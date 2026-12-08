package com.minhphuc.weapons.content.dbs;

import com.minhphuc.weapons.data.EntityDataHelper;
import com.minhphuc.weapons.init.ModItems;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;

/**
 * Hệ thống Bản Năng Vô Cực (Ultra Instinct) học từ Whis hoặc ước từ Siêu Rồng Thần:
 * - Tự động né đòn (65%, tăng lên 75% khi cầm Quyền Trượng Thiên Sứ).
 * - Hào quang bạc-xanh & tốc độ phản xạ siêu việt.
 */
public final class UltraInstinctManager {

    private static final String KEY_UI_UNLOCKED = "TensuraUltraInstinct";

    private UltraInstinctManager() {
    }

    public static boolean isUnlocked(ServerPlayer player) {
        if (player == null) return false;
        return EntityDataHelper.getCustomData(player).getBoolean(KEY_UI_UNLOCKED);
    }

    public static void unlock(ServerPlayer player) {
        if (player == null) return;
        EntityDataHelper.getCustomData(player).putBoolean(KEY_UI_UNLOCKED, true);
        player.displayClientMessage(Component.literal("§b§l[BẢN NĂNG VÔ CỰC] §fCơ thể bạn đã tự động phản xạ — Thức tỉnh §f§lUltra Instinct§f!"), false);
        if (player.level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 1.0, player.getZ(), 45, 0.7, 1.0, 0.7, 0.08);
            sl.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.5F, 1.6F);
        }
    }

    public static boolean tryAutoDodge(ServerPlayer player, DamageSource source) {
        if (player == null || player.level().isClientSide()) return false;
        boolean hasUI = isUnlocked(player);
        boolean hasStaff = player.getMainHandItem().is(ModItems.WHIS_STAFF.get())
                || player.getOffhandItem().is(ModItems.WHIS_STAFF.get());
        if (!hasUI && !hasStaff) return false;

        double chance = (hasUI && hasStaff) ? 0.75D : (hasUI ? 0.65D : 0.35D);
        if (player.getRandom().nextDouble() >= chance) return false;

        if (player.level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 1.0, player.getZ(), 10, 0.35, 0.5, 0.35, 0.08);
            sl.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.5F, 1.9F);
            if (hasUI && source.getEntity() instanceof LivingEntity attacker && attacker != player && attacker.isAlive()) {
                attacker.hurt(player.damageSources().playerAttack(player), 10.0F);
            }
        }
        player.displayClientMessage(Component.literal(hasUI ? "§f§l[Ultra Instinct] §bTự động né đòn!" : "§b[Quyền Trượng Thiên Sứ] §fNé đòn!"), true);
        return true;
    }

    public static void tickPlayer(ServerPlayer player) {
        if (player == null || !isUnlocked(player) || player.tickCount % 20 != 0) return;
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 45, 1, true, false));
        if (player.level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 0.9, player.getZ(), 2, 0.35, 0.5, 0.35, 0.01);
        }
    }
}
