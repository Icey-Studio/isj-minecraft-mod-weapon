package com.minhphuc.weapons.content.dbs;

import com.minhphuc.weapons.content.tensura.MagiculesManager;
import com.minhphuc.weapons.content.tensura.PrimordialPossessionManager;
import com.minhphuc.weapons.content.tensura.TensuraSkillHelper;
import com.minhphuc.weapons.content.zeno.ZenoPermanentSkillManager;
import com.minhphuc.weapons.data.EntityDataHelper;
import com.minhphuc.weapons.init.ModItems;
import com.minhphuc.weapons.network.ClientboundZenoEffectPacket;
import com.minhphuc.weapons.network.ModMessages;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

/**
 * Hệ thống Bản Năng Vô Cực (Ultra Instinct):
 * - Dạng Toggle (Bật/Tắt) trong Bánh Xe Kỹ Năng [G]/[Z], lưu vĩnh viễn qua tử vong.
 * - Mở khóa qua Whis, Siêu Rồng Thần, Cung Điện Zeno hoặc Thức Tỉnh Sinh Tử.
 * - Tự động né đòn (80%, 90% với Quyền Trượng Thiên Sứ), lách người + dư ảnh 3D + phản đòn tức thì.
 * - Xung đột với chế độ Tự Động (Raphael Auto-Battle) & Nhập Xác Thủy Tổ.
 */
public final class UltraInstinctManager {

    private static final String KEY_UI_UNLOCKED = "TensuraUltraInstinct";
    private static final String KEY_UI_ACTIVE = "TensuraUltraInstinctActive";
    private static final String TAG_RAPHAEL_AUTO = "TensuraRaphaelAutoBattle";
    private static final long DODGE_MP_COST = 300L;

    private UltraInstinctManager() {
    }

    public static boolean isUnlocked(ServerPlayer player) {
        if (player == null) return false;
        return EntityDataHelper.getCustomData(player).getBoolean(KEY_UI_UNLOCKED);
    }

    public static boolean isActive(ServerPlayer player) {
        if (player == null || !isUnlocked(player)) return false;
        return EntityDataHelper.getCustomData(player).getBoolean(KEY_UI_ACTIVE);
    }

    public static void unlock(ServerPlayer player) {
        if (player == null) return;
        EntityDataHelper.getCustomData(player).putBoolean(KEY_UI_UNLOCKED, true);
        setActive(player, true);
        player.displayClientMessage(Component.literal("§b§l[BẢN NĂNG VÔ CỰC] §fCơ thể bạn đã tự động phản xạ — Thức tỉnh §f§lUltra Instinct§f!"), false);
        if (player.level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 1.0, player.getZ(), 55, 0.8, 1.2, 0.8, 0.10);
            sl.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.6F, 1.6F);
        }
    }

    public static void toggle(ServerPlayer player) {
        if (player == null) return;
        if (!isUnlocked(player)) {
            if (player.isCreative()) {
                unlock(player);
            } else {
                player.displayClientMessage(Component.literal("§c[Bản Năng Vô Cực] §7Bạn chưa thức tỉnh Bản Năng Vô Cực!"), true);
            }
            return;
        }
        setActive(player, !isActive(player));
    }

    public static void setActive(ServerPlayer player, boolean active) {
        if (player == null) return;
        var data = EntityDataHelper.getCustomData(player);
        if (active) {
            // Xung đột với Raphael Auto-Battle và Nhập Xác Thủy Tổ
            if (data.getBoolean(TAG_RAPHAEL_AUTO)) {
                data.putBoolean(TAG_RAPHAEL_AUTO, false);
                TensuraSkillHelper.syncSkillStateToClient(player);
                player.sendSystemMessage(Component.literal("§b[Raphael] §7Đã tự động tắt Auto-Battle để nhường tâm trí cho §fBản Năng Vô Cực§7."));
            }
            if (PrimordialPossessionManager.isPossessing(player)) {
                PrimordialPossessionManager.stopPossession(player, false);
                player.sendSystemMessage(Component.literal("§d[Thủy Tổ] §7Đã tách xác để kích hoạt §fBản Năng Vô Cực§7."));
            }
        }

        data.putBoolean(KEY_UI_ACTIVE, active);
        ZenoPermanentSkillManager.syncToClient(player);

        if (player.level() instanceof ServerLevel sl) {
            if (active) {
                var pkt = new ClientboundZenoEffectPacket(ClientboundZenoEffectPacket.MODE_UI_ACTIVATE, player.getId(), player.position());
                for (ServerPlayer viewer : sl.players()) {
                    if (viewer.distanceToSqr(player) <= 64.0D * 64.0D) {
                        ModMessages.sendToPlayer(pkt, viewer);
                    }
                }
                sl.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 1.5F, 1.7F);
                sl.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 0.7F, 1.6F);
                player.displayClientMessage(Component.literal("§f§l[BẢN NĂNG VÔ CỰC] §bĐã BẬT — Cơ thể tự động né & phản xạ!"), true);
            } else {
                sl.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 1.0F, 1.4F);
                player.displayClientMessage(Component.literal("§7[Bản Năng Vô Cực] Đã TẮT."), true);
            }
        }
    }

    public static void disableIfActive(ServerPlayer player, String conflictReason) {
        if (player != null && isActive(player)) {
            EntityDataHelper.getCustomData(player).putBoolean(KEY_UI_ACTIVE, false);
            ZenoPermanentSkillManager.syncToClient(player);
            player.sendSystemMessage(Component.literal("§7[Bản Năng Vô Cực] Đã tự tắt do xung đột với §e" + conflictReason + "§7."));
        }
    }

    public static boolean tryLifeOrDeathAwakening(ServerPlayer player, DamageSource source, float incomingDamage) {
        if (player == null || player.level().isClientSide() || isUnlocked(player)) return false;
        if (isUndodgeableDamage(source)) return false;

        float hpAfter = player.getHealth() - incomingDamage;
        if (hpAfter > player.getMaxHealth() * 0.15F) return false;
        if (MagiculesManager.getCurrentMagicules(player) < 50_000L) return false;

        boolean toughFight = false;
        if (player.level() instanceof ServerLevel sl) {
            if (source.getEntity() instanceof LivingEntity attacker && attacker.getMaxHealth() >= 80.0F) {
                toughFight = true;
            } else {
                toughFight = !sl.getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(24.0D),
                        m -> m.isAlive() && m.getMaxHealth() >= 80.0F).isEmpty();
            }
        }
        if (!toughFight) return false;

        if (player.getRandom().nextFloat() >= 0.45F) return false;

        MagiculesManager.consumeMagiculesWithExhaustion(player, 25_000L, false, "Thức Tỉnh Sinh Tử");
        player.setHealth(Math.max(4.0F, player.getMaxHealth() * 0.30F));
        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 60, 2));
        unlock(player);
        if (player.level() instanceof ServerLevel sl) {
            for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(8.0D),
                    e -> e != player && e.isAlive())) {
                Vec3 push = e.position().subtract(player.position()).normalize().scale(1.4D);
                e.setDeltaMovement(push.x, 0.45D, push.z);
                e.hurtMarked = true;
            }
        }
        player.sendSystemMessage(Component.literal("§f§l[THỨC TỈNH SINH TỬ] §bTrong khoảnh khắc sinh tử, giới hạn bị phá vỡ — §fBản Năng Vô Cực §bđã thức tỉnh!"));
        return true;
    }

    public static boolean tryAutoDodge(ServerPlayer player, DamageSource source) {
        if (player == null || player.level().isClientSide()) return false;
        if (isUndodgeableDamage(source)) return false;

        boolean activeUI = isActive(player);
        boolean hasStaff = player.getMainHandItem().is(ModItems.WHIS_STAFF.get())
                || player.getOffhandItem().is(ModItems.WHIS_STAFF.get());
        if (!activeUI && !hasStaff) return false;

        double chance;
        if (activeUI) {
            boolean hasMp = MagiculesManager.getCurrentMagicules(player) >= DODGE_MP_COST;
            chance = hasStaff ? 0.90D : (hasMp ? 0.80D : 0.55D);
        } else {
            chance = 0.35D;
        }
        if (player.getRandom().nextDouble() >= chance) return false;

        if (activeUI) {
            if (MagiculesManager.getCurrentMagicules(player) >= DODGE_MP_COST) {
                MagiculesManager.consumeMagiculesWithExhaustion(player, DODGE_MP_COST, false, "Né Đòn Vô Cực");
            }
            performSafeDodgeDash(player);
        }

        if (player.level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 1.0, player.getZ(), 12, 0.35, 0.5, 0.35, 0.08);
            sl.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.55F, 1.95F);
            if (activeUI && source.getEntity() instanceof LivingEntity attacker && attacker != player && attacker.isAlive()) {
                attacker.invulnerableTime = 0;
                attacker.hurt(player.damageSources().playerAttack(player), 18.0F);
                Vec3 knock = attacker.position().subtract(player.position()).normalize().scale(0.6D);
                attacker.push(knock.x, 0.2D, knock.z);
            }
        }
        player.displayClientMessage(Component.literal(activeUI ? "§f§l[Ultra Instinct] §bTự động né & phản đòn!" : "§b[Quyền Trượng Thiên Sứ] §fNé đòn!"), true);
        return true;
    }

    private static boolean isUndodgeableDamage(DamageSource source) {
        return source.is(DamageTypes.GENERIC_KILL)
                || source.is(DamageTypes.FELL_OUT_OF_WORLD)
                || source.is(DamageTypes.STARVE)
                || source.is(DamageTypes.DROWN)
                || source.is(DamageTypes.IN_WALL)
                || source.is(DamageTypes.DRY_OUT);
    }

    private static void performSafeDodgeDash(ServerPlayer player) {
        if (!(player.level() instanceof ServerLevel sl)) return;
        Vec3 oldPos = player.position();
        var pkt = new ClientboundZenoEffectPacket(ClientboundZenoEffectPacket.MODE_UI_DODGE, player.getId(), oldPos);
        for (ServerPlayer viewer : sl.players()) {
            if (viewer.distanceToSqr(oldPos) <= 48.0D * 48.0D) {
                ModMessages.sendToPlayer(pkt, viewer);
            }
        }
        double angle = player.getRandom().nextDouble() * Math.PI * 2.0D;
        double dist = 2.2D;
        double nx = oldPos.x + Math.cos(angle) * dist;
        double nz = oldPos.z + Math.sin(angle) * dist;
        BlockPos targetPos = BlockPos.containing(nx, oldPos.y, nz);
        if (sl.getBlockState(targetPos).isAir() && sl.getBlockState(targetPos.above()).isAir()) {
            player.teleportTo(nx, oldPos.y, nz);
        }
    }

    public static void tickPlayer(ServerPlayer player) {
        if (player == null || !isActive(player) || player.tickCount % 20 != 0) return;
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 45, 1, true, false));
        player.addEffect(new MobEffectInstance(MobEffects.DIG_SPEED, 45, 1, true, false));
        if (player.level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 0.9, player.getZ(), 3, 0.38, 0.55, 0.38, 0.02);
        }
    }
}
