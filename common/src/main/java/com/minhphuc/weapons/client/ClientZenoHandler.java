package com.minhphuc.weapons.client;

import net.minecraft.world.phys.Vec3;

import java.util.Iterator;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Quản lý trạng thái hiệu ứng Xóa Sổ (sọc dọc) và Cinematic Đổi Góc Máy Hủy Diệt Vũ Trụ của Zeno ở Client.
 */
public final class ClientZenoHandler {

    public record Pose(Vec3 position, float yaw, float pitch) {
    }

    private static final long ENTITY_ERASE_DURATION_MS = 1250L;
    private static final long PLAYER_ERASE_DURATION_MS = 1100L;
    private static final long UNIVERSE_CINEMATIC_DURATION_MS = 5800L;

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
        return Math.min(1.0F, t * 1.4F);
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
        long elapsed = System.currentTimeMillis() - universeCinematicStartMs;
        return elapsed >= 2100L && elapsed <= 5000L;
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
        if (sec < 2.1F) {
            // Pha 1: Lùi camera nhìn Zeno giơ 2 tay phát sáng bay lên
            float t = sec / 2.1F;
            Vec3 camPos = universeOrigin.add(0.0D, 1.8D + t * 4.5D, 5.5D + t * 6.0D);
            return new Pose(camPos, 180.0F, 12.0F + t * 10.0F);
        }
        if (sec <= 5.0F) {
            // Pha 2: Đổi góc máy lên quỹ đạo không gian nhìn Trái Đất & Vũ Trụ bị ánh sáng xóa sổ
            float t = (sec - 2.1F) / 2.9F;
            Vec3 orbitCam = universeOrigin.add(0.0D, 95.0D + t * 25.0D, 42.0D + t * 18.0D);
            return new Pose(orbitCam, 180.0F, 28.0F);
        }
        return null;
    }

    public static void clearAll() {
        ERASING_ENTITIES.clear();
        playerEraseStartMs = 0L;
        universeCinematicStartMs = 0L;
    }
}
