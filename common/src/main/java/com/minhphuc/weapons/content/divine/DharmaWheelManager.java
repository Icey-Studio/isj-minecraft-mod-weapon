package com.minhphuc.weapons.content.divine;

import com.minhphuc.weapons.content.tensura.MagiculesManager;
import com.minhphuc.weapons.content.tensura.SkillNullificationAbility;
import com.minhphuc.weapons.content.tensura.VoiceOfTheWorld;
import com.minhphuc.weapons.data.EntityDataHelper;
import com.minhphuc.weapons.init.ModItems;
import com.minhphuc.weapons.network.ClientboundSyncDharmaWheelPacket;
import com.minhphuc.weapons.network.ModMessages;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Quản lý cơ chế Pháp Luân Bát Chánh của Mahoraga (Eight-Handled Sword Dharma Wheel).
 * - Mọi người chơi tìm thấy Pháp Luân đều có thể kích hoạt:
 *   + Người thường: giới hạn tối đa 2 ô nhớ sát thương, thích nghi tối đa nấc 3 (75% giảm sát thương).
 *   + Chân Ma Vương (True Demon Lord) / Creative: mở khóa [Vòng Vô Hạn] — không giới hạn ô nhớ,
 *     đạt 100% miễn nhiễm ở nấc 4 và tiếp tục xoay vô hạn (nấc 5+) để kháng hiệu ứng, chống đẩy lùi,
 *     tăng hồi phục HP/Ma tố và phản đòn thích nghi lên thực thể tấn công.
 * - Bao phủ cả sát thương Vanilla lẫn các nhánh sức mạnh đặc thù trong mod (Tensura, Divine, Dark Gathering, Space).
 */
public class DharmaWheelManager {

    private static final String KEY_SAVED_ROTATIONS = "DharmaSavedRotations";
    private static final String KEY_WHEEL_NBT = "DharmaWheelData";
    public static final int NORMAL_MAX_MEMORY_SLOTS = 2;
    public static final int NORMAL_MAX_STAGE = 3;
    public static final int IMMUNITY_STAGE = 4;
    public static final long SPIN_COOLDOWN_TICKS = 50L; // 2.5 giây mỗi nấc xoay
    private static final long UPKEEP_MAGICULE_COST = 15L; // Mỗi giây duy trì

    public enum DamageCategory {
        MELEE("Cận Chiến", "§f⚔"),
        PROJECTILE("Tầm Xa", "§e🏹"),
        FIRE_HEAT("Lửa & Nhiệt", "§6🔥"),
        EXPLOSION("Nổ", "§c💥"),
        LIGHTNING("Sét", "§b⚡"),
        SONIC_VOID("Sóng Âm & Hư Không", "§3🔊"),
        MAGIC_DOT("Ma Thuật & Độc", "§5✦"),
        ENVIRONMENT("Môi Trường", "§a🌿"),
        TENSURA_ABYSS("Hư Vô & Hắc Hỏa", "§8❖"),
        DRAGON_COSMIC("Long Năng & Thiên Thạch", "§c☄"),
        DIVINE_HOLY("Thánh Quang & Thần Khí", "§e☀"),
        DARK_CURSE("Nguyền Chú", "§4☠");

        public final String displayName;
        public final String icon;

        DamageCategory(String displayName, String icon) {
            this.displayName = displayName;
            this.icon = icon;
        }
    }

    public static class WheelState {
        public boolean active = false;
        public int totalRotations = 0;
        public long lastSpinTick = -100L;
        public long lastHealTick = -100L;
        public long lastUpkeepTick = 0L;
        public long lastEmergencyReviveTick = -400L;
        public long lastLightningProcTick = -100L;
        public long lastAuraTick = -100L;
        public long lastSkillCastTick = -200L;
        public int sealAdaptTicks = 0;
        public int urielProgress = 0;
        public boolean urielBypassed = false;
        public boolean awakenedInnate = false;
        public boolean awakeningRolled = false;
        public double lastSafeX = 0.0D;
        public double lastSafeY = 80.0D;
        public double lastSafeZ = 0.0D;
        public boolean hasSafePos = false;
        public final LinkedHashMap<DamageCategory, Integer> adaptations = new LinkedHashMap<>(8, 0.75f, true);
        public final LinkedHashMap<EntityType<?>, Integer> entityAdaptations = new LinkedHashMap<>(16, 0.75f, true);
        public final LinkedHashMap<String, Integer> skillAdaptations = new LinkedHashMap<>(16, 0.75f, true);
        public final Set<DamageCategory> learnedSkills = new LinkedHashSet<>();
    }

    public static boolean hasAdaptedAgainstBypass(Player player, DamageSource source) {
        if (player == null || source == null) return false;
        WheelState state = STATES.get(player.getUUID());
        if (state == null || !state.active) return false;
        DamageCategory cat = classifyDamage(source);
        if (state.adaptations.getOrDefault(cat, 0) >= IMMUNITY_STAGE) return true;
        String skillKey = normalizeSkillKey(source);
        if (skillKey != null && state.skillAdaptations.getOrDefault(skillKey, 0) >= IMMUNITY_STAGE) return true;
        if (source.getEntity() instanceof LivingEntity attacker) {
            if (state.entityAdaptations.getOrDefault(attacker.getType(), 0) >= IMMUNITY_STAGE) return true;
        }
        return false;
    }

    static final Map<UUID, WheelState> STATES = new ConcurrentHashMap<>();

    public static WheelState getOrCreateState(UUID uuid) {
        return STATES.computeIfAbsent(uuid, k -> new WheelState());
    }

    /**
     * Lấy trạng thái từ RAM hoặc khôi phục từ NBT của thực thể nếu chưa nạp.
     */
    public static WheelState getOrLoadState(LivingEntity entity) {
        if (entity == null) return new WheelState();
        WheelState existing = STATES.get(entity.getUUID());
        if (existing != null) return existing;
        WheelState loaded = new WheelState();
        loadStateFromEntity(entity, loaded);
        STATES.put(entity.getUUID(), loaded);
        return loaded;
    }

    public static void saveStateToEntity(LivingEntity entity, WheelState state) {
        if (entity == null || state == null) return;
        CompoundTag custom = EntityDataHelper.getCustomData(entity);
        CompoundTag tag = new CompoundTag();
        tag.putBoolean("Active", state.active);
        tag.putInt("TotalRotations", state.totalRotations);
        tag.putInt("UrielProgress", state.urielProgress);
        tag.putBoolean("UrielBypassed", state.urielBypassed);
        tag.putBoolean("AwakenedInnate", state.awakenedInnate);
        tag.putBoolean("AwakeningRolled", state.awakeningRolled);

        ListTag catList = new ListTag();
        for (Map.Entry<DamageCategory, Integer> e : state.adaptations.entrySet()) {
            CompoundTag entry = new CompoundTag();
            entry.putString("Key", e.getKey().name());
            entry.putInt("Stage", e.getValue());
            catList.add(entry);
        }
        tag.put("Categories", catList);

        ListTag entList = new ListTag();
        for (Map.Entry<EntityType<?>, Integer> e : state.entityAdaptations.entrySet()) {
            ResourceLocation id = BuiltInRegistries.ENTITY_TYPE.getKey(e.getKey());
            CompoundTag entry = new CompoundTag();
            entry.putString("Key", id.toString());
            entry.putInt("Stage", e.getValue());
            entList.add(entry);
        }
        tag.put("Entities", entList);

        ListTag skillList = new ListTag();
        for (Map.Entry<String, Integer> e : state.skillAdaptations.entrySet()) {
            CompoundTag entry = new CompoundTag();
            entry.putString("Key", e.getKey());
            entry.putInt("Stage", e.getValue());
            skillList.add(entry);
        }
        tag.put("Skills", skillList);

        ListTag learnedList = new ListTag();
        for (DamageCategory cat : state.learnedSkills) {
            learnedList.add(StringTag.valueOf(cat.name()));
        }
        tag.put("LearnedSkills", learnedList);

        custom.put(KEY_WHEEL_NBT, tag);
        if (entity instanceof Player) {
            custom.putInt(KEY_SAVED_ROTATIONS, state.totalRotations);
        }
    }

    private static void loadStateFromEntity(LivingEntity entity, WheelState state) {
        CompoundTag custom = EntityDataHelper.getCustomData(entity);
        if (!custom.contains(KEY_WHEEL_NBT, Tag.TAG_COMPOUND)) {
            int legacyRot = custom.getInt(KEY_SAVED_ROTATIONS);
            if (legacyRot > 0) {
                state.totalRotations = legacyRot;
            }
            return;
        }
        CompoundTag tag = custom.getCompound(KEY_WHEEL_NBT);
        state.active = tag.getBoolean("Active");
        state.totalRotations = tag.getInt("TotalRotations");
        state.urielProgress = tag.getInt("UrielProgress");
        state.urielBypassed = tag.getBoolean("UrielBypassed");
        state.awakenedInnate = tag.getBoolean("AwakenedInnate");
        state.awakeningRolled = tag.getBoolean("AwakeningRolled");

        state.adaptations.clear();
        ListTag catList = tag.getList("Categories", Tag.TAG_COMPOUND);
        for (int i = 0; i < catList.size(); i++) {
            CompoundTag entry = catList.getCompound(i);
            try {
                DamageCategory cat = DamageCategory.valueOf(entry.getString("Key"));
                int st = entry.getInt("Stage");
                if (st > 0) state.adaptations.put(cat, st);
            } catch (IllegalArgumentException ignored) {
            }
        }

        state.entityAdaptations.clear();
        ListTag entList = tag.getList("Entities", Tag.TAG_COMPOUND);
        for (int i = 0; i < entList.size(); i++) {
            CompoundTag entry = entList.getCompound(i);
            ResourceLocation id = ResourceLocation.tryParse(entry.getString("Key"));
            int st = entry.getInt("Stage");
            if (id != null && st > 0) {
                BuiltInRegistries.ENTITY_TYPE.getOptional(id).ifPresent(type -> state.entityAdaptations.put(type, st));
            }
        }

        state.skillAdaptations.clear();
        ListTag skillList = tag.getList("Skills", Tag.TAG_COMPOUND);
        for (int i = 0; i < skillList.size(); i++) {
            CompoundTag entry = skillList.getCompound(i);
            String key = entry.getString("Key");
            int st = entry.getInt("Stage");
            if (!key.isEmpty() && st > 0) {
                state.skillAdaptations.put(key, st);
            }
        }

        state.learnedSkills.clear();
        ListTag learnedList = tag.getList("LearnedSkills", Tag.TAG_STRING);
        for (int i = 0; i < learnedList.size(); i++) {
            try {
                state.learnedSkills.add(DamageCategory.valueOf(learnedList.getString(i)));
            } catch (IllegalArgumentException ignored) {
            }
        }
    }

    public static void clearWheelData(LivingEntity entity) {
        if (entity == null) return;
        STATES.remove(entity.getUUID());
        CompoundTag custom = EntityDataHelper.getCustomData(entity);
        custom.remove(KEY_WHEEL_NBT);
        custom.putInt(KEY_SAVED_ROTATIONS, 0);
    }

    public static boolean isWheelActive(LivingEntity entity) {
        if (entity == null) return false;
        WheelState state = STATES.get(entity.getUUID());
        return state != null && state.active;
    }

    public static boolean canUseWheel(Player player) {
        return player != null;
    }

    public static boolean isInfiniteWheelUnlocked(Player player) {
        if (player == null) return false;
        if (player.isCreative()) return true;
        return EntityDataHelper.getCustomData(player).getBoolean("TensuraTrueDemonLord");
    }

    public static boolean hasWheelItem(Player player) {
        if (player == null) return false;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            if (player.getInventory().getItem(i).is(ModItems.MAHORAGA_DHARMA_WHEEL.get())) {
                return true;
            }
        }
        return false;
    }

    public static void toggleWheel(ServerPlayer player) {
        WheelState state = getOrLoadState(player);
        if (!state.active) {
            state.active = true;
            state.lastUpkeepTick = player.level().getGameTime();
            boolean infinite = isInfiniteWheelUnlocked(player);
            player.displayClientMessage(Component.literal(infinite
                    ? "§6§l[Pháp Luân Bát Chánh — Vô Hạn] §aĐã kích hoạt — Giữ nguyên mọi thích nghi đã tích lũy!"
                    : "§6§l[Pháp Luân Bát Chánh] §aĐã kích hoạt — Tiếp tục phân tích quy luật sát thương (Giới hạn Thường: 2 ô / 75%)."), true);
            if (player.level() instanceof ServerLevel sl) {
                sl.playSound(null, player.getX(), player.getY(), player.getZ(),
                        SoundEvents.BELL_BLOCK, SoundSource.PLAYERS, 1.4F, 0.75F);
                sl.playSound(null, player.getX(), player.getY(), player.getZ(),
                        SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 0.6F, 1.35F);
                spawnSpinRing(sl, player, true);
            }
        } else {
            deactivateWheel(player, "§6§l[Pháp Luân Bát Chánh] §7Đã tạm thu hồi pháp luân (giữ nguyên điểm thích nghi).");
        }
        saveStateToEntity(player, state);
        syncState(player);
    }

    public static void deactivateWheel(ServerPlayer player, String reason) {
        WheelState state = STATES.get(player.getUUID());
        if (state == null || !state.active) return;
        state.active = false;
        saveStateToEntity(player, state);
        if (reason != null) {
            player.displayClientMessage(Component.literal(reason), true);
        }
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 0.9F, 1.1F);
        syncState(player);
    }

    public static void onPlayerLoginOrSync(ServerPlayer player) {
        if (player == null) return;
        WheelState state = getOrLoadState(player);
        if (state.active) {
            state.lastUpkeepTick = player.level().getGameTime();
        }
        syncState(player);
    }

    public static void onPlayerClone(ServerPlayer oldPlayer, ServerPlayer newPlayer, boolean wonGame) {
        if (newPlayer == null) return;
        if (!wonGame) {
            clearWheelData(newPlayer);
            syncState(newPlayer);
            return;
        }
        if (oldPlayer != null) {
            WheelState oldState = getOrLoadState(oldPlayer);
            saveStateToEntity(newPlayer, oldState);
            STATES.put(newPlayer.getUUID(), oldState);
        }
        syncState(newPlayer);
    }

    public static void onPlayerQuit(ServerPlayer player) {
        if (player == null) return;
        WheelState state = STATES.remove(player.getUUID());
        if (state != null) {
            saveStateToEntity(player, state);
        }
    }

    public static void clearOnDeathOrLogout(UUID uuid) {
        STATES.remove(uuid);
    }

    public static void onPlayerDeath(ServerPlayer player) {
        if (player == null) return;
        clearWheelData(player);
        syncState(player);
    }

    public static void tickPlayer(ServerPlayer player) {
        WheelState state = STATES.get(player.getUUID());
        if (state == null || !state.active) return;

        if (!hasWheelItem(player)) {
            deactivateWheel(player, "§6§l[Pháp Luân Bát Chánh] §cKhông tìm thấy Pháp Luân trong hành trang — Đã tự động thu hồi.");
            return;
        }

        long now = player.level().getGameTime();
        boolean infinite = isInfiniteWheelUnlocked(player);

        if (player.onGround() && player.getY() > player.level().getMinBuildHeight() + 4) {
            state.lastSafeX = player.getX();
            state.lastSafeY = player.getY();
            state.lastSafeZ = player.getZ();
            state.hasSafePos = true;
        }

        // Thích nghi Hư Không: Rơi xuống Void tự động dịch chuyển ngược lên vị trí an toàn
        if (state.adaptations.getOrDefault(DamageCategory.SONIC_VOID, 0) >= IMMUNITY_STAGE
                && player.getY() < player.level().getMinBuildHeight() + 2
                && state.hasSafePos) {
            player.teleportTo(state.lastSafeX, state.lastSafeY + 1.0D, state.lastSafeZ);
            player.resetFallDistance();
            player.displayClientMessage(Component.literal("§d§l[Bát Chánh] §fThích nghi Hư Không — Đã dịch chuyển thoát khỏi Void!"), true);
        }

        // Phá giải Phong Sát Kỹ Năng ở trạng thái Vòng Vô Hạn
        if (infinite && SkillNullificationAbility.isEntitySkillSealed(player)) {
            state.sealAdaptTicks++;
            if (state.sealAdaptTicks >= 60) {
                state.sealAdaptTicks = 0;
                state.totalRotations++;
                SkillNullificationAbility.clearEntitySeal(player);
                player.displayClientMessage(Component.literal("§d§l[Bát Chánh Vô Hạn] §fĐã thích nghi và phá giải hoàn toàn §cPhong Sát Kỹ Năng!"), true);
                if (player.level() instanceof ServerLevel sl) {
                    spawnSpinRing(sl, player, true);
                    sl.playSound(null, player.getX(), player.getY(), player.getZ(),
                            SoundEvents.BELL_BLOCK, SoundSource.PLAYERS, 1.5F, 1.4F);
                }
                syncState(player);
            }
        } else {
            state.sealAdaptTicks = 0;
        }

        // Hào Quang Bát Chánh & Địa Chấn Trọng Lực: đẩy nhẹ, làm chậm & kéo mob bay xuống đất khi bị vây (>= 3 mob hoặc xoay >= 4)
        if (state.totalRotations >= 4 && now - state.lastAuraTick >= 15L && player.level() instanceof ServerLevel sl) {
            state.lastAuraTick = now;
            List<LivingEntity> nearbyHostiles = sl.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(6.0D),
                    e -> e != player && e.isAlive() && !(e instanceof Player));
            if (nearbyHostiles.size() >= 3 || state.totalRotations >= 8) {
                for (LivingEntity mob : nearbyHostiles) {
                    mob.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 1, true, false));
                    if (mob.getY() > player.getY() + 1.8D) {
                        mob.setDeltaMovement(mob.getDeltaMovement().x, -0.55D, mob.getDeltaMovement().z);
                    }
                    net.minecraft.world.phys.Vec3 push = mob.position().subtract(player.position());
                    if (push.lengthSqr() > 0.01D) {
                        push = push.normalize().scale(0.32D);
                        mob.push(push.x, 0.08D, push.z);
                    }
                }
            }
        }

        if (now - state.lastUpkeepTick >= 20L) {
            state.lastUpkeepTick = now;
            if (!player.isCreative()) {
                long currentMp = MagiculesManager.getCurrentMagicules(player);
                if (currentMp < UPKEEP_MAGICULE_COST) {
                    deactivateWheel(player, "§6§l[Pháp Luân Bát Chánh] §cMa tố cạn kiệt — Pháp luân ngừng hoạt động!");
                    return;
                }
                MagiculesManager.consumeMagiculesWithExhaustion(player, UPKEEP_MAGICULE_COST, true, "Pháp Luân Bát Chánh");
            }

            // Tình huống 1, 4, 14: Bất Đói Vĩnh Cửu & Thần Nhãn Hang Sâu (ánh sáng < 4 hoặc bị Mù)
            if (player.getFoodData().getFoodLevel() < 14) {
                player.getFoodData().eat(4, 0.8F);
            }
            if (player.hasEffect(MobEffects.BLINDNESS) || player.hasEffect(MobEffects.DARKNESS)
                    || player.level().getMaxLocalRawBrightness(player.blockPosition()) < 4) {
                player.removeEffect(MobEffects.BLINDNESS);
                player.removeEffect(MobEffects.DARKNESS);
                player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 240, 0, true, false));
            }

            // Tình huống 2, 3, 5, 15, 46: Giải độc, Héo mòn, Trì trệ, Levitation & Bất Tử Trạng Thái
            player.removeEffect(MobEffects.POISON);
            player.removeEffect(MobEffects.CONFUSION);
            player.removeEffect(MobEffects.DIG_SLOWDOWN);
            if (infinite) {
                player.removeEffect(MobEffects.WITHER);
                player.removeEffect(MobEffects.WEAKNESS);
                player.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
                player.removeEffect(MobEffects.LEVITATION);
                if (state.totalRotations >= 15) {
                    player.addEffect(new MobEffectInstance(MobEffects.DIG_SPEED, 45, 3, true, false));
                    player.addEffect(new MobEffectInstance(MobEffects.JUMP, 45, 1, true, false));
                }
                if (state.totalRotations >= 25) {
                    player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 45, 1, true, false));
                    player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 45, 2, true, false));
                }
            }

            // Nội tại thích nghi quy luật môi trường & tự nhiên (từ Nấc 3+ cho người thường, nâng cấp ở Nấc 4+)
            int fireStage = state.adaptations.getOrDefault(DamageCategory.FIRE_HEAT, 0);
            if (fireStage >= NORMAL_MAX_STAGE) {
                player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 45, 0, true, false));
                player.clearFire();
            }
            int envStage = state.adaptations.getOrDefault(DamageCategory.ENVIRONMENT, 0);
            if (envStage >= NORMAL_MAX_STAGE) {
                player.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, 45, 0, true, false));
                if (player.isInWater() && player.getAirSupply() < player.getMaxAirSupply()) {
                    player.setAirSupply(player.getMaxAirSupply());
                }
                player.setTicksFrozen(0);
                if (envStage >= IMMUNITY_STAGE) {
                    player.addEffect(new MobEffectInstance(MobEffects.DOLPHINS_GRACE, 45, 0, true, false));
                }
            }
            if (state.adaptations.getOrDefault(DamageCategory.LIGHTNING, 0) >= IMMUNITY_STAGE) {
                player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 45, 1, true, false));
            }

            // Nếu đã thích nghi Nguyền Chú >= nấc 3: tự động giải các hiệu ứng suy yếu/độc/wither
            int curseStage = state.adaptations.getOrDefault(DamageCategory.DARK_CURSE, 0);
            if (curseStage >= 3) {
                player.removeEffect(MobEffects.WITHER);
                player.removeEffect(MobEffects.WEAKNESS);
                player.removeEffect(MobEffects.DARKNESS);
            }
        }
    }

    /**
     * Xử lý sát thương đi vào người chơi đang bật Pháp Luân Bát Chánh.
     * Trả về lượng sát thương sau khi đã giảm trừ (0.0F = miễn nhiễm hoàn toàn).
     */
    public static float onModifyIncomingDamage(ServerPlayer player, DamageSource source, float amount) {
        if (amount <= 0.0F) return amount;
        WheelState state = STATES.get(player.getUUID());
        if (state == null || !state.active) return amount;

        if (!hasWheelItem(player)) {
            deactivateWheel(player, null);
            return amount;
        }

        boolean infinite = isInfiniteWheelUnlocked(player);
        int maxStageForPlayer = infinite ? Integer.MAX_VALUE : NORMAL_MAX_STAGE;

        DamageCategory category = classifyDamage(source);
        EntityType<?> attackerType = (source.getEntity() instanceof LivingEntity living && living != player)
                ? living.getType()
                : null;
        String skillKey = normalizeSkillKey(source);

        int catStage = Math.min(state.adaptations.getOrDefault(category, 0), maxStageForPlayer);
        int entStage = attackerType != null
                ? Math.min(state.entityAdaptations.getOrDefault(attackerType, 0), maxStageForPlayer)
                : 0;
        int skillStage = skillKey != null
                ? Math.min(state.skillAdaptations.getOrDefault(skillKey, 0), maxStageForPlayer)
                : 0;
        int effectiveStage = Math.max(catStage, Math.max(entStage, skillStage));

        // 0. Né Đòn Tuyệt Đối (Absolute Evasion - từ Nấc 4+: 15% + 10% mỗi cấp Vô Hạn, tối đa 75%)
        long now = player.level().getGameTime();
        if (effectiveStage >= IMMUNITY_STAGE) {
            int infiniteTier = Math.max(0, effectiveStage - IMMUNITY_STAGE);
            double evadeChance = Math.min(0.75D, 0.15D + infiniteTier * 0.10D);
            if (player.getRandom().nextDouble() < evadeChance) {
                if (player.level() instanceof ServerLevel sl) {
                    sl.sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 1.0, player.getZ(), 8, 0.3, 0.4, 0.3, 0.08);
                    sl.playSound(null, player.getX(), player.getY(), player.getZ(),
                            SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.45F, 1.8F);
                }
                player.displayClientMessage(Component.literal("§d§l[Bát Chánh] §bNé Đòn Tuyệt Đối!"), true);
                return 0.0F;
            }
        }

        // 1. Giảm sát thương theo nấc cao nhất trong 3 tầng (Nhóm / Sinh vật / Kỹ năng)
        float reducedAmount = amount;
        if (effectiveStage >= IMMUNITY_STAGE) {
            reducedAmount = 0.0F;
        } else if (effectiveStage > 0) {
            reducedAmount = amount * (1.0F - 0.25F * effectiveStage);
        }

        // 2. Xử lý giải trừ hiệu ứng khi stage >= 3 (và chống đẩy lùi khi đạt Vòng Vô Hạn >= 5)
        if (effectiveStage >= 3) {
            applyImmunityCleansing(player, category, effectiveStage >= 5);
        }

        // Tình huống 22 & 23: Cộng Hưởng Chân Long & Áp Chế Đại Boss
        if (source.getEntity() instanceof LivingEntity bossAttacker && effectiveStage >= 2) {
            String cls = bossAttacker.getClass().getSimpleName();
            if (cls.contains("Veldora") || cls.contains("Velgrynd") || cls.contains("Velzard") || cls.contains("Milim")) {
                reducedAmount *= 0.50F;
            } else if (bossAttacker.getMaxHealth() > 200.0F) {
                reducedAmount *= 0.70F;
                bossAttacker.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 60, 1, true, false));
            }
        }

        // Tình huống 39: Cạn Kiệt Ma Tố (< 10%) -> Chuyển hóa sát thương thành +2,000 MP
        if (!player.isCreative()) {
            long curMp = MagiculesManager.getCurrentMagicules(player);
            long maxMp = MagiculesManager.getMaxMagicules(player);
            if (maxMp > 0 && curMp * 10L < maxMp) {
                MagiculesManager.restoreMagicules(player, 2_000L);
            }
        }

        // 3. Nếu đã miễn nhiễm 100% (nấc 4+): Hấp thụ hồi phục toàn diện (HP + MP + Khiên Vàng) + phản đòn + phản đạn + xung kích
        if (effectiveStage >= IMMUNITY_STAGE) {
            int infiniteTier = Math.max(0, effectiveStage - IMMUNITY_STAGE);
            int totalAdapted = state.adaptations.size() + state.entityAdaptations.size() + state.skillAdaptations.size();
            boolean singularity = totalAdapted >= 12;
            if (now - state.lastHealTick >= 15L) {
                state.lastHealTick = now;
                float healAmt = Math.min(18.0F, (1.5F + infiniteTier * 0.75F + amount * 0.15F) * (singularity ? 2.0F : 1.0F));
                long mpRestore = (30L + infiniteTier * 20L + Math.round(amount * 5.0D)) * (singularity ? 2L : 1L);
                player.heal(healAmt);
                player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 100, Math.min(4, infiniteTier), true, false));
                if (!player.isCreative()) {
                    MagiculesManager.restoreMagicules(player, mpRestore);
                }
            }
            // Tình huống 27 & 28: Hấp thụ Nổ thành Máu (+6 HP) & Sét thành Ma Tố (+1,500 MP)
            if (category == DamageCategory.EXPLOSION) {
                player.heal(6.0F);
            } else if (category == DamageCategory.LIGHTNING && !player.isCreative()) {
                MagiculesManager.restoreMagicules(player, 1_500L);
            }
            if (infiniteTier > 0 && source.getEntity() instanceof LivingEntity attacker && attacker != player && attacker.isAlive()) {
                float counterDamage = Math.min(40.0F, 4.0F + infiniteTier * 2.5F);
                attacker.hurt(player.damageSources().magic(), counterDamage);
            }
            // Tình huống 17 & 18: Phản ngược đạn tầm xa & Dịch Chuyển Phản Công khi Sneak bị bắn >= 10m
            if (catStage >= IMMUNITY_STAGE && source.getDirectEntity() instanceof Projectile proj
                    && proj.getOwner() instanceof LivingEntity shooter && shooter != player && shooter.isAlive()) {
                shooter.hurt(player.damageSources().mobProjectile(proj, player), Math.max(4.0F, amount * 0.65F));
                if (infinite && player.isShiftKeyDown() && player.distanceToSqr(shooter) >= 100.0D) {
                    net.minecraft.world.phys.Vec3 behind = shooter.position().subtract(shooter.getLookAngle().scale(1.8D));
                    player.teleportTo(behind.x, shooter.getY(), behind.z);
                    player.displayClientMessage(Component.literal("§d§l[Bát Chánh] §bDịch Chuyển Phản Công!"), true);
                }
            }
            // Đáp đất từ trên cao tạo sóng xung kích (Environment >= 4)
            if (catStage >= IMMUNITY_STAGE && source.is(DamageTypeTags.IS_FALL) && amount >= 4.0F && player.level() instanceof ServerLevel sl) {
                for (LivingEntity nearby : sl.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(5.0D), e -> e != player && e.isAlive())) {
                    nearby.hurt(player.damageSources().playerAttack(player), Math.min(30.0F, amount * 1.5F));
                }
                sl.sendParticles(ParticleTypes.EXPLOSION, player.getX(), player.getY() + 0.2, player.getZ(), 4, 1.5, 0.2, 1.5, 0.05);
            }
            if (player.level() instanceof ServerLevel sl) {
                DustParticleOptions dust = infiniteTier > 0
                        ? new DustParticleOptions(new Vector3f(0.85F, 0.45F, 1.0F), 1.4F)
                        : new DustParticleOptions(new Vector3f(1.0F, 0.85F, 0.25F), 1.3F);
                sl.sendParticles(dust, player.getX(), player.getY() + 1.1, player.getZ(), 10, 0.45, 0.5, 0.45, 0.02);
                sl.playSound(null, player.getX(), player.getY(), player.getZ(),
                        SoundEvents.SHIELD_BLOCK, SoundSource.PLAYERS, 0.7F, infiniteTier > 0 ? 1.65F : 1.45F);
            }
        }

        // 4. Xoay khẩn cấp chống sốc sát thương (Emergency Adaptation Revive - Vòng Vô Hạn)
        if (infinite && effectiveStage < IMMUNITY_STAGE && reducedAmount > 0.0F
                && (player.getHealth() - reducedAmount) <= 0.0F
                && !source.is(DamageTypes.FELL_OUT_OF_WORLD)
                && (now - state.lastEmergencyReviveTick) >= 200L) {
            long mpCost = 5_000L;
            if (player.isCreative() || MagiculesManager.getCurrentMagicules(player) >= mpCost) {
                if (!player.isCreative()) {
                    MagiculesManager.consumeMagiculesWithExhaustion(player, mpCost, true, "Xoay Khẩn Cấp Bát Chánh");
                }
                state.lastEmergencyReviveTick = now;
                player.setHealth(Math.max(player.getHealth(), 4.0F));
                advanceAdaptation(player, state, category, attackerType, skillKey, now, true);
                player.displayClientMessage(Component.literal("§d§l[Bát Chánh Vô Hạn] §eXoay Khẩn Cấp — Đã hóa giải đòn kết liễu & thích nghi ngay lập tức!"), true);
                if (player.level() instanceof ServerLevel sl) {
                    sl.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, player.getX(), player.getY() + 1.0, player.getZ(), 24, 0.5, 0.6, 0.5, 0.12);
                }
                return 0.0F;
            }
        }

        // 5. Nếu còn dư địa thích nghi ở bất kỳ tầng nào -> Xoay 45 độ (Vòng Xoay Siêu Tốc 1.0s ở Vô Hạn >= 15 vòng)
        long spinCd = (infinite && state.totalRotations >= 15) ? 20L : SPIN_COOLDOWN_TICKS;
        boolean canAdvanceAny = catStage < maxStageForPlayer
                || (attackerType != null && entStage < maxStageForPlayer)
                || (skillKey != null && skillStage < maxStageForPlayer);
        if (canAdvanceAny && now - state.lastSpinTick >= spinCd) {
            advanceAdaptation(player, state, category, attackerType, skillKey, now, infinite);
        }

        return effectiveStage >= IMMUNITY_STAGE ? 0.0F : reducedAmount;
    }

    /**
     * Xuyên phá Phòng Ngự Tuyệt Đối Uriel khi đạt Vòng Vô Hạn Lv.3+ (nấc 7+ hoặc >= 20 vòng xoay).
     */
    public static boolean canBypassAbsoluteDefense(ServerPlayer attacker, LivingEntity target) {
        if (attacker == null || target == null) return false;
        WheelState state = STATES.get(attacker.getUUID());
        if (state == null || !state.active || !isInfiniteWheelUnlocked(attacker)) return false;
        int entStage = state.entityAdaptations.getOrDefault(target.getType(), 0);
        int holyStage = state.adaptations.getOrDefault(DamageCategory.DIVINE_HOLY, 0);
        return entStage >= 7 || holyStage >= 7 || state.totalRotations >= 20;
    }

    /**
     * Xử lý đòn đánh đầu ra của người chơi đang bật Vòng Vô Hạn:
     * - Từ Nấc 4+: Đính kèm nguyên tố đã thích nghi (Lửa, Nguyền chú, Thiên lôi).
     * - Từ Vô Hạn Lv.1 (Nấc 5+): Phá khiên, xóa buff Kháng Cự / Hấp Thụ và tăng sát thương (+20%/cấp, tối đa +200%).
     */
    public static float onModifyOutgoingDamage(ServerPlayer attacker, LivingEntity target, float amount) {
        if (amount <= 0.0F || attacker == null || target == null) return amount;
        WheelState state = STATES.get(attacker.getUUID());
        if (state == null || !state.active) return amount;

        // Bắt chước nguyên tố từ thích nghi (Nấc 4+)
        if (state.adaptations.getOrDefault(DamageCategory.FIRE_HEAT, 0) >= IMMUNITY_STAGE) {
            target.igniteForSeconds(5.0F);
        }
        if (state.adaptations.getOrDefault(DamageCategory.ENVIRONMENT, 0) >= IMMUNITY_STAGE) {
            target.setTicksFrozen(Math.max(target.getTicksFrozen(), 140));
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 2));
        }
        if (state.adaptations.getOrDefault(DamageCategory.DARK_CURSE, 0) >= IMMUNITY_STAGE) {
            target.addEffect(new MobEffectInstance(MobEffects.WITHER, 80, 1));
        }
        // Thanh Tẩy Tà Ác (1.5x lên Undead / Ác ma)
        if (target.isInvertedHealAndHarm() || target.getClass().getSimpleName().contains("Demon")) {
            amount *= 1.5F;
        }
        long now = attacker.level().getGameTime();
        if (state.adaptations.getOrDefault(DamageCategory.LIGHTNING, 0) >= IMMUNITY_STAGE
                && now - state.lastLightningProcTick >= 80L
                && attacker.level() instanceof ServerLevel sl) {
            state.lastLightningProcTick = now;
            LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(sl);
            if (bolt != null) {
                bolt.moveTo(target.getX(), target.getY(), target.getZ());
                bolt.setCause(attacker);
                sl.addFreshEntity(bolt);
            }
        }

        if (!isInfiniteWheelUnlocked(attacker)) return amount;

        int entStage = state.entityAdaptations.getOrDefault(target.getType(), 0);
        int maxCatStage = 0;
        for (int st : state.adaptations.values()) {
            if (st > maxCatStage) maxCatStage = st;
        }
        int peakStage = Math.max(entStage, maxCatStage);
        if (peakStage <= IMMUNITY_STAGE) return amount;

        // Chém xuyên quy luật: Xóa Kháng Cự, Hấp Thụ & Phá Khiên
        target.removeEffect(MobEffects.DAMAGE_RESISTANCE);
        target.removeEffect(MobEffects.ABSORPTION);
        if (target instanceof Player targetPlayer) {
            targetPlayer.disableShield();
        }

        // Hút Máu Thích Nghi (12%) & Đánh Lan Sóng Âm (3.5m)
        attacker.heal(Math.min(12.0F, amount * 0.12F));
        if (attacker.level() instanceof ServerLevel sl) {
            for (LivingEntity cleaveMob : sl.getEntitiesOfClass(LivingEntity.class, target.getBoundingBox().inflate(3.5D),
                    e -> e != attacker && e != target && e.isAlive())) {
                cleaveMob.hurt(sl.damageSources().magic(), Math.min(45.0F, amount * 0.40F));
            }
        }

        int infiniteTier = entStage > IMMUNITY_STAGE ? (entStage - IMMUNITY_STAGE) : Math.max(1, (peakStage - IMMUNITY_STAGE) / 2);
        float multiplier = 1.25F + Math.min(2.0F, infiniteTier * 0.20F);
        return amount * multiplier;
    }

    /**
     * Thao tác chủ động 1 (Shift + Chuột Phải Vòng Bát Chánh): Xung Kích Bát Chánh — Hất tung & giải giáp 12m.
     */
    public static void castDharmaShockwave(ServerLevel level, ServerPlayer player) {
        if (!hasWheelItem(player)) return;
        int hitCount = 0;
        for (LivingEntity mob : level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(12.0D),
                e -> e != player && e.isAlive())) {
            mob.removeEffect(MobEffects.DAMAGE_RESISTANCE);
            mob.removeEffect(MobEffects.ABSORPTION);
            mob.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 3));
            net.minecraft.world.phys.Vec3 dir = mob.position().subtract(player.position());
            if (dir.lengthSqr() > 0.01D) {
                dir = dir.normalize().scale(2.1D);
                mob.push(dir.x, 0.75D, dir.z);
            }
            mob.hurt(level.damageSources().playerAttack(player), 42.0F);
            hitCount++;
        }
        spawnSpinRing(level, player, true);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 1.2F, 1.4F);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 1.2F, 1.2F);
        player.displayClientMessage(Component.literal("§6§l[Xung Kích Bát Chánh] §fĐã hất tung & giải giáp §e" + hitCount + " §fmục tiêu quanh 12m!"), true);
    }

    /**
     * Thao tác chủ động 2 (Shift + Chuột Trái Vòng Bát Chánh): Hấp Tinh Ma Tố — Hút HP & MP quanh 16m.
     */
    public static void castDharmaSiphon(ServerLevel level, ServerPlayer player) {
        if (!hasWheelItem(player)) return;
        int count = 0;
        for (LivingEntity mob : level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(16.0D),
                e -> e != player && e.isAlive())) {
            mob.hurt(level.damageSources().magic(), 28.0F);
            count++;
        }
        if (count > 0) {
            player.heal(Math.min(player.getMaxHealth(), count * 4.0F));
            if (!player.isCreative()) {
                MagiculesManager.restoreMagicules(player, count * 3_500L);
            }
        }
        level.sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 1.0D, player.getZ(), 20, 1.5, 0.8, 1.5, 0.05);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BELL_BLOCK, SoundSource.PLAYERS, 1.4F, 1.35F);
        player.displayClientMessage(Component.literal("§d§l[Hấp Tinh Ma Tố] §fĐã hấp thụ sinh lực & Ma tố từ §e" + count + " §fkẻ địch quanh 16m!"), true);
    }

    static String normalizeSkillKey(DamageSource source) {
        if (source == null) return null;
        String id = source.getMsgId() != null ? source.getMsgId().trim().toLowerCase() : "";
        if (source.getEntity() instanceof LivingEntity living) {
            ItemStack held = living.getMainHandItem();
            if (!held.isEmpty()) {
                String itemKey = held.getItem().getDescriptionId();
                return id.isEmpty() ? itemKey : id + ":" + itemKey;
            }
        }
        return id.isEmpty() ? null : id;
    }

    private static void advanceAdaptation(ServerPlayer player, WheelState state, DamageCategory category,
                                          EntityType<?> attackerType, String skillKey, long now, boolean infinite) {
        int maxSlots = infinite ? Integer.MAX_VALUE : NORMAL_MAX_MEMORY_SLOTS;
        int maxStage = infinite ? Integer.MAX_VALUE : NORMAL_MAX_STAGE;

        // 1) Thích nghi Nhóm sát thương
        if (!state.adaptations.containsKey(category) && state.adaptations.size() >= maxSlots) {
            DamageCategory oldest = state.adaptations.keySet().iterator().next();
            state.adaptations.remove(oldest);
        }
        int newCatStage = Math.min(maxStage, state.adaptations.getOrDefault(category, 0) + 1);
        state.adaptations.put(category, newCatStage);

        // 2) Thích nghi Sinh vật / Mob cụ thể
        int newEntStage = 0;
        if (attackerType != null) {
            if (!state.entityAdaptations.containsKey(attackerType) && state.entityAdaptations.size() >= maxSlots) {
                EntityType<?> oldestEnt = state.entityAdaptations.keySet().iterator().next();
                state.entityAdaptations.remove(oldestEnt);
            }
            newEntStage = Math.min(maxStage, state.entityAdaptations.getOrDefault(attackerType, 0) + 1);
            state.entityAdaptations.put(attackerType, newEntStage);
        }

        // 3) Thích nghi Từng Kỹ Năng / Hiện tượng riêng biệt (chỉ mở rộng không giới hạn hoặc theo slot)
        int newSkillStage = 0;
        if (skillKey != null) {
            if (!state.skillAdaptations.containsKey(skillKey) && state.skillAdaptations.size() >= maxSlots) {
                String oldestSkill = state.skillAdaptations.keySet().iterator().next();
                state.skillAdaptations.remove(oldestSkill);
            }
            newSkillStage = Math.min(maxStage, state.skillAdaptations.getOrDefault(skillKey, 0) + 1);
            state.skillAdaptations.put(skillKey, newSkillStage);
        }

        state.totalRotations++;
        state.lastSpinTick = now;
        saveStateToEntity(player, state);

        // Tự Sửa Chữa Thần Khí khi vòng xoay
        for (ItemStack armor : player.getArmorSlots()) {
            if (armor.isDamaged()) armor.setDamageValue(Math.max(0, armor.getDamageValue() - 4));
        }
        ItemStack mainHand = player.getMainHandItem();
        if (mainHand.isDamaged()) mainHand.setDamageValue(Math.max(0, mainHand.getDamageValue() - 4));

        int peakStage = Math.max(newCatStage, Math.max(newEntStage, newSkillStage));
        boolean completedImmunity = (peakStage == IMMUNITY_STAGE);
        boolean infiniteSpin = (peakStage > IMMUNITY_STAGE);
        String targetSuffix = attackerType != null
                ? " §7| §bSinh vật: §f" + attackerType.getDescription().getString()
                : "";
        String msg;
        if (infiniteSpin) {
            int lv = peakStage - IMMUNITY_STAGE;
            msg = "§d§l[Bát Chánh Vô Hạn] " + category.icon + " §f" + category.displayName + targetSuffix + " §d§l→ Vô Hạn Lv." + lv;
        } else if (completedImmunity) {
            msg = "§6§l[Bát Chánh] " + category.icon + " §f" + category.displayName + targetSuffix + " §a§l→ MIỄN NHIỄM 100%!";
        } else {
            msg = "§6§l[Bát Chánh] " + category.icon + " §f" + category.displayName + targetSuffix + " §e→ " + (peakStage * 25) + "% (" + peakStage + "/" + (infinite ? "4" : "3") + ")";
        }
        player.displayClientMessage(Component.literal(msg), true);

        if (player.level() instanceof ServerLevel sl) {
            sl.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 0.55F, (completedImmunity || infiniteSpin) ? 1.5F : 1.15F);
            sl.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.BELL_BLOCK, SoundSource.PLAYERS, (completedImmunity || infiniteSpin) ? 1.5F : 1.0F, infiniteSpin ? 1.45F : (completedImmunity ? 1.25F : 0.85F));
            spawnSpinRing(sl, player, completedImmunity || infiniteSpin);
        }

        syncState(player);
    }

    static void applyImmunityCleansing(LivingEntity entity, DamageCategory category, boolean infiniteCleansing) {
        switch (category) {
            case FIRE_HEAT -> entity.clearFire();
            case MAGIC_DOT -> {
                entity.removeEffect(MobEffects.POISON);
                entity.removeEffect(MobEffects.WITHER);
            }
            case SONIC_VOID -> entity.removeEffect(MobEffects.DARKNESS);
            case DARK_CURSE -> {
                entity.removeEffect(MobEffects.WITHER);
                entity.removeEffect(MobEffects.WEAKNESS);
                entity.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
            }
            default -> {
            }
        }
        if (infiniteCleansing) {
            entity.removeEffect(MobEffects.LEVITATION);
            entity.setDeltaMovement(entity.getDeltaMovement().multiply(0.2D, 1.0D, 0.2D));
        }
    }

    static void spawnSpinRing(ServerLevel sl, LivingEntity entity, boolean goldenBurst) {
        double y = entity.getY() + entity.getBbHeight() + 0.42D;
        DustParticleOptions goldDust = new DustParticleOptions(new Vector3f(1.0F, 0.84F, 0.22F), goldenBurst ? 1.6F : 1.1F);
        int points = goldenBurst ? 24 : 16;
        double radius = goldenBurst ? 0.85D : 0.65D;
        for (int i = 0; i < points; i++) {
            double ang = (2.0 * Math.PI * i) / points;
            double px = entity.getX() + Math.cos(ang) * radius;
            double pz = entity.getZ() + Math.sin(ang) * radius;
            sl.sendParticles(goldDust, px, y, pz, 1, 0.0, 0.0, 0.0, 0.0);
        }
        if (goldenBurst) {
            sl.sendParticles(ParticleTypes.END_ROD, entity.getX(), y, entity.getZ(), 10, 0.35, 0.15, 0.35, 0.04);
        }
    }

    /**
     * Phân loại nguồn sát thương bao phủ cả Minecraft thuần và mod Weapons.
     */
    public static DamageCategory classifyDamage(DamageSource source) {
        String msgId = source.getMsgId() != null ? source.getMsgId().toLowerCase() : "";
        Entity attacker = source.getEntity();

        // 1. Kiểm tra thực thể/kỹ năng đặc thù của Mod
        if (attacker != null) {
            String clsName = attacker.getClass().getSimpleName();
            if (clsName.contains("Veldora") || clsName.contains("Velgrynd") || clsName.contains("Velzard") || clsName.contains("Milim")) {
                return DamageCategory.DRAGON_COSMIC;
            }
            if (clsName.contains("Kubo") || clsName.contains("CuuThe") || clsName.contains("TaKinh")) {
                return DamageCategory.DARK_CURSE;
            }
            if (clsName.contains("Primordial") || clsName.contains("Underworld")) {
                return DamageCategory.TENSURA_ABYSS;
            }
            if (attacker instanceof LivingEntity living) {
                ItemStack held = living.getMainHandItem();
                String itemClass = held.getItem().getClass().getSimpleName();
                if (itemClass.contains("Hinata") || itemClass.contains("Moonlight") || itemClass.contains("ThienMa")) {
                    return DamageCategory.DIVINE_HOLY;
                }
            }
        }

        // 2. Kiểm tra msgId / Tags từ kỹ năng mod & vanilla
        if (msgId.contains("nihility") || msgId.contains("azathoth") || msgId.contains("beelzebuth") || msgId.contains("black_flame")) {
            return DamageCategory.TENSURA_ABYSS;
        }
        if (msgId.contains("dragon") || msgId.contains("hellflare") || msgId.contains("supernova") || msgId.contains("orbital")) {
            return DamageCategory.DRAGON_COSMIC;
        }
        if (msgId.contains("holy") || msgId.contains("divine") || msgId.contains("jacob") || msgId.contains("purification") || msgId.contains("sanctuary")) {
            return DamageCategory.DIVINE_HOLY;
        }
        if (msgId.contains("curse") || msgId.contains("taisui") || msgId.contains("rykuzin")) {
            return DamageCategory.DARK_CURSE;
        }

        // 3. Phân loại chuẩn Vanilla DamageTypes & Tags
        if (source.is(DamageTypes.SONIC_BOOM) || source.is(DamageTypes.FELL_OUT_OF_WORLD) || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return DamageCategory.SONIC_VOID;
        }
        if (source.is(DamageTypeTags.IS_LIGHTNING) || source.is(DamageTypes.LIGHTNING_BOLT)) {
            return DamageCategory.LIGHTNING;
        }
        if (source.is(DamageTypeTags.IS_EXPLOSION)) {
            return DamageCategory.EXPLOSION;
        }
        if (source.is(DamageTypeTags.IS_FIRE)) {
            return DamageCategory.FIRE_HEAT;
        }
        if (source.is(DamageTypeTags.IS_PROJECTILE)) {
            return DamageCategory.PROJECTILE;
        }
        if (source.is(DamageTypeTags.IS_FALL) || source.is(DamageTypeTags.IS_DROWNING) || source.is(DamageTypeTags.IS_FREEZING)
                || source.is(DamageTypes.IN_WALL) || source.is(DamageTypes.CRAMMING) || source.is(DamageTypes.STARVE)
                || source.is(DamageTypes.CACTUS) || source.is(DamageTypes.SWEET_BERRY_BUSH)) {
            return DamageCategory.ENVIRONMENT;
        }
        if (source.is(DamageTypes.MAGIC) || source.is(DamageTypes.INDIRECT_MAGIC) || source.is(DamageTypes.WITHER)
                || source.is(DamageTypes.DRAGON_BREATH) || source.is(DamageTypes.THORNS)) {
            return DamageCategory.MAGIC_DOT;
        }
        return DamageCategory.MELEE;
    }

    public static void syncState(ServerPlayer player) {
        WheelState state = getOrLoadState(player);
        syncStateToNearby(player, state);
    }

    public static void syncStateToNearby(LivingEntity entity, WheelState state) {
        if (entity == null || state == null) return;
        List<DamageCategory> cats = new ArrayList<>();
        List<Integer> stages = new ArrayList<>();
        for (Map.Entry<DamageCategory, Integer> entry : state.adaptations.entrySet()) {
            cats.add(entry.getKey());
            stages.add(entry.getValue());
        }
        boolean infinite = (entity instanceof Player p) && isInfiniteWheelUnlocked(p);
        ClientboundSyncDharmaWheelPacket packet = new ClientboundSyncDharmaWheelPacket(
                entity.getUUID(), state.active, infinite, state.totalRotations,
                state.entityAdaptations.size(), state.skillAdaptations.size(), cats, stages
        );
        if (entity.level() instanceof ServerLevel sl) {
            for (ServerPlayer viewer : sl.players()) {
                if (viewer == entity || viewer.distanceToSqr(entity) <= 64.0 * 64.0) {
                    ModMessages.sendToPlayer(packet, viewer);
                }
            }
        } else if (entity instanceof ServerPlayer sp) {
            ModMessages.sendToPlayer(packet, sp);
        }
    }
}
