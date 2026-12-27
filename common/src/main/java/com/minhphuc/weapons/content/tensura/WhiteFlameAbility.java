package com.minhphuc.weapons.content.tensura;

import com.minhphuc.weapons.config.SkillVisualConfig;
import com.minhphuc.weapons.data.EntityDataHelper;
import com.minhphuc.weapons.entity.tensura.PrimordialDemonEntity;
import com.minhphuc.weapons.entity.tensura.VelgryndEntity;
import com.minhphuc.weapons.network.ClientboundCinematicSkillPacket;
import com.minhphuc.weapons.network.ModMessages;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;

/**
 * KỸ NĂNG: LỬA TRẮNG (WHITE FLAME)
 * - Mở khóa từ giai đoạn Hạt Giống Ma Vương (chiêu chủ lực tầm trung) và tự động cường hóa khi thành Chân Ma Vương.
 * - Phóng cầu/luồng Lửa Trắng tốc độ cao tạo vùng thiêu đốt linh hồn (bỏ qua kháng lửa, đốt theo % HP), không phá hủy block địa hình.
 */
public final class WhiteFlameAbility {

    private static final DustParticleOptions WHITE_FLAME_DUST = new DustParticleOptions(new Vector3f(0.92F, 0.97F, 1.0F), 1.7F);
    private static final DustParticleOptions CYAN_CORE_DUST = new DustParticleOptions(new Vector3f(0.65F, 0.92F, 1.0F), 1.3F);

    public static class ActiveWhiteFlameZone {
        public final ServerLevel level;
        public final UUID casterUuid;
        public final Vec3 center;
        public final double radius;
        public final boolean trueDemonLord;
        public final List<BlockPos> tempFireBlocks = new ArrayList<>();
        public int ticksRemaining;

        public ActiveWhiteFlameZone(ServerLevel level, UUID casterUuid, Vec3 center, double radius, boolean trueDemonLord, int durationTicks) {
            this.level = level;
            this.casterUuid = casterUuid;
            this.center = center;
            this.radius = radius;
            this.trueDemonLord = trueDemonLord;
            this.ticksRemaining = durationTicks;
        }
    }

    private static final List<ActiveWhiteFlameZone> ACTIVE_ZONES = Collections.synchronizedList(new ArrayList<>());

    private WhiteFlameAbility() {}

    public static void cast(ServerLevel level, ServerPlayer player) {
        if (level == null || player == null) return;

        CompoundTag data = EntityDataHelper.getCustomData(player);
        boolean isTrueDemonLord = data.getBoolean("TensuraTrueDemonLord");
        boolean hasSeed = data.getBoolean("TensuraHasSeed");
        if (!isTrueDemonLord && !hasSeed && !player.isCreative()) {
            player.displayClientMessage(Component.literal("§c⚠️ Cần sở hữu Hạt Giống Ma Vương để thi triển [Lửa Trắng]!"), true);
            return;
        }

        double maxRange = isTrueDemonLord ? 56.0D : 36.0D;
        double radius = isTrueDemonLord ? 12.0D : 6.5D;
        float baseDamage = isTrueDemonLord ? 95.0F : 36.0F;

        Vec3 eyePos = player.getEyePosition(1.0F);
        Vec3 lookVec = player.getLookAngle().normalize();
        Vec3 maxTarget = eyePos.add(lookVec.scale(maxRange));

        BlockHitResult blockHit = level.clip(new ClipContext(eyePos, maxTarget,
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        Vec3 hitPos = (blockHit.getType() != HitResult.Type.MISS) ? blockHit.getLocation() : maxTarget;

        AABB scanBox = new AABB(eyePos, hitPos).inflate(1.8D);
        List<LivingEntity> candidates = level.getEntitiesOfClass(LivingEntity.class, scanBox,
                e -> e != player && e.isAlive() && !e.isSpectator());

        LivingEntity directTarget = null;
        double bestDistSq = Double.MAX_VALUE;
        for (LivingEntity cand : candidates) {
            var clip = cand.getBoundingBox().inflate(0.6D).clip(eyePos, hitPos);
            if (clip.isPresent()) {
                double dSq = eyePos.distanceToSqr(clip.get());
                if (dSq < bestDistSq) {
                    bestDistSq = dSq;
                    directTarget = cand;
                }
            }
        }

        Vec3 impactCenter = (directTarget != null)
                ? directTarget.position().add(0.0D, directTarget.getBbHeight() * 0.45D, 0.0D)
                : hitPos;

        // Đặt block WHITE_FIRE thật tạm thời trên mặt đất (tự tắt sau 3.5s, không cháy lan) + BlockDisplay fullbright
        BlockState whiteFireState = com.minhphuc.weapons.init.ModBlocks.WHITE_FIRE.get().defaultBlockState();
        ActiveWhiteFlameZone zone = new ActiveWhiteFlameZone(level, player.getUUID(), impactCenter, radius, isTrueDemonLord, 70);
        int fireCount = isTrueDemonLord ? 18 : 12;
        for (int i = 0; i < fireCount; i++) {
            double ang = (Math.PI * 2.0 * i / fireCount) + level.random.nextDouble() * 0.4D;
            double dist = (i == 0) ? 0.0D : (1.2D + level.random.nextDouble() * (radius * 0.78D));
            Vec3 fp = impactCenter.add(Math.cos(ang) * dist, 0.0D, Math.sin(ang) * dist);
            float fScale = (isTrueDemonLord ? 1.75F : 1.3F) + level.random.nextFloat() * 0.65F;
            com.minhphuc.weapons.content.kny.NakimeBlockDisplayManager.spawnDisplay(
                    level, fp, whiteFireState,
                    new org.joml.Vector3f(fScale, fScale * 1.2F, fScale),
                    (float) ang, new Vec3(0, 0.008D, 0), 70
            );

            // Tìm bề mặt đất gần fp để đặt block WHITE_FIRE thật tạm thời
            BlockPos basePos = BlockPos.containing(fp);
            for (int dy = 2; dy >= -3; dy--) {
                BlockPos check = basePos.offset(0, dy, 0);
                BlockPos below = check.below();
                BlockState cur = level.getBlockState(check);
                if ((cur.isAir() || cur.canBeReplaced()) && level.getBlockState(below).isSolidRender(level, below)) {
                    level.setBlock(check, whiteFireState, 3);
                    zone.tempFireBlocks.add(check);
                    break;
                }
            }
        }
        level.sendParticles(ParticleTypes.FLASH, impactCenter.x, impactCenter.y + 1.0D, impactCenter.z, 2, 0.2D, 0.2D, 0.2D, 0.0D);

        // Phát gói tin 3D Client (vòng sóng trắng sắc nét)
        float powerScale = isTrueDemonLord ? 1.55F : 1.0F;
        ModMessages.sendToPlayers(level.players(), new ClientboundCinematicSkillPacket(
                SkillVisualConfig.SKILL_WHITE_FLAME,
                player.getUUID(),
                impactCenter,
                lookVec,
                32,
                ClientboundCinematicSkillPacket.ACTION_START,
                powerScale
        ));

        // Âm thanh khai hỏa & bùng nổ Lửa Trắng (Zero block break)
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 1.4F, 1.45F);
        level.playSound(null, impactCenter.x, impactCenter.y, impactCenter.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 1.5F, 1.5F);
        level.playSound(null, impactCenter.x, impactCenter.y, impactCenter.z, SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.1F, 1.7F);

        // Hạt bùng nổ tức thì
        level.sendParticles(ParticleTypes.END_ROD, impactCenter.x, impactCenter.y + 0.4D, impactCenter.z, 36, radius * 0.35D, 0.8D, radius * 0.35D, 0.14D);
        level.sendParticles(ParticleTypes.SNOWFLAKE, impactCenter.x, impactCenter.y + 0.5D, impactCenter.z, 28, radius * 0.4D, 0.9D, radius * 0.4D, 0.08D);
        level.sendParticles(WHITE_FLAME_DUST, impactCenter.x, impactCenter.y + 0.4D, impactCenter.z, 30, radius * 0.4D, 0.7D, radius * 0.4D, 0.05D);

        // Sát thương ma pháp tức thì (bỏ qua kháng lửa)
        AABB aoe = new AABB(impactCenter, impactCenter).inflate(radius);
        List<LivingEntity> victims = level.getEntitiesOfClass(LivingEntity.class, aoe,
                e -> isValidTarget(player, e) && e.distanceToSqr(impactCenter) <= radius * radius);
        for (LivingEntity victim : victims) {
            victim.hurt(level.damageSources().indirectMagic(player, player), baseDamage);
            victim.setRemainingFireTicks(Math.max(victim.getRemainingFireTicks(), isTrueDemonLord ? 140 : 80));
            Vec3 push = victim.position().subtract(impactCenter);
            if (push.lengthSqr() > 1e-4) {
                push = push.normalize().scale(isTrueDemonLord ? 0.85D : 0.45D);
                victim.push(push.x, 0.25D, push.z);
            }
        }

        // Kích hoạt vùng Thiêu Đốt Linh Hồn 3.5 giây (70 ticks)
        ACTIVE_ZONES.add(zone);
    }

    public static void tick(ServerLevel level) {
        if (ACTIVE_ZONES.isEmpty()) return;
        synchronized (ACTIVE_ZONES) {
            Iterator<ActiveWhiteFlameZone> it = ACTIVE_ZONES.iterator();
            while (it.hasNext()) {
                ActiveWhiteFlameZone zone = it.next();
                if (zone.level != level) continue;
                zone.ticksRemaining--;
                if (zone.ticksRemaining <= 0) {
                    for (BlockPos bp : zone.tempFireBlocks) {
                        if (level.getBlockState(bp).is(com.minhphuc.weapons.init.ModBlocks.WHITE_FIRE.get())) {
                            level.setBlock(bp, Blocks.AIR.defaultBlockState(), 3);
                        }
                    }
                    it.remove();
                    continue;
                }

                // Phát hạt nhẹ mỗi 4 ticks
                if (zone.ticksRemaining % 4 == 0) {
                    for (int i = 0; i < 6; i++) {
                        double ang = level.random.nextDouble() * Math.PI * 2.0D;
                        double r = level.random.nextDouble() * zone.radius * 0.85D;
                        double px = zone.center.x + Math.cos(ang) * r;
                        double pz = zone.center.z + Math.sin(ang) * r;
                        level.sendParticles(ParticleTypes.END_ROD, px, zone.center.y + 0.15D, pz, 1, 0.05D, 0.35D, 0.05D, 0.04D);
                        if (i % 2 == 0) {
                            level.sendParticles(CYAN_CORE_DUST, px, zone.center.y + 0.25D, pz, 1, 0.1D, 0.2D, 0.1D, 0.01D);
                        }
                    }
                }

                // Thiêu đốt theo % HP mỗi 10 ticks (0.5s)
                if (zone.ticksRemaining % 10 == 0) {
                    ServerPlayer caster = level.getServer().getPlayerList().getPlayer(zone.casterUuid);
                    AABB box = new AABB(zone.center, zone.center).inflate(zone.radius);
                    List<LivingEntity> victims = level.getEntitiesOfClass(LivingEntity.class, box,
                            e -> isValidTarget(caster, e) && e.distanceToSqr(zone.center) <= zone.radius * zone.radius);
                    for (LivingEntity victim : victims) {
                        float pctDmg = victim.getMaxHealth() * (zone.trueDemonLord ? 0.06F : 0.03F);
                        float flatDmg = zone.trueDemonLord ? 14.0F : 6.0F;
                        float dmg = Math.min(zone.trueDemonLord ? 220.0F : 45.0F, Math.max(flatDmg, pctDmg));
                        victim.hurt(level.damageSources().indirectMagic(caster, caster), dmg);
                    }
                }
            }
        }
    }

    private static boolean isValidTarget(ServerPlayer caster, LivingEntity e) {
        if (e == null || !e.isAlive() || e.isSpectator()) return false;
        if (caster != null && e == caster) return false;
        if (e instanceof Villager) return false;
        if (caster != null && e instanceof TamableAnimal ta && ta.isTame() && caster.getUUID().equals(ta.getOwnerUUID())) return false;
        if (caster != null && e instanceof VelgryndEntity vg && vg.isAllied() && caster.getUUID().equals(vg.getParsedOwnerUUID())) return false;
        return !(caster != null && e instanceof PrimordialDemonEntity pd && caster.getUUID().equals(pd.getOwnerUUID()));
    }
}
