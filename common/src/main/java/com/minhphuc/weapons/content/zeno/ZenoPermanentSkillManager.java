package com.minhphuc.weapons.content.zeno;

import com.minhphuc.weapons.data.EntityDataHelper;
import com.minhphuc.weapons.entity.ModEntities;
import com.minhphuc.weapons.entity.dbs.BeerusEntity;
import com.minhphuc.weapons.entity.dbs.DaishinkanEntity;
import com.minhphuc.weapons.entity.dbs.WhisEntity;
import com.minhphuc.weapons.entity.dbs.ZenoGuardEntity;
import com.minhphuc.weapons.entity.zeno.ZenoEntity;
import com.minhphuc.weapons.network.ClientboundOpenSizeGuiPacket;
import com.minhphuc.weapons.network.ClientboundSyncZenoSkillsPacket;
import com.minhphuc.weapons.network.ModMessages;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Quản lý 3 kỹ năng vĩnh viễn trong hệ thống Skill [G]/[Z]:
 * - 200: Toàn Vương: Xóa Sổ (Zeno Erase - Đơn & Xóa Sổ Vũ Trụ y chang Zeno)
 * - 201: Phóng To Sinh Vật (nhắm vào sinh vật khác)
 * - 202: Thu Nhỏ Sinh Vật (nhắm vào sinh vật khác)
 */
public final class ZenoPermanentSkillManager {

    public static final int SKILL_ID_ZENO_ERASE = 200;
    public static final int SKILL_ID_GROW_TARGET = 201;
    public static final int SKILL_ID_SHRINK_TARGET = 202;
    public static final int SKILL_ID_TAKAMURA_SLASH = 203;
    public static final int SKILL_ID_IDLE_TRANSFIGURATION = 204;
    public static final int SKILL_ID_ZENO_RECONSTRUCT = 205;
    public static final int SKILL_ID_ZENO_LAW = 206;
    public static final int SKILL_ID_BEST_FRIEND_MARK = 207;
    public static final int SKILL_ID_ULTRA_INSTINCT = 208;

    private static final String TAG_ERASE = "UnlockedZenoErase";
    private static final String TAG_SIZE = "UnlockedSizeSkill";
    private static final String TAG_TAKAMURA = "UnlockedTakamuraSlash";
    private static final String TAG_MAHITO = "UnlockedIdleTransfiguration";
    private static final String TAG_RECONSTRUCT = "UnlockedZenoReconstruct";
    private static final String TAG_LAW = "UnlockedZenoLaw";
    private static final String TAG_BEST_FRIEND = "UnlockedBestFriendMark";
    private static final ResourceLocation SCALE_MOD_ID = ResourceLocation.fromNamespaceAndPath("weapons", "zeno_infinite_scale");

    private static final Map<UUID, Long> ERASE_COOLDOWN_UNTIL = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> AOE_ERASE_COOLDOWN_UNTIL = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> RECONSTRUCT_COOLDOWN_UNTIL = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> LAW_COOLDOWN_UNTIL = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> MARK_SUMMON_COOLDOWN_UNTIL = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> MARK_DEATH_IMMUNITY_UNTIL = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> FROZEN_MOBS_UNTIL = new ConcurrentHashMap<>();
    private static final Map<String, Map<BlockPos, BlockState>> VOID_SCAR_BLOCKS = new ConcurrentHashMap<>();

    private ZenoPermanentSkillManager() {
    }

    public static boolean hasZenoErase(ServerPlayer player) {
        return EntityDataHelper.getCustomData(player).getBoolean(TAG_ERASE);
    }

    public static boolean hasSizeSkill(ServerPlayer player) {
        return EntityDataHelper.getCustomData(player).getBoolean(TAG_SIZE);
    }

    public static boolean hasTakamuraSlash(ServerPlayer player) {
        return EntityDataHelper.getCustomData(player).getBoolean(TAG_TAKAMURA);
    }

    public static boolean hasIdleTransfiguration(ServerPlayer player) {
        return EntityDataHelper.getCustomData(player).getBoolean(TAG_MAHITO);
    }

    public static boolean hasZenoReconstruct(ServerPlayer player) {
        return EntityDataHelper.getCustomData(player).getBoolean(TAG_RECONSTRUCT);
    }

    public static boolean hasZenoLaw(ServerPlayer player) {
        return EntityDataHelper.getCustomData(player).getBoolean(TAG_LAW);
    }

    public static boolean hasBestFriendMark(ServerPlayer player) {
        return EntityDataHelper.getCustomData(player).getBoolean(TAG_BEST_FRIEND);
    }

    public static void unlockZenoReconstruct(ServerPlayer player) {
        EntityDataHelper.getCustomData(player).putBoolean(TAG_RECONSTRUCT, true);
        syncToClient(player);
        player.sendSystemMessage(Component.literal("§a§l[Toàn Vương] §fBạn đã lĩnh hội vĩnh viễn §e§l★ Toàn Vương: Tái Thiết Thực Tại§f! Nhấn §e[G] §fhoặc §e[Z] §fđể chọn."));
    }

    public static void unlockZenoLaw(ServerPlayer player) {
        EntityDataHelper.getCustomData(player).putBoolean(TAG_LAW, true);
        syncToClient(player);
        player.sendSystemMessage(Component.literal("§b§l[Toàn Vương] §fBạn đã lĩnh hội vĩnh viễn §b§l★ Luật Lệ Toàn Vương§f! Nhấn §e[G] §fhoặc §e[Z] §fđể chọn."));
    }

    public static void unlockBestFriendMark(ServerPlayer player) {
        EntityDataHelper.getCustomData(player).putBoolean(TAG_BEST_FRIEND, true);
        syncToClient(player);
        player.sendSystemMessage(Component.literal("§d§l[Toàn Vương] §fBạn đã nhận vĩnh viễn §d§l★ Ấn Ký Bạn Thân Toàn Vương§f (miễn chết 1 lần + gọi Hộ Vệ)!"));
    }

    public static void unlockTakamuraSlash(ServerPlayer player) {
        EntityDataHelper.getCustomData(player).putBoolean(TAG_TAKAMURA, true);
        syncToClient(player);
        player.sendSystemMessage(Component.literal("§7§l[ORDER - TAKAMURA] §fBạn đã lĩnh hội vĩnh viễn tuyệt kỹ §f§l★ Vô Thanh Nhất Trảm§f (chết không mất)! Nhấn §e[G] §fhoặc §e[Z] §fđể chọn."));
    }

    public static void unlockIdleTransfiguration(ServerPlayer player) {
        EntityDataHelper.getCustomData(player).putBoolean(TAG_MAHITO, true);
        syncToClient(player);
        player.sendSystemMessage(Component.literal("§3§l[VÔ VI CHUYỂN BIẾN] §fBạn đã lĩnh hội vĩnh viễn kỹ năng §d§l★ Vô Vi Chuyển Biến§f (chết không mất)! Nhấn §e[G] §fhoặc §e[Z] §fđể chọn."));
    }

    public static void unlockZenoErase(ServerPlayer player) {
        EntityDataHelper.getCustomData(player).putBoolean(TAG_ERASE, true);
        syncToClient(player);
        player.sendSystemMessage(Component.literal("§d§l[Toàn Vương] §fBạn đã học vĩnh viễn kỹ năng §b§lToàn Vương: Xóa Sổ§f! Nhấn §e[G] §fhoặc §e[Z] §fđể chọn và dùng."));
    }

    public static void unlockSizeSkill(ServerPlayer player) {
        EntityDataHelper.getCustomData(player).putBoolean(TAG_SIZE, true);
        syncToClient(player);
        player.sendSystemMessage(Component.literal("§b§l[Pháp Tắc Kích Thước] §fBạn đã học vĩnh viễn 2 kỹ năng §e§lPhóng To Sinh Vật§f & §a§lThu Nhỏ Sinh Vật§f! Nhấn §e[G] §fhoặc §e[Z] §fđể chọn."));
    }

    public static void syncToClient(ServerPlayer player) {
        ModMessages.sendToPlayer(new ClientboundSyncZenoSkillsPacket(
                hasZenoErase(player), hasSizeSkill(player), hasTakamuraSlash(player), hasIdleTransfiguration(player),
                hasZenoReconstruct(player), hasZenoLaw(player), hasBestFriendMark(player),
                com.minhphuc.weapons.content.dbs.UltraInstinctManager.isUnlocked(player),
                com.minhphuc.weapons.content.dbs.UltraInstinctManager.isActive(player)), player);
    }

    public static boolean isPermanentSkillId(int skillId) {
        return skillId == SKILL_ID_ZENO_ERASE
                || skillId == SKILL_ID_GROW_TARGET
                || skillId == SKILL_ID_SHRINK_TARGET
                || skillId == SKILL_ID_TAKAMURA_SLASH
                || skillId == SKILL_ID_IDLE_TRANSFIGURATION
                || skillId == SKILL_ID_ZENO_RECONSTRUCT
                || skillId == SKILL_ID_ZENO_LAW
                || skillId == SKILL_ID_BEST_FRIEND_MARK
                || skillId == SKILL_ID_ULTRA_INSTINCT;
    }

    public static String getSkillName(int skillId) {
        return switch (skillId) {
            case SKILL_ID_ZENO_ERASE -> "§d§l★ Toàn Vương: Xóa Sổ (Zeno Erase)";
            case SKILL_ID_GROW_TARGET -> "§e§l★ Phóng To Sinh Vật (Mục Tiêu)";
            case SKILL_ID_SHRINK_TARGET -> "§a§l★ Thu Nhỏ Sinh Vật (Mục Tiêu)";
            case SKILL_ID_TAKAMURA_SLASH -> "§f§l★ Vô Thanh Nhất Trảm (Takamura)";
            case SKILL_ID_IDLE_TRANSFIGURATION -> "§3§l★ Vô Vi Chuyển Biến (Mahito)";
            case SKILL_ID_ZENO_RECONSTRUCT -> "§a§l★ Toàn Vương: Tái Thiết Thực Tại";
            case SKILL_ID_ZENO_LAW -> "§b§l★ Luật Lệ Toàn Vương (Ngưng Đọng)";
            case SKILL_ID_BEST_FRIEND_MARK -> "§d§l★ Ấn Ký Bạn Thân Toàn Vương";
            case SKILL_ID_ULTRA_INSTINCT -> "§f§l★ Bản Năng Vô Cực (Bật/Tắt)";
            default -> "§7Chưa chọn";
        };
    }

    public static boolean executePermanentSkill(ServerLevel sl, ServerPlayer player, int skillId) {
        if (skillId == SKILL_ID_ZENO_ERASE) {
            if (!hasZenoErase(player) && !player.isCreative()) return false;
            castZenoErase(sl, player, player.isShiftKeyDown());
            return true;
        }
        if (skillId == SKILL_ID_GROW_TARGET || skillId == SKILL_ID_SHRINK_TARGET) {
            if (!hasSizeSkill(player) && !player.isCreative()) return false;
            boolean isGrow = (skillId == SKILL_ID_GROW_TARGET);
            LivingEntity target = findTargetEntity(player, 32.0D, false);
            if (target == null) {
                player.displayClientMessage(Component.literal("§b[Kích Thước] §eHãy nhắm vào một sinh vật khác để " + (isGrow ? "Phóng To" : "Thu Nhỏ") + "!"), true);
                return true;
            }
            if (player.isShiftKeyDown()) {
                ModMessages.sendToPlayer(new ClientboundOpenSizeGuiPacket(target.getId(), getCurrentScale(target), isGrow), player);
            } else {
                double cur = getCurrentScale(target);
                double next = isGrow ? cur * 2.0D : cur * 0.5D;
                applyScaleToTarget(sl, player, target, next);
            }
            return true;
        }
        if (skillId == SKILL_ID_TAKAMURA_SLASH) {
            if (!hasTakamuraSlash(player) && !player.isCreative()) return false;
            if (player.isShiftKeyDown()) {
                com.minhphuc.weapons.content.sakamoto.TakamuraKatanaItem.castOmnidirectionalCage(sl, player);
            } else {
                com.minhphuc.weapons.content.sakamoto.TakamuraKatanaItem.castHorizonCleave(sl, player);
            }
            return true;
        }
        if (skillId == SKILL_ID_IDLE_TRANSFIGURATION) {
            if (!hasIdleTransfiguration(player) && !player.isCreative()) return false;
            castIdleTransfiguration(sl, player);
            return true;
        }
        if (skillId == SKILL_ID_ZENO_RECONSTRUCT) {
            if (!hasZenoReconstruct(player) && !player.isCreative()) return false;
            castZenoReconstruct(sl, player);
            return true;
        }
        if (skillId == SKILL_ID_ZENO_LAW) {
            if (!hasZenoLaw(player) && !player.isCreative()) return false;
            castZenoLaw(sl, player);
            return true;
        }
        if (skillId == SKILL_ID_BEST_FRIEND_MARK) {
            if (!hasBestFriendMark(player) && !player.isCreative()) return false;
            castBestFriendMark(sl, player);
            return true;
        }
        if (skillId == SKILL_ID_ULTRA_INSTINCT) {
            com.minhphuc.weapons.content.dbs.UltraInstinctManager.toggle(player);
            return true;
        }
        return false;
    }

    private static void castIdleTransfiguration(ServerLevel sl, ServerPlayer player) {
        long now = sl.getGameTime();
        if (player.isShiftKeyDown()) {
            // Bành Trướng Lãnh Địa: Tự Bế Viên Đốn Khỏa (16m 3D Hands)
            Vec3 center = player.position();
            ModMessages.sendToPlayers(sl.players(), new com.minhphuc.weapons.network.ClientboundCinematicSkillPacket(
                    com.minhphuc.weapons.config.SkillVisualConfig.SKILL_MAHITO_DOMAIN,
                    player.getUUID(), center, new Vec3(0, 1, 0), 80,
                    com.minhphuc.weapons.network.ClientboundCinematicSkillPacket.ACTION_START, 1.0F
            ));
            sl.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.WARDEN_ROAR, SoundSource.PLAYERS, 1.6F, 0.85F);
            AABB dom = player.getBoundingBox().inflate(16.0D);
            for (LivingEntity target : sl.getEntitiesOfClass(LivingEntity.class, dom,
                    e -> e != player && e.isAlive() && !e.getTags().contains("PlayerTransfiguredAlly"))) {
                if (target.position().distanceToSqr(center) <= 16.0D * 16.0D) {
                    target.invulnerableTime = 0;
                    target.hurt(sl.damageSources().indirectMagic(player, player), Math.max(45.0F, target.getMaxHealth() * 0.22F));
                    target.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN, 80, 2));
                }
            }
            player.displayClientMessage(Component.literal("§5§l[TỰ BẾ VIÊN ĐỐN KHỎA] §dLãnh địa Vô Vi Chuyển Biến đã bành trướng 16m!"), true);
        } else {
            // Chạm Linh Hồn (16m): Nổ linh hồn xuyên giáp + Biến mob thường thành đồng minh!
            LivingEntity target = findTargetEntity(player, 16.0D, false);
            if (target == null) {
                player.displayClientMessage(Component.literal("§3[Vô Vi Chuyển Biến] §7Hãy nhắm vào mục tiêu trong 16m (hoặc giữ Shift để mở Lãnh Địa)!"), true);
                return;
            }
            sl.playSound(null, target.getX(), target.getY(), target.getZ(), SoundEvents.SOUL_ESCAPE.value(), SoundSource.PLAYERS, 1.4F, 0.85F);
            sl.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, target.getX(), target.getEyeY(), target.getZ(), 24, 0.4, 0.6, 0.4, 0.06);
            if (target instanceof net.minecraft.world.entity.Mob mob && target.getMaxHealth() <= 60.0F && !(mob instanceof net.minecraft.world.entity.boss.wither.WitherBoss)) {
                Vec3 pos = mob.position();
                mob.discard();
                var ally = net.minecraft.world.entity.EntityType.ZOMBIE.create(sl);
                if (ally != null) {
                    ally.moveTo(pos.x, pos.y, pos.z, 0.0F, 0.0F);
                    ally.addTag("PlayerTransfiguredAlly");
                    ally.setCustomName(Component.literal("§d[Đồng Minh Biến Hình]"));
                    ally.setCustomNameVisible(true);
                    ally.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.DAMAGE_BOOST, 2400, 2));
                    ally.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.MOVEMENT_SPEED, 2400, 1));
                    sl.addFreshEntity(ally);
                }
                player.displayClientMessage(Component.literal("§3[Vô Vi Chuyển Biến] §aĐã biến hình mục tiêu thành Đồng Minh Biến Hình!"), true);
            } else {
                target.invulnerableTime = 0;
                target.hurt(sl.damageSources().indirectMagic(player, player), Math.max(55.0F, target.getMaxHealth() * 0.16F));
                player.displayClientMessage(Component.literal("§3[Vô Vi Chuyển Biến] §dĐã gây bùng nổ linh hồn xuyên giáp lên §e" + target.getName().getString()), true);
            }
        }
    }

    @Nullable
    private static LivingEntity findTargetEntity(ServerPlayer player, double range, boolean excludeGods) {
        Vec3 eye = player.getEyePosition(1.0F);
        Vec3 look = player.getViewVector(1.0F);
        Vec3 end = eye.add(look.scale(range));
        AABB box = player.getBoundingBox().expandTowards(look.scale(range)).inflate(2.0D);
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(
                player, eye, end, box,
                e -> e instanceof LivingEntity && e != player && e.isAlive()
                        && (!excludeGods || (!(e instanceof ZenoEntity) && !(e instanceof DaishinkanEntity)
                        && !(e instanceof WhisEntity) && !(e instanceof BeerusEntity))),
                range * range
        );
        return (hit != null && hit.getEntity() instanceof LivingEntity le) ? le : null;
    }

    private static void castZenoErase(ServerLevel sl, ServerPlayer player, boolean aoe) {
        long now = sl.getGameTime();
        if (aoe) {
            long until = AOE_ERASE_COOLDOWN_UNTIL.getOrDefault(player.getUUID(), 0L);
            if (now < until && !player.isCreative()) {
                player.displayClientMessage(Component.literal("§c[Xóa Sổ Vũ Trụ] §7Hồi chiêu còn §e" + ((until - now + 19) / 20) + "s"), true);
                return;
            }
            AOE_ERASE_COOLDOWN_UNTIL.put(player.getUUID(), now + 300L);
            ZenoEraseManager.triggerPlayerUniverseErase(sl, player);
            return;
        }

        long until = ERASE_COOLDOWN_UNTIL.getOrDefault(player.getUUID(), 0L);
        if (now < until && !player.isCreative()) {
            player.displayClientMessage(Component.literal("§c[Xóa Sổ] §7Hồi chiêu còn §e" + ((until - now + 19) / 20) + "s"), true);
            return;
        }
        LivingEntity target = findTargetEntity(player, 32.0D, true);
        if (target == null) {
            player.displayClientMessage(Component.literal("§b[Xóa Sổ] §eNhắm vào mục tiêu để xóa sổ, hoặc giữ Shift để Xóa Sổ Vũ Trụ!"), true);
            return;
        }
        ERASE_COOLDOWN_UNTIL.put(player.getUUID(), now + 100L);
        ZenoEraseManager.scheduleEntityErase(sl, target);
        player.displayClientMessage(Component.literal("§b§l[Xóa Sổ] §fĐã xóa sổ §e" + target.getDisplayName().getString() + "§f khỏi thực tại!"), true);
    }

    public static double getCurrentScale(LivingEntity entity) {
        var attr = entity.getAttribute(Attributes.SCALE);
        return attr != null ? attr.getValue() : 1.0D;
    }

    public static void applyScaleToTarget(ServerLevel sl, ServerPlayer caster, LivingEntity target, double targetScale) {
        double clamped = Math.clamp(targetScale, 0.01D, 1024.0D);
        var attr = target.getAttribute(Attributes.SCALE);
        if (attr == null) return;
        attr.removeModifier(SCALE_MOD_ID);
        double delta = clamped - attr.getBaseValue();
        if (Math.abs(delta) > 1.0E-5D) {
            attr.addPermanentModifier(new AttributeModifier(SCALE_MOD_ID, delta, AttributeModifier.Operation.ADD_VALUE));
        }
        sl.sendParticles(ParticleTypes.END_ROD, target.getX(), target.getY() + target.getBbHeight() * 0.5D, target.getZ(), 14, 0.4, 0.6, 0.4, 0.04);
        sl.playSound(null, target.getX(), target.getY(), target.getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0F, 1.4F);
        caster.displayClientMessage(Component.literal(String.format("§b§l[Kích Thước] §fĐã chỉnh §e%s §fthành §e%.2fx§f! (Giữ Shift để tự nhập số)", target.getDisplayName().getString(), clamped)), true);
    }

    public static void recordVoidBlock(ServerLevel sl, BlockPos pos, BlockState oldState) {
        String dim = sl.dimension().location().toString();
        VOID_SCAR_BLOCKS.computeIfAbsent(dim, k -> new ConcurrentHashMap<>()).putIfAbsent(pos.immutable(), oldState);
    }

    private static void castZenoReconstruct(ServerLevel sl, ServerPlayer player) {
        long now = sl.getGameTime();
        long until = RECONSTRUCT_COOLDOWN_UNTIL.getOrDefault(player.getUUID(), 0L);
        if (now < until && !player.isCreative()) {
            player.displayClientMessage(Component.literal("§c[Tái Thiết Thực Tại] §7Hồi chiêu còn §e" + ((until - now + 19) / 20) + "s"), true);
            return;
        }
        RECONSTRUCT_COOLDOWN_UNTIL.put(player.getUUID(), now + 240L);

        int restored = 0;
        String dim = sl.dimension().location().toString();
        Map<BlockPos, BlockState> map = VOID_SCAR_BLOCKS.get(dim);
        if (map != null && !map.isEmpty()) {
            Iterator<Map.Entry<BlockPos, BlockState>> it = map.entrySet().iterator();
            while (it.hasNext()) {
                var e = it.next();
                if (e.getKey().distSqr(player.blockPosition()) <= 32.0D * 32.0D) {
                    sl.setBlock(e.getKey(), e.getValue(), 3);
                    sl.sendParticles(ParticleTypes.HAPPY_VILLAGER, e.getKey().getX() + 0.5, e.getKey().getY() + 1.0, e.getKey().getZ() + 0.5, 4, 0.2, 0.2, 0.2, 0.02);
                    it.remove();
                    restored++;
                }
            }
        }

        int healed = 0;
        for (LivingEntity ally : sl.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(18.0D),
                e -> e.isAlive() && !(e instanceof Enemy))) {
            ally.setHealth(ally.getMaxHealth());
            ally.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 200, 2));
            ally.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 400, 2));
            healed++;
        }
        player.getFoodData().eat(10, 6.0F);
        sl.sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 1.0D, player.getZ(), 45, 2.5, 1.2, 2.5, 0.06);
        sl.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 1.4F, 1.6F);
        player.displayClientMessage(Component.literal("§a§l[Tái Thiết Thực Tại] §fĐã khôi phục §e" + restored + " §fkhối hư vô & hồi sinh lực cho §e" + healed + " §fđồng minh!"), true);
    }

    private static void castZenoLaw(ServerLevel sl, ServerPlayer player) {
        long now = sl.getGameTime();
        long until = LAW_COOLDOWN_UNTIL.getOrDefault(player.getUUID(), 0L);
        if (now < until && !player.isCreative()) {
            player.displayClientMessage(Component.literal("§c[Luật Lệ Toàn Vương] §7Hồi chiêu còn §e" + ((until - now + 19) / 20) + "s"), true);
            return;
        }
        LAW_COOLDOWN_UNTIL.put(player.getUUID(), now + 360L);

        int count = 0;
        for (Mob mob : sl.getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(18.0D),
                m -> m instanceof Enemy && m.isAlive())) {
            mob.setNoAi(true);
            mob.setDeltaMovement(Vec3.ZERO);
            mob.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 120, 10));
            mob.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 120, 5));
            mob.addEffect(new MobEffectInstance(MobEffects.GLOWING, 120, 0));
            FROZEN_MOBS_UNTIL.put(mob.getUUID(), now + 120L);
            count++;
        }
        sl.sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 1.0D, player.getZ(), 50, 4.0, 1.0, 4.0, 0.03);
        sl.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ELDER_GUARDIAN_CURSE, SoundSource.PLAYERS, 1.3F, 1.5F);
        player.displayClientMessage(Component.literal("§b§l[Luật Lệ Toàn Vương] §fĐóng băng thời gian & vô hiệu hóa §e" + count + " §fkẻ địch trong 6 giây!"), true);
    }

    private static void castBestFriendMark(ServerLevel sl, ServerPlayer player) {
        long now = sl.getGameTime();
        long until = MARK_SUMMON_COOLDOWN_UNTIL.getOrDefault(player.getUUID(), 0L);
        if (now < until && !player.isCreative()) {
            player.displayClientMessage(Component.literal("§c[Ấn Ký Bạn Thân] §7Hồi chiêu còn §e" + ((until - now + 19) / 20) + "s"), true);
            return;
        }
        MARK_SUMMON_COOLDOWN_UNTIL.put(player.getUUID(), now + 600L);
        summonEscortBodyguards(sl, player, 600);
        if (sl.random.nextBoolean()) {
            BeerusEntity beerus = ModEntities.BEERUS.get().create(sl);
            if (beerus != null) {
                beerus.moveTo(player.getX(), player.getY(), player.getZ() + 2.5D, 0.0F, 0.0F);
                beerus.setTemporaryGuest(600);
                sl.addFreshEntity(beerus);
                beerus.playArrivalVfx(sl);
            }
        } else {
            WhisEntity whis = ModEntities.WHIS.get().create(sl);
            if (whis != null) {
                whis.moveTo(player.getX(), player.getY(), player.getZ() + 2.5D, 0.0F, 0.0F);
                whis.setTemporaryGuest(600);
                sl.addFreshEntity(whis);
                whis.playArrivalVfx(sl);
            }
        }
        player.displayClientMessage(Component.literal("§d§l[Ấn Ký Bạn Thân] §fĐã triệu hồi 2 Hộ Vệ Toàn Vương & trợ chiến bảo vệ bạn trong 30 giây!"), true);
    }

    public static boolean tryBestFriendDeathImmunity(ServerPlayer player) {
        if (!hasBestFriendMark(player) || !(player.level() instanceof ServerLevel sl)) return false;
        long now = sl.getGameTime();
        long until = MARK_DEATH_IMMUNITY_UNTIL.getOrDefault(player.getUUID(), 0L);
        if (now < until) return false;

        MARK_DEATH_IMMUNITY_UNTIL.put(player.getUUID(), now + 6000L); // 5 phút cooldown
        player.setHealth(Math.max(4.0F, player.getMaxHealth() * 0.5F));
        player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 400, 3));
        player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 200, 2));
        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 120, 3));
        summonEscortBodyguards(sl, player, 400);
        sl.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, player.getX(), player.getY() + 1.0D, player.getZ(), 45, 0.7, 1.0, 0.7, 0.15);
        sl.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 1.5F, 1.2F);
        player.sendSystemMessage(Component.literal("§d§l[Ấn Ký Bạn Thân Toàn Vương] §f\"Bạn thân của Zeno không được phép chết đâu!\" — Đã kích hoạt bảo hộ & gọi Hộ Vệ!"));
        return true;
    }

    private static void summonEscortBodyguards(ServerLevel sl, ServerPlayer player, int ticks) {
        for (int side : new int[]{-2, 2}) {
            ZenoGuardEntity guard = ModEntities.ZENO_GUARD.get().create(sl);
            if (guard != null) {
                guard.moveTo(player.getX() + side, player.getY(), player.getZ() + 1.5D, 0.0F, 0.0F);
                guard.setTemporaryEscort(ticks);
                guard.setProtectedPlayerUuid(player.getUUID());
                sl.addFreshEntity(guard);
                guard.playArrivalVfx(sl);
            }
        }
    }

    public static void tick(ServerLevel sl) {
        if (FROZEN_MOBS_UNTIL.isEmpty()) return;
        long now = sl.getGameTime();
        Iterator<Map.Entry<UUID, Long>> it = FROZEN_MOBS_UNTIL.entrySet().iterator();
        while (it.hasNext()) {
            var entry = it.next();
            if (now >= entry.getValue()) {
                Entity e = sl.getEntity(entry.getKey());
                if (e instanceof Mob mob && mob.isAlive()) {
                    mob.setNoAi(false);
                }
                it.remove();
            }
        }
    }
}
