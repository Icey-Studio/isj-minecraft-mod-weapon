package com.minhphuc.weapons.client;

import net.minecraft.world.phys.Vec3;

/**
 * Điều phối Cinematic Du Hành Vũ Trụ qua Cột Plasma 3D 4 chặng:
 * 1) Xuyên tầng mây rời Trái Đất 3D -> 2) Bay qua các hành tinh đa sắc ->
 * 3) Bay qua 12 Vũ Trụ & Dải Ngân Hà -> 4) Đáp xuống chiều không gian mới.
 */
public final class ClientDbsTravelHandler {

    public record Pose(Vec3 position, float yaw, float pitch) {
    }

    private static final long DURATION_MS = 3800L;
    private static long startMs = 0L;
    private static boolean zenoStyle = false;
    private static Vec3 startPos = Vec3.ZERO;

    private ClientDbsTravelHandler() {
    }

    public static void start(boolean isZenoStyle, Vec3 origin) {
        startMs = System.currentTimeMillis();
        zenoStyle = isZenoStyle;
        startPos = origin != null ? origin : Vec3.ZERO;
    }

    public static boolean isActive() {
        if (startMs == 0L) return false;
        if (System.currentTimeMillis() - startMs > DURATION_MS) {
            startMs = 0L;
            return false;
        }
        return true;
    }

    public static boolean isZenoStyle() {
        return zenoStyle;
    }

    public static float getProgress() {
        if (!isActive()) return 0.0F;
        return Math.clamp((System.currentTimeMillis() - startMs) / (float) DURATION_MS, 0.0F, 1.0F);
    }

    public static Vec3 getOrigin() {
        return startPos;
    }

    public static Pose getCameraPose() {
        if (!isActive()) return null;
        float p = getProgress();
        var mc = net.minecraft.client.Minecraft.getInstance();
        Vec3 target = mc.player != null ? mc.player.position().add(0.0D, 1.0D, 0.0D) : startPos.add(0.0D, p * 120.0D, 0.0D);

        // Camera lùi sau lưng ~6.2m và cao hơn ~1.5m rồi ngắm thẳng vào nhân vật đang bay vút lên giữa Cột Plasma
        double orbitRad = Math.toRadians(20.0D + p * 160.0D);
        double dist = 6.2D + Math.sin(p * Math.PI) * 2.0D;
        double camX = target.x - Math.sin(orbitRad) * dist;
        double camZ = target.z + Math.cos(orbitRad) * dist;
        double camY = target.y + 1.4D + Math.sin(p * Math.PI) * 0.8D;

        double dx = target.x - camX;
        double dy = target.y - camY;
        double dz = target.z - camZ;
        double horiz = Math.hypot(dx, dz);
        float yaw = (float) (Math.toDegrees(Math.atan2(-dx, dz)));
        float pitch = (float) (-Math.toDegrees(Math.atan2(dy, horiz)));
        return new Pose(new Vec3(camX, camY, camZ), yaw, pitch);
    }

    public static void stop() {
        startMs = 0L;
    }
}
