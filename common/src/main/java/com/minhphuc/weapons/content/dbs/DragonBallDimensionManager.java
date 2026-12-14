package com.minhphuc.weapons.content.dbs;

import com.minhphuc.weapons.WeaponsMod;
import com.minhphuc.weapons.content.tensura.SageManager;
import com.minhphuc.weapons.data.EntityDataHelper;
import com.minhphuc.weapons.entity.ModEntities;
import com.minhphuc.weapons.entity.dbs.BeerusEntity;
import com.minhphuc.weapons.entity.dbs.DaishinkanEntity;
import com.minhphuc.weapons.entity.dbs.DragonBallEntity;
import com.minhphuc.weapons.entity.dbs.ShenronEntity;
import com.minhphuc.weapons.entity.dbs.WhisEntity;
import com.minhphuc.weapons.entity.dbs.ZenoGuardEntity;
import com.minhphuc.weapons.entity.zeno.ZenoEntity;
import com.minhphuc.weapons.network.ClientboundDbsTravelPacket;
import com.minhphuc.weapons.network.ModMessages;
import com.minhphuc.weapons.network.ServerboundSageActionPacket;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;

import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Quản lý 2 chiều không gian mới: Hành Tinh Thần Hủy Diệt (Beerus) và Cung Điện Toàn Vương (Zeno),
 * luồng du hành 4 chặng qua Cột Plasma 3D, 3 trường hợp đồng hành, Hành Lang Vô Tận và Luật Cấm Cung Điện.
 */
public final class DragonBallDimensionManager {

    public static final ResourceKey<Level> BEERUS_PLANET_KEY = ResourceKey.create(
            Registries.DIMENSION, ResourceLocation.fromNamespaceAndPath(WeaponsMod.MOD_ID, "beerus_planet"));
    public static final ResourceKey<Level> ZENO_PALACE_KEY = ResourceKey.create(
            Registries.DIMENSION, ResourceLocation.fromNamespaceAndPath(WeaponsMod.MOD_ID, "zeno_palace"));
    public static final ResourceKey<Level> OUTER_SPACE_KEY = ResourceKey.create(
            Registries.DIMENSION, ResourceLocation.fromNamespaceAndPath(WeaponsMod.MOD_ID, "outer_space"));

    // Tọa độ cố định của Quả Cầu Trái Đất trong Không Gian Vũ Trụ Vô Tận (để đâm thẳng vào là quay về Overworld)
    public static final double EARTH_SPACE_X = 0.0D;
    public static final double EARTH_SPACE_Y = 120.0D;
    public static final double EARTH_SPACE_Z = 85.0D;
    public static final double EARTH_SPACE_RADIUS = 22.0D;

    // 7 Ngọc Rồng Siêu Cấp khổng lồ (to bằng hành tinh) rải rác trong Vũ Trụ Vô Tận
    public static final double SUPER_BALL_RADIUS = 18.0D;
    public static final double[][] SUPER_BALL_COORDS = {
            {155.0D, 145.0D, 165.0D},
            {-175.0D, 110.0D, 190.0D},
            {230.0D, 85.0D, -140.0D},
            {-220.0D, 165.0D, -160.0D},
            {95.0D, 210.0D, 290.0D},
            {-120.0D, 65.0D, 310.0D},
            {295.0D, 130.0D, 45.0D}
    };

    public enum CompanionType {
        NONE, BEERUS, WHIS
    }

    private static final class PendingTravel {
        final UUID playerUuid;
        final ResourceKey<Level> targetDim;
        final boolean zenoStyle;
        final CompanionType companion;
        int ticksLeft;

        PendingTravel(UUID playerUuid, ResourceKey<Level> targetDim, boolean zenoStyle, CompanionType companion, int ticksLeft) {
            this.playerUuid = playerUuid;
            this.targetDim = targetDim;
            this.zenoStyle = zenoStyle;
            this.companion = companion;
            this.ticksLeft = ticksLeft;
        }
    }

    private static final Map<UUID, PendingTravel> PENDING_TRAVELS = new ConcurrentHashMap<>();
    private static final Set<ResourceKey<Level>> BUILT_DIMS = ConcurrentHashMap.newKeySet();

    private DragonBallDimensionManager() {
    }

    public static boolean isZenoPalace(Level level) {
        return level != null && level.dimension().equals(ZENO_PALACE_KEY);
    }

    public static boolean isBeerusPlanet(Level level) {
        return level != null && level.dimension().equals(BEERUS_PLANET_KEY);
    }

    public static boolean isOuterSpace(Level level) {
        return level != null && level.dimension().equals(OUTER_SPACE_KEY);
    }

    public static boolean isDbsDimension(Level level) {
        return isZenoPalace(level) || isBeerusPlanet(level) || isOuterSpace(level);
    }

    public static void travelWithPlasmaCinematic(ServerPlayer player, ResourceKey<Level> targetDim, boolean zenoStyle, CompanionType companion) {
        if (player == null || player.level().isClientSide()) return;
        if (PENDING_TRAVELS.containsKey(player.getUUID())) return;

        ModMessages.sendToPlayer(new ClientboundDbsTravelPacket(zenoStyle), player);
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 1.8F, 1.4F);
        PENDING_TRAVELS.put(player.getUUID(), new PendingTravel(player.getUUID(), targetDim, zenoStyle, companion, 72));
    }

    public static void tickServer(ServerLevel level) {
        Iterator<Map.Entry<UUID, PendingTravel>> it = PENDING_TRAVELS.entrySet().iterator();
        while (it.hasNext()) {
            PendingTravel pt = it.next().getValue();
            ServerPlayer player = level.getServer().getPlayerList().getPlayer(pt.playerUuid);
            if (player == null) {
                it.remove();
                continue;
            }
            if (player.level() != level) continue;
            pt.ticksLeft--;
            if (pt.ticksLeft > 0) {
                player.setDeltaMovement(0.0D, 1.45D, 0.0D);
                player.hasImpulse = true;
                player.hurtMarked = true;
                player.fallDistance = 0.0F;
            }
            if (pt.ticksLeft <= 0) {
                it.remove();
                executeDimensionTeleport(player, pt.targetDim, pt.companion);
            }
        }
    }

    private static void executeDimensionTeleport(ServerPlayer player, ResourceKey<Level> targetDim, CompanionType companion) {
        ServerLevel dest = player.getServer().getLevel(targetDim);
        if (dest == null) {
            player.displayClientMessage(Component.literal("§cKhông tìm thấy chiều không gian: " + targetDim.location()), true);
            return;
        }

        if (targetDim.equals(OUTER_SPACE_KEY)) {
            var data = EntityDataHelper.getCustomData(player);
            data.putInt("OuterSpaceStayTicks", 0);
            data.putBoolean("OuterSpaceGrantedFly", true);
            player.teleportTo(dest, 0.5D, 120.0D, -18.0D, 0.0F, 0.0F);
            if (!player.isCreative() && !player.isSpectator()) {
                player.getAbilities().mayfly = true;
                player.getAbilities().flying = true;
                player.onUpdateAbilities();
            }
            player.displayClientMessage(Component.literal("§9§l[Không Gian Vũ Trụ] §fBạn đã tiến vào Vũ Trụ Vô Tận! Đâm thẳng vào Hành Tinh Trái Đất phía trước để quay về."), true);
        } else if (targetDim.equals(BEERUS_PLANET_KEY)) {
            restoreOuterSpaceFlightIfNeeded(player);
            ensureBeerusPlanetBuilt(dest);
            player.teleportTo(dest, 0.5D, 82.0D, -20.0D, 0.0F, 0.0F);
            player.displayClientMessage(Component.literal("§5§l[Hành Tinh Thần Hủy Diệt] §fĐã đặt chân tới hành tinh của Ngài Beerus!"), true);
        } else if (targetDim.equals(ZENO_PALACE_KEY)) {
            restoreOuterSpaceFlightIfNeeded(player);
            ensureZenoPalaceBuilt(dest);
            // Reset điều ước Toàn Vương mỗi lần quay lại từ Trái Đất
            var data = EntityDataHelper.getCustomData(player);
            data.putBoolean("ZenoPalaceWishUsed", false);
            data.putString("ZenoCompanionType", companion.name());

            player.teleportTo(dest, 0.5D, 81.0D, -12.0D, 0.0F, 0.0F);
            spawnPalaceCompanion(dest, player, companion, 2.5D, -10.0D);
            player.displayClientMessage(Component.literal("§d§l[Cung Điện Toàn Vương] §fChào mừng tới Cung Điện của Toàn Vương Zeno! Hãy bước qua cổng."), true);
        } else {
            restoreOuterSpaceFlightIfNeeded(player);
            // Quay về Overworld: reset cờ điều ước Zeno
            EntityDataHelper.getCustomData(player).putBoolean("ZenoPalaceWishUsed", false);
            BlockPos spawn = dest.getSharedSpawnPos();
            player.teleportTo(dest, spawn.getX() + 0.5D, spawn.getY() + 1.0D, spawn.getZ() + 0.5D, 0.0F, 0.0F);
            player.displayClientMessage(Component.literal("§b§l[Trái Đất] §fĐã quay trở về Trái Đất an toàn!"), true);
        }
    }

    public static void enterZenoThroneRoom(ServerPlayer player) {
        if (!(player.level() instanceof ServerLevel sl) || !isZenoPalace(sl)) return;
        player.teleportTo(sl, 0.5D, 81.0D, 495.0D, 0.0F, 0.0F);
        String compStr = EntityDataHelper.getCustomData(player).getString("ZenoCompanionType");
        CompanionType comp = CompanionType.NONE;
        try {
            if (!compStr.isEmpty()) comp = CompanionType.valueOf(compStr);
        } catch (IllegalArgumentException ignored) {
        }
        spawnPalaceCompanion(sl, player, comp, 3.0D, 496.0D);
        player.displayClientMessage(Component.literal("§d§l[Phòng Ngai Vàng] §fNgài Zeno đang ngồi trên ngai vàng phía trước!"), false);
    }

    public static void exitZenoThroneToCourtyard(ServerPlayer player) {
        if (!(player.level() instanceof ServerLevel sl) || !isZenoPalace(sl)) return;
        player.teleportTo(sl, 0.5D, 81.0D, -10.0D, 180.0F, 0.0F);
        String compStr = EntityDataHelper.getCustomData(player).getString("ZenoCompanionType");
        CompanionType comp = CompanionType.NONE;
        try {
            if (!compStr.isEmpty()) comp = CompanionType.valueOf(compStr);
        } catch (IllegalArgumentException ignored) {
        }
        if (comp == CompanionType.NONE) {
            SageManager.sendCornerAlert(player,
                    "Bạn đã ra trước cổng Cung Điện. Quay về Trái Đất?",
                    0xFF38BDF8, 8000, true, ServerboundSageActionPacket.ACTION_DBS_RETURN_EARTH);
        } else {
            spawnPalaceCompanion(sl, player, comp, 2.5D, -8.0D);
            player.displayClientMessage(Component.literal("§b[Cổng Cung Điện] §fHãy nói chuyện với "
                    + (comp == CompanionType.WHIS ? "Whis" : "Beerus") + " để trở về Trái Đất!"), true);
        }
    }

    private static void spawnPalaceCompanion(ServerLevel sl, ServerPlayer player, CompanionType comp, double x, double z) {
        if (comp == CompanionType.WHIS) {
            var existing = sl.getEntitiesOfClass(WhisEntity.class, new AABB(x - 20, 60, z - 20, x + 20, 120, z + 20));
            if (existing.isEmpty()) {
                WhisEntity whis = ModEntities.WHIS.get().create(sl);
                if (whis != null) {
                    whis.moveTo(x, 81.0D, z, 0.0F, 0.0F);
                    sl.addFreshEntity(whis);
                }
            }
        } else if (comp == CompanionType.BEERUS) {
            var existing = sl.getEntitiesOfClass(BeerusEntity.class, new AABB(x - 20, 60, z - 20, x + 20, 120, z + 20));
            if (existing.isEmpty()) {
                BeerusEntity beerus = ModEntities.BEERUS.get().create(sl);
                if (beerus != null) {
                    beerus.moveTo(x, 81.0D, z, 0.0F, 0.0F);
                    sl.addFreshEntity(beerus);
                }
            }
        }
    }

    private static void restoreOuterSpaceFlightIfNeeded(ServerPlayer player) {
        var data = EntityDataHelper.getCustomData(player);
        if (data.getBoolean("OuterSpaceGrantedFly")) {
            data.putBoolean("OuterSpaceGrantedFly", false);
            if (!player.isCreative() && !player.isSpectator()) {
                player.getAbilities().mayfly = false;
                player.getAbilities().flying = false;
                player.onUpdateAbilities();
            }
        }
    }

    public static void tickPlayerInDimensions(ServerPlayer sp) {
        if (sp == null || sp.level().isClientSide()) return;
        Level level = sp.level();

        // Ở Overworld: rơi/bay xuyên qua đáy Đá Nền (Y <= -65) -> Xuyên thẳng ra Không Gian Vũ Trụ Vô Tận
        if (level.dimension().equals(Level.OVERWORLD)) {
            restoreOuterSpaceFlightIfNeeded(sp);
            if (sp.getY() <= -65.0D && !PENDING_TRAVELS.containsKey(sp.getUUID())) {
                ServerLevel spaceLevel = sp.getServer().getLevel(OUTER_SPACE_KEY);
                if (spaceLevel != null) {
                    sp.fallDistance = 0.0F;
                    executeDimensionTeleport(sp, OUTER_SPACE_KEY, CompanionType.NONE);
                }
            }
            return;
        }

        if (!isDbsDimension(level)) return;

        // Xử lý Không Gian Vũ Trụ Vô Tận (weapons:outer_space)
        if (isOuterSpace(level) && level instanceof ServerLevel sl) {
            sp.fallDistance = 0.0F;
            sp.setAirSupply(sp.getMaxAirSupply());
            if (!sp.isCreative() && !sp.isSpectator() && !sp.getAbilities().mayfly) {
                EntityDataHelper.getCustomData(sp).putBoolean("OuterSpaceGrantedFly", true);
                sp.getAbilities().mayfly = true;
                sp.getAbilities().flying = true;
                sp.onUpdateAbilities();
            }

            // Giữ tọa độ Y trong vùng vô tận an toàn (không bao giờ chạm đáy chết)
            if (sp.getY() < -460.0D || sp.getY() > 460.0D) {
                sp.teleportTo(sl, sp.getX(), sp.getY() < 0 ? 420.0D : -420.0D, sp.getZ(), sp.getYRot(), sp.getXRot());
            }

            // Đâm thẳng vào Hành Tinh Trái Đất -> xuyên khí quyển trở về Overworld
            double dx = sp.getX() - EARTH_SPACE_X;
            double dy = sp.getY() - EARTH_SPACE_Y;
            double dz = sp.getZ() - EARTH_SPACE_Z;
            if (dx * dx + dy * dy + dz * dz <= (EARTH_SPACE_RADIUS + 1.5D) * (EARTH_SPACE_RADIUS + 1.5D)) {
                if (!PENDING_TRAVELS.containsKey(sp.getUUID())) {
                    ServerLevel overworld = sp.getServer().getLevel(Level.OVERWORLD);
                    if (overworld != null) {
                        restoreOuterSpaceFlightIfNeeded(sp);
                        BlockPos spawn = overworld.getSharedSpawnPos();
                        sp.teleportTo(overworld, spawn.getX() + 0.5D, 220.0D, spawn.getZ() + 0.5D, sp.getYRot(), sp.getXRot());
                        sp.addEffect(new net.minecraft.world.effect.MobEffectInstance(
                                net.minecraft.world.effect.MobEffects.SLOW_FALLING, 240, 0, false, false));
                        sp.displayClientMessage(Component.literal("§b§l[Xuyên Khí Quyển] §fĐã đâm xuyên khí quyển Trái Đất trở về Overworld!"), true);
                    }
                }
                return;
            }

            // Đâm thẳng vào 7 Ngọc Rồng Siêu Cấp khổng lồ -> thu thập viên Ngọc Rồng Siêu Cấp tương ứng
            var superBalls = new net.minecraft.world.item.Item[]{
                    com.minhphuc.weapons.init.ModItems.SUPER_DRAGON_BALL_1.get(),
                    com.minhphuc.weapons.init.ModItems.SUPER_DRAGON_BALL_2.get(),
                    com.minhphuc.weapons.init.ModItems.SUPER_DRAGON_BALL_3.get(),
                    com.minhphuc.weapons.init.ModItems.SUPER_DRAGON_BALL_4.get(),
                    com.minhphuc.weapons.init.ModItems.SUPER_DRAGON_BALL_5.get(),
                    com.minhphuc.weapons.init.ModItems.SUPER_DRAGON_BALL_6.get(),
                    com.minhphuc.weapons.init.ModItems.SUPER_DRAGON_BALL_7.get()
            };
            for (int i = 0; i < SUPER_BALL_COORDS.length; i++) {
                var item = superBalls[i];
                if (sp.getInventory().countItem(item) > 0) continue;
                double sdx = sp.getX() - SUPER_BALL_COORDS[i][0];
                double sdy = sp.getY() - SUPER_BALL_COORDS[i][1];
                double sdz = sp.getZ() - SUPER_BALL_COORDS[i][2];
                if (sdx * sdx + sdy * sdy + sdz * sdz <= (SUPER_BALL_RADIUS + 2.0D) * (SUPER_BALL_RADIUS + 2.0D)) {
                    var stack = new net.minecraft.world.item.ItemStack(item);
                    if (!sp.getInventory().add(stack)) {
                        sp.drop(stack, false);
                    }
                    sl.sendParticles(net.minecraft.core.particles.ParticleTypes.END_ROD, sp.getX(), sp.getY() + 1.0D, sp.getZ(), 40, 1.5, 1.5, 1.5, 0.08);
                    sl.playSound(null, sp.getX(), sp.getY(), sp.getZ(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 1.3F, 1.2F);
                    sp.displayClientMessage(Component.literal("§6§l[NGỌC RỒNG SIÊU CẤP " + (i + 1) + "★] §fĐã bay chạm và thu thập thành công!"), true);
                }
            }

            // Raphael: Cứ mỗi 60 giây (1200 ticks) ở Vũ Trụ Vô Tận hỏi dịch chuyển tới Hành Tinh Beerus
            var data = EntityDataHelper.getCustomData(sp);
            int stay = data.getInt("OuterSpaceStayTicks") + 1;
            data.putInt("OuterSpaceStayTicks", stay);
            if (stay > 0 && stay % 1200 == 0) {
                SageManager.sendCornerAlert(sp,
                        "Đã xác định được Hành Tinh của Thần Hủy Diệt Beerus! Ngài có muốn dùng ma pháp dịch chuyển tới đó không?",
                        0xFFA855F7, 12000, true, ServerboundSageActionPacket.ACTION_DBS_GO_BEERUS);
            }
            return;
        }

        // Ở Hành Tinh Beerus: dọn sạch nếu có Ruined Portal / Nether Portal vô tình sinh ra + Whis tự động tua ngược thời gian phục hồi nếu bị phá
        if (isBeerusPlanet(level) && level instanceof ServerLevel sl) {
            if (level.getGameTime() % 60L == 0L) {
                purgePortalsAround(sl, sp.blockPosition(), 32);
                if (isBeerusPlanetDamaged(sl)) {
                    var data = EntityDataHelper.getCustomData(sp);
                    long now = level.getGameTime();
                    if (now - data.getLong("WhisAutoRestoreTick") >= 120L) {
                        data.putLong("WhisAutoRestoreTick", now);
                        var whisList = sl.getEntitiesOfClass(WhisEntity.class, sp.getBoundingBox().inflate(96.0D));
                        if (!whisList.isEmpty()) {
                            WhisEntity whis = whisList.get(0);
                            sl.sendParticles(net.minecraft.core.particles.ParticleTypes.END_ROD,
                                    whis.getX(), whis.getY() + 1.4D, whis.getZ(), 50, 1.8D, 1.8D, 1.8D, 0.08D);
                        }
                        rebuildBeerusPlanetBlocks(sl);
                        sl.playSound(null, sp.getX(), sp.getY(), sp.getZ(),
                                SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 1.6F, 1.8F);
                        sp.displayClientMessage(Component.literal(
                                "§b§l[Thiên Sứ Whis] §f\"Chà chà, lại nữa rồi lúc nào tôi cũng phải dọn dẹp mớ hỗn độn của Ngài Beerus cả~ Để tôi Đảo Ngược Thời Gian phục hồi lại nguyên vẹn nhé!\""), false);
                    }
                }
            }
            for (Entity e : sl.getEntities(sp, sp.getBoundingBox().inflate(96.0D))) {
                if (e instanceof WhisEntity || e instanceof BeerusEntity) {
                    boolean noFloor = sl.getBlockState(e.blockPosition().below()).isAir();
                    if (noFloor || e.getY() < 80.0D) {
                        e.setNoGravity(true);
                        e.fallDistance = 0.0F;
                        if (e.getY() < 80.0D) e.setPos(e.getX(), 80.5D, e.getZ());
                        var mot = e.getDeltaMovement();
                        if (mot.y < 0.0D) e.setDeltaMovement(mot.x, 0.0D, mot.z);
                    } else {
                        e.setNoGravity(false);
                    }
                }
            }
        }

        // Ở Hành Tinh Beerus: nếu bay ra rìa vũ trụ hoặc ở lâu ngoài khoảng không -> Raphael hỏi quay về Vũ Trụ Vô Tận
        if (isBeerusPlanet(level)) {
            double distXZ = Math.hypot(sp.getX(), sp.getZ());
            if (distXZ > 64.0D || sp.getY() < 35.0D || sp.getY() > 165.0D) {
                var data = EntityDataHelper.getCustomData(sp);
                long now = level.getGameTime();
                if (now - data.getLong("BeerusSpacePromptTick") >= 1200L) {
                    data.putLong("BeerusSpacePromptTick", now);
                    SageManager.sendCornerAlert(sp,
                            "Đã xác định được tọa độ Không Gian Vũ Trụ bên ngoài! Ngài có muốn dùng ma pháp dịch chuyển quay về không?",
                            0xFF38BDF8, 12000, true, ServerboundSageActionPacket.ACTION_DBS_GO_OUTER_SPACE);
                }
            }
            if (sp.getY() < -20.0D && !PENDING_TRAVELS.containsKey(sp.getUUID())) {
                travelWithPlasmaCinematic(sp, OUTER_SPACE_KEY, false, CompanionType.NONE);
                return;
            }
        }

        // Rơi xuống khoảng không ở Cung Điện Zeno -> chết ngay lập tức
        if (isZenoPalace(level) && sp.getY() < 0.0D) {
            sp.hurt(level.damageSources().fellOutOfWorld(), Float.MAX_VALUE);
            return;
        }

        if (isZenoPalace(level) && level instanceof ServerLevel sl) {
            // Cấm chế độ khán giả (Spectator) trong Cung Điện Zeno
            if (sp.gameMode.getGameModeForPlayer() == GameType.SPECTATOR) {
                sp.setGameMode(GameType.SURVIVAL);
                sp.displayClientMessage(Component.literal("§b[Đại Thiên Sứ] §cKhông được phép dùng chế độ Khán Giả trong Cung Điện Toàn Vương!"), true);
            }

            // Bước qua cổng trước cửa (z >= 24 && z < 40) -> Dịch chuyển vào Hành Lang Vô Tận (z = 120)
            if (sp.getZ() >= 24.0D && sp.getZ() < 45.0D && Math.abs(sp.getX()) < 10.0D) {
                sp.teleportTo(sl, 0.5D, 81.0D, 120.0D, 0.0F, 0.0F);
                sp.displayClientMessage(Component.literal("§b§l[Đại Thiên Sứ] §f\"Xin mời đi theo ta.\""), false);
            }

            // Chống tuyệt đối Ruined Portal / Nether Portal trong Cung Điện Zeno
            if (sl.getGameTime() % 60L == 0L) {
                purgePortalsAround(sl, sp.blockPosition(), 32);
            }

            // Dù sàn có bị nổ bể, tất cả thực thể thần thánh vẫn lơ lửng uy nghiêm như Zeno
            for (Entity e : sl.getEntities(sp, sp.getBoundingBox().inflate(96.0D))) {
                if (e instanceof ZenoEntity || e instanceof DaishinkanEntity || e instanceof ZenoGuardEntity
                        || e instanceof WhisEntity || e instanceof BeerusEntity) {
                    boolean noFloor = sl.getBlockState(e.blockPosition().below()).isAir();
                    if (noFloor || e.getY() < 80.0D) {
                        e.setNoGravity(true);
                        e.fallDistance = 0.0F;
                        if (e.getY() < 80.0D) {
                            e.setPos(e.getX(), 80.5D, e.getZ());
                        }
                        var mot = e.getDeltaMovement();
                        if (mot.y < 0.0D) {
                            e.setDeltaMovement(mot.x, 0.0D, mot.z);
                        }
                    } else if (!(e instanceof ZenoEntity)) {
                        e.setNoGravity(false);
                    }
                }
            }

            // Kiểm tra hư hại sàn Cung Điện Zeno -> Raphael hỏi Y/N tái tạo lại nguyên trạng
            if (sl.getGameTime() % 80L == 0L && isZenoPalaceDamaged(sl)) {
                var data = EntityDataHelper.getCustomData(sp);
                long now = sl.getGameTime();
                if (now - data.getLong("ZenoRebuildPromptTick") >= 400L) {
                    data.putLong("ZenoRebuildPromptTick", now);
                    SageManager.sendCornerAlert(sp,
                            "Phát hiện cấu trúc Cung Điện Toàn Vương bị tổn hại! Ngài có muốn tái tạo lại nguyên trạng Cung Điện không?",
                            0xFFE879F9, 10000, true, ServerboundSageActionPacket.ACTION_DBS_REBUILD_ZENO_PALACE);
                }
            }

            // Cấm triệu hồi thực thể lạ vào Cung Điện Zeno
            for (Entity e : sl.getEntities(sp, sp.getBoundingBox().inflate(24.0D))) {
                if (e instanceof ServerPlayer || e instanceof ZenoEntity || e instanceof DaishinkanEntity
                        || e instanceof ZenoGuardEntity || e instanceof WhisEntity
                        || e instanceof BeerusEntity || e instanceof ShenronEntity) {
                    continue;
                }
                e.discard();
                sp.displayClientMessage(Component.literal("§b[Đại Thiên Sứ] §cCảnh báo: Không được phép triệu hồi bất kỳ ai khác vào Cung Điện Toàn Vương!"), true);
            }
        }
    }

    public static void ensureBeerusPlanetBuilt(ServerLevel sl) {
        if (!BUILT_DIMS.add(BEERUS_PLANET_KEY) && sl.getBlockState(new BlockPos(0, 88, 28)).is(Blocks.GOLD_BLOCK)) return;
        boolean baseExists = !sl.getBlockState(new BlockPos(0, 79, 0)).isAir();
        if (!baseExists) {

        // Đảo Hành Tinh Beerus rộng bán kính 42 block
        int r = 42;
        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                double d2 = dx * dx + dz * dz;
                if (d2 <= r * r) {
                    for (int dy = 74; dy <= 79; dy++) {
                        sl.setBlock(new BlockPos(dx, dy, dz),
                                dy == 79 ? (d2 > 1400 ? Blocks.MOSS_BLOCK.defaultBlockState() : Blocks.GRASS_BLOCK.defaultBlockState())
                                        : Blocks.END_STONE.defaultBlockState(), 2);
                    }
                    // Hồ nước
                    if (dx >= 10 && dx <= 22 && dz >= -8 && dz <= 8) {
                        sl.setBlock(new BlockPos(dx, 79, dz), Blocks.WATER.defaultBlockState(), 2);
                    }
                }
            }
        }

        // Cây cổ thụ khổng lồ của Beerus ở tâm (0, 80, 12)
        for (int y = 80; y <= 108; y++) {
            for (int dx = -2; dx <= 2; dx++) {
                for (int dz = 10; dz <= 14; dz++) {
                    sl.setBlock(new BlockPos(dx, y, dz), Blocks.OAK_WOOD.defaultBlockState(), 2);
                }
            }
        }
        for (int dx = -12; dx <= 12; dx++) {
            for (int dz = 0; dz <= 24; dz++) {
                for (int dy = 102; dy <= 112; dy++) {
                    if (dx * dx + (dz - 12) * (dz - 12) + (dy - 106) * (dy - 106) * 2 <= 144) {
                        sl.setBlock(new BlockPos(dx, dy, dz), Blocks.AZALEA_LEAVES.defaultBlockState(), 2);
                    }
                }
            }
        }

        // Spawn Beerus, Whis và 7 Ngọc Rồng Siêu Cấp khổng lồ lơ lửng trên trời
        BeerusEntity beerus = ModEntities.BEERUS.get().create(sl);
        if (beerus != null) {
            beerus.moveTo(4.0D, 80.0D, 2.0D, 180.0F, 0.0F);
            sl.addFreshEntity(beerus);
        }
        WhisEntity whis = ModEntities.WHIS.get().create(sl);
        if (whis != null) {
            whis.moveTo(-4.0D, 80.0D, 2.0D, 180.0F, 0.0F);
            sl.addFreshEntity(whis);
        }
        for (int s = 1; s <= 7; s++) {
            double ang = (2.0 * Math.PI * (s - 1)) / 7.0;
            DragonBallEntity sb = ModEntities.DRAGON_BALL.get().create(sl);
            if (sb != null) {
                sb.setSuperBall(true);
                sb.setStars(s);
                sb.setFloatingDecor(true);
                sb.moveTo(Math.cos(ang) * 32.0D, 114.0D, Math.sin(ang) * 32.0D, 0.0F, 0.0F);
                sl.addFreshEntity(sb);
            }
        }
        }
        // Đền thờ Thần Hủy Diệt Beerus (tại x=0, z=28)
        for (int tier = 0; tier < 8; tier++) {
            int half = 8 - tier;
            for (int dx = -half; dx <= half; dx++) {
                for (int dz = 28 - half; dz <= 28 + half; dz++) {
                    sl.setBlock(new BlockPos(dx, 80 + tier, dz),
                            (tier == 7 || Math.abs(dx) == half || Math.abs(dz - 28) == half)
                                    ? Blocks.PURPLE_CONCRETE.defaultBlockState()
                                    : Blocks.CUT_SANDSTONE.defaultBlockState(), 2);
                }
            }
        }
        sl.setBlock(new BlockPos(0, 88, 28), Blocks.GOLD_BLOCK.defaultBlockState(), 2);
    }

    public static void ensureZenoPalaceBuilt(ServerLevel sl) {
        if (!BUILT_DIMS.add(ZENO_PALACE_KEY) && sl.getBlockState(new BlockPos(-16, 95, 510)).is(Blocks.QUARTZ_PILLAR)) return;
        boolean baseExists = !sl.getBlockState(new BlockPos(0, 79, 0)).isAir();
        if (!baseExists) {

        // Khu vực 1: Gò tròn xanh ngọc viền cam & Ngôi Đền Toàn Vương 3 tầng mái đen chóp vàng
        buildZenoPalaceExterior(sl);

        // Khu vực 2: Hành Lang Vô Tận (z = 110..290)
        for (int dz = 110; dz <= 290; dz++) {
            for (int dx = -8; dx <= 8; dx++) {
                sl.setBlock(new BlockPos(dx, 79, dz),
                        (Math.abs(dx) == 8 || dz % 12 == 0) ? Blocks.SEA_LANTERN.defaultBlockState() : Blocks.SMOOTH_QUARTZ.defaultBlockState(), 2);
            }
            if (dz % 14 == 0) {
                for (int y = 80; y <= 94; y++) {
                    sl.setBlock(new BlockPos(-7, y, dz), Blocks.LIGHT_BLUE_STAINED_GLASS.defaultBlockState(), 2);
                    sl.setBlock(new BlockPos(7, y, dz), Blocks.LIGHT_BLUE_STAINED_GLASS.defaultBlockState(), 2);
                }
            }
        }
        DaishinkanEntity daishinkan = ModEntities.DAISHINKAN.get().create(sl);
        if (daishinkan != null) {
            daishinkan.moveTo(0.5D, 80.0D, 128.0D, 0.0F, 0.0F);
            sl.addFreshEntity(daishinkan);
        }

        // Khu vực 3: Phòng Ngai Vàng (z = 480..540)
        for (int dx = -24; dx <= 24; dx++) {
            for (int dz = 480; dz <= 540; dz++) {
                if (dx * dx + (dz - 510) * (dz - 510) <= 625) {
                    sl.setBlock(new BlockPos(dx, 79, dz),
                            ((dx + dz) % 6 == 0) ? Blocks.GOLD_BLOCK.defaultBlockState() : Blocks.QUARTZ_BLOCK.defaultBlockState(), 2);
                }
            }
        }
        // Ngai Vàng Zeno lơ lửng tại (0, 82, 518)
        for (int dx = -1; dx <= 1; dx++) {
            sl.setBlock(new BlockPos(dx, 82, 518), Blocks.GOLD_BLOCK.defaultBlockState(), 2);
            sl.setBlock(new BlockPos(dx, 83, 519), Blocks.GOLD_BLOCK.defaultBlockState(), 2);
            sl.setBlock(new BlockPos(dx, 84, 519), Blocks.MAGENTA_CONCRETE.defaultBlockState(), 2);
        }

        ZenoEntity zeno = ModEntities.ZENO.get().create(sl);
        if (zeno != null) {
            zeno.setPalaceHost(true);
            zeno.moveTo(0.5D, 83.0D, 518.0D, 180.0F, 0.0F);
            sl.addFreshEntity(zeno);
        }
        DaishinkanEntity throneDaishinkan = ModEntities.DAISHINKAN.get().create(sl);
        if (throneDaishinkan != null) {
            throneDaishinkan.moveTo(-4.0D, 80.0D, 512.0D, 180.0F, 0.0F);
            sl.addFreshEntity(throneDaishinkan);
        }
        for (int side : new int[]{-4, 5}) {
            ZenoGuardEntity guard = ModEntities.ZENO_GUARD.get().create(sl);
            if (guard != null) {
                guard.moveTo(side, 80.0D, 518.0D, 180.0F, 0.0F);
                sl.addFreshEntity(guard);
            }
        }

        // Siêu Rồng Thần Vàng khổng lồ bay lượn ở xa ngoài vũ trụ (Ambient)
        ShenronEntity cosmicDragon = ModEntities.SHENRON.get().create(sl);
        if (cosmicDragon != null) {
            cosmicDragon.setSuperShenron(true);
            cosmicDragon.setCosmicAmbient(true, 0.0D, 510.0D);
            cosmicDragon.moveTo(155.0D, 105.0D, 510.0D, 0.0F, 0.0F);
            sl.addFreshEntity(cosmicDragon);
        }
        }
        // Hàng cột cẩm thạch trắng-vàng cao vút bao quanh Phòng Ngai Vàng (chuẩn ảnh nguyên tác)
        int[][] pillarCoords = {
                {-16, 510}, {16, 510}, {-14, 496}, {14, 496}, {-14, 524}, {14, 524},
                {-8, 488}, {8, 488}, {-8, 530}, {8, 530}
        };
        for (int[] p : pillarCoords) {
            for (int y = 80; y <= 108; y++) {
                boolean cap = (y <= 81 || y >= 107);
                for (int dx = -1; dx <= 1; dx++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        if (!cap && (Math.abs(dx) + Math.abs(dz) == 2)) continue;
                        sl.setBlock(new BlockPos(p[0] + dx, y, p[1] + dz),
                                cap ? Blocks.GOLD_BLOCK.defaultBlockState() : Blocks.QUARTZ_PILLAR.defaultBlockState(), 2);
                    }
                }
            }
        }
    }

    private static void buildZenoPalaceExterior(ServerLevel sl) {
        int centerZ = 10;
        for (int y = 60; y <= 79; y++) {
            int depth = 79 - y;
            double radius = 32.0D + depth * 0.75D;
            int rInt = (int) Math.ceil(radius);
            for (int dx = -rInt; dx <= rInt; dx++) {
                for (int dz = -rInt; dz <= rInt; dz++) {
                    double dist = Math.sqrt(dx * dx + dz * dz);
                    if (y == 79) {
                        if (dist <= radius) {
                            var state = (dist >= radius - 1.3D)
                                    ? Blocks.ORANGE_TERRACOTTA.defaultBlockState()
                                    : Blocks.DARK_PRISMARINE.defaultBlockState();
                            sl.setBlock(new BlockPos(dx, y, centerZ + dz), state, 2);
                        }
                    } else if (dist <= radius && dist >= radius - 2.2D) {
                        boolean orangeRib = (depth % 2 == 1) && ((dx + dz) % 2 == 0);
                        sl.setBlock(new BlockPos(dx, y, centerZ + dz),
                                orangeRib ? Blocks.ORANGE_TERRACOTTA.defaultBlockState() : Blocks.DARK_PRISMARINE.defaultBlockState(), 2);
                    }
                }
            }
        }

        for (int y = 80; y <= 116; y++) {
            for (int dx = -18; dx <= 18; dx++) {
                for (int dz = 10; dz <= 40; dz++) {
                    sl.setBlock(new BlockPos(dx, y, dz), Blocks.AIR.defaultBlockState(), 2);
                }
            }
        }

        buildTempleTier(sl, -12, 12, 18, 34, 80, 85);
        buildTempleTier(sl, -9, 9, 20, 32, 86, 91);
        buildTempleTier(sl, -7, 7, 21, 31, 92, 97);

        for (int dx = -3; dx <= 3; dx++) {
            for (int y = 80; y <= 84; y++) {
                for (int dz = 16; dz <= 25; dz++) {
                    if (y == 84) {
                        sl.setBlock(new BlockPos(dx, y, dz), Blocks.BLACKSTONE.defaultBlockState(), 2);
                    } else if (Math.abs(dx) == 3 && dz == 17) {
                        sl.setBlock(new BlockPos(dx, y, dz), Blocks.GOLD_BLOCK.defaultBlockState(), 2);
                    } else if (Math.abs(dx) <= 2) {
                        sl.setBlock(new BlockPos(dx, y, dz), Blocks.AIR.defaultBlockState(), 2);
                    }
                }
            }
            if (Math.abs(dx) <= 1) {
                for (int dz = 14; dz <= 26; dz++) {
                    sl.setBlock(new BlockPos(dx, 79, dz), Blocks.RED_WOOL.defaultBlockState(), 2);
                }
            }
        }
        for (int dx = -4; dx <= 4; dx++) {
            sl.setBlock(new BlockPos(dx, 85, 17), Blocks.BLACK_CONCRETE.defaultBlockState(), 2);
            sl.setBlock(new BlockPos(dx, 85, 18), Blocks.GOLD_BLOCK.defaultBlockState(), 2);
        }

        for (int step = 0; step <= 11; step++) {
            int y = 98 + step;
            int halfW = 15 - step;
            int minZ = 15 + (step / 2);
            int maxZ = 37 - (step / 2);
            for (int dx = -halfW; dx <= halfW; dx++) {
                for (int dz = minZ; dz <= maxZ; dz++) {
                    boolean edgeX = Math.abs(dx) == halfW;
                    boolean edgeZ = (dz == minZ || dz == maxZ);
                    if (step == 0 && (edgeX || edgeZ)) {
                        sl.setBlock(new BlockPos(dx, y, dz), Blocks.QUARTZ_BLOCK.defaultBlockState(), 2);
                    } else if (edgeX || edgeZ || step >= 10) {
                        sl.setBlock(new BlockPos(dx, y, dz), Blocks.BLACK_CONCRETE.defaultBlockState(), 2);
                    } else if (dz == minZ + 1 && Math.abs(dx) % 2 == 0) {
                        sl.setBlock(new BlockPos(dx, y, dz), Blocks.GOLD_BLOCK.defaultBlockState(), 2);
                    }
                }
            }
        }
        for (int side : new int[]{-2, 2}) {
            sl.setBlock(new BlockPos(side, 110, 26), Blocks.GOLD_BLOCK.defaultBlockState(), 2);
            sl.setBlock(new BlockPos(side, 111, 26), Blocks.GOLD_BLOCK.defaultBlockState(), 2);
            sl.setBlock(new BlockPos(side, 112, 26), Blocks.GOLD_BLOCK.defaultBlockState(), 2);
            sl.setBlock(new BlockPos(side + (side > 0 ? 1 : -1), 112, 26), Blocks.GOLD_BLOCK.defaultBlockState(), 2);
        }
    }

    private static void buildTempleTier(ServerLevel sl, int minX, int maxX, int minZ, int maxZ, int minY, int maxY) {
        for (int y = minY; y <= maxY; y++) {
            for (int dx = minX; dx <= maxX; dx++) {
                for (int dz = minZ; dz <= maxZ; dz++) {
                    boolean onPerimeter = (dx == minX || dx == maxX || dz == minZ || dz == maxZ);
                    if (!onPerimeter) continue;
                    boolean isTrim = (y == minY || y == maxY);
                    boolean isWindow = !isTrim && ((dx + dz) % 2 == 0);
                    var state = isTrim
                            ? Blocks.ORANGE_CONCRETE.defaultBlockState()
                            : (isWindow ? Blocks.DARK_OAK_PLANKS.defaultBlockState() : Blocks.QUARTZ_BLOCK.defaultBlockState());
                    sl.setBlock(new BlockPos(dx, y, dz), state, 2);
                }
            }
        }
    }

    private static void purgePortalsAround(ServerLevel sl, BlockPos center, int radius) {
        int minY = Math.max(sl.getMinBuildHeight(), 74);
        int maxY = Math.min(sl.getMaxBuildHeight() - 1, 115);
        for (int dx = -radius; dx <= radius; dx += 2) {
            for (int dz = -radius; dz <= radius; dz += 2) {
                for (int y = minY; y <= maxY; y += 2) {
                    BlockPos pos = new BlockPos(center.getX() + dx, y, center.getZ() + dz);
                    var st = sl.getBlockState(pos);
                    if (st.is(Blocks.NETHER_PORTAL) || st.is(Blocks.OBSIDIAN)
                            || st.is(Blocks.CRYING_OBSIDIAN) || st.is(Blocks.MAGMA_BLOCK)) {
                        for (int bx = -2; bx <= 2; bx++) {
                            for (int by = -2; by <= 4; by++) {
                                for (int bz = -2; bz <= 2; bz++) {
                                    BlockPos sub = pos.offset(bx, by, bz);
                                    var subst = sl.getBlockState(sub);
                                    if (subst.is(Blocks.NETHER_PORTAL) || subst.is(Blocks.OBSIDIAN)
                                            || subst.is(Blocks.CRYING_OBSIDIAN) || subst.is(Blocks.MAGMA_BLOCK)) {
                                        sl.setBlock(sub, Blocks.AIR.defaultBlockState(), 2);
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    private static boolean isBeerusPlanetDamaged(ServerLevel sl) {
        return sl.getBlockState(new BlockPos(0, 79, 0)).isAir()
                || sl.getBlockState(new BlockPos(12, 79, 0)).isAir()
                || sl.getBlockState(new BlockPos(-12, 79, 0)).isAir()
                || sl.getBlockState(new BlockPos(0, 79, -12)).isAir()
                || sl.getBlockState(new BlockPos(0, 88, 28)).isAir()
                || sl.getBlockState(new BlockPos(0, 82, 12)).isAir();
    }

    private static void rebuildBeerusPlanetBlocks(ServerLevel sl) {
        int r = 44;
        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                double d2 = dx * dx + dz * dz;
                if (d2 <= r * r) {
                    // Đảo nổi nhiều tầng bo tròn tự nhiên phía dưới
                    double norm = Math.sqrt(d2) / r;
                    int minDepth = (int) (71 + norm * norm * 8);
                    for (int dy = minDepth; dy <= 79; dy++) {
                        sl.setBlock(new BlockPos(dx, dy, dz),
                                dy == 79 ? (norm > 0.85 ? Blocks.MOSS_BLOCK.defaultBlockState() : Blocks.GRASS_BLOCK.defaultBlockState())
                                        : (dy > 76 ? Blocks.DIRT.defaultBlockState() : Blocks.END_STONE.defaultBlockState()), 2);
                    }
                    // Hồ nước uốn cong tự nhiên phía Đông
                    double lakeDist = (dx - 16) * (dx - 16) / 64.0 + (dz + Math.sin(dx * 0.25) * 3.0) * (dz + Math.sin(dx * 0.25) * 3.0) / 49.0;
                    if (lakeDist <= 1.0) {
                        sl.setBlock(new BlockPos(dx, 78, dz), Blocks.SAND.defaultBlockState(), 2);
                        sl.setBlock(new BlockPos(dx, 79, dz), Blocks.WATER.defaultBlockState(), 2);
                    }
                }
            }
        }
        // Cây cổ thụ khổng lồ của Beerus với rễ uốn & 3 tầng tán lá sum suê
        for (int y = 80; y <= 110; y++) {
            int thick = (y <= 84) ? 3 : 2;
            int offsetX = (y > 95) ? (y - 95) / 5 : 0;
            for (int dx = -thick; dx <= thick; dx++) {
                for (int dz = 12 - thick; dz <= 12 + thick; dz++) {
                    if (dx * dx + (dz - 12) * (dz - 12) <= thick * thick + 1) {
                        sl.setBlock(new BlockPos(dx + offsetX, y, dz), Blocks.OAK_WOOD.defaultBlockState(), 2);
                    }
                }
            }
        }
        int[][] canopies = {{0, 104, 12, 14}, {4, 111, 13, 11}, {-3, 108, 10, 9}};
        for (int[] c : canopies) {
            int cr = c[3];
            for (int dx = -cr; dx <= cr; dx++) {
                for (int dz = -cr; dz <= cr; dz++) {
                    for (int dy = -5; dy <= 5; dy++) {
                        if (dx * dx + dz * dz + dy * dy * 3 <= cr * cr) {
                            sl.setBlock(new BlockPos(c[0] + dx, c[1] + dy, c[2] + dz), Blocks.AZALEA_LEAVES.defaultBlockState(), 2);
                        }
                    }
                }
            }
        }
        // Đền thờ Thần Hủy Diệt Beerus (kim tự tháp + cột vàng + chóp xoắn)
        for (int tier = 0; tier < 9; tier++) {
            int half = 9 - tier;
            for (int dx = -half; dx <= half; dx++) {
                for (int dz = 28 - half; dz <= 28 + half; dz++) {
                    boolean border = (tier == 8 || Math.abs(dx) == half || Math.abs(dz - 28) == half);
                    sl.setBlock(new BlockPos(dx, 80 + tier, dz),
                            border ? Blocks.PURPLE_CONCRETE.defaultBlockState() : Blocks.CUT_SANDSTONE.defaultBlockState(), 2);
                }
            }
        }
        for (int y = 89; y <= 96; y++) {
            sl.setBlock(new BlockPos(0, y, 28), (y % 2 == 0) ? Blocks.GOLD_BLOCK.defaultBlockState() : Blocks.PURPLE_CONCRETE.defaultBlockState(), 2);
        }
        purgePortalsAround(sl, new BlockPos(0, 80, 0), 40);
    }

    private static boolean isZenoPalaceDamaged(ServerLevel sl) {
        // Kiểm tra mẫu sàn Phòng Ngai Vàng, Sân Trước, Hành Lang & Ngai Vàng
        if (sl.getBlockState(new BlockPos(0, 79, 510)).isAir()
                || sl.getBlockState(new BlockPos(6, 79, 510)).isAir()
                || sl.getBlockState(new BlockPos(-6, 79, 510)).isAir()
                || sl.getBlockState(new BlockPos(0, 79, 500)).isAir()
                || sl.getBlockState(new BlockPos(0, 79, 520)).isAir()
                || sl.getBlockState(new BlockPos(0, 82, 518)).isAir()
                || sl.getBlockState(new BlockPos(0, 79, 0)).isAir()
                || sl.getBlockState(new BlockPos(0, 79, 150)).isAir()) {
            return true;
        }
        return false;
    }

    public static void rebuildZenoPalace(ServerPlayer sp) {
        if (sp == null || !(sp.level() instanceof ServerLevel sl) || !isZenoPalace(sl)) return;
        // Tái tạo Gò tròn & Ngôi Đền Toàn Vương 3 tầng
        buildZenoPalaceExterior(sl);
        // Tái tạo Hành Lang Vô Tận
        for (int dz = 110; dz <= 290; dz++) {
            for (int dx = -8; dx <= 8; dx++) {
                sl.setBlock(new BlockPos(dx, 79, dz),
                        (Math.abs(dx) == 8 || dz % 12 == 0) ? Blocks.SEA_LANTERN.defaultBlockState() : Blocks.SMOOTH_QUARTZ.defaultBlockState(), 2);
            }
            if (dz % 14 == 0) {
                for (int y = 80; y <= 94; y++) {
                    sl.setBlock(new BlockPos(-7, y, dz), Blocks.LIGHT_BLUE_STAINED_GLASS.defaultBlockState(), 2);
                    sl.setBlock(new BlockPos(7, y, dz), Blocks.LIGHT_BLUE_STAINED_GLASS.defaultBlockState(), 2);
                }
            }
        }
        // Tái tạo Phòng Ngai Vàng & Ngai Vàng
        for (int dx = -24; dx <= 24; dx++) {
            for (int dz = 480; dz <= 540; dz++) {
                if (dx * dx + (dz - 510) * (dz - 510) <= 625) {
                    sl.setBlock(new BlockPos(dx, 79, dz),
                            ((dx + dz) % 6 == 0) ? Blocks.GOLD_BLOCK.defaultBlockState() : Blocks.QUARTZ_BLOCK.defaultBlockState(), 2);
                }
            }
        }
        for (int dx = -1; dx <= 1; dx++) {
            sl.setBlock(new BlockPos(dx, 82, 518), Blocks.GOLD_BLOCK.defaultBlockState(), 2);
            sl.setBlock(new BlockPos(dx, 83, 519), Blocks.GOLD_BLOCK.defaultBlockState(), 2);
            sl.setBlock(new BlockPos(dx, 84, 519), Blocks.MAGENTA_CONCRETE.defaultBlockState(), 2);
        }
        int[][] pillarCoords = {
                {-16, 510}, {16, 510}, {-14, 496}, {14, 496}, {-14, 524}, {14, 524},
                {-8, 488}, {8, 488}, {-8, 530}, {8, 530}
        };
        for (int[] p : pillarCoords) {
            for (int y = 80; y <= 108; y++) {
                boolean cap = (y <= 81 || y >= 107);
                for (int dx = -1; dx <= 1; dx++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        if (!cap && (Math.abs(dx) + Math.abs(dz) == 2)) continue;
                        sl.setBlock(new BlockPos(p[0] + dx, y, p[1] + dz),
                                cap ? Blocks.GOLD_BLOCK.defaultBlockState() : Blocks.QUARTZ_PILLAR.defaultBlockState(), 2);
                    }
                }
            }
        }
        purgePortalsAround(sl, new BlockPos(0, 80, 510), 40);
        purgePortalsAround(sl, new BlockPos(0, 80, 180), 40);
        sl.playSound(null, sp.getX(), sp.getY(), sp.getZ(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.5F, 1.2F);
        sp.displayClientMessage(Component.literal("§d§l[Thông Tuệ Vương Raphael] §fĐã tái tạo nguyên trạng Cung Điện của Ngài Zeno!"), true);
    }
}
