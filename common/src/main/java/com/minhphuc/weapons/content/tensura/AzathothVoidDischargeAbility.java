package com.minhphuc.weapons.content.tensura;

import com.minhphuc.weapons.config.SkillVisualConfig;
import com.minhphuc.weapons.content.divine.SkillPowerRoll;
import com.minhphuc.weapons.network.ClientboundCinematicSkillPacket;
import com.minhphuc.weapons.network.ModMessages;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;

/**
 * Tuyệt kỹ thứ 39: Hư Vô Phóng Thích — Chung Cực Hắc Quang (Azathoth Void Discharge).
 * - Tập trung toàn bộ vật phẩm/sinh vật trong Không Gian Ảo Azathoth (giữ lại Veldora an toàn)
 *   để chuyển hóa thành Cột Sáng Đen 3D khổng lồ (tái sử dụng renderer cột sáng 3D của Lời Chúc Tử Vong).
 * - Phá hủy địa hình diện rộng theo từng đợt tick (tối đa 450 block/tick, không rơi block rác) để giữ 20 TPS Zero Lag.
 */
public final class AzathothVoidDischargeAbility {

    private AzathothVoidDischargeAbility() {}

    private static final int MAX_BLOCKS_PER_TICK = 450;
    private static final DustParticleOptions VOID_BLACK = new DustParticleOptions(new Vector3f(0.06F, 0.02F, 0.10F), 2.4F);
    private static final DustParticleOptions VOID_VIOLET = new DustParticleOptions(new Vector3f(0.58F, 0.14F, 0.95F), 2.0F);

    private static class ActiveDischarge {
        final ServerLevel level;
        final UUID casterUuid;
        final Vec3 center;
        final int radius;
        final float damage;
        final List<BlockPos> pendingBlocks;
        int cursor = 0;
        int ticksElapsed = 0;
        boolean impactDone = false;

        ActiveDischarge(ServerLevel level, UUID casterUuid, Vec3 center, int radius, float damage, List<BlockPos> pendingBlocks) {
            this.level = level;
            this.casterUuid = casterUuid;
            this.center = center;
            this.radius = radius;
            this.damage = damage;
            this.pendingBlocks = pendingBlocks;
        }
    }

    private static final List<ActiveDischarge> ACTIVE_DISCHARGES = new ArrayList<>();

    public static void cast(ServerLevel level, ServerPlayer player) {
        long[] payload = AzathothStomachData.consumeAllForVoidDischarge(player);
        int consumedCount = (int) payload[0];
        long totalEp = payload[1];

        if (consumedCount <= 0 && !player.isCreative()) {
            long mpCost = 25_000L;
            if (MagiculesManager.getCurrentMagicules(player) < mpCost) {
                player.displayClientMessage(Component.literal("§5⚠ Không Gian Ảo trống và Ma Tố không đủ (cần 25,000 MP) để phóng thích Hư Vô!"), true);
                return;
            }
            MagiculesManager.consumeMagiculesWithExhaustion(player, mpCost, true, "Hư Vô Phóng Thích");
        }

        // Raycast điểm rơi trong tầm 48m
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        Vec3 end = eye.add(look.scale(48.0D));
        BlockHitResult hit = level.clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        Vec3 center = hit.getType() != HitResult.Type.MISS ? hit.getLocation() : eye.add(look.scale(26.0D));

        int radius = Math.min(44, 18 + Math.min(26, consumedCount / 3));
        SkillPowerRoll roll = SkillPowerRoll.roll();
        float epBonus = (float) Math.min(2000.0D, Math.sqrt(Math.max(0L, totalEp)) * 0.25D);
        float damage = (160.0F + consumedCount * 14.0F + epBonus) * roll.multiplier;

        // Phát Cột Sáng Đen 3D (Client-side Noir Pillar giống Lời Chúc Tử Vong — Zero Entity Lag!)
        if (SkillVisualConfig.isCinematicEnabled(SkillVisualConfig.SKILL_CHROMATIC_PILLAR)) {
            ModMessages.sendToPlayers(level.players(), new ClientboundCinematicSkillPacket(
                    SkillVisualConfig.SKILL_CHROMATIC_PILLAR,
                    player.getUUID(),
                    center,
                    new Vec3(0, 1, 0),
                    90,
                    ClientboundCinematicSkillPacket.ACTION_START,
                    2.0F
            ));
        }

        level.playSound(null, center.x, center.y, center.z, SoundEvents.WITHER_SPAWN, SoundSource.PLAYERS, 3.0F, 0.55F);
        level.playSound(null, center.x, center.y, center.z, SoundEvents.ENDER_DRAGON_GROWL, SoundSource.PLAYERS, 3.5F, 0.65F);
        level.playSound(null, center.x, center.y, center.z, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 4.0F, 0.75F);

        List<BlockPos> craterBlocks = collectCraterBlocks(level, BlockPos.containing(center), radius);
        ACTIVE_DISCHARGES.add(new ActiveDischarge(level, player.getUUID(), center, radius, damage, craterBlocks));

        TensuraSkillHelper.syncSkillStateToClient(player);
        SageManager.sendCornerAlert(player,
                "Hư Vô Phóng Thích! Tập trung [" + consumedCount + " thực thể/vật phẩm] -> Cột Sáng Đen 3D (Bán kính " + radius + "m)!",
                0xFFA855F7, 6500, false);
    }

    private static List<BlockPos> collectCraterBlocks(ServerLevel level, BlockPos origin, int radius) {
        List<BlockPos> list = new ArrayList<>();
        int minY = Math.max(level.getMinBuildHeight() + 1, origin.getY() - radius / 2);
        int maxY = Math.min(level.getMaxBuildHeight() - 1, origin.getY() + radius);
        int rSq = radius * radius;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();

        for (int dy = maxY - origin.getY(); dy >= minY - origin.getY(); dy--) {
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    double distSq = dx * dx + dz * dz + (dy * dy * 1.35D);
                    if (distSq > rSq) continue;
                    m.set(origin.getX() + dx, origin.getY() + dy, origin.getZ() + dz);
                    BlockState st = level.getBlockState(m);
                    if (st.isAir()) continue;
                    if (st.is(Blocks.BEDROCK) || st.is(Blocks.END_PORTAL_FRAME) || st.is(Blocks.BARRIER)
                            || st.getDestroySpeed(level, m) < 0.0F) {
                        continue;
                    }
                    list.add(m.immutable());
                }
            }
        }
        // Sắp xếp từ tâm ra ngoài để hố nổ lan dần mượt mà
        list.sort(Comparator.comparingDouble(p -> p.distSqr(origin)));
        return list;
    }

    public static void tickDischarges(ServerLevel level) {
        if (ACTIVE_DISCHARGES.isEmpty()) return;
        Iterator<ActiveDischarge> it = ACTIVE_DISCHARGES.iterator();
        while (it.hasNext()) {
            ActiveDischarge d = it.next();
            if (d.level != level) continue;
            d.ticksElapsed++;

            // Gây sát thương bùng nổ ở tick đầu
            if (!d.impactDone) {
                d.impactDone = true;
                ServerPlayer caster = level.getServer().getPlayerList().getPlayer(d.casterUuid);
                AABB box = new AABB(
                        d.center.x - d.radius, d.center.y - d.radius, d.center.z - d.radius,
                        d.center.x + d.radius, d.center.y + d.radius + 32.0D, d.center.z + d.radius
                );
                for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, box,
                        e -> e.isAlive() && !e.getUUID().equals(d.casterUuid))) {
                    target.hurt(caster != null ? level.damageSources().playerAttack(caster) : level.damageSources().magic(), d.damage);
                }
                level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, d.center.x, d.center.y + 1.0, d.center.z, 3, 2.0, 1.0, 2.0, 0.0);
            }

            // Vòng hạt đen-tím quanh cột sáng 3D trong lúc phá địa hình
            if (d.ticksElapsed <= 80 && d.ticksElapsed % 2 == 0) {
                double ringR = Math.min(d.radius * 0.75D, 4.0D + d.ticksElapsed * 0.35D);
                for (int i = 0; i < 18; i++) {
                    double ang = (2.0 * Math.PI * i) / 18.0 + d.ticksElapsed * 0.12D;
                    double px = d.center.x + Math.cos(ang) * ringR;
                    double pz = d.center.z + Math.sin(ang) * ringR;
                    level.sendParticles(i % 2 == 0 ? VOID_BLACK : VOID_VIOLET, px, d.center.y + 0.5D, pz, 1, 0.2, 0.4, 0.2, 0.02);
                }
            }

            // Xóa block theo từng đợt (tối đa 450 block/tick, không drop item rác, không physics cascade -> Zero Lag)
            int processed = 0;
            while (d.cursor < d.pendingBlocks.size() && processed < MAX_BLOCKS_PER_TICK) {
                BlockPos pos = d.pendingBlocks.get(d.cursor++);
                if (!level.getBlockState(pos).isAir()) {
                    level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_SUPPRESS_DROPS);
                }
                processed++;
            }

            if (d.cursor >= d.pendingBlocks.size() && d.ticksElapsed >= 90) {
                it.remove();
            }
        }
    }
}
