package com.minhphuc.weapons.content.kny;

import com.minhphuc.weapons.config.SkillVisualConfig;
import com.minhphuc.weapons.data.EntityDataHelper;
import com.minhphuc.weapons.init.ModBlocks;
import com.minhphuc.weapons.init.ModItems;
import com.minhphuc.weapons.network.ClientboundCinematicSkillPacket;
import com.minhphuc.weapons.network.ModMessages;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Random;

/**
 * QUẢN LÝ CHIỀU KHÔNG GIAN VÔ HẠN THÀNH (INFINITY CASTLE - NAKIME)
 * - Sinh thành phố Vô Hạn Thành trải dài vô tận theo lưới ô 32x32 deterministic:
 *   Sảnh Tatami nhiều tầng, cột gỗ sẫm chân viền vàng, phòng lộn ngược, cầu nối & vách Shoji phát sáng.
 * - Vòng lặp rơi vô tận: Rơi xuống dưới Y < -20 tự động dịch chuyển lên tầng trên (Y = 180).
 * - Hỗ trợ nút Khôi Phục Vô Hạn Thành từ Dạ Dày Azathoth.
 */
public final class InfinityCastleManager {

    public static final ResourceKey<Level> INFINITY_CASTLE_KEY = ResourceKey.create(
            Registries.DIMENSION,
            ResourceLocation.fromNamespaceAndPath("weapons", "infinity_castle")
    );

    private static final String TAG_RET_DIM = "InfinityCastleReturnDim";
    private static final String TAG_RET_X = "InfinityCastleReturnX";
    private static final String TAG_RET_Y = "InfinityCastleReturnY";
    private static final String TAG_RET_Z = "InfinityCastleReturnZ";

    private InfinityCastleManager() {}

    public static boolean isInInfinityCastle(Level level) {
        return level != null && level.dimension().equals(INFINITY_CASTLE_KEY);
    }

    public static void playBiwaStrum(ServerLevel level, Vec3 pos, float pitch) {
        level.playSound(null, pos.x, pos.y, pos.z, SoundEvents.NOTE_BLOCK_BASS.value(), SoundSource.PLAYERS, 2.2F, 0.55F * pitch);
        level.playSound(null, pos.x, pos.y, pos.z, SoundEvents.NOTE_BLOCK_GUITAR.value(), SoundSource.PLAYERS, 1.8F, 0.62F * pitch);
        level.playSound(null, pos.x, pos.y, pos.z, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.4F, 0.72F * pitch);
    }

    public static void teleportPlayerToOrFrom(ServerPlayer player, boolean pullNearbyEnemies) {
        if (player == null) return;
        MinecraftServer server = player.getServer();
        if (server == null) return;

        ServerLevel castleLevel = server.getLevel(INFINITY_CASTLE_KEY);
        if (castleLevel == null) {
            player.displayClientMessage(Component.literal("§c⚠ Chiều không gian Vô Hạn Thành chưa sẵn sàng!"), true);
            return;
        }

        if (isInInfinityCastle(player.level())) {
            // Quay về vị trí cũ
            CompoundTag data = EntityDataHelper.getCustomData(player);
            String dimStr = data.getString(TAG_RET_DIM);
            ServerLevel targetDim = server.overworld();
            if (!dimStr.isEmpty()) {
                ResourceLocation rl = ResourceLocation.tryParse(dimStr);
                if (rl != null) {
                    ServerLevel found = server.getLevel(ResourceKey.create(Registries.DIMENSION, rl));
                    if (found != null) targetDim = found;
                }
            }
            double rx = data.contains(TAG_RET_X) ? data.getDouble(TAG_RET_X) : targetDim.getSharedSpawnPos().getX() + 0.5D;
            double ry = data.contains(TAG_RET_Y) ? data.getDouble(TAG_RET_Y) : targetDim.getSharedSpawnPos().getY() + 1.0D;
            double rz = data.contains(TAG_RET_Z) ? data.getDouble(TAG_RET_Z) : targetDim.getSharedSpawnPos().getZ() + 0.5D;

            playBiwaStrum(player.serverLevel(), player.position(), 1.1F);
            player.teleportTo(targetDim, rx, ry, rz, player.getYRot(), player.getXRot());
            playBiwaStrum(targetDim, player.position(), 1.0F);
            player.displayClientMessage(Component.literal("§6§l[ĐÀN BIWA - VÔ HẠN THÀNH] §fĐã mở cửa Shoji quay trở về thế giới cũ!"), true);
            return;
        }

        // Lưu vị trí cũ & dịch chuyển vào Vô Hạn Thành
        CompoundTag data = EntityDataHelper.getCustomData(player);
        data.putString(TAG_RET_DIM, player.level().dimension().location().toString());
        data.putDouble(TAG_RET_X, player.getX());
        data.putDouble(TAG_RET_Y, player.getY());
        data.putDouble(TAG_RET_Z, player.getZ());

        ServerLevel originLevel = player.serverLevel();
        Vec3 originPos = player.position();
        playBiwaStrum(originLevel, originPos, 0.9F);

        ensureCellsAround(castleLevel, 0, 0, false);

        if (pullNearbyEnemies) {
            List<LivingEntity> victims = originLevel.getEntitiesOfClass(LivingEntity.class,
                    player.getBoundingBox().inflate(16.0D),
                    e -> e != player && e.isAlive());
            for (LivingEntity victim : victims) {
                double ox = (originLevel.random.nextDouble() - 0.5D) * 14.0D;
                double oz = (originLevel.random.nextDouble() - 0.5D) * 14.0D;
                if (victim instanceof ServerPlayer spVictim) {
                    CompoundTag vd = EntityDataHelper.getCustomData(spVictim);
                    vd.putString(TAG_RET_DIM, originLevel.dimension().location().toString());
                    vd.putDouble(TAG_RET_X, spVictim.getX());
                    vd.putDouble(TAG_RET_Y, spVictim.getY());
                    vd.putDouble(TAG_RET_Z, spVictim.getZ());
                    spVictim.teleportTo(castleLevel, 0.5D + ox, 80.0D, 0.5D + oz, spVictim.getYRot(), spVictim.getXRot());
                } else {
                    victim.changeDimension(new net.minecraft.world.level.portal.DimensionTransition(
                            castleLevel, new Vec3(0.5D + ox, 80.0D, 0.5D + oz), Vec3.ZERO, victim.getYRot(), victim.getXRot(),
                            net.minecraft.world.level.portal.DimensionTransition.DO_NOTHING));
                }
            }
        }

        player.teleportTo(castleLevel, 0.5D, 65.5D, 0.5D, player.getYRot(), player.getXRot());
        player.fallDistance = 0.0F;
        playBiwaStrum(castleLevel, player.position(), 0.85F);
        player.displayClientMessage(Component.literal("§6§l[ĐÀN BIWA] §eChào mừng đến với §c§lVÔ HẠN THÀNH§e! (Bấm lại Chiêu 10 để quay về)"), true);
    }

    public static void tickDimension(ServerLevel level) {
        if (!isInInfinityCastle(level)) return;
        long now = level.getGameTime();
        if (now % 10L != 0L) return;

        for (ServerPlayer sp : level.players()) {
            int cx = Math.floorDiv(sp.blockPosition().getX(), 32);
            int cz = Math.floorDiv(sp.blockPosition().getZ(), 32);
            ensureCellsAround(level, cx, cz, false);

            // Chủ nhân Đàn Biwa miễn nhiễm sát thương rơi trong Vô Hạn Thành
            if (sp.getMainHandItem().is(ModItems.NAKIME_BIWA.get()) || sp.getOffhandItem().is(ModItems.NAKIME_BIWA.get())) {
                sp.fallDistance = 0.0F;
            }

            // Vòng lặp rơi vô tận cho người chơi (Y < -20 -> lên lại Y = 180)
            if (sp.getY() < -20.0D) {
                sp.teleportTo(sp.getX(), 180.0D, sp.getZ());
                sp.fallDistance = 0.0F;
                playBiwaStrum(level, sp.position(), 1.0F);
                sp.displayClientMessage(Component.literal("§6[Vô Hạn Thành] §7Không gian đảo lộn — dịch chuyển lên tầng trên!"), true);
            }

            // Vòng lặp rơi vô tận cho Mob/Boss gần người chơi
            for (LivingEntity le : level.getEntitiesOfClass(LivingEntity.class, sp.getBoundingBox().inflate(64.0D),
                    e -> !(e instanceof ServerPlayer) && e.isAlive() && e.getY() < -20.0D)) {
                le.teleportTo(le.getX(), 175.0D, le.getZ());
                le.fallDistance = 0.0F;
            }

            // Cửa Shoji 3D bay lơ lửng xoay tròn (GPU zero-lag)
            if (now % 40L == 0L) {
                ModMessages.sendToPlayer(new ClientboundCinematicSkillPacket(
                        SkillVisualConfig.SKILL_NAKIME_SHOJI,
                        sp.getUUID(),
                        sp.position().add(0.0D, 8.0D, 0.0D),
                        new Vec3(0, 1, 0),
                        50,
                        ClientboundCinematicSkillPacket.ACTION_START,
                        -1.0F
                ), sp);
            }
        }
    }

    public static void rebuildCastle(ServerPlayer player) {
        MinecraftServer server = player.getServer();
        if (server == null) return;
        ServerLevel castleLevel = server.getLevel(INFINITY_CASTLE_KEY);
        if (castleLevel == null) return;

        ensureCellsAround(castleLevel, 0, 0, true);
        if (isInInfinityCastle(player.level())) {
            int cx = Math.floorDiv(player.blockPosition().getX(), 32);
            int cz = Math.floorDiv(player.blockPosition().getZ(), 32);
            ensureCellsAround(castleLevel, cx, cz, true);
        }
        playBiwaStrum(player.serverLevel(), player.position(), 0.85F);
        player.displayClientMessage(Component.literal("§6§l[KHÔI PHỤC VÔ HẠN THÀNH] §aĐã tái kiến tạo toàn bộ sảnh Tatami, cột gỗ & vách Shoji!"), true);
    }

    private static void ensureCellsAround(ServerLevel sl, int centerCellX, int centerCellZ, boolean forceRebuild) {
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                int cx = centerCellX + dx;
                int cz = centerCellZ + dz;
                int baseX = cx * 32;
                int baseZ = cz * 32;
                BlockPos marker = new BlockPos(baseX + 2, 64, baseZ + 2);
                if (forceRebuild || !sl.getBlockState(marker).is(ModBlocks.CASTLE_GOLD_TRIM.get())) {
                    buildCell(sl, cx, cz);
                }
            }
        }
    }

    private static void buildCell(ServerLevel sl, int cellX, int cellZ) {
        int bx = cellX * 32;
        int bz = cellZ * 32;
        Random rng = new Random(cellX * 73428767L ^ cellZ * 912931L ^ 0x4E414B49L);

        BlockState tatami = ModBlocks.TATAMI_MAT.get().defaultBlockState();
        BlockState shoji = ModBlocks.SHOJI_WALL.get().defaultBlockState();
        BlockState lantern = ModBlocks.SHOJI_LANTERN_WALL.get().defaultBlockState();
        BlockState pillar = ModBlocks.CASTLE_DARK_PILLAR.get().defaultBlockState();
        BlockState goldTrim = ModBlocks.CASTLE_GOLD_TRIM.get().defaultBlockState();
        BlockState roof = ModBlocks.CASTLE_ROOF_TILE.get().defaultBlockState();

        // 1) Tầng Chính (Y=64) & Tầng Trên (Y=78) & Tầng Sâu (Y=24)
        boolean isOrigin = (cellX == 0 && cellZ == 0);
        int[] floors = isOrigin ? new int[]{24, 64, 78, 92} : new int[]{24, 64, 78 + rng.nextInt(2) * 14};

        for (int fy : floors) {
            // Sàn Tatami (22x22 ở giữa ô 32x32, chừa khoảng không vực thẳm xung quanh & cầu nối)
            for (int x = 5; x <= 26; x++) {
                for (int z = 5; z <= 26; z++) {
                    boolean border = (x == 5 || x == 26 || z == 5 || z == 26);
                    sl.setBlock(new BlockPos(bx + x, fy, bz + z), border ? pillar : tatami, 2);
                }
            }

            // 4 Cột gỗ sẫm có chân viền vàng
            int[] cols = {6, 15, 25};
            for (int cx : cols) {
                for (int cz : cols) {
                    if (cx == 15 && cz == 15) continue;
                    sl.setBlock(new BlockPos(bx + cx, fy, bz + cz), goldTrim, 2);
                    for (int h = 1; h <= 11; h++) {
                        sl.setBlock(new BlockPos(bx + cx, fy + h, bz + cz), (h == 1 || h == 11) ? goldTrim : pillar, 2);
                    }
                }
            }

            // Vách Shoji & Đèn Hổ Phách ở các cạnh (chừa lối đi rộng 6 block ở giữa mỗi cạnh)
            for (int i = 7; i <= 24; i++) {
                if (i >= 13 && i <= 18) continue; // Lối thông sang cầu nối
                for (int h = 1; h <= 5; h++) {
                    BlockState wall = ((i + h) % 3 == 0) ? lantern : shoji;
                    if (rng.nextFloat() < 0.75F || isOrigin) {
                        sl.setBlock(new BlockPos(bx + i, fy + h, bz + 5), wall, 2);
                        sl.setBlock(new BlockPos(bx + i, fy + h, bz + 26), wall, 2);
                    }
                    if (rng.nextFloat() < 0.75F || isOrigin) {
                        sl.setBlock(new BlockPos(bx + 5, fy + h, bz + i), wall, 2);
                        sl.setBlock(new BlockPos(bx + 26, fy + h, bz + i), wall, 2);
                    }
                }
            }
        }

        // 2) Cầu gỗ nối liền sang 4 hướng (0..31) ở Y=64 và Y=24
        for (int fy : new int[]{24, 64}) {
            for (int i = 0; i < 32; i++) {
                for (int w = 14; w <= 17; w++) {
                    sl.setBlock(new BlockPos(bx + i, fy, bz + w), (w == 14 || w == 17) ? pillar : tatami, 2);
                    sl.setBlock(new BlockPos(bx + w, fy, bz + i), (w == 14 || w == 17) ? pillar : tatami, 2);
                }
            }
        }

        // 3) Phòng lộn ngược treo trên cao (Y=118..126) với mái ngói úp ngược
        int roofY = 122;
        for (int x = 8; x <= 23; x++) {
            for (int z = 8; z <= 23; z++) {
                sl.setBlock(new BlockPos(bx + x, roofY, bz + z), roof, 2);
                if (x == 8 || x == 23 || z == 8 || z == 23) {
                    sl.setBlock(new BlockPos(bx + x, roofY - 1, bz + z), lantern, 2);
                    sl.setBlock(new BlockPos(bx + x, roofY - 2, bz + z), shoji, 2);
                }
            }
        }

        // Marker nhận diện ô đã dựng ở (baseX+2, 64, baseZ+2)
        sl.setBlock(new BlockPos(bx + 2, 64, bz + 2), goldTrim, 2);
    }
}
