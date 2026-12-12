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

        // Góc máy thứ 3 quay quanh nhân vật đang bay vút lên giữa Cột Plasma 3D xuyên mây & vũ trụ
        float camYaw = 25.0F + p * 155.0F;
        double rad = Math.toRadians(camYaw);
        double dist = 5.8D + Math.sin(p * Math.PI) * 2.2D;
        double camX = target.x - Math.sin(rad) * dist;
        double camZ = target.z + Math.cos(rad) * dist;
        double camY = target.y - 1.2D + p * 1.8D;
        return new Pose(new Vec3(camX, camY, camZ), camYaw, -18.0F - p * 12.0F);
    }

    public static void stop() {
        startMs = 0L;
    }
}
