package com.minhphuc.weapons.client;

import net.minecraft.world.phys.Vec3;

import java.util.Iterator;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Quản lý trạng thái hiệu ứng Xóa Sổ (sọc dọc nhanh ~0.5s) và Cinematic 3D đa cảnh Hủy Diệt Vũ Trụ của Zeno / Người chơi.
 */
public final class ClientZenoHandler {

    public record Pose(Vec3 position, float yaw, float pitch) {
    }

    private static final long ENTITY_ERASE_DURATION_MS = 550L;
    private static final long PLAYER_ERASE_DURATION_MS = 900L;
    private static final long UNIVERSE_CINEMATIC_DURATION_MS = 6500L;

    private static final Map<Integer, Long> ERASING_ENTITIES = new ConcurrentHashMap<>();
    private static long playerEraseStartMs = 0L;
    private static long universeCinematicStartMs = 0L;
    private static Vec3 universeOrigin = Vec3.ZERO;

    private ClientZenoHandler() {
    }

    public static void startEntityErase(int entityId) {
        ERASING_ENTITIES.put(entityId, System.currentTimeMillis());
    }

    public static void startPlayerErase() {
        playerEraseStartMs = System.currentTimeMillis();
    }

    public static void startUniverseCinematic(Vec3 origin) {
        universeCinematicStartMs = System.currentTimeMillis();
        universeOrigin = origin != null ? origin : Vec3.ZERO;
    }

    public static Map<Integer, Long> getErasingEntities() {
        long now = System.currentTimeMillis();
        Iterator<Map.Entry<Integer, Long>> it = ERASING_ENTITIES.entrySet().iterator();
        while (it.hasNext()) {
            if (now - it.next().getValue() > ENTITY_ERASE_DURATION_MS) {
                it.remove();
            }
        }
        return ERASING_ENTITIES;
    }

    public static float getEntityEraseProgress(int entityId) {
        Long start = ERASING_ENTITIES.get(entityId);
        if (start == null) return -1.0F;
        long elapsed = System.currentTimeMillis() - start;
        if (elapsed > ENTITY_ERASE_DURATION_MS) {
            ERASING_ENTITIES.remove(entityId);
            return -1.0F;
        }
        return (float) elapsed / (float) ENTITY_ERASE_DURATION_MS;
    }

    public static float getPlayerEraseFlashAlpha() {
        if (playerEraseStartMs == 0L) return 0.0F;
        long elapsed = System.currentTimeMillis() - playerEraseStartMs;
        if (elapsed > PLAYER_ERASE_DURATION_MS) {
            playerEraseStartMs = 0L;
            return 0.0F;
        }
        float t = (float) elapsed / (float) PLAYER_ERASE_DURATION_MS;
        return Math.min(1.0F, t * 1.5F);
    }

    public static boolean isUniverseCinematicActive() {
        if (universeCinematicStartMs == 0L) return false;
        long elapsed = System.currentTimeMillis() - universeCinematicStartMs;
        if (elapsed > UNIVERSE_CINEMATIC_DURATION_MS) {
            universeCinematicStartMs = 0L;
            return false;
        }
        return true;
    }

    public static boolean isOrbitalPhase() {
        if (!isUniverseCinematicActive()) return false;
        float sec = getUniverseElapsedSec();
        return sec >= 3.5F && sec <= 6.2F;
    }

    public static float getOrbitalProgress() {
        float sec = getUniverseElapsedSec();
        if (sec < 3.5F) return 0.0F;
        return Math.min(1.0F, (sec - 3.5F) / 2.5F);
    }

    public static float getUniverseElapsedSec() {
        if (!isUniverseCinematicActive()) return -1.0F;
        return (System.currentTimeMillis() - universeCinematicStartMs) / 1000.0F;
    }

    public static Vec3 getUniverseOrigin() {
        return universeOrigin;
    }

    public static Pose getCameraPose() {
        if (!isUniverseCinematicActive()) return null;
        float sec = getUniverseElapsedSec();
        if (sec < 3.5F) {
            // Cảnh 1 & 2: Camera lùi & xoay nhẹ nhìn Zeno / Người chơi bay lên, giang hai tay phát sáng rồi cầu sáng lan rộng
            float t = sec / 3.5F;
            double angle = t * 0.65D;
            double dist = 4.8D + t * 8.5D;
            Vec3 camPos = universeOrigin.add(Math.sin(angle) * dist, 1.5D + t * 5.0D, Math.cos(angle) * dist);
            float yaw = (float) Math.toDegrees(Math.atan2(universeOrigin.x - camPos.x, -(universeOrigin.z - camPos.z)));
            return new Pose(camPos, yaw, 8.0F + t * 14.0F);
        }
        if (sec <= 6.2F) {
            // Cảnh 3: Đổi góc máy lên quỹ đạo không gian nhìn thẳng xuống Trái Đất 3D siêu thực đang bị Xóa Sổ từ tâm
            float t = (sec - 3.5F) / 2.7F;
            Vec3 orbitCam = universeOrigin.add(0.0D, 255.0D + t * 30.0D, 155.0D + t * 25.0D);
            return new Pose(orbitCam, 180.0F, 48.0F);
        }
        return null;
    }

    public static void clearAll() {
        ERASING_ENTITIES.clear();
        playerEraseStartMs = 0L;
        universeCinematicStartMs = 0L;
    }
}
