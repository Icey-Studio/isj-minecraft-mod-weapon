package com.minhphuc.weapons.client;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Quản lý hiệu ứng Xóa Sổ (sọc dọc ~0.7s), Cinematic 3D đa cảnh Hủy Diệt Vũ Trụ (Zeno/Người chơi)
 * và Cinematic Cột Plasma 3D khi Zeno rời đi xuyên qua Trái Đất vào vũ trụ.
 */
public final class ClientZenoHandler {

    public record Pose(Vec3 position, float yaw, float pitch) {
    }

    public record PlasmaLanding(Vec3 pos, long startMs) {
    }

    private static final long ENTITY_ERASE_DURATION_MS = 720L;
    private static final long PLAYER_ERASE_DURATION_MS = 950L;
    private static final long UNIVERSE_CINEMATIC_DURATION_MS = 6500L;
    private static final long DEPARTURE_CINEMATIC_DURATION_MS = 2800L;
    private static final long PLASMA_LANDING_DURATION_MS = 1800L;
    private static final long UI_AFTERIMAGE_DURATION_MS = 480L;
    private static final long UI_ACTIVATE_DURATION_MS = 850L;

    private static final Map<Integer, Long> ERASING_ENTITIES = new ConcurrentHashMap<>();
    private static final List<PlasmaLanding> PLASMA_LANDINGS = new ArrayList<>();
    private static final List<PlasmaLanding> UI_AFTERIMAGES = new ArrayList<>();
    private static long uiActivateStartMs = 0L;
    private static Vec3 uiActivateOrigin = Vec3.ZERO;
    private static long playerEraseStartMs = 0L;
    private static long universeCinematicStartMs = 0L;
    private static int universeCasterEntityId = -1;
    private static Vec3 universeOrigin = Vec3.ZERO;

    private static long departureStartMs = 0L;
    private static Vec3 departureOrigin = Vec3.ZERO;

    private ClientZenoHandler() {
    }

    public static void startEntityErase(int entityId) {
        ERASING_ENTITIES.put(entityId, System.currentTimeMillis());
    }

    public static void startPlayerErase() {
        playerEraseStartMs = System.currentTimeMillis();
    }

    public static void startUniverseCinematic(int casterEntityId, Vec3 origin) {
        universeCinematicStartMs = System.currentTimeMillis();
        universeCasterEntityId = casterEntityId;
        universeOrigin = origin != null ? origin : Vec3.ZERO;
    }

    public static void startDepartureCinematic(Vec3 origin) {
        departureStartMs = System.currentTimeMillis();
        departureOrigin = origin != null ? origin : Vec3.ZERO;
    }

    public static void addPlasmaLanding(Vec3 pos) {
        if (pos == null) return;
        synchronized (PLASMA_LANDINGS) {
            PLASMA_LANDINGS.add(new PlasmaLanding(pos, System.currentTimeMillis()));
        }
    }

    public static List<PlasmaLanding> getActivePlasmaLandings() {
        long now = System.currentTimeMillis();
        synchronized (PLASMA_LANDINGS) {
            PLASMA_LANDINGS.removeIf(p -> now - p.startMs() > PLASMA_LANDING_DURATION_MS);
            return new ArrayList<>(PLASMA_LANDINGS);
        }
    }

    public static float getPlasmaLandingProgress(PlasmaLanding landing) {
        return Math.clamp((System.currentTimeMillis() - landing.startMs()) / (float) PLASMA_LANDING_DURATION_MS, 0.0F, 1.0F);
    }

    public static void addUiAfterimage(Vec3 pos) {
        if (pos == null) return;
        synchronized (UI_AFTERIMAGES) {
            UI_AFTERIMAGES.add(new PlasmaLanding(pos, System.currentTimeMillis()));
        }
    }

    public static List<PlasmaLanding> getActiveUiAfterimages() {
        long now = System.currentTimeMillis();
        synchronized (UI_AFTERIMAGES) {
            UI_AFTERIMAGES.removeIf(p -> now - p.startMs() > UI_AFTERIMAGE_DURATION_MS);
            return new ArrayList<>(UI_AFTERIMAGES);
        }
    }

    public static float getUiAfterimageProgress(PlasmaLanding p) {
        return Math.clamp((System.currentTimeMillis() - p.startMs()) / (float) UI_AFTERIMAGE_DURATION_MS, 0.0F, 1.0F);
    }

    public static void startUiActivateShockwave(Vec3 pos) {
        uiActivateStartMs = System.currentTimeMillis();
        uiActivateOrigin = pos != null ? pos : Vec3.ZERO;
    }

    public static float getUiActivateProgress() {
        if (uiActivateStartMs <= 0L) return -1.0F;
        long elapsed = System.currentTimeMillis() - uiActivateStartMs;
        if (elapsed > UI_ACTIVATE_DURATION_MS) {
            uiActivateStartMs = 0L;
            return -1.0F;
        }
        return Math.clamp(elapsed / (float) UI_ACTIVATE_DURATION_MS, 0.0F, 1.0F);
    }

    public static Vec3 getUiActivateOrigin() {
        return uiActivateOrigin;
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

    public static Vec3 getLiveCasterCenter(float partialTicks) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null && universeCasterEntityId != -1) {
            Entity e = mc.level.getEntity(universeCasterEntityId);
            if (e != null) {
                return e.getPosition(partialTicks).add(0.0D, e.getBbHeight() * 0.55D, 0.0D);
            }
        }
        return universeOrigin.add(0.0D, 1.0D, 0.0D);
    }

    public static Vec3 getUniverseOrigin() {
        return universeOrigin;
    }

    public static boolean isDepartureActive() {
        if (departureStartMs == 0L) return false;
        long elapsed = System.currentTimeMillis() - departureStartMs;
        if (elapsed > DEPARTURE_CINEMATIC_DURATION_MS) {
            departureStartMs = 0L;
            return false;
        }
        return true;
    }

    public static boolean isDepartureSpacePhase() {
        if (!isDepartureActive()) return false;
        float sec = (System.currentTimeMillis() - departureStartMs) / 1000.0F;
        return sec >= 1.35F;
    }

    public static float getDepartureProgress() {
        if (!isDepartureActive()) return 0.0F;
        return Math.min(1.0F, (System.currentTimeMillis() - departureStartMs) / (float) DEPARTURE_CINEMATIC_DURATION_MS);
    }

    public static Vec3 getDepartureOrigin() {
        return departureOrigin;
    }

    public static Pose getCameraPose(float partialTicks) {
        if (isUniverseCinematicActive()) {
            float sec = getUniverseElapsedSec();
            if (sec < 3.5F) {
                // Cảnh 1 & 2: Camera đặt phía trước nhìn chính diện Zeno / Người chơi ở trung tâm bay lên giang 2 tay phát sáng
                Vec3 center = getLiveCasterCenter(partialTicks);
                float t = sec / 3.5F;
                double angle = -0.35D + t * 0.85D;
                double dist = 4.2D + t * 4.5D;
                Vec3 camPos = center.add(Math.sin(angle) * dist, -0.2D + t * 1.2D, Math.cos(angle) * dist);
                return lookAt(camPos, center);
            }
            if (sec <= 6.2F) {
                // Cảnh 3: Góc máy ISS ngoài quỹ đạo nhìn ngang vào Trái Đất 3D siêu thực giữa nền vũ trụ đen
                float t = (sec - 3.5F) / 2.7F;
                Vec3 camPos = universeOrigin.add(0.0D, 235.0D + t * 15.0D, -260.0D - t * 35.0D);
                Vec3 earthHorizonTarget = universeOrigin.add(0.0D, 45.0D, 140.0D);
                return lookAt(camPos, earthHorizonTarget);
            }
        }

        if (isDepartureActive()) {
            float sec = (System.currentTimeMillis() - departureStartMs) / 1000.0F;
            if (sec < 1.35F) {
                float t = sec / 1.35F;
                Vec3 camPos = departureOrigin.add(5.5D, 1.8D + t * 4.0D, 6.5D);
                return lookAt(camPos, departureOrigin.add(0.0D, 3.0D + t * 10.0D, 0.0D));
            } else {
                float t = (sec - 1.35F) / 1.45F;
                Vec3 camPos = departureOrigin.add(40.0D, 235.0D + t * 25.0D, -250.0D);
                Vec3 target = departureOrigin.add(0.0D, 65.0D + t * 40.0D, 120.0D);
                return lookAt(camPos, target);
            }
        }

        return null;
    }

    private static Pose lookAt(Vec3 from, Vec3 to) {
        Vec3 diff = to.subtract(from);
        double horiz = Math.sqrt(diff.x * diff.x + diff.z * diff.z);
        float yaw = (float) Math.toDegrees(Math.atan2(-diff.x, diff.z));
        float pitch = (float) Math.toDegrees(-Math.atan2(diff.y, horiz));
        return new Pose(from, yaw, pitch);
    }

    public static void clearAll() {
        ERASING_ENTITIES.clear();
        synchronized (PLASMA_LANDINGS) {
            PLASMA_LANDINGS.clear();
        }
        playerEraseStartMs = 0L;
        universeCinematicStartMs = 0L;
        departureStartMs = 0L;
    }
}
