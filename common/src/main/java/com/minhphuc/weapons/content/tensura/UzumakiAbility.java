package com.minhphuc.weapons.content.tensura;

import com.minhphuc.weapons.config.SkillVisualConfig;
import com.minhphuc.weapons.content.soul.EntitySoulItem;
import com.minhphuc.weapons.data.EntityDataHelper;
import com.minhphuc.weapons.entity.tensura.PrimordialDemonEntity;
import com.minhphuc.weapons.entity.tensura.VelgryndEntity;
import com.minhphuc.weapons.init.ModItems;
import com.minhphuc.weapons.network.ClientboundCinematicSkillPacket;
import com.minhphuc.weapons.network.ModMessages;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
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
import net.minecraft.world.item.ItemStack;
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
 * CỰC PHIÊN: UZUMAKI (CHÚ LINH THAO THUẬT - DẠ DÀY VÔ HẠN)
 * - Kích hoạt từ nút bên trong giao diện Dạ Dày Azathoth [B].
 * - Hút & tiêu thụ toàn bộ Sinh Vật (trừ Veldora) + toàn bộ Linh Hồn đang lưu trữ trong Dạ Dày.
 * - Tụ lực 2.0 giây (người chơi xoay chuột tự do để nhắm), sau đó phóng chùm tia xoắn kép 3D xuyên thấu 60-80m
 *   và bùng nổ xoáy 8-18m, không phá hủy block địa hình.
 */
public final class UzumakiAbility {

    private static final DustParticleOptions UZUMAKI_DARK_DUST = new DustParticleOptions(new Vector3f(0.32F, 0.08F, 0.55F), 2.0F);
    private static final DustParticleOptions UZUMAKI_PALE_DUST = new DustParticleOptions(new Vector3f(0.88F, 0.90F, 0.96F), 1.6F);

    public static class ActiveUzumaki {
        public final ServerLevel level;
        public final UUID casterUuid;
        public final int absorbedCount;
        public final long totalEp;
        public final float powerScale;
        public int ticksElapsed = 0;

        public ActiveUzumaki(ServerLevel level, UUID casterUuid, int absorbedCount, long totalEp, float powerScale) {
            this.level = level;
            this.casterUuid = casterUuid;
            this.absorbedCount = absorbedCount;
            this.totalEp = totalEp;
            this.powerScale = powerScale;
        }
    }

    private static final List<ActiveUzumaki> ACTIVE_CASTS = Collections.synchronizedList(new ArrayList<>());

    private UzumakiAbility() {}

    public static boolean startFromStomach(ServerLevel level, ServerPlayer player) {
        if (level == null || player == null) return false;

        CompoundTag data = EntityDataHelper.getCustomData(player);
        boolean isTrueDemonLord = data.getBoolean("TensuraTrueDemonLord");
        boolean hasSeed = data.getBoolean("TensuraHasSeed");
        if (!isTrueDemonLord && !hasSeed && !player.isCreative()) {
            player.displayClientMessage(Component.literal("§c⚠️ Cần sở hữu Hạt Giống Ma Vương để thi triển [Cực Phiên: Uzumaki]!"), true);
            return false;
        }

        ListTag list = data.getList(AzathothStomachData.KEY_STOMACH, Tag.TAG_COMPOUND);
        if (list.isEmpty()) {
            player.displayClientMessage(Component.literal("§c⚠ Dạ Dày hiện đang trống — cần ít nhất 1 Sinh Vật hoặc Linh Hồn!"), true);
            return false;
        }

        ListTag remaining = new ListTag();
        int absorbedCount = 0;
        long totalEp = 0L;

        for (int i = 0; i < list.size(); i++) {
            CompoundTag slot = list.getCompound(i);
            if ("VELDORA".equals(slot.getString("SpecialKind"))) {
                remaining.add(slot);
                continue;
            }

            String kind = slot.getString("Kind");
            boolean consume = false;
            int stackCount = 1;

            if ("ENTITY".equals(kind)) {
                consume = true;
            } else if ("ITEM".equals(kind) && slot.contains("ItemTag")) {
                ItemStack stack = ItemStack.parseOptional(level.registryAccess(), slot.getCompound("ItemTag"));
                if (isSoulItem(stack)) {
                    consume = true;
                    stackCount = Math.max(1, stack.getCount());
                }
            }

            if (consume) {
                absorbedCount += stackCount;
                long slotEp = Math.max(20_000L, slot.getLong("Ep"));
                totalEp = totalEp > Long.MAX_VALUE - slotEp ? Long.MAX_VALUE : totalEp + slotEp;
            } else {
                remaining.add(slot);
            }
        }

        if (absorbedCount <= 0) {
            player.displayClientMessage(Component.literal("§c⚠ Dạ Dày hiện không có Sinh Vật hay Linh Hồn nào để tụ [Cực Phiên: Uzumaki]!"), true);
            return false;
        }

        data.put(AzathothStomachData.KEY_STOMACH, remaining);
        TensuraSkillHelper.syncSkillStateToClient(player);

        float scale = Math.min(3.2F, 1.0F + absorbedCount * 0.08F + (float) Math.log10(Math.max(10_000L, totalEp)) * 0.10F);

        // Phát gói 3D Giai đoạn 1: Tụ xoắn ốc 2.0 giây (40 ticks) phía sau/trên đầu người chơi
        ModMessages.sendToPlayers(level.players(), new ClientboundCinematicSkillPacket(
                SkillVisualConfig.SKILL_UZUMAKI,
                player.getUUID(),
                player.position().add(0.0D, 2.4D, 0.0D),
                player.getLookAngle().normalize(),
                42,
                ClientboundCinematicSkillPacket.ACTION_START,
                scale
        ));

        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.WITHER_SPAWN, SoundSource.PLAYERS, 1.2F, 0.7F);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 1.4F, 0.65F);

        player.displayClientMessage(Component.literal(
                "§5§l[CỰC PHIÊN: UZUMAKI] §fĐang nén §d" + absorbedCount + " §fSinh Vật/Linh Hồn! Hãy xoay chuột nhắm mục tiêu (2.0s)..."), true);

        ACTIVE_CASTS.add(new ActiveUzumaki(level, player.getUUID(), absorbedCount, totalEp, scale));
        return true;
    }

    public static void tick(ServerLevel level) {
        if (ACTIVE_CASTS.isEmpty()) return;
        synchronized (ACTIVE_CASTS) {
            Iterator<ActiveUzumaki> it = ACTIVE_CASTS.iterator();
            while (it.hasNext()) {
                ActiveUzumaki cast = it.next();
                if (cast.level != level) continue;

                ServerPlayer caster = level.getServer().getPlayerList().getPlayer(cast.casterUuid);
                if (caster == null || !caster.isAlive() || caster.serverLevel() != level) {
                    it.remove();
                    continue;
                }

                cast.ticksElapsed++;
                Vec3 look = caster.getLookAngle().normalize();

                if (cast.ticksElapsed < 40) {
                    // Giai đoạn tụ lực 2.0s: phát tia định hướng nhẹ & hạt xoáy sau lưng
                    if (cast.ticksElapsed % 4 == 0) {
                        Vec3 vortexCenter = caster.position().subtract(look.x * 1.6D, -2.5D, look.z * 1.6D);
                        level.sendParticles(UZUMAKI_DARK_DUST, vortexCenter.x, vortexCenter.y, vortexCenter.z, 8, 1.2D, 1.2D, 1.2D, 0.04D);
                        level.sendParticles(UZUMAKI_PALE_DUST, vortexCenter.x, vortexCenter.y, vortexCenter.z, 5, 0.9D, 0.9D, 0.9D, 0.03D);

                        Vec3 eye = caster.getEyePosition();
                        for (int step = 4; step <= 24; step += 5) {
                            Vec3 p = eye.add(look.scale(step));
                            level.sendParticles(ParticleTypes.WITCH, p.x, p.y, p.z, 1, 0.05D, 0.05D, 0.05D, 0.0D);
                        }
                    }
                    continue;
                }

                // Hết 2.0s -> Khai hỏa Uzumaki!
                fireUzumakiBeam(level, caster, cast, look);
                it.remove();
            }
        }
    }

    private static void fireUzumakiBeam(ServerLevel level, ServerPlayer caster, ActiveUzumaki cast, Vec3 look) {
        Vec3 eyePos = caster.getEyePosition(1.0F);
        double range = Math.min(80.0D, 60.0D + cast.powerScale * 6.0D);

        // Khóa nhẹ mục tiêu gần tâm ngắm nhất nếu nằm trong hình nón
        LivingEntity softLock = null;
        double bestDot = 0.92D;
        List<LivingEntity> candidates = level.getEntitiesOfClass(LivingEntity.class,
                caster.getBoundingBox().inflate(range),
                e -> isValidTarget(caster, e));
        for (LivingEntity cand : candidates) {
            Vec3 toTarget = cand.getEyePosition().subtract(eyePos);
            double dist = toTarget.length();
            if (dist < 1.0D || dist > range) continue;
            double dot = look.dot(toTarget.scale(1.0D / dist));
            if (dot > bestDot) {
                bestDot = dot;
                softLock = cand;
            }
        }

        Vec3 fireDir = (softLock != null)
                ? softLock.getEyePosition().subtract(eyePos).normalize()
                : look;

        Vec3 maxEnd = eyePos.add(fireDir.scale(range));
        BlockHitResult blockHit = level.clip(new ClipContext(eyePos, maxEnd,
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, caster));
        Vec3 impactPos = (blockHit.getType() != HitResult.Type.MISS) ? blockHit.getLocation() : maxEnd;

        // Phát gói 3D Giai đoạn 2 (ACTION_IMPACT): Chùm tia xoắn kép + vòng sóng xung kích
        ModMessages.sendToPlayers(level.players(), new ClientboundCinematicSkillPacket(
                SkillVisualConfig.SKILL_UZUMAKI,
                caster.getUUID(),
                eyePos.add(fireDir.scale(1.5D)),
                fireDir,
                40,
                ClientboundCinematicSkillPacket.ACTION_IMPACT,
                cast.powerScale
        ));

        level.playSound(null, caster.getX(), caster.getY(), caster.getZ(), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 2.2F, 0.75F);
        level.playSound(null, impactPos.x, impactPos.y, impactPos.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 2.4F, 0.85F);

        double explosionRadius = Math.min(18.0D, 8.0D + cast.powerScale * 3.0D);
        float damage = (float) Math.min(2400.0D, 75.0D + cast.absorbedCount * 18.0D + Math.sqrt(cast.totalEp / 1000.0D) * 2.5D);
        boolean highThreshold = cast.absorbedCount >= 32 || cast.totalEp >= 2_000_000L;

        // Sát thương xuyên thấu dọc hành lang tia bắn
        double beamLength = eyePos.distanceTo(impactPos);
        double corridorRadius = 2.4D + cast.powerScale * 0.5D;
        List<LivingEntity> hitSet = new ArrayList<>();

        AABB beamBox = new AABB(eyePos, impactPos).inflate(explosionRadius);
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, beamBox, e -> isValidTarget(caster, e))) {
            Vec3 rel = target.getEyePosition().subtract(eyePos);
            double proj = rel.dot(fireDir);
            boolean alongBeam = proj >= 0.0D && proj <= beamLength
                    && rel.subtract(fireDir.scale(proj)).lengthSqr() <= corridorRadius * corridorRadius;
            boolean inExplosion = target.position().distanceToSqr(impactPos) <= explosionRadius * explosionRadius;

            if (alongBeam || inExplosion) {
                hitSet.add(target);
            }
        }

        for (LivingEntity target : hitSet) {
            if (highThreshold) {
                target.invulnerableTime = 0;
            }
            target.hurt(level.damageSources().indirectMagic(caster, caster), damage);
            target.addEffect(new MobEffectInstance(MobEffects.WITHER, 100, highThreshold ? 2 : 1));
            Vec3 push = target.position().subtract(impactPos);
            if (push.lengthSqr() > 1e-4) {
                push = push.normalize().scale(1.4D);
                target.push(push.x, 0.45D, push.z);
            }
        }

        // Hạt nổ xoáy tại điểm va chạm (không phá block)
        level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, impactPos.x, impactPos.y + 0.5D, impactPos.z, 2, 0.4D, 0.4D, 0.4D, 0.0D);
        level.sendParticles(UZUMAKI_DARK_DUST, impactPos.x, impactPos.y + 1.0D, impactPos.z, 40, explosionRadius * 0.35D, 1.5D, explosionRadius * 0.35D, 0.08D);
        level.sendParticles(UZUMAKI_PALE_DUST, impactPos.x, impactPos.y + 1.0D, impactPos.z, 30, explosionRadius * 0.35D, 1.5D, explosionRadius * 0.35D, 0.08D);

        SageManager.sendCornerAlert(caster,
                "« CỰC PHIÊN: UZUMAKI » Đã khai hỏa từ " + cast.absorbedCount + " Sinh Vật/Linh Hồn (" + hitSet.size() + " mục tiêu trúng đòn)!",
                0xFFA855F7, 5000, false);
    }

    private static boolean isSoulItem(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return false;
        if (stack.is(ModItems.MOB_SOUL.get())) return true;
        if (stack.getItem() instanceof EntitySoulItem) return true;
        return stack.is(ModItems.MILIM_SOUL.get())
                || stack.is(ModItems.VELGRYND_SOUL.get())
                || stack.is(ModItems.VELZARD_SOUL.get())
                || stack.is(ModItems.PRIMORDIAL_DEMON_SOUL.get())
                || stack.is(ModItems.WARDEN_SOUL.get())
                || stack.is(ModItems.ENDER_DRAGON_SOUL.get())
                || stack.is(ModItems.WITHER_SOUL.get())
                || stack.is(ModItems.MARIABELL_SOUL.get());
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
