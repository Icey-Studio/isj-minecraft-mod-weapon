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
        boolean isOrigin = (cellX == 0 && cellZ == 0);

        if (isOrigin) {
            // Sảnh Chính tại (0, 64, 0) + 4 Tháp Góc Cao Tầng bao quanh tạo hẻm vực tráng lệ
            buildTower(sl, bx + 2, bz + 2, 11, 11, 16, 12, 8, rng, true);
            buildTower(sl, bx + 19, bz + 2, 11, 11, 24, 11, 8, rng, true);
            buildTower(sl, bx + 2, bz + 19, 11, 11, 20, 12, 8, rng, true);
            buildTower(sl, bx + 19, bz + 19, 11, 11, 28, 10, 8, rng, true);
            // Sảnh mở trung tâm (Y=64) nối 4 tháp
            buildCentralPlaza(sl, bx + 8, bz + 8, 16, 16, 64);
        } else {
            // 2-3 Quần Thể Tháp Dày Đặc Đa Độ Cao (từ Y=12 đến Y=140)
            int w1 = 10 + rng.nextInt(4);
            int d1 = 10 + rng.nextInt(4);
            int y1 = 14 + rng.nextInt(3) * 8;
            int stories1 = 7 + rng.nextInt(4);
            buildTower(sl, bx + 2, bz + 2, w1, d1, y1, stories1, 8, rng, false);

            int w2 = 9 + rng.nextInt(4);
            int d2 = 9 + rng.nextInt(4);
            int y2 = 22 + rng.nextInt(4) * 8;
            int stories2 = 6 + rng.nextInt(4);
            buildTower(sl, bx + 18, bz + 17, w2, d2, y2, stories2, 8, rng, false);

            if (rng.nextBoolean()) {
                int y3 = 48 + rng.nextInt(4) * 8;
                buildTower(sl, bx + 18, bz + 3, 10, 9, y3, 5 + rng.nextInt(3), 8, rng, false);
            } else {
                int y4 = 36 + rng.nextInt(4) * 8;
                buildTower(sl, bx + 3, bz + 18, 9, 10, y4, 5 + rng.nextInt(3), 8, rng, false);
            }
        }

        // Cầu gỗ có lan can & đèn lồng bắc ngang ở nhiều độ cao (Y=32, 64, 96)
        buildBridge(sl, bx, bz, 32, rng);
        buildBridge(sl, bx, bz, 64, rng);
        buildBridge(sl, bx, bz, 96, rng);

        // Phòng lộn ngược treo trên cao (Y=128..142) với mái ngói úp ngược & đèn Shoji
        buildUpsideDownRoom(sl, bx + 9 + rng.nextInt(6), bz + 9 + rng.nextInt(6), 11, 11, 134);

        // Marker nhận diện ô đã dựng
        sl.setBlock(new BlockPos(bx + 2, 64, bz + 2), ModBlocks.CASTLE_GOLD_TRIM.get().defaultBlockState(), 2);
    }

    private static void buildCentralPlaza(ServerLevel sl, int sx, int sz, int w, int d, int fy) {
        BlockState tatami = ModBlocks.TATAMI_MAT.get().defaultBlockState();
        BlockState pillar = ModBlocks.CASTLE_DARK_PILLAR.get().defaultBlockState();
        BlockState goldTrim = ModBlocks.CASTLE_GOLD_TRIM.get().defaultBlockState();
        BlockState fence = Blocks.DARK_OAK_FENCE.defaultBlockState();
        BlockState lantern = Blocks.LANTERN.defaultBlockState();

        for (int x = 0; x < w; x++) {
            for (int z = 0; z < d; z++) {
                boolean border = (x == 0 || x == w - 1 || z == 0 || z == d - 1);
                sl.setBlock(new BlockPos(sx + x, fy, sz + z), border ? pillar : tatami, 2);
                if (border && (x + z) % 2 == 0) {
                    sl.setBlock(new BlockPos(sx + x, fy + 1, sz + z), fence, 2);
                }
            }
        }
        int[][] corners = {{1, 1}, {w - 2, 1}, {1, d - 2}, {w - 2, d - 2}};
        for (int[] c : corners) {
            sl.setBlock(new BlockPos(sx + c[0], fy, sz + c[1]), goldTrim, 2);
            sl.setBlock(new BlockPos(sx + c[0], fy + 1, sz + c[1]), pillar, 2);
            sl.setBlock(new BlockPos(sx + c[0], fy + 2, sz + c[1]), pillar, 2);
            sl.setBlock(new BlockPos(sx + c[0], fy + 3, sz + c[1]), lantern, 2);
        }
    }

    private static void buildTower(ServerLevel sl, int sx, int sz, int w, int d, int startY, int stories, int storyH, Random rng, boolean forceLit) {
        BlockState tatami = ModBlocks.TATAMI_MAT.get().defaultBlockState();
        BlockState shoji = ModBlocks.SHOJI_WALL.get().defaultBlockState();
        BlockState lanternWall = ModBlocks.SHOJI_LANTERN_WALL.get().defaultBlockState();
        BlockState pillar = ModBlocks.CASTLE_DARK_PILLAR.get().defaultBlockState();
        BlockState goldTrim = ModBlocks.CASTLE_GOLD_TRIM.get().defaultBlockState();
        BlockState roof = ModBlocks.CASTLE_ROOF_TILE.get().defaultBlockState();
        BlockState fence = Blocks.DARK_OAK_FENCE.defaultBlockState();

        for (int s = 0; s < stories; s++) {
            int fy = startY + s * storyH;
            if (fy + storyH > 155) break;

            // Sàn Tatami & Dầm viền gỗ sẫm
            for (int x = 0; x < w; x++) {
                for (int z = 0; z < d; z++) {
                    boolean border = (x == 0 || x == w - 1 || z == 0 || z == d - 1);
                    sl.setBlock(new BlockPos(sx + x, fy, sz + z), border ? pillar : tatami, 2);
                }
            }

            // Mái hiên nhô ra mỗi 2 tầng (giống kiến trúc chùa/thành Nhật)
            if (s % 2 == 1) {
                for (int x = -1; x <= w; x++) {
                    sl.setBlock(new BlockPos(sx + x, fy, sz - 1), roof, 2);
                    sl.setBlock(new BlockPos(sx + x, fy, sz + d), roof, 2);
                    if (s % 4 == 1 && (x == 0 || x == w - 1)) {
                        sl.setBlock(new BlockPos(sx + x, fy + 1, sz - 1), fence, 2);
                    }
                }
                for (int z = 0; z < d; z++) {
                    sl.setBlock(new BlockPos(sx - 1, fy, sz + z), roof, 2);
                    sl.setBlock(new BlockPos(sx + w, fy, sz + z), roof, 2);
                }
            }

            // Mặt tiền các tầng: Cột góc + Dầm ngang + Ô cửa Shoji phát sáng rực rỡ
            for (int h = 1; h < storyH; h++) {
                boolean beam = (h == storyH - 1);
                for (int x = 0; x < w; x++) {
                    for (int z = 0; z < d; z++) {
                        boolean isCorner = (x == 0 || x == w - 1) && (z == 0 || z == d - 1);
                        boolean isEdge = (x == 0 || x == w - 1 || z == 0 || z == d - 1);
                        if (!isEdge) continue;

                        // Chừa cửa ra vào tầng ở giữa mặt trước/sau
                        boolean isDoorway = (h <= 3) && ((x >= w / 2 - 1 && x <= w / 2) || (z >= d / 2 - 1 && z <= d / 2));
                        if (isDoorway) continue;

                        BlockState b;
                        if (isCorner) {
                            b = (h == 1) ? goldTrim : pillar;
                        } else if (beam || x % 3 == 0 || z % 3 == 0) {
                            b = pillar;
                        } else {
                            b = (forceLit || (s + x + z) % 2 == 0 || h >= 3) ? lanternWall : shoji;
                        }
                        sl.setBlock(new BlockPos(sx + x, fy + h, sz + z), b, 2);
                    }
                }
            }

            // Nội thất bên trong mỗi phòng + Cầu thang nối tầng
            furnishRoom(sl, sx, sz, w, d, fy, storyH, s < stories - 1, rng);
        }

        // Mái ngói đỉnh tháp
        int topY = startY + Math.min(stories, (155 - startY) / storyH) * storyH;
        for (int x = -1; x <= w; x++) {
            for (int z = -1; z <= d; z++) {
                sl.setBlock(new BlockPos(sx + x, topY, sz + z), roof, 2);
            }
        }
    }

    private static void furnishRoom(ServerLevel sl, int sx, int sz, int w, int d, int fy, int storyH, boolean hasUpper, Random rng) {
        int midX = sx + w / 2;
        int midZ = sz + d / 2;

        // 1) Bàn trà thấp Chabudai + Đệm ngồi Zabuton (Thảm đỏ/trắng)
        sl.setBlock(new BlockPos(midX, fy + 1, midZ), Blocks.DARK_OAK_SLAB.defaultBlockState(), 2);
        sl.setBlock(new BlockPos(midX + 1, fy + 1, midZ), Blocks.RED_CARPET.defaultBlockState(), 2);
        sl.setBlock(new BlockPos(midX - 1, fy + 1, midZ), Blocks.WHITE_CARPET.defaultBlockState(), 2);
        sl.setBlock(new BlockPos(midX, fy + 1, midZ + 1), Blocks.RED_CARPET.defaultBlockState(), 2);

        // 2) Đèn lồng treo trần
        BlockPos lanternPos = new BlockPos(midX, fy + storyH - 1, midZ);
        sl.setBlock(lanternPos, Blocks.LANTERN.defaultBlockState()
                .setValue(net.minecraft.world.level.block.LanternBlock.HANGING, true), 2);

        // 3) Tủ sách, Kệ cuộn giấy & Chậu hoa góc phòng
        if (w >= 7 && d >= 7) {
            sl.setBlock(new BlockPos(sx + 2, fy + 1, sz + 2), Blocks.BOOKSHELF.defaultBlockState(), 2);
            sl.setBlock(new BlockPos(sx + 2, fy + 2, sz + 2), Blocks.BOOKSHELF.defaultBlockState(), 2);
            sl.setBlock(new BlockPos(sx + 3, fy + 1, sz + 2), Blocks.LECTERN.defaultBlockState(), 2);
            sl.setBlock(new BlockPos(sx + w - 3, fy + 1, sz + 2),
                    rng.nextBoolean() ? Blocks.POTTED_BAMBOO.defaultBlockState() : Blocks.POTTED_RED_TULIP.defaultBlockState(), 2);
        }

        // 4) Cầu thang gỗ sẫm nối lên tầng trên
        if (hasUpper && w >= 8 && d >= 8) {
            for (int step = 1; step < storyH; step++) {
                int stX = sx + 2 + Math.min(w - 4, step);
                int stZ = sz + d - 3;
                sl.setBlock(new BlockPos(stX, fy + step, stZ), Blocks.DARK_OAK_PLANKS.defaultBlockState(), 2);
                sl.setBlock(new BlockPos(stX, fy + storyH, stZ), Blocks.AIR.defaultBlockState(), 2);
            }
        }
    }

    private static void buildBridge(ServerLevel sl, int bx, int bz, int fy, Random rng) {
        BlockState tatami = ModBlocks.TATAMI_MAT.get().defaultBlockState();
        BlockState pillar = ModBlocks.CASTLE_DARK_PILLAR.get().defaultBlockState();
        BlockState fence = Blocks.DARK_OAK_FENCE.defaultBlockState();
        BlockState lantern = Blocks.LANTERN.defaultBlockState();

        for (int i = 0; i < 32; i++) {
            for (int w = 14; w <= 17; w++) {
                boolean edge = (w == 14 || w == 17);
                sl.setBlock(new BlockPos(bx + i, fy, bz + w), edge ? pillar : tatami, 2);
                sl.setBlock(new BlockPos(bx + w, fy, bz + i), edge ? pillar : tatami, 2);
                if (edge) {
                    sl.setBlock(new BlockPos(bx + i, fy + 1, bz + w), fence, 2);
                    sl.setBlock(new BlockPos(bx + w, fy + 1, bz + i), fence, 2);
                    if (i % 8 == 0) {
                        sl.setBlock(new BlockPos(bx + i, fy + 2, bz + w), lantern, 2);
                        sl.setBlock(new BlockPos(bx + w, fy + 2, bz + i), lantern, 2);
                    }
                }
            }
        }
    }

    private static void buildUpsideDownRoom(ServerLevel sl, int sx, int sz, int w, int d, int roofY) {
        BlockState roof = ModBlocks.CASTLE_ROOF_TILE.get().defaultBlockState();
        BlockState lanternWall = ModBlocks.SHOJI_LANTERN_WALL.get().defaultBlockState();
        BlockState shoji = ModBlocks.SHOJI_WALL.get().defaultBlockState();
        BlockState pillar = ModBlocks.CASTLE_DARK_PILLAR.get().defaultBlockState();

        for (int x = 0; x < w; x++) {
            for (int z = 0; z < d; z++) {
                sl.setBlock(new BlockPos(sx + x, roofY, sz + z), roof, 2);
                boolean edge = (x == 0 || x == w - 1 || z == 0 || z == d - 1);
                if (edge) {
                    for (int h = 1; h <= 6; h++) {
                        boolean corner = (x == 0 || x == w - 1) && (z == 0 || z == d - 1);
                        BlockState b = corner ? pillar : ((h + x + z) % 2 == 0 ? lanternWall : shoji);
                        sl.setBlock(new BlockPos(sx + x, roofY - h, sz + z), b, 2);
                    }
                }
            }
        }
    }
}
