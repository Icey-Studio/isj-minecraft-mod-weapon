package com.minhphuc.weapons.content.kny;

import com.minhphuc.weapons.init.ModBlocks;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.FloatTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;

/**
 * QUẢN LÝ HIỂN THỊ THỰC THỂ RẮN BLOCK_DISPLAY CHO ĐÀN BIWA NAKIME & LỬA TRẮNG
 * - Dùng Display.BlockDisplay chính chủ Minecraft 1.21.1 để hiển thị block thật 100%
 *   (độ dày, đổ bóng, ánh sáng thật, không mờ ảo như khí).
 */
public final class NakimeBlockDisplayManager {

    public static class ManagedDisplay {
        public final ServerLevel level;
        public final UUID entityUuid;
        public final Vec3 velocity;
        public int ticksRemaining;

        public ManagedDisplay(ServerLevel level, UUID entityUuid, Vec3 velocity, int ticksRemaining) {
            this.level = level;
            this.entityUuid = entityUuid;
            this.velocity = velocity;
            this.ticksRemaining = ticksRemaining;
        }
    }

    private static final List<ManagedDisplay> ACTIVE = Collections.synchronizedList(new ArrayList<>());

    private NakimeBlockDisplayManager() {}

    public static void spawnDisplay(ServerLevel sl, Vec3 pos, BlockState state,
                                    Vector3f scale, float yawRad, Vec3 velocity, int lifetimeTicks) {
        Display.BlockDisplay disp = EntityType.BLOCK_DISPLAY.create(sl);
        if (disp == null) return;

        Quaternionf rot = new Quaternionf().rotateY(yawRad);
        Vector3f trans = new Vector3f(-scale.x * 0.5f, 0.0f, -scale.z * 0.5f);

        CompoundTag tag = new CompoundTag();
        tag.put("block_state", NbtUtils.writeBlockState(state));

        CompoundTag tr = new CompoundTag();
        ListTag transList = new ListTag();
        transList.add(FloatTag.valueOf(trans.x));
        transList.add(FloatTag.valueOf(trans.y));
        transList.add(FloatTag.valueOf(trans.z));
        tr.put("translation", transList);

        ListTag leftRot = new ListTag();
        leftRot.add(FloatTag.valueOf(rot.x));
        leftRot.add(FloatTag.valueOf(rot.y));
        leftRot.add(FloatTag.valueOf(rot.z));
        leftRot.add(FloatTag.valueOf(rot.w));
        tr.put("left_rotation", leftRot);

        ListTag scaleList = new ListTag();
        scaleList.add(FloatTag.valueOf(scale.x));
        scaleList.add(FloatTag.valueOf(scale.y));
        scaleList.add(FloatTag.valueOf(scale.z));
        tr.put("scale", scaleList);

        ListTag rightRot = new ListTag();
        rightRot.add(FloatTag.valueOf(0.0f));
        rightRot.add(FloatTag.valueOf(0.0f));
        rightRot.add(FloatTag.valueOf(0.0f));
        rightRot.add(FloatTag.valueOf(1.0f));
        tr.put("right_rotation", rightRot);

        tag.put("transformation", tr);
        tag.putInt("interpolation_duration", 4);
        tag.putInt("start_interpolation", 0);
        tag.putFloat("view_range", 1.5F);
        CompoundTag brightness = new CompoundTag();
        brightness.putInt("sky", 15);
        brightness.putInt("block", 15);
        tag.put("brightness", brightness);

        disp.load(tag);
        disp.setPos(pos.x, pos.y, pos.z);
        sl.addFreshEntity(disp);

        ACTIVE.add(new ManagedDisplay(sl, disp.getUUID(), velocity, lifetimeTicks));
    }

    public static void spawnRoomCrush(ServerLevel sl, Vec3 center, Vec3 look) {
        Vec3 right = look.cross(new Vec3(0, 1, 0)).normalize();
        if (right.lengthSqr() < 1e-4) right = new Vec3(1, 0, 0);
        float yaw = (float) Math.atan2(-right.x, right.z);

        BlockState shoji = ModBlocks.SHOJI_WALL.get().defaultBlockState();
        BlockState lantern = ModBlocks.SHOJI_LANTERN_WALL.get().defaultBlockState();

        // 2 Bức tường Shoji rắn lao từ 2 bên kẹp vào tâm
        spawnDisplay(sl, center.add(right.scale(5.5D)), shoji, new Vector3f(4.5f, 4.5f, 0.45f), yaw, right.scale(-0.22D), 32);
        spawnDisplay(sl, center.subtract(right.scale(5.5D)), lantern, new Vector3f(4.5f, 4.5f, 0.45f), yaw, right.scale(0.22D), 32);
    }

    public static void spawnShojiBarrage(ServerLevel sl, Vec3 eye, Vec3 look) {
        float yaw = (float) Math.atan2(-look.x, look.z);
        BlockState shoji = ModBlocks.SHOJI_WALL.get().defaultBlockState();
        BlockState lantern = ModBlocks.SHOJI_LANTERN_WALL.get().defaultBlockState();
        for (int i = 0; i < 4; i++) {
            Vec3 offset = look.scale(2.0D + i * 1.4D).add(0, -0.5 + (i % 2) * 0.6, 0);
            spawnDisplay(sl, eye.add(offset), (i % 2 == 0) ? shoji : lantern,
                    new Vector3f(2.6f, 3.8f, 0.35f), yaw, look.scale(0.85D), 28);
        }
    }

    public static void spawnShojiDome(ServerLevel sl, Vec3 center) {
        BlockState shoji = ModBlocks.SHOJI_WALL.get().defaultBlockState();
        BlockState pillar = ModBlocks.CASTLE_DARK_PILLAR.get().defaultBlockState();
        for (int i = 0; i < 8; i++) {
            double ang = i * (Math.PI * 2.0 / 8.0);
            Vec3 p = center.add(Math.cos(ang) * 4.5D, 0.0D, Math.sin(ang) * 4.5D);
            spawnDisplay(sl, p, (i % 2 == 0) ? shoji : pillar,
                    new Vector3f(2.2f, 4.2f, 0.40f), (float) (-ang + Math.PI * 0.5), Vec3.ZERO, 60);
        }
    }

    public static void spawnCastleCollapse(ServerLevel sl, Vec3 center) {
        BlockState pillar = ModBlocks.CASTLE_DARK_PILLAR.get().defaultBlockState();
        BlockState roof = ModBlocks.CASTLE_ROOF_TILE.get().defaultBlockState();
        BlockState shoji = ModBlocks.SHOJI_LANTERN_WALL.get().defaultBlockState();
        for (int i = 0; i < 6; i++) {
            double a = i * (Math.PI / 3.0);
            Vec3 p = center.add(Math.cos(a) * 6.0D, 16.0D, Math.sin(a) * 6.0D);
            spawnDisplay(sl, p, pillar, new Vector3f(1.4f, 9.0f, 1.4f), (float) a, new Vec3(0, -0.75D, 0), 38);
            spawnDisplay(sl, p.add(0, 2.0D, 0), (i % 2 == 0) ? shoji : roof,
                    new Vector3f(3.5f, 3.8f, 0.5f), (float) a, new Vec3(0, -0.75D, 0), 38);
        }
    }

    public static void spawnFloatingDoors(ServerLevel sl, Vec3 center) {
        BlockState shoji = ModBlocks.SHOJI_WALL.get().defaultBlockState();
        BlockState lantern = ModBlocks.SHOJI_LANTERN_WALL.get().defaultBlockState();
        for (int i = 0; i < 4; i++) {
            double ang = sl.random.nextDouble() * Math.PI * 2.0D;
            double dist = 10.0D + sl.random.nextDouble() * 10.0D;
            Vec3 p = center.add(Math.cos(ang) * dist, 4.0D + sl.random.nextDouble() * 8.0D, Math.sin(ang) * dist);
            spawnDisplay(sl, p, (i % 2 == 0) ? shoji : lantern,
                    new Vector3f(2.2f, 3.6f, 0.25f), (float) ang, new Vec3(0, 0.04D, 0), 50);
        }
    }

    public static void tick(ServerLevel level) {
        if (ACTIVE.isEmpty()) return;
        synchronized (ACTIVE) {
            Iterator<ManagedDisplay> it = ACTIVE.iterator();
            while (it.hasNext()) {
                ManagedDisplay md = it.next();
                if (md.level != level) continue;
                Entity e = level.getEntity(md.entityUuid);
                md.ticksRemaining--;
                if (md.ticksRemaining <= 0 || e == null || !e.isAlive()) {
                    if (e != null) e.discard();
                    it.remove();
                    continue;
                }
                if (md.velocity.lengthSqr() > 1e-6) {
                    e.setPos(e.getX() + md.velocity.x, e.getY() + md.velocity.y, e.getZ() + md.velocity.z);
                }
            }
        }
    }
}
