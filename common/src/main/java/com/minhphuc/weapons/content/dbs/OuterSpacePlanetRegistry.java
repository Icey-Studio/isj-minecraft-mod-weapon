package com.minhphuc.weapons.content.dbs;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Quản lý 36 Hành Tinh Khí ở tọa độ thế giới thực trong Vũ Trụ Vô Tận (weapons:outer_space):
 * - Có thể bay lại gần và bay xuyên thẳng vào bên trong khí quyển của chúng.
 * - Khi người chơi dùng skill trong Vũ Trụ hướng về hành tinh khí (trừ Trái Đất), có thể phá hủy hành tinh đó!
 */
public final class OuterSpacePlanetRegistry {

    public static final int PLANET_COUNT = 36;
    private static final long RESPAWN_MS = 300_000L; // 5 phút tự hình thành lại hành tinh mới
    private static final Map<Integer, Long> DESTROYED_AT_MS = new ConcurrentHashMap<>();

    public static final int[][] PALETTE = {
            {195, 38, 30},   // Đỏ Sao Thổ khổng lồ
            {215, 175, 45},  // Vàng kim có vành đai
            {45, 175, 225},  // Xanh lam đại dương
            {65, 210, 95},   // Xanh lục Namek
            {155, 80, 220},  // Tím tinh vân
            {230, 120, 55}   // Cam khí quyển
    };

    private OuterSpacePlanetRegistry() {
    }

    public static Vec3 getPlanetWorldPos(int index, float time) {
        float baseAng = (float) (index * (Math.PI * 2.0 / PLANET_COUNT));
        float driftAng = baseAng + time * (0.00018F * ((index % 2 == 0) ? 1.0F : -0.75F)) + Mth.sin(time * 0.0008F + index) * 0.14F;
        float dist = 115.0F + (index % 6) * 58.0F + Mth.cos(time * 0.0012F + index * 1.7F) * 16.0F;
        float px = Mth.cos(driftAng) * dist;
        float pz = 40.0F + Mth.sin(driftAng) * dist;
        float py = 120.0F + ((index % 7) - 3) * 38.0F + Mth.sin(time * 0.0015F + index * 2.3F) * 18.0F;
        return new Vec3(px, py, pz);
    }

    public static float getPlanetRadius(int index) {
        return 14.0F + (index % 4) * 5.5F;
    }

    public static boolean hasRing(int index) {
        return index % 3 == 0;
    }

    public static boolean isDestroyed(int index) {
        Long ts = DESTROYED_AT_MS.get(index);
        if (ts == null) return false;
        if (System.currentTimeMillis() - ts > RESPAWN_MS) {
            DESTROYED_AT_MS.remove(index);
            return false;
        }
        return true;
    }

    /**
     * Gọi khi người chơi thi triển kỹ năng trong Vũ Trụ Vô Tận:
     * Nếu tia chiêu thức hướng trúng hoặc chạm vào Hành Tinh Khí (không phải Trái Đất) -> nổ tung phá hủy!
     */
    public static void onPlayerSkillCast(ServerPlayer sp) {
        if (sp == null || !(sp.level() instanceof ServerLevel sl)) return;
        if (!DragonBallDimensionManager.isOuterSpace(sl)) return;

        float time = sl.getGameTime();
        Vec3 eye = sp.getEyePosition(1.0F);
        Vec3 look = sp.getViewVector(1.0F).normalize();

        int hitIdx = -1;
        double bestDist = Double.MAX_VALUE;

        for (int i = 0; i < PLANET_COUNT; i++) {
            if (isDestroyed(i)) continue;
            Vec3 center = getPlanetWorldPos(i, time);
            double radius = getPlanetRadius(i);

            // Bỏ qua nếu vô tình trùng vùng Trái Đất
            if (center.distanceToSqr(DragonBallDimensionManager.EARTH_SPACE_X,
                    DragonBallDimensionManager.EARTH_SPACE_Y,
                    DragonBallDimensionManager.EARTH_SPACE_Z) < 1600.0D) {
                continue;
            }

            Vec3 toCenter = center.subtract(eye);
            double proj = toCenter.dot(look);
            double distToPlayer = toCenter.length();

            // Trong tầm gần 55m hoặc tia nhìn cắt qua quả cầu hành tinh (trong tầm 360m)
            boolean hit = distToPlayer <= radius + 36.0D;
            if (!hit && proj > 0.0D && proj <= 360.0D) {
                Vec3 closest = eye.add(look.scale(proj));
                if (closest.distanceToSqr(center) <= (radius + 6.0D) * (radius + 6.0D)) {
                    hit = true;
                }
            }

            if (hit && distToPlayer < bestDist) {
                bestDist = distToPlayer;
                hitIdx = i;
            }
        }

        if (hitIdx >= 0) {
            DESTROYED_AT_MS.put(hitIdx, System.currentTimeMillis());
            Vec3 pPos = getPlanetWorldPos(hitIdx, time);
            sl.sendParticles(ParticleTypes.EXPLOSION_EMITTER, pPos.x, pPos.y, pPos.z, 12, 6.0, 6.0, 6.0, 0.1);
            sl.sendParticles(ParticleTypes.END_ROD, pPos.x, pPos.y, pPos.z, 80, 10.0, 10.0, 10.0, 0.25);
            sl.playSound(null, sp.getX(), sp.getY(), sp.getZ(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 2.0F, 0.65F);
            sp.displayClientMessage(Component.literal("§6§l[Vũ Trụ Vô Tận] §eĐòn đánh của bạn đã thổi bay một Hành Tinh Khí!"), true);
        }
    }
}
