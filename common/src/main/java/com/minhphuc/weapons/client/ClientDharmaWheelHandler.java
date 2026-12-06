package com.minhphuc.weapons.client;

import com.minhphuc.weapons.content.divine.DharmaWheelManager.DamageCategory;
import net.minecraft.client.Minecraft;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Lưu trữ trạng thái hiển thị & animation xoay 45 độ mượt mà cho Vòng Bát Chánh ở phía Client.
 */
public class ClientDharmaWheelHandler {

    public static class ClientWheelState {
        public boolean active = false;
        public boolean infiniteUnlocked = false;
        public int totalRotations = 0;
        public int entityCount = 0;
        public int skillCount = 0;
        public long spinStartTimeMs = 0L;
        public float spinFromDeg = 0.0F;
        public float spinTargetDeg = 0.0F;
        public final List<DamageCategory> categories = new ArrayList<>();
        public final List<Integer> stages = new ArrayList<>();
    }

    private static final Map<UUID, ClientWheelState> CLIENT_STATES = new ConcurrentHashMap<>();
    private static final long SPIN_ANIM_DURATION_MS = 420L;

    public static void updateState(UUID uuid, boolean active, boolean infiniteUnlocked, int totalRotations,
                                   int entityCount, int skillCount,
                                   List<DamageCategory> categories, List<Integer> stages) {
        ClientWheelState state = CLIENT_STATES.computeIfAbsent(uuid, k -> new ClientWheelState());
        boolean newlySpun = active && totalRotations > state.totalRotations;
        float currentDeg = getCurrentRotationDeg(state);

        state.active = active;
        state.infiniteUnlocked = infiniteUnlocked;
        state.totalRotations = totalRotations;
        state.entityCount = entityCount;
        state.skillCount = skillCount;
        state.categories.clear();
        state.categories.addAll(categories);
        state.stages.clear();
        state.stages.addAll(stages);

        if (newlySpun) {
            state.spinFromDeg = currentDeg;
            state.spinTargetDeg = totalRotations * 45.0F;
            state.spinStartTimeMs = System.currentTimeMillis();
        } else if (!active) {
            state.spinFromDeg = 0.0F;
            state.spinTargetDeg = 0.0F;
        } else {
            state.spinTargetDeg = totalRotations * 45.0F;
            if (state.spinStartTimeMs == 0L) {
                state.spinFromDeg = state.spinTargetDeg;
            }
        }
    }

    public static ClientWheelState getState(UUID uuid) {
        return CLIENT_STATES.get(uuid);
    }

    public static ClientWheelState getLocalPlayerState() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return null;
        return CLIENT_STATES.get(mc.player.getUUID());
    }

    public static boolean isSpinning(ClientWheelState state) {
        if (state == null || !state.active) return false;
        return (System.currentTimeMillis() - state.spinStartTimeMs) < SPIN_ANIM_DURATION_MS;
    }

    /**
     * Tính góc xoay hiện tại (độ) với đường cong easeOutBack tạo cảm giác khấc bánh xe vào khớp.
     */
    public static float getCurrentRotationDeg(ClientWheelState state) {
        if (state == null) return 0.0F;
        long elapsed = System.currentTimeMillis() - state.spinStartTimeMs;
        if (elapsed >= SPIN_ANIM_DURATION_MS || state.spinStartTimeMs == 0L) {
            return state.spinTargetDeg;
        }
        float t = Math.clamp((float) elapsed / (float) SPIN_ANIM_DURATION_MS, 0.0F, 1.0F);
        // easeOutBack
        float c1 = 1.70158F;
        float c3 = c1 + 1.0F;
        float eased = 1.0F + c3 * (float) Math.pow(t - 1.0F, 3) + c1 * (float) Math.pow(t - 1.0F, 2);
        return state.spinFromDeg + (state.spinTargetDeg - state.spinFromDeg) * eased;
    }

    public static void clearAll() {
        CLIENT_STATES.clear();
    }
}
