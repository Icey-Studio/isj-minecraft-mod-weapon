package com.minhphuc.weapons.content.zeno;

import com.minhphuc.weapons.entity.zeno.ZenoEntity;
import com.minhphuc.weapons.network.ClientboundZenoEffectPacket;
import com.minhphuc.weapons.network.ModMessages;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Quản lý hiệu ứng Xóa Sổ (biến mất vĩnh viễn kèm sọc dọc trắng-xanh, không ngã chết),
 * Hủy Diệt Tất Cả (Cinematic Vũ Trụ) và Cầu Hủy Diệt (Hakai) của Toàn Vương Zeno.
 */
public final class ZenoEraseManager {

    private static final class PendingErase {
        final ServerLevel level;
        final UUID entityUuid;
        final boolean isPlayer;
        int ticksRemaining;

        PendingErase(ServerLevel level, UUID entityUuid, boolean isPlayer, int ticksRemaining) {
            this.level = level;
            this.entityUuid = entityUuid;
            this.isPlayer = isPlayer;
            this.ticksRemaining = ticksRemaining;
        }
    }

    private static final class PendingUniverseErase {
        final ServerLevel level;
        final UUID zenoUuid;
        final Vec3 origin;
        final boolean killPlayersToo;
        int ticksElapsed;
        boolean executed;

        PendingUniverseErase(ServerLevel level, UUID zenoUuid, Vec3 origin, boolean killPlayersToo) {
            this.level = level;
            this.zenoUuid = zenoUuid;
            this.origin = origin;
            this.killPlayersToo = killPlayersToo;
        }
    }

    private static final Map<UUID, PendingErase> PENDING_ERASES = new ConcurrentHashMap<>();
    private static final List<PendingUniverseErase> PENDING_UNIVERSES = new ArrayList<>();

    private ZenoEraseManager() {
    }

    public static void scheduleEntityErase(ServerLevel level, LivingEntity target) {
        if (level == null || target == null || target instanceof ZenoEntity || !target.isAlive()) return;
        if (target instanceof ServerPlayer sp) {
            schedulePlayerErase(level, sp);
            return;
        }
        if (PENDING_ERASES.containsKey(target.getUUID())) return;

        if (target instanceof Mob mob) {
            mob.setNoAi(true);
        }
        target.setDeltaMovement(Vec3.ZERO);
        target.setInvulnerable(true);

        PENDING_ERASES.put(target.getUUID(), new PendingErase(level, target.getUUID(), false, 14));
        broadcastEffect(level, target.position(), 64.0D,
                new ClientboundZenoEffectPacket(ClientboundZenoEffectPacket.MODE_ENTITY_ERASE, target.getId(), target.position()));
        level.playSound(null, target.getX(), target.getY(), target.getZ(),
                SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.2F, 1.8F);
    }

    public static void schedulePlayerErase(ServerLevel level, ServerPlayer player) {
        if (level == null || player == null || !player.isAlive()) return;
        if (PENDING_ERASES.containsKey(player.getUUID())) return;

        PENDING_ERASES.put(player.getUUID(), new PendingErase(level, player.getUUID(), true, 20));
        broadcastEffect(level, player.position(), 64.0D,
                new ClientboundZenoEffectPacket(ClientboundZenoEffectPacket.MODE_PLAYER_ERASE, player.getId(), player.position()));
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.BEACON_DEACTIVATE, SoundSource.HOSTILE, 1.4F, 1.9F);
    }

    public static void triggerPlayerUniverseErase(ServerLevel level, ServerPlayer caster) {
        if (level == null || caster == null) return;
        caster.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.LEVITATION, 42, 1, true, false));
        caster.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.SLOW_FALLING, 140, 0, true, false));
        PENDING_UNIVERSES.add(new PendingUniverseErase(level, caster.getUUID(), caster.position(), false));
        broadcastEffect(level, caster.position(), 96.0D,
                new ClientboundZenoEffectPacket(ClientboundZenoEffectPacket.MODE_UNIVERSE_ERASE, caster.getId(), caster.position()));
        level.playSound(null, caster.getX(), caster.getY(), caster.getZ(),
                SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 2.0F, 1.5F);
        caster.displayClientMessage(Component.literal("§b§l[Xóa Sổ Vũ Trụ] §fKích hoạt quyền năng Toàn Vương — XÓA SỔ!"), true);
    }

    public static void triggerUniverseErase(ServerLevel level, ZenoEntity zeno, boolean killPlayersToo) {
        if (level == null || zeno == null) return;
        PENDING_UNIVERSES.add(new PendingUniverseErase(level, zeno.getUUID(), zeno.position(), killPlayersToo));
        broadcastEffect(level, zeno.position(), 96.0D,
                new ClientboundZenoEffectPacket(ClientboundZenoEffectPacket.MODE_UNIVERSE_ERASE, zeno.getId(), zeno.position()));
        level.playSound(null, zeno.getX(), zeno.getY(), zeno.getZ(),
                SoundEvents.BEACON_POWER_SELECT, SoundSource.HOSTILE, 2.0F, 1.5F);
    }

    public static void castDestructionSphere(ServerLevel level, ServerPlayer caster) {
        if (level == null || caster == null) return;
        HitResult hit = caster.pick(42.0D, 0.0F, false);
        Vec3 center = hit.getLocation();

        BlockPos origin = BlockPos.containing(center);
        int radius = 9;
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dy = -radius; dy <= radius; dy++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    if (dx * dx + dy * dy + dz * dz <= radius * radius) {
                        BlockPos pos = origin.offset(dx, dy, dz);
                        BlockState state = level.getBlockState(pos);
                        if (!state.isAir() && state.getDestroySpeed(level, pos) >= 0.0F && !state.is(Blocks.BEDROCK)) {
                            level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
                        }
                    }
                }
            }
        }

        AABB box = new AABB(center, center).inflate(16.0D);
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, box, e -> e != caster && !(e instanceof ZenoEntity) && e.isAlive())) {
            scheduleEntityErase(level, target);
        }

        level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, center.x, center.y, center.z, 6, 3.0, 3.0, 3.0, 0.1);
        level.sendParticles(ParticleTypes.DRAGON_BREATH, center.x, center.y, center.z, 90, 4.5, 4.5, 4.5, 0.08);
        level.playSound(null, center.x, center.y, center.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 2.2F, 0.65F);
        caster.displayClientMessage(Component.literal("§5§l[Hakai — Phá Hủy] §fĐã hủy diệt hoàn toàn mục tiêu & địa hình!"), true);
    }

    public static void tick(ServerLevel level) {
        Iterator<Map.Entry<UUID, PendingErase>> it = PENDING_ERASES.entrySet().iterator();
        while (it.hasNext()) {
            PendingErase pe = it.next().getValue();
            if (pe.level != level) continue;

            Entity entity = level.getEntity(pe.entityUuid);
            if (entity == null || !entity.isAlive()) {
                it.remove();
                continue;
            }

            if (pe.isPlayer && entity instanceof ServerPlayer sp) {
                sp.setDeltaMovement(Vec3.ZERO);
                pe.ticksRemaining--;
                if (pe.ticksRemaining <= 0) {
                    it.remove();
                    level.getServer().getPlayerList().broadcastSystemMessage(
                            Component.literal("§b§l[Ngài] §f" + sp.getDisplayName().getString() + " §cđã bị Zeno xóa sổ khỏi thực tại."),
                            false
                    );
                    sp.hurt(level.damageSources().fellOutOfWorld(), Float.MAX_VALUE);
                    if (sp.isAlive()) {
                        sp.kill();
                    }
                }
            } else if (entity instanceof LivingEntity living) {
                living.setDeltaMovement(Vec3.ZERO);
                pe.ticksRemaining--;
                if (pe.ticksRemaining <= 0) {
                    it.remove();
                    living.discard(); // Biến mất vĩnh viễn không ngã chết, không khói, không rớt đồ
                }
            } else {
                it.remove();
            }
        }

        Iterator<PendingUniverseErase> uIt = PENDING_UNIVERSES.iterator();
        while (uIt.hasNext()) {
            PendingUniverseErase ue = uIt.next();
            if (ue.level != level) continue;
            ue.ticksElapsed++;
            if (!ue.executed && ue.ticksElapsed >= 100) {
                ue.executed = true;
                AABB box = new AABB(ue.origin, ue.origin).inflate(64.0D);
                for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, box, e -> !(e instanceof ZenoEntity) && e.isAlive())) {
                    if (target.getUUID().equals(ue.zenoUuid)) continue;
                    if (target instanceof Player && !ue.killPlayersToo) {
                        continue;
                    }
                    if (target instanceof ServerPlayer sp) {
                        schedulePlayerErase(level, sp);
                    } else {
                        target.discard();
                    }
                }
                level.playSound(null, ue.origin.x, ue.origin.y, ue.origin.z,
                        SoundEvents.END_PORTAL_SPAWN, SoundSource.HOSTILE, 2.0F, 1.4F);
            }
            if (ue.ticksElapsed >= 130) {
                uIt.remove();
            }
        }
    }

    public static void cleanup(ServerLevel level) {
        PENDING_ERASES.values().removeIf(pe -> pe.level == level);
        PENDING_UNIVERSES.removeIf(ue -> ue.level == level);
    }

    private static void broadcastEffect(ServerLevel level, Vec3 pos, double radius, ClientboundZenoEffectPacket packet) {
        double r2 = radius * radius;
        for (ServerPlayer viewer : level.players()) {
            if (viewer.distanceToSqr(pos) <= r2) {
                ModMessages.sendToPlayer(packet, viewer);
            }
        }
    }
}
