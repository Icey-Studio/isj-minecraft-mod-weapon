package com.minhphuc.weapons.content.zeno;

import com.minhphuc.weapons.data.EntityDataHelper;
import com.minhphuc.weapons.entity.dbs.BeerusEntity;
import com.minhphuc.weapons.entity.dbs.DaishinkanEntity;
import com.minhphuc.weapons.entity.dbs.WhisEntity;
import com.minhphuc.weapons.entity.zeno.ZenoEntity;
import com.minhphuc.weapons.network.ClientboundOpenSizeGuiPacket;
import com.minhphuc.weapons.network.ClientboundSyncZenoSkillsPacket;
import com.minhphuc.weapons.network.ModMessages;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Quản lý 2 kỹ năng vĩnh viễn trong hệ thống Skill [G]/[Z]:
 * - 200: Toàn Vương: Xóa Sổ (Zeno Erase - Đơn & Đa mục tiêu)
 * - 201: Phóng To / Thu Nhỏ Vô Hạn (Cycle hoặc Shift mở GUI nhập kích thước)
 */
public final class ZenoPermanentSkillManager {

    public static final int SKILL_ID_ZENO_ERASE = 200;
    public static final int SKILL_ID_INFINITE_SIZE = 201;

    private static final String TAG_ERASE = "UnlockedZenoErase";
    private static final String TAG_SIZE = "UnlockedSizeSkill";
    private static final ResourceLocation SCALE_MOD_ID = ResourceLocation.fromNamespaceAndPath("weapons", "zeno_infinite_scale");

    private static final double[] CYCLE_SCALES = {1.0D, 2.0D, 4.0D, 8.0D, 16.0D, 0.5D, 0.25D, 0.1D};

    private static final Map<UUID, Long> ERASE_COOLDOWN_UNTIL = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> AOE_ERASE_COOLDOWN_UNTIL = new ConcurrentHashMap<>();

    private ZenoPermanentSkillManager() {
    }

    public static boolean hasZenoErase(ServerPlayer player) {
        return EntityDataHelper.getCustomData(player).getBoolean(TAG_ERASE);
    }

    public static boolean hasSizeSkill(ServerPlayer player) {
        return EntityDataHelper.getCustomData(player).getBoolean(TAG_SIZE);
    }

    public static void unlockZenoErase(ServerPlayer player) {
        EntityDataHelper.getCustomData(player).putBoolean(TAG_ERASE, true);
        syncToClient(player);
        player.sendSystemMessage(Component.literal("§d§l[Toàn Vương] §fBạn đã học vĩnh viễn kỹ năng §b§lToàn Vương: Xóa Sổ§f! Nhấn §e[G] §fhoặc §e[Z] §fđể chọn và dùng."));
    }

    public static void unlockSizeSkill(ServerPlayer player) {
        EntityDataHelper.getCustomData(player).putBoolean(TAG_SIZE, true);
        syncToClient(player);
        player.sendSystemMessage(Component.literal("§b§l[Pháp Tắc Kích Thước] §fBạn đã học vĩnh viễn kỹ năng §e§lPhóng To / Thu Nhỏ Vô Hạn§f! Nhấn §e[G] §fhoặc §e[Z] §fđể chọn."));
    }

    public static void syncToClient(ServerPlayer player) {
        ModMessages.sendToPlayer(new ClientboundSyncZenoSkillsPacket(hasZenoErase(player), hasSizeSkill(player)), player);
    }

    public static String getSkillName(int skillId) {
        if (skillId == SKILL_ID_ZENO_ERASE) {
            return "§d§l★ Toàn Vương: Xóa Sổ (Zeno Erase)";
        }
        if (skillId == SKILL_ID_INFINITE_SIZE) {
            return "§b§l★ Phóng To / Thu Nhỏ Vô Hạn";
        }
        return "§7Chưa chọn";
    }

    public static boolean executePermanentSkill(ServerLevel sl, ServerPlayer player, int skillId) {
        if (skillId == SKILL_ID_ZENO_ERASE) {
            if (!hasZenoErase(player) && !player.isCreative()) return false;
            castZenoErase(sl, player, player.isShiftKeyDown());
            return true;
        }
        if (skillId == SKILL_ID_INFINITE_SIZE) {
            if (!hasSizeSkill(player) && !player.isCreative()) return false;
            if (player.isShiftKeyDown()) {
                ModMessages.sendToPlayer(new ClientboundOpenSizeGuiPacket(getCurrentScale(player)), player);
            } else {
                cycleScale(sl, player);
            }
            return true;
        }
        return false;
    }

    private static void castZenoErase(ServerLevel sl, ServerPlayer player, boolean aoe) {
        long now = sl.getGameTime();
        if (aoe) {
            long until = AOE_ERASE_COOLDOWN_UNTIL.getOrDefault(player.getUUID(), 0L);
            if (now < until && !player.isCreative()) {
                player.displayClientMessage(Component.literal("§c[Xóa Sổ Đa Mục Tiêu] §7Hồi chiêu còn §e" + ((until - now + 19) / 20) + "s"), true);
                return;
            }
            var enemies = sl.getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(32.0D),
                    e -> e instanceof Enemy && e.isAlive());
            if (enemies.isEmpty()) {
                player.displayClientMessage(Component.literal("§d[Xóa Sổ] §7Không có quái vật thù địch nào trong 32m!"), true);
                return;
            }
            for (Mob target : enemies) {
                ZenoEraseManager.scheduleEntityErase(sl, target);
            }
            AOE_ERASE_COOLDOWN_UNTIL.put(player.getUUID(), now + 300L);
            sl.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.4F, 1.6F);
            player.displayClientMessage(Component.literal("§d§l[XÓA SỔ ĐA MỤC TIÊU] §fĐã xóa sổ §e" + enemies.size() + " §fquái vật trong 32m!"), true);
            return;
        }

        long until = ERASE_COOLDOWN_UNTIL.getOrDefault(player.getUUID(), 0L);
        if (now < until && !player.isCreative()) {
            player.displayClientMessage(Component.literal("§c[Xóa Sổ] §7Hồi chiêu còn §e" + ((until - now + 19) / 20) + "s"), true);
            return;
        }
        double range = 32.0D;
        Vec3 eye = player.getEyePosition(1.0F);
        Vec3 look = player.getViewVector(1.0F);
        Vec3 end = eye.add(look.scale(range));
        AABB box = player.getBoundingBox().expandTowards(look.scale(range)).inflate(2.0D);
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(
                player, eye, end, box,
                e -> e instanceof LivingEntity && e != player
                        && !(e instanceof ZenoEntity) && !(e instanceof DaishinkanEntity)
                        && !(e instanceof WhisEntity) && !(e instanceof BeerusEntity) && e.isAlive(),
                range * range
        );
        if (hit == null || !(hit.getEntity() instanceof LivingEntity target)) {
            player.displayClientMessage(Component.literal("§b[Xóa Sổ] §eNhắm vào mục tiêu để xóa sổ, hoặc giữ Shift để Xóa Sổ Đa Mục Tiêu!"), true);
            return;
        }
        ERASE_COOLDOWN_UNTIL.put(player.getUUID(), now + 100L);
        ZenoEraseManager.scheduleEntityErase(sl, target);
        player.displayClientMessage(Component.literal("§b§l[Xóa Sổ] §fĐã xóa sổ §e" + target.getDisplayName().getString() + "§f!"), true);
    }

    public static double getCurrentScale(ServerPlayer player) {
        var attr = player.getAttribute(Attributes.SCALE);
        return attr != null ? attr.getValue() : 1.0D;
    }

    private static void cycleScale(ServerLevel sl, ServerPlayer player) {
        double cur = getCurrentScale(player);
        int nextIdx = 0;
        double bestDiff = Double.MAX_VALUE;
        for (int i = 0; i < CYCLE_SCALES.length; i++) {
            double diff = Math.abs(cur - CYCLE_SCALES[i]);
            if (diff < bestDiff) {
                bestDiff = diff;
                nextIdx = (i + 1) % CYCLE_SCALES.length;
            }
        }
        applyScale(sl, player, CYCLE_SCALES[nextIdx]);
    }

    public static void applyScale(ServerLevel sl, ServerPlayer player, double targetScale) {
        double clamped = Math.clamp(targetScale, 0.01D, 1024.0D);
        var attr = player.getAttribute(Attributes.SCALE);
        if (attr == null) return;
        attr.removeModifier(SCALE_MOD_ID);
        double delta = clamped - attr.getBaseValue();
        if (Math.abs(delta) > 1.0E-5D) {
            attr.addPermanentModifier(new AttributeModifier(SCALE_MOD_ID, delta, AttributeModifier.Operation.ADD_VALUE));
        }
        sl.sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 0.8D, player.getZ(), 12, 0.3, 0.5, 0.3, 0.04);
        sl.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0F, 1.4F);
        player.displayClientMessage(Component.literal(String.format("§b§l[Kích Thước] §fĐã chỉnh kích thước thành §e%.2fx§f! (Giữ Shift để tự nhập số)", clamped)), true);
    }
}
