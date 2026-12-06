package com.minhphuc.weapons.content.divine;

import com.minhphuc.weapons.content.tensura.MagiculesManager;
import com.minhphuc.weapons.content.tensura.VoiceOfTheWorld;
import com.minhphuc.weapons.data.EntityDataHelper;
import com.minhphuc.weapons.init.ModItems;
import com.minhphuc.weapons.network.ClientboundSyncDharmaWheelPacket;
import com.minhphuc.weapons.network.ModMessages;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Quản lý cơ chế Pháp Luân Bát Chánh của Mahoraga (Eight-Handled Sword Dharma Wheel).
 * - Chỉ Chân Ma Vương (True Demon Lord) hoặc người chơi Creative mới có thể kích hoạt.
 * - Ghi nhớ tối đa 4 nhóm sát thương (LRU), mỗi nhóm thích nghi 4 nấc (25% -> 50% -> 75% -> 100% Miễn nhiễm).
 * - Bao phủ cả sát thương Vanilla lẫn các nhánh sức mạnh đặc thù trong mod (Tensura, Divine, Dark Gathering, Space).
 */
public class DharmaWheelManager {

    public static final int MAX_MEMORY_SLOTS = 4;
    public static final int MAX_STAGE = 4;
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
        public final LinkedHashMap<DamageCategory, Integer> adaptations = new LinkedHashMap<>(8, 0.75f, true);
    }

    private static final Map<UUID, WheelState> STATES = new ConcurrentHashMap<>();

    public static WheelState getOrCreateState(UUID uuid) {
        return STATES.computeIfAbsent(uuid, k -> new WheelState());
    }

    public static boolean isWheelActive(Player player) {
        if (player == null) return false;
        WheelState state = STATES.get(player.getUUID());
        return state != null && state.active;
    }

    public static boolean canUseWheel(Player player) {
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
        if (!canUseWheel(player)) {
            VoiceOfTheWorld.announce(player, "Từ chối kích hoạt. Chỉ cá thể đã thức tỉnh [Chân Ma Vương] mới đủ tư cách gánh vác Pháp Luân Bát Chánh!");
            player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 1.0F, 0.6F);
            return;
        }

        WheelState state = getOrCreateState(player.getUUID());
        if (!state.active) {
            state.active = true;
            state.lastUpkeepTick = player.level().getGameTime();
            player.displayClientMessage(Component.literal("§6§l[Pháp Luân Bát Chánh] §aĐã kích hoạt — Bắt đầu phân tích quy luật sát thương."), true);
            if (player.level() instanceof ServerLevel sl) {
                sl.playSound(null, player.getX(), player.getY(), player.getZ(),
                        SoundEvents.BELL_BLOCK, SoundSource.PLAYERS, 1.4F, 0.75F);
                sl.playSound(null, player.getX(), player.getY(), player.getZ(),
                        SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 0.6F, 1.35F);
                spawnSpinRing(sl, player, true);
            }
        } else {
            deactivateWheel(player, "§6§l[Pháp Luân Bát Chánh] §7Đã thu hồi pháp luân.");
        }
        syncState(player);
    }

    public static void deactivateWheel(ServerPlayer player, String reason) {
        WheelState state = STATES.get(player.getUUID());
        if (state == null || !state.active) return;
        state.active = false;
        state.adaptations.clear();
        if (reason != null) {
            player.displayClientMessage(Component.literal(reason), true);
        }
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 0.9F, 1.1F);
        syncState(player);
    }

    public static void clearOnDeathOrLogout(UUID uuid) {
        STATES.remove(uuid);
    }

    public static void tickPlayer(ServerPlayer player) {
        WheelState state = STATES.get(player.getUUID());
        if (state == null || !state.active) return;

        if (!hasWheelItem(player)) {
            deactivateWheel(player, "§6§l[Pháp Luân Bát Chánh] §cKhông tìm thấy Pháp Luân trong hành trang — Đã tự động thu hồi.");
            return;
        }

        if (!canUseWheel(player)) {
            deactivateWheel(player, "§6§l[Pháp Luân Bát Chánh] §cMất tư cách Ma Vương — Đã thu hồi.");
            return;
        }

        long now = player.level().getGameTime();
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

        if (!hasWheelItem(player) || !canUseWheel(player)) {
            deactivateWheel(player, null);
            return amount;
        }

        DamageCategory category = classifyDamage(source);
        int stage = state.adaptations.getOrDefault(category, 0);

        // 1. Giảm sát thương theo nấc hiện tại (0% -> 25% -> 50% -> 75% -> 100%)
        float reducedAmount = amount;
        if (stage >= MAX_STAGE) {
            reducedAmount = 0.0F;
        } else if (stage > 0) {
            reducedAmount = amount * (1.0F - 0.25F * stage);
        }

        // 2. Xử lý giải trừ hiệu ứng khi stage >= 3
        if (stage >= 3) {
            applyImmunityCleansing(player, category);
        }

        // 3. Nếu đã miễn nhiễm 100%: hồi máu/ma tố nhẹ + hiệu ứng phản hồi vàng
        long now = player.level().getGameTime();
        if (stage >= MAX_STAGE) {
            if (now - state.lastHealTick >= 15L) {
                state.lastHealTick = now;
                player.heal(1.5F);
                if (!player.isCreative()) {
                    MagiculesManager.restoreMagicules(player, 25L);
                }
            }
            if (player.level() instanceof ServerLevel sl) {
                sl.sendParticles(new DustParticleOptions(new Vector3f(1.0F, 0.85F, 0.25F), 1.3F),
                        player.getX(), player.getY() + 1.1, player.getZ(), 10, 0.45, 0.5, 0.45, 0.02);
                sl.playSound(null, player.getX(), player.getY(), player.getZ(),
                        SoundEvents.SHIELD_BLOCK, SoundSource.PLAYERS, 0.7F, 1.45F);
            }
            return 0.0F;
        }

        // 4. Nếu chưa đạt Max Stage và hết cooldown -> Xoay 45 độ để thích nghi thêm 1 nấc!
        if (now - state.lastSpinTick >= SPIN_COOLDOWN_TICKS) {
            advanceAdaptation(player, state, category, now);
        }

        return reducedAmount;
    }

    private static void advanceAdaptation(ServerPlayer player, WheelState state, DamageCategory category, long now) {
        if (!state.adaptations.containsKey(category) && state.adaptations.size() >= MAX_MEMORY_SLOTS) {
            // Đẩy loại cũ nhất (LRU) ra khỏi bộ nhớ
            DamageCategory oldest = state.adaptations.keySet().iterator().next();
            state.adaptations.remove(oldest);
        }

        int newStage = Math.min(MAX_STAGE, state.adaptations.getOrDefault(category, 0) + 1);
        state.adaptations.put(category, newStage);
        state.totalRotations++;
        state.lastSpinTick = now;

        boolean completed = (newStage == MAX_STAGE);
        String msg = completed
                ? "§6§l[Bát Chánh] " + category.icon + " §f" + category.displayName + " §a§l→ MIỄN NHIỄM HOÀN TOÀN!"
                : "§6§l[Bát Chánh] " + category.icon + " §f" + category.displayName + " §e→ Thích nghi " + (newStage * 25) + "% (" + newStage + "/4)";
        player.displayClientMessage(Component.literal(msg), true);

        if (player.level() instanceof ServerLevel sl) {
            sl.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 0.55F, completed ? 1.5F : 1.15F);
            sl.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.BELL_BLOCK, SoundSource.PLAYERS, completed ? 1.5F : 1.0F, completed ? 1.25F : 0.85F);
            spawnSpinRing(sl, player, completed);
        }

        syncState(player);
    }

    private static void applyImmunityCleansing(ServerPlayer player, DamageCategory category) {
        switch (category) {
            case FIRE_HEAT -> player.clearFire();
            case MAGIC_DOT -> {
                player.removeEffect(MobEffects.POISON);
                player.removeEffect(MobEffects.WITHER);
            }
            case SONIC_VOID -> player.removeEffect(MobEffects.DARKNESS);
            case DARK_CURSE -> {
                player.removeEffect(MobEffects.WITHER);
                player.removeEffect(MobEffects.WEAKNESS);
                player.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
            }
            default -> {
            }
        }
    }

    private static void spawnSpinRing(ServerLevel sl, ServerPlayer player, boolean goldenBurst) {
        double y = player.getY() + player.getBbHeight() + 0.42D;
        DustParticleOptions goldDust = new DustParticleOptions(new Vector3f(1.0F, 0.84F, 0.22F), goldenBurst ? 1.6F : 1.1F);
        int points = goldenBurst ? 24 : 16;
        double radius = goldenBurst ? 0.85D : 0.65D;
        for (int i = 0; i < points; i++) {
            double ang = (2.0 * Math.PI * i) / points;
            double px = player.getX() + Math.cos(ang) * radius;
            double pz = player.getZ() + Math.sin(ang) * radius;
            sl.sendParticles(goldDust, px, y, pz, 1, 0.0, 0.0, 0.0, 0.0);
        }
        if (goldenBurst) {
            sl.sendParticles(ParticleTypes.END_ROD, player.getX(), y, player.getZ(), 10, 0.35, 0.15, 0.35, 0.04);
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
        WheelState state = getOrCreateState(player.getUUID());
        List<DamageCategory> cats = new ArrayList<>();
        List<Integer> stages = new ArrayList<>();
        for (Map.Entry<DamageCategory, Integer> entry : state.adaptations.entrySet()) {
            cats.add(entry.getKey());
            stages.add(entry.getValue());
        }
        ClientboundSyncDharmaWheelPacket packet = new ClientboundSyncDharmaWheelPacket(
                player.getUUID(), state.active, state.totalRotations, cats, stages
        );
        if (player.level() instanceof ServerLevel sl) {
            for (ServerPlayer viewer : sl.players()) {
                if (viewer == player || viewer.distanceToSqr(player) <= 64.0 * 64.0) {
                    ModMessages.sendToPlayer(packet, viewer);
                }
            }
        } else {
            ModMessages.sendToPlayer(packet, player);
        }
    }
}
