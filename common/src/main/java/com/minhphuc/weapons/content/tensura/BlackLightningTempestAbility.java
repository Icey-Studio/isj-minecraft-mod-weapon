package com.minhphuc.weapons.content.tensura;

import com.minhphuc.weapons.config.SkillVisualConfig;
import com.minhphuc.weapons.data.EntityDataHelper;
import com.minhphuc.weapons.network.ClientboundCinematicSkillPacket;
import com.minhphuc.weapons.network.ModMessages;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.level.ClipContext;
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
 * HẮC LÔI GIÔNG (BLACK LIGHTNING TEMPEST)
 * - Mở khóa từ giai đoạn Hạt Giống Ma Vương, cường hóa mạnh khi thành Chân Ma Vương.
 * - Tạo vùng giông bão đen-tím trên cao, giáng liên tiếp 15 cột Sét Đen 3D khổng lồ xuống khu vực 18m
 *   trong 3.5 giây; gây sát thương ma pháp + Tê Liệt (Slowness IV) + Mù nhẹ, không phá block.
 */
public final class BlackLightningTempestAbility {

    private static final DustParticleOptions BLACK_SPARK_DUST = new DustParticleOptions(new Vector3f(0.08F, 0.04F, 0.14F), 1.9F);
    private static final DustParticleOptions VIOLET_SPARK_DUST = new DustParticleOptions(new Vector3f(0.65F, 0.25F, 0.95F), 1.5F);

    public static class ActiveTempest {
        public final ServerLevel level;
        public final UUID casterUuid;
        public final Vec3 center;
        public final double radius;
        public final boolean trueDemonLord;
        public int ticksRemaining;

        public ActiveTempest(ServerLevel level, UUID casterUuid, Vec3 center, double radius, boolean trueDemonLord, int durationTicks) {
            this.level = level;
            this.casterUuid = casterUuid;
            this.center = center;
            this.radius = radius;
            this.trueDemonLord = trueDemonLord;
            this.ticksRemaining = durationTicks;
        }
    }

    private static final List<ActiveTempest> ACTIVE_TEMPESTS = Collections.synchronizedList(new ArrayList<>());

    private BlackLightningTempestAbility() {}

    public static void cast(ServerLevel level, ServerPlayer player) {
        if (level == null || player == null) return;
        CompoundTag data = EntityDataHelper.getCustomData(player);
        boolean isTrueDemonLord = data.getBoolean("TensuraTrueDemonLord");
        boolean hasSeed = data.getBoolean("TensuraHasSeed");
        if (!isTrueDemonLord && !hasSeed && !player.isCreative()) {
            player.displayClientMessage(Component.literal("§c⚠️ Cần sở hữu Hạt Giống Ma Vương để thi triển [Hắc Lôi Giông]!"), true);
            return;
        }

        double maxRange = isTrueDemonLord ? 52.0D : 34.0D;
        double radius = isTrueDemonLord ? 18.0D : 11.0D;
        Vec3 eye = player.getEyePosition();
        Vec3 end = eye.add(player.getLookAngle().normalize().scale(maxRange));
        BlockHitResult hit = level.clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        Vec3 center = (hit.getType() != HitResult.Type.MISS) ? hit.getLocation() : end;

        level.playSound(null, center.x, center.y, center.z, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 2.2F, 0.65F);
        ACTIVE_TEMPESTS.add(new ActiveTempest(level, player.getUUID(), center, radius, isTrueDemonLord, 68));
    }

    public static void tick(ServerLevel level) {
        if (ACTIVE_TEMPESTS.isEmpty()) return;
        synchronized (ACTIVE_TEMPESTS) {
            Iterator<ActiveTempest> it = ACTIVE_TEMPESTS.iterator();
            while (it.hasNext()) {
                ActiveTempest tempest = it.next();
                if (tempest.level != level) continue;
                tempest.ticksRemaining--;
                if (tempest.ticksRemaining <= 0) {
                    it.remove();
                    continue;
                }

                // Mây bão đen-tím trên cao
                if (tempest.ticksRemaining % 3 == 0) {
                    for (int i = 0; i < 6; i++) {
                        double a = level.random.nextDouble() * Math.PI * 2.0D;
                        double r = level.random.nextDouble() * tempest.radius * 0.9D;
                        double cx = tempest.center.x + Math.cos(a) * r;
                        double cz = tempest.center.z + Math.sin(a) * r;
                        level.sendParticles(BLACK_SPARK_DUST, cx, tempest.center.y + 22.0D, cz, 3, 1.4D, 0.7D, 1.4D, 0.02D);
                        level.sendParticles(VIOLET_SPARK_DUST, cx, tempest.center.y + 21.0D, cz, 2, 1.4D, 0.6D, 1.4D, 0.02D);
                        level.sendParticles(ParticleTypes.SQUID_INK, cx, tempest.center.y + 23.0D, cz, 2, 1.5D, 0.5D, 1.5D, 0.01D);
                    }
                }

                // Giáng 1 cột Sét Đen mỗi 4 ticks (~17 cột trong 3.4s)
                if (tempest.ticksRemaining % 4 == 0) {
                    ServerPlayer caster = level.getServer().getPlayerList().getPlayer(tempest.casterUuid);
                    List<LivingEntity> candidates = level.getEntitiesOfClass(LivingEntity.class,
                            new AABB(tempest.center, tempest.center).inflate(tempest.radius),
                            e -> isValidTarget(caster, e) && e.distanceToSqr(tempest.center) <= tempest.radius * tempest.radius);

                    Vec3 strikePos;
                    if (!candidates.isEmpty() && level.random.nextFloat() < 0.75F) {
                        LivingEntity chosen = candidates.get(level.random.nextInt(candidates.size()));
                        strikePos = chosen.position();
                    } else {
                        double a = level.random.nextDouble() * Math.PI * 2.0D;
                        double r = level.random.nextDouble() * tempest.radius * 0.85D;
                        strikePos = tempest.center.add(Math.cos(a) * r, 0.0D, Math.sin(a) * r);
                    }

                    ModMessages.sendToPlayers(level.players(), new ClientboundCinematicSkillPacket(
                            SkillVisualConfig.SKILL_BLACK_LIGHTNING,
                            tempest.casterUuid,
                            strikePos,
                            new Vec3(0, 1, 0),
                            16,
                            ClientboundCinematicSkillPacket.ACTION_START,
                            tempest.trueDemonLord ? 1.5F : 1.0F
                    ));

                    level.playSound(null, strikePos.x, strikePos.y, strikePos.z, SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.PLAYERS, 1.6F, 0.75F);
                    level.sendParticles(ParticleTypes.FLASH, strikePos.x, strikePos.y + 1.2D, strikePos.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
                    level.sendParticles(ParticleTypes.SQUID_INK, strikePos.x, strikePos.y + 1.0D, strikePos.z, 12, 0.8D, 1.8D, 0.8D, 0.08D);
                    level.sendParticles(BLACK_SPARK_DUST, strikePos.x, strikePos.y + 0.8D, strikePos.z, 18, 1.2D, 1.5D, 1.2D, 0.1D);
                    level.sendParticles(ParticleTypes.ELECTRIC_SPARK, strikePos.x, strikePos.y + 1.0D, strikePos.z, 14, 1.0D, 1.0D, 1.0D, 0.15D);

                    float dmg = tempest.trueDemonLord ? 105.0F : 42.0F;
                    double hitR = tempest.trueDemonLord ? 5.2D : 3.6D;
                    for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class,
                            new AABB(strikePos, strikePos).inflate(hitR),
                            e -> isValidTarget(caster, e) && e.distanceToSqr(strikePos) <= hitR * hitR)) {
                        victim.invulnerableTime = 0;
                        victim.hurt(level.damageSources().indirectMagic(caster, caster), dmg);
                        victim.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 70, 3));
                        victim.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 35, 0));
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
        if (caster != null && e instanceof com.minhphuc.weapons.entity.tensura.VelgryndEntity vg && vg.isAllied() && caster.getUUID().equals(vg.getParsedOwnerUUID())) return false;
        return !(caster != null && e instanceof com.minhphuc.weapons.entity.tensura.PrimordialDemonEntity pd && caster.getUUID().equals(pd.getOwnerUUID()));
    }
}
