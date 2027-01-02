package com.minhphuc.weapons.entity.zeno;

import com.minhphuc.weapons.content.dbs.HakaiItem;
import com.minhphuc.weapons.content.tensura.SageManager;
import com.minhphuc.weapons.content.zeno.ZenoButtonItem;
import com.minhphuc.weapons.content.zeno.ZenoEraseManager;
import com.minhphuc.weapons.content.zeno.ZenoMood;
import com.minhphuc.weapons.content.zeno.ZenoWishCatalog;
import com.minhphuc.weapons.entity.ModEntities;
import com.minhphuc.weapons.entity.dbs.BeerusEntity;
import com.minhphuc.weapons.entity.dbs.DaishinkanEntity;
import com.minhphuc.weapons.entity.dbs.WhisEntity;
import com.minhphuc.weapons.entity.dbs.ZenoGuardEntity;
import com.minhphuc.weapons.network.ClientboundOpenZenoGuiPacket;
import com.minhphuc.weapons.network.ClientboundZenoEffectPacket;
import com.minhphuc.weapons.network.ModMessages;
import com.minhphuc.weapons.network.ServerboundSageActionPacket;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Toàn Vương Zeno (Omni-King) từ Dragon Ball Super.
 * - Bất tử tuyệt đối trước mọi đòn đánh, kỹ năng mod và lệnh /kill.
 * - Zeno triệu hồi qua nút bấm: thực hiện tối đa 3 điều ước (trong >50 lựa chọn) rồi hóa cột sáng bay lên trời.
 * - Zeno hoang dã (~5% hiếm gặp): đi dạo tự nhiên, click vào sẽ chào thân thiện; nếu bị đánh sẽ xóa sổ kẻ tấn công.
 */
public class ZenoEntity extends PathfinderMob {

    public static final int ANIM_NONE = 0;
    public static final int ANIM_ARRIVAL = 1;
    public static final int ANIM_UNIVERSE_ERASE = 2;
    public static final int ANIM_DEPARTURE = 3;

    private static final EntityDataAccessor<Integer> DATA_ANIM_STATE =
            SynchedEntityData.defineId(ZenoEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_ANIM_TICK =
            SynchedEntityData.defineId(ZenoEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_SUMMONED =
            SynchedEntityData.defineId(ZenoEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Optional<UUID>> DATA_OWNER_UUID =
            SynchedEntityData.defineId(ZenoEntity.class, EntityDataSerializers.OPTIONAL_UUID);
    private static final EntityDataAccessor<Integer> DATA_WISHES_LEFT =
            SynchedEntityData.defineId(ZenoEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_PALACE_HOST =
            SynchedEntityData.defineId(ZenoEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> DATA_MOOD_SCORE =
            SynchedEntityData.defineId(ZenoEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_IS_PARTNER =
            SynchedEntityData.defineId(ZenoEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Optional<UUID>> DATA_PARTNER_UUID =
            SynchedEntityData.defineId(ZenoEntity.class, EntityDataSerializers.OPTIONAL_UUID);

    private static final List<String> IDLE_LINES = List.of(
            "Ừm~ Thế giới vuông vức này trông thú vị ghê ha!",
            "Chán quá đi mất... Có trò gì vui hơn không ta?",
            "Ta là Zeno đó! Nhớ đừng làm ta giận nha~",
            "Jos dạo này không biết đang ở đâu nhỉ...",
            "Nếu ở đây mà có 12 vũ trụ xếp hàng thì vui biết mấy!",
            "Ồ~ Cái cây kia vuông vuông ngộ ghê!",
            "Hì hì, nhìn mọi người chạy tới chạy lui vui ghê luôn~",
            "Ta thích những thứ lấp lánh và thật hoành tráng!",
            "Nếu có ai dám phá rối cuộc dạo chơi của ta thì... XÓA SỔ!",
            "Thần Hủy Diệt ở thế giới này đâu rồi ta? Ngủ quên nữa hả?",
            "Ừm... Bầu trời hôm nay đẹp thật đó!",
            "Bạn muốn làm bạn với ta không? Ta rất thích kết bạn mới nha~",
            "Ta có thể xóa cả một vũ trụ chỉ bằng một cái phất tay thôi đó!",
            "Chỗ này hơi yên tĩnh quá nhỉ... Hay là cho nổ vài cái cho vui?"
    );

    private static final List<String> WILD_GREETINGS = List.of(
            "Ồ~ Xin chào nhé! Ta chỉ đang đi dạo xem các vũ trụ dạo này có yên bình không thôi~",
            "Hì hì, đừng căng thẳng thế! Hôm nay ta chỉ đi dạo hóng gió, không định xóa sổ ai đâu~",
            "Chào người bạn nhỏ! Thế giới của bạn dễ thương ghê, ta đi dạo một lát rồi về cung điện đây!",
            "Ừm~ Bạn nhìn thấy ta hả? Hiếm lắm mới có người gặp Toàn Vương đi dạo ngoài đường đó nha!",
            "Xin chào~ Hôm nay Đại Thiên Sứ cho ta nghỉ ngơi nên ta ghé qua đây dạo chơi chút xíu!"
    );

    private int idleChatCooldown = 160;
    private int wildLifeTicks = 0;
    private int raphaelPromptCooldown = 15;
    private int blessCooldown = 300;
    private int plasmaHopCooldown = 500;
    private int aggroPullCooldown = 80;
    private boolean palacePlaying = false;
    private int friendshipScore = 0;
    private int wildEventCooldown = 260;
    private int hideAndSeekTicks = 0;
    private int hideAndSeekCooldown = 0;
    private int feedCooldown = 0;
    private boolean triedGuestSummon = false;
    private int escortPhaseTicks = 0;
    private boolean stayExtended = false;
    private int errandCooldown = 360;
    private int rescueCooldown = 0;
    private int twinPlayCooldown = 220;
    private boolean wildWishGranted = false;
    private int moodDecayTicks = 0;
    private int moodWarnCooldown = 0;
    @Nullable
    private UUID leaderUuid = null;
    @Nullable
    private ServerBossEvent moodBossBar = null;
    @Nullable
    private UUID hideAndSeekPlayer = null;

    public ZenoEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        this.setPersistenceRequired();
        this.setInvulnerable(true);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 1000.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.24D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0D);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new WaterAvoidingRandomStrollGoal(this, 0.85D));
        this.goalSelector.addGoal(2, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(3, new RandomLookAroundGoal(this));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_ANIM_STATE, ANIM_NONE);
        builder.define(DATA_ANIM_TICK, 0);
        builder.define(DATA_SUMMONED, false);
        builder.define(DATA_OWNER_UUID, Optional.empty());
        builder.define(DATA_WISHES_LEFT, 3);
        builder.define(DATA_PALACE_HOST, false);
        builder.define(DATA_MOOD_SCORE, 68);
        builder.define(DATA_IS_PARTNER, false);
        builder.define(DATA_PARTNER_UUID, Optional.empty());
    }

    public boolean isPalacePlaying() {
        return this.palacePlaying;
    }

    public boolean isPartner() {
        return this.entityData.get(DATA_IS_PARTNER);
    }

    public void setPartner(boolean partner) {
        this.entityData.set(DATA_IS_PARTNER, partner);
    }

    public int getMoodScore() {
        return this.entityData.get(DATA_MOOD_SCORE);
    }

    public void setMoodScore(int score) {
        this.entityData.set(DATA_MOOD_SCORE, Math.clamp(score, 0, 100));
    }

    public ZenoMood getMood() {
        return ZenoMood.fromScore(this.getMoodScore());
    }

    public void adjustMood(int delta, @Nullable ServerPlayer actor, @Nullable String reason) {
        int prev = this.getMoodScore();
        int next = Math.clamp(prev + delta, 0, 100);
        this.setMoodScore(next);
        this.moodDecayTicks = 0;
        if (actor != null && reason != null && delta >= 8) {
            ZenoMood mood = ZenoMood.fromScore(next);
            actor.displayClientMessage(Component.literal("§d[Song Vương Zeno] §f" + reason + " §7(" + mood.chatColor + mood.label + " " + next + "%§7)"), true);
        }
    }

    public void sayTwinPair(ServerLevel sl, String leaderLine, String partnerLine) {
        for (ServerPlayer viewer : sl.players()) {
            if (viewer.distanceToSqr(this) <= 28.0D * 28.0D) {
                viewer.sendSystemMessage(Component.literal("§d§l[Zeno Hiện Tại] §f" + leaderLine));
                viewer.sendSystemMessage(Component.literal("§b§l[Zeno Tương Lai] §f" + partnerLine));
            }
        }
    }

    public boolean isPalaceHost() {
        return this.entityData.get(DATA_PALACE_HOST);
    }

    public void setPalaceHost(boolean palaceHost) {
        this.entityData.set(DATA_PALACE_HOST, palaceHost);
        if (palaceHost) {
            this.setNoAi(true); // Ngồi yên trên ngai vàng cho tới khi người chơi tới chơi
        }
    }

    public int getAnimState() {
        return this.entityData.get(DATA_ANIM_STATE);
    }

    public int getAnimTick() {
        return this.entityData.get(DATA_ANIM_TICK);
    }

    public boolean isSummoned() {
        return this.entityData.get(DATA_SUMMONED);
    }

    public void setSummoned(boolean summoned) {
        this.entityData.set(DATA_SUMMONED, summoned);
    }

    public Optional<UUID> getOwnerUuid() {
        return this.entityData.get(DATA_OWNER_UUID);
    }

    public void setOwnerUuid(@Nullable UUID uuid) {
        this.entityData.set(DATA_OWNER_UUID, Optional.ofNullable(uuid));
    }

    public int getWishesLeft() {
        return this.entityData.get(DATA_WISHES_LEFT);
    }

    public void setWishesLeft(int wishes) {
        this.entityData.set(DATA_WISHES_LEFT, Math.max(0, wishes));
    }

    public void triggerArrival() {
        this.entityData.set(DATA_ANIM_STATE, ANIM_ARRIVAL);
        this.entityData.set(DATA_ANIM_TICK, 0);
        if (!this.level().isClientSide()) {
            this.level().playSound(null, this.getX(), this.getY(), this.getZ(),
                    SoundEvents.BEACON_ACTIVATE, SoundSource.NEUTRAL, 1.6F, 1.6F);
        }
    }

    public void startUniverseErase(boolean killPlayersToo) {
        this.entityData.set(DATA_ANIM_STATE, ANIM_UNIVERSE_ERASE);
        this.entityData.set(DATA_ANIM_TICK, 0);
        this.setNoGravity(true);
        if (this.level() instanceof ServerLevel sl) {
            ZenoEraseManager.triggerUniverseErase(sl, this, killPlayersToo);
        }
    }

    public void plasmaTeleportTo(double x, double y, double z) {
        this.teleportTo(x, y, z);
        if (this.level() instanceof ServerLevel sl) {
            Vec3 landing = new Vec3(x, y, z);
            var pkt = new ClientboundZenoEffectPacket(ClientboundZenoEffectPacket.MODE_PLASMA_LANDING, this.getId(), landing);
            for (ServerPlayer viewer : sl.players()) {
                if (viewer.distanceToSqr(landing) <= 80.0D * 80.0D) {
                    ModMessages.sendToPlayer(pkt, viewer);
                }
            }
            sl.playSound(null, x, y, z, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.NEUTRAL, 1.5F, 1.3F);
            sl.playSound(null, x, y, z, SoundEvents.BEACON_ACTIVATE, SoundSource.NEUTRAL, 1.6F, 1.5F);
        }
    }

    public void startDeparture() {
        if (this.getAnimState() == ANIM_DEPARTURE) return;
        this.entityData.set(DATA_ANIM_STATE, ANIM_DEPARTURE);
        this.entityData.set(DATA_ANIM_TICK, 0);
        this.setNoGravity(true);
        if (this.level() instanceof ServerLevel sl) {
            sl.playSound(null, this.getX(), this.getY(), this.getZ(),
                    SoundEvents.BEACON_POWER_SELECT, SoundSource.NEUTRAL, 2.0F, 1.8F);
            var pkt = new ClientboundZenoEffectPacket(ClientboundZenoEffectPacket.MODE_DEPARTURE, this.getId(), this.position());
            for (ServerPlayer viewer : sl.players()) {
                if (viewer.distanceToSqr(this) <= 64.0D * 64.0D) {
                    ModMessages.sendToPlayer(pkt, viewer);
                }
            }
        }
    }

    public void sayTo(Player player, String msg) {
        if (player != null) {
            player.sendSystemMessage(Component.literal("§d§l[Toàn Vương Zeno] §f" + msg));
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (this.getHealth() < this.getMaxHealth()) {
            this.setHealth(this.getMaxHealth());
        }

        int state = this.getAnimState();
        int tick = this.getAnimTick();
        if (!this.level().isClientSide() && this.level() instanceof ServerLevel sl && !this.isPartner()) {
            ensureAndSyncPartner(sl);
        }
        if (state != ANIM_NONE) {
            this.entityData.set(DATA_ANIM_TICK, tick + 1);
            if (state == ANIM_UNIVERSE_ERASE) {
                if (tick < 60 && !this.level().isClientSide()) {
                    this.setDeltaMovement(0.0D, 0.045D, 0.0D);
                } else {
                    this.setDeltaMovement(Vec3.ZERO);
                }
                if (!this.level().isClientSide() && tick >= 115) {
                    this.setNoGravity(false);
                    this.entityData.set(DATA_ANIM_STATE, ANIM_NONE);
                    this.entityData.set(DATA_ANIM_TICK, 0);
                    if (this.isSummoned() && this.getWishesLeft() <= 0) {
                        startDeparture();
                    }
                }
                return;
            }
            if (!this.level().isClientSide()) {
                if (state == ANIM_ARRIVAL && tick >= 30) {
                    this.entityData.set(DATA_ANIM_STATE, ANIM_NONE);
                    this.entityData.set(DATA_ANIM_TICK, 0);
                } else if (state == ANIM_DEPARTURE) {
                    this.setDeltaMovement(0.0D, 0.25D, 0.0D);
                    if (tick >= 45) {
                        this.discard();
                    }
                }
            }
            return;
        }

        if (!this.level().isClientSide() && this.level() instanceof ServerLevel sl) {
            // Đồng bộ Song Vương Zeno (Hiện tại + Tương lai) đi cùng nhau mọi lúc
            if (this.isPartner()) {
                tickPartnerSync(sl);
                return;
            }
            ensureAndSyncPartner(sl);
            updateMoodBossBar(sl);
            tickHover(sl);
            tickMoodDynamics(sl);

            // Thoại ngẫu nhiên khi đi dạo
            this.idleChatCooldown--;
            if (this.idleChatCooldown <= 0) {
                this.idleChatCooldown = 260 + this.random.nextInt(240);
                String line = IDLE_LINES.get(this.random.nextInt(IDLE_LINES.size()));
                for (ServerPlayer viewer : sl.players()) {
                    if (viewer.distanceToSqr(this) <= 20.0D * 20.0D) {
                        sayTo(viewer, line);
                    }
                }
            }

            // 1. Quái vật thù địch gần đó thỉnh thoảng coi Zeno là mục tiêu tấn công
            this.aggroPullCooldown--;
            if (this.aggroPullCooldown <= 0) {
                this.aggroPullCooldown = 80;
                for (Mob mob : sl.getEntitiesOfClass(Mob.class, this.getBoundingBox().inflate(14.0D),
                        m -> m instanceof Enemy && m.isAlive() && m.getTarget() == null)) {
                    if (this.random.nextFloat() < 0.35F) {
                        mob.setTarget(this);
                    }
                }
            }

            // 2. Ban Phước Toàn Vương cho sinh vật hiền lành/trung lập gần đó (phóng to + hồi máu + tăng tốc)
            this.blessCooldown--;
            if (this.blessCooldown <= 0) {
                this.blessCooldown = 320 + this.random.nextInt(100);
                blessNearbyCreature(sl);
            }

            // 3. Thỉnh thoảng dịch chuyển đi dạo bằng Cột Plasma 3D khổng lồ xuyên tầng mây
            this.plasmaHopCooldown--;
            if (this.plasmaHopCooldown <= 0) {
                this.plasmaHopCooldown = 520 + this.random.nextInt(240);
                double nx = this.getX() + (this.random.nextDouble() - 0.5D) * 24.0D;
                double nz = this.getZ() + (this.random.nextDouble() - 0.5D) * 24.0D;
                int topY = sl.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (int) nx, (int) nz);
                if (topY > sl.getMinBuildHeight()) {
                    plasmaTeleportTo(nx, topY, nz);
                }
            }

            // Tự động hỏi [Y]/[N] qua Raphael mỗi 20 giây khi Zeno triệu hồi ở gần và còn điều ước
            if (this.isSummoned() && this.getWishesLeft() > 0 && this.getOwnerUuid().isPresent()) {
                this.raphaelPromptCooldown--;
                if (this.raphaelPromptCooldown <= 0) {
                    this.raphaelPromptCooldown = 400; // 20 giây
                    var owner = sl.getServer().getPlayerList().getPlayer(this.getOwnerUuid().get());
                    if (owner != null && owner.level() == sl && owner.distanceToSqr(this) <= 14.0D * 14.0D
                            && owner.containerMenu == owner.inventoryMenu) {
                        SageManager.sendCornerAlert(
                                owner,
                                "Toàn Vương Zeno đang chờ ban điều ước (" + this.getWishesLeft() + "/3). Mở bảng điều ước?",
                                0xFFD946EF, 7000, true, ServerboundSageActionPacket.ACTION_OPEN_ZENO_WISH
                        );
                    }
                }
            }

            // Zeno hoang dã: xử lý các tính năng tương tác nhẹ (Đói bụng, Trốn tìm, Hủy diệt vô tình, Trọng lực/Thời tiết, Bạn thân)
            if (!this.isSummoned() && !this.isPalaceHost()) {
                tickWildBehaviors(sl);
            }
        }
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) {
            return InteractionResult.PASS;
        }
        // Cho phép Chuột Phải tay không, giữ Shift + Chuột Phải, hoặc cầm đồ ăn đưa cho Zeno hoang dã
        ItemStack held = player.getMainHandItem();
        boolean isWildFood = !this.isSummoned() && !this.isPalaceHost() && held.has(DataComponents.FOOD);
        if (!held.isEmpty() && !player.isShiftKeyDown() && !isWildFood) {
            return InteractionResult.PASS;
        }
        if (this.level().isClientSide()) {
            return InteractionResult.SUCCESS;
        }

        if (this.getAnimState() == ANIM_UNIVERSE_ERASE || this.getAnimState() == ANIM_DEPARTURE) {
            return InteractionResult.CONSUME;
        }

        if (this.isPartner() && this.leaderUuid != null && this.level() instanceof ServerLevel sl) {
            Entity leader = sl.getEntity(this.leaderUuid);
            if (leader instanceof ZenoEntity zLeader && zLeader.isAlive()) {
                return zLeader.mobInteract(player, hand);
            }
        }
        if (this.isPalaceHost()) {
            if (player.isShiftKeyDown() && player instanceof ServerPlayer sp) {
                SageManager.sendCornerAlert(sp, "Toàn Vương Zeno: \"Muốn ra lại cổng Cung Điện để về Trái Đất hả?\" (Nhấn Y)", 0xFFD946EF, 7000, true, ServerboundSageActionPacket.ACTION_DBS_EXIT_ZENO_THRONE);
                return InteractionResult.CONSUME;
            }
            if (!this.palacePlaying) {
                this.palacePlaying = true;
                this.setNoAi(false); // Xuống ngai vàng đi/bay dạo chơi cùng người chơi
                sayTo(player, "Hì hì~ Cuối cùng cũng có người tới Cung Điện chơi với ta rồi! Nào, ta xuống ghế chơi cùng nhé~");
            }
            if (player instanceof ServerPlayer sp) {
                if (com.minhphuc.weapons.data.EntityDataHelper.getCustomData(sp).getBoolean("ZenoPalaceWishUsed")) {
                    sayTo(sp, "Hôm nay bạn ước rồi đó nha! Chờ 1 năm nữa (hoặc về Trái Đất rồi quay lại) thì ta cho ước tiếp~");
                    SageManager.sendCornerAlert(sp, "Muốn ra cổng về Trái Đất để làm mới lượt ước không? (Nhấn Y)", 0xFF38BDF8, 6000, true, ServerboundSageActionPacket.ACTION_DBS_EXIT_ZENO_THRONE);
                } else {
                    ModMessages.sendToPlayer(new com.minhphuc.weapons.network.ClientboundOpenZenoPalaceWishPacket(this.getId()), sp);
                }
            }
            return InteractionResult.CONSUME;
        }

        if (!this.isSummoned()) {
            if (this.level() instanceof ServerLevel sl) {
                return handleWildInteract(sl, player, held);
            }
            return InteractionResult.CONSUME;
        }

        if (this.getOwnerUuid().isPresent() && !this.getOwnerUuid().get().equals(player.getUUID())) {
            sayTo(player, "Ủa? Bạn không phải người bấm nút gọi ta mà~");
            return InteractionResult.CONSUME;
        }

        if (this.getWishesLeft() <= 0) {
            sayTo(player, "Ta làm xong cả 3 việc rồi nhé! Hẹn gặp lại~");
            startDeparture();
            return InteractionResult.CONSUME;
        }

        if (player instanceof ServerPlayer sp) {
            ModMessages.sendToPlayer(new ClientboundOpenZenoGuiPacket(this.getId(), this.getWishesLeft()), sp);
        }
        return InteractionResult.CONSUME;
    }

    public void handleWishRequest(ServerPlayer player, String wishId) {
        boolean canWildWish = !this.isSummoned() && this.wildWishGranted;
        if ((!this.isSummoned() && !canWildWish) || this.getWishesLeft() <= 0) return;
        if (this.isSummoned() && this.getOwnerUuid().isPresent() && !this.getOwnerUuid().get().equals(player.getUUID())) return;

        boolean ok = ZenoWishCatalog.executeWish(player, this, wishId);
        if (!ok) return;
        this.adjustMood(12, player, "Thực hiện điều ước cùng bạn thật vui!");

        int remaining = Math.max(0, this.getWishesLeft() - 1);
        this.setWishesLeft(remaining);
        if (this.isSummoned()) {
            ZenoButtonItem.syncButtonWishes(player, this.getUUID(), remaining);
        }

        if (remaining <= 0) {
            if (this.isSummoned()) {
                ZenoButtonItem.consumeLinkedButton(player, this.getUUID());
                if (this.getAnimState() != ANIM_UNIVERSE_ERASE) {
                    sayTo(player, "Xong cả 3 điều rồi nhé! Chơi vui lắm luôn~ Tạm biệt nha!");
                    startDeparture();
                }
            } else {
                sayTo(player, "Ước xong rồi nhé bạn thân~ Chơi tiếp nào!");
            }
        } else {
            sayTo(player, "Còn §e" + remaining + "§f điều ước nữa đó, chọn tiếp đi nào~!");
        }
    }

    // =========================================================
    // BẤT TỬ TUYỆT ĐỐI & PHẢN CÔNG XÓA SỔ
    // =========================================================
    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        return true;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (this.isPartner() && this.leaderUuid != null && this.level() instanceof ServerLevel sl) {
            Entity leader = sl.getEntity(this.leaderUuid);
            if (leader instanceof ZenoEntity zLeader && zLeader.isAlive()) {
                return zLeader.hurt(source, amount);
            }
        }
        if (this.isPalaceHost()) {
            if (!this.level().isClientSide() && source.getEntity() instanceof ServerPlayer sp) {
                sayTo(sp, "Hì hì, nhột quá đi mất~ Trong Cung Điện cứ thoải mái đi nhé!");
            }
            return false;
        }
        if (!this.level().isClientSide() && this.level() instanceof ServerLevel sl) {
            if (source.getEntity() instanceof ServerPlayer attacker) {
                if (this.random.nextBoolean()) {
                    sayTo(attacker, "Á! Sao bạn dám đánh Toàn Vương?! XÓA SỔ!");
                    ZenoEraseManager.schedulePlayerErase(sl, attacker);
                } else {
                    sayTo(attacker, "Hư quá đi mất! Thế thì... XÓA SỔ TẤT CẢ LUÔN!");
                    startUniverseErase(true);
                }
            } else if (source.getEntity() instanceof LivingEntity mobAttacker && !(mobAttacker instanceof ZenoEntity)) {
                var nearbyHostiles = sl.getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(18.0D),
                        e -> e instanceof Enemy && e.isAlive());
                if (nearbyHostiles.size() >= 3 && this.random.nextFloat() < 0.30F) {
                    for (ServerPlayer viewer : sl.players()) {
                        if (viewer.distanceToSqr(this) <= 48.0D * 48.0D) {
                            sayTo(viewer, "Hừ, bọn quái vật ồn ào quá! Riêng bạn thì ta chừa lại đó nha~");
                        }
                    }
                    startUniverseErase(false);
                } else {
                    ZenoEraseManager.scheduleEntityErase(sl, mobAttacker);
                }
            }
        }
        return false;
    }

    @Override
    public void kill() {
        // Không thể bị giết bởi lệnh /kill hay kỹ năng tức tử
    }

    @Override
    public void die(DamageSource damageSource) {
        this.setHealth(this.getMaxHealth());
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return false;
    }

    @Override
    @Nullable
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType, @Nullable SpawnGroupData spawnData) {
        if (spawnType == MobSpawnType.NATURAL) {
            this.setSummoned(false);
        }
        return super.finalizeSpawn(level, difficulty, spawnType, spawnData);
    }

    private void blessNearbyCreature(ServerLevel sl) {
        var candidates = sl.getEntitiesOfClass(Mob.class, this.getBoundingBox().inflate(12.0D),
                m -> !(m instanceof Enemy) && !(m instanceof ZenoEntity)
                        && !(m instanceof BeerusEntity) && !(m instanceof WhisEntity)
                        && !(m instanceof DaishinkanEntity) && !(m instanceof ZenoGuardEntity)
                        && m.isAlive() && !m.getTags().contains("ZenoBlessed"));
        if (candidates.isEmpty()) return;

        Mob chosen = candidates.get(this.random.nextInt(candidates.size()));
        chosen.addTag("ZenoBlessed");

        double scaleBoost = 0.45D + this.random.nextDouble() * 0.55D; // 1.45x -> 2.0x
        var scaleAttr = chosen.getAttribute(Attributes.SCALE);
        if (scaleAttr != null) {
            scaleAttr.addOrReplacePermanentModifier(new AttributeModifier(
                    ResourceLocation.fromNamespaceAndPath("weapons", "zeno_blessing_scale"),
                    scaleBoost,
                    AttributeModifier.Operation.ADD_VALUE
            ));
        }
        var hpAttr = chosen.getAttribute(Attributes.MAX_HEALTH);
        if (hpAttr != null) {
            hpAttr.addOrReplacePermanentModifier(new AttributeModifier(
                    ResourceLocation.fromNamespaceAndPath("weapons", "zeno_blessing_hp"),
                    20.0D,
                    AttributeModifier.Operation.ADD_VALUE
            ));
        }
        chosen.setHealth(chosen.getMaxHealth());
        chosen.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 1200, 1));
        chosen.addEffect(new MobEffectInstance(MobEffects.GLOWING, 200, 0));

        sl.sendParticles(ParticleTypes.END_ROD, chosen.getX(), chosen.getY() + chosen.getBbHeight() * 0.5, chosen.getZ(), 28, 0.5, 0.6, 0.5, 0.06);
        sl.playSound(null, chosen.getX(), chosen.getY(), chosen.getZ(), SoundEvents.PLAYER_LEVELUP, SoundSource.NEUTRAL, 1.0F, 1.5F);
        for (ServerPlayer viewer : sl.players()) {
            if (viewer.distanceToSqr(this) <= 24.0D * 24.0D) {
                sayTo(viewer, "Hì hì~ Bé §e" + chosen.getDisplayName().getString() + "§f dễ thương quá, ta ban phước cho lớn lên nè!");
            }
        }
    }

    public static boolean checkWildSpawnRules(EntityType<ZenoEntity> type, LevelAccessor level, MobSpawnType spawnType, BlockPos pos, RandomSource random) {
        if (random.nextFloat() >= 0.05F) return false; // Chỉ ~5% tỉ lệ roll thành công
        if (!Mob.checkMobSpawnRules(type, level, spawnType, pos, random)) return false;
        if (level instanceof ServerLevel sl) {
            AABB area = new AABB(pos).inflate(128.0D);
            return sl.getEntitiesOfClass(ZenoEntity.class, area).isEmpty();
        }
        return true;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Summoned", this.isSummoned());
        tag.putBoolean("PalaceHost", this.isPalaceHost());
        tag.putBoolean("PalacePlaying", this.palacePlaying);
        tag.putInt("WishesLeft", this.getWishesLeft());
        tag.putInt("WildLifeTicks", this.wildLifeTicks);
        tag.putInt("FriendshipScore", this.friendshipScore);
        tag.putBoolean("TriedGuestSummon", this.triedGuestSummon);
        tag.putBoolean("StayExtended", this.stayExtended);
        tag.putBoolean("WildWishGranted", this.wildWishGranted);
        tag.putInt("MoodScore", this.getMoodScore());
        tag.putBoolean("IsPartner", this.isPartner());
        this.entityData.get(DATA_PARTNER_UUID).ifPresent(uuid -> tag.putUUID("PartnerUuid", uuid));
        if (this.leaderUuid != null) tag.putUUID("LeaderUuid", this.leaderUuid);
        this.getOwnerUuid().ifPresent(uuid -> tag.putUUID("OwnerUuid", uuid));
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.setSummoned(tag.getBoolean("Summoned"));
        this.setPalaceHost(tag.getBoolean("PalaceHost"));
        this.palacePlaying = tag.getBoolean("PalacePlaying");
        if (this.palacePlaying) this.setNoAi(false);
        if (tag.contains("WishesLeft")) {
            this.setWishesLeft(tag.getInt("WishesLeft"));
        }
        this.wildLifeTicks = tag.getInt("WildLifeTicks");
        this.friendshipScore = tag.getInt("FriendshipScore");
        this.triedGuestSummon = tag.getBoolean("TriedGuestSummon");
        this.stayExtended = tag.getBoolean("StayExtended");
        this.wildWishGranted = tag.getBoolean("WildWishGranted");
        if (tag.contains("MoodScore")) {
            this.setMoodScore(tag.getInt("MoodScore"));
        }
        this.setPartner(tag.getBoolean("IsPartner"));
        if (tag.hasUUID("PartnerUuid")) {
            this.entityData.set(DATA_PARTNER_UUID, Optional.of(tag.getUUID("PartnerUuid")));
        }
        if (tag.hasUUID("LeaderUuid")) {
            this.leaderUuid = tag.getUUID("LeaderUuid");
        }
        if (tag.hasUUID("OwnerUuid")) {
            this.setOwnerUuid(tag.getUUID("OwnerUuid"));
        }
    }

    @Override
    public void remove(RemovalReason reason) {
        if (this.moodBossBar != null) {
            this.moodBossBar.removeAllPlayers();
        }
        super.remove(reason);
    }

    public boolean isAwaitingStayDecision() {
        return !this.isSummoned() && !this.isPalaceHost() && this.escortPhaseTicks > 0 && !this.stayExtended;
    }

    public void grantStayExtension(ServerPlayer sp) {
        if (!isAwaitingStayDecision()) return;
        this.stayExtended = true;
        this.escortPhaseTicks = 0;
        this.wildLifeTicks = 1800; // Ở lại thêm 90 giây
        this.friendshipScore += 2;
        sayTo(sp, "Yeay~ Cảm ơn bạn nhé! Nghe lời bạn thân, ta xin ở lại chơi thêm §e90 giây§f nữa nha~");
        sp.level().playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.PLAYER_LEVELUP, SoundSource.NEUTRAL, 1.0F, 1.7F);
    }

    private void sayToNearby(ServerLevel sl, String msg) {
        for (ServerPlayer viewer : sl.players()) {
            if (viewer.distanceToSqr(this) <= 24.0D * 24.0D) {
                sayTo(viewer, msg);
            }
        }
    }

    private void tickWildBehaviors(ServerLevel sl) {
        if (this.feedCooldown > 0) this.feedCooldown--;
        if (this.hideAndSeekCooldown > 0) this.hideAndSeekCooldown--;
        if (this.rescueCooldown > 0) this.rescueCooldown--;

        if (this.rescueCooldown <= 0) {
            for (ServerPlayer viewer : sl.players()) {
                if (viewer.distanceToSqr(this) <= 18.0D * 18.0D
                        && viewer.getLastHurtByMobTimestamp() > 0
                        && (viewer.tickCount - viewer.getLastHurtByMobTimestamp()) <= 40
                        && viewer.getLastHurtByMob() instanceof Mob attacker
                        && attacker instanceof Enemy && attacker.isAlive()) {
                    this.rescueCooldown = 100;
                    this.friendshipScore++;
                    viewer.heal(4.0F);
                    sayTo(viewer, "Á! Dám đánh bạn của ta trước mặt ta hả?! XÓA SỔ!");
                    ZenoEraseManager.scheduleEntityErase(sl, attacker);
                    break;
                }
            }
        }

        if (this.hideAndSeekTicks > 0) {
            this.hideAndSeekTicks--;
            if (this.hideAndSeekTicks == 0) {
                if (this.hideAndSeekPlayer != null) {
                    var target = sl.getServer().getPlayerList().getPlayer(this.hideAndSeekPlayer);
                    if (target != null && target.level() == sl) {
                        sayTo(target, "Hết giờ rồi nha~ Lần này ta thắng rồi hì hì!");
                    }
                }
                this.hideAndSeekCooldown = 600;
                this.hideAndSeekPlayer = null;
            }
        }

        // Tương tác khi có 2 Zeno (Hiện Tại & Tương Lai) đứng gần nhau
        this.twinPlayCooldown--;
        if (this.twinPlayCooldown <= 0) {
            this.twinPlayCooldown = 260 + this.random.nextInt(140);
            var twins = sl.getEntitiesOfClass(ZenoEntity.class, this.getBoundingBox().inflate(24.0D),
                    z -> z != this && z.isAlive());
            if (!twins.isEmpty()) {
                ZenoEntity other = twins.get(0);
                if (this.distanceToSqr(other) > 9.0D) {
                    this.getNavigation().moveTo(other, 1.0D);
                } else {
                    this.jumpFromGround();
                    other.jumpFromGround();
                }
                if (this.getId() < other.getId()) {
                    sl.sendParticles(ParticleTypes.HAPPY_VILLAGER, this.getX(), this.getY() + 1.0D, this.getZ(), 8, 0.4, 0.4, 0.4, 0.04);
                    sayToNearby(sl, this.random.nextBoolean()
                            ? "Ồ! Một Toàn Vương nữa kìa! Chúng ta chơi cùng nhau nhé~"
                            : "Hì hì~ Có hai Toàn Vương thì vui gấp đôi luôn nè!");
                    // Tăng tốc sự kiện vui vẻ gấp đôi khi có 2 Zeno
                    this.wildEventCooldown = Math.min(this.wildEventCooldown, 120);
                }
            }
        }

        this.wildEventCooldown--;
        if (this.wildEventCooldown <= 0) {
            this.wildEventCooldown = 260 + this.random.nextInt(160);
            boolean hasNearbyPlayer = false;
            for (ServerPlayer viewer : sl.players()) {
                if (viewer.distanceToSqr(this) <= 24.0D * 24.0D) {
                    hasNearbyPlayer = true;
                    break;
                }
            }
            if (hasNearbyPlayer) {
                runRandomWildEvent(sl);
            }
        }

        this.wildLifeTicks++;

        // Sau ~35s đi dạo: ~40% tỉ lệ Zeno gọi Beerus / Whis / cả 2 xuống chơi cùng
        if (!this.triedGuestSummon && this.wildLifeTicks >= 700) {
            this.triedGuestSummon = true;
            if (this.random.nextFloat() < 0.40F) {
                summonWildGuests(sl);
            }
        }

        // Sai vặt Beerus / Whis nếu đang ở gần
        this.errandCooldown--;
        if (this.errandCooldown <= 0) {
            this.errandCooldown = 360 + this.random.nextInt(180);
            runGuestErrand(sl);
        }

        // Đang chờ quyết định ở lại hay về cùng người đón
        if (this.escortPhaseTicks > 0) {
            this.escortPhaseTicks--;
            if (this.escortPhaseTicks == 0) {
                finishWildDeparture(sl);
            }
            return;
        }

        if (this.wildLifeTicks >= 3600) {
            int roll = this.random.nextInt(100);
            if (roll < 45) {
                finishWildDeparture(sl);
            } else {
                triggerEscortArrival(sl, roll);
            }
        }
    }

    private void summonWildGuests(ServerLevel sl) {
        int mode = this.random.nextInt(3); // 0 = Beerus, 1 = Whis, 2 = Cả 2
        if (mode == 0 || mode == 2) {
            BeerusEntity beerus = ModEntities.BEERUS.get().create(sl);
            if (beerus != null) {
                beerus.moveTo(this.getX() + 3.0D, this.getY(), this.getZ() + 2.0D, this.random.nextFloat() * 360.0F, 0.0F);
                beerus.setTemporaryGuest(1800);
                sl.addFreshEntity(beerus);
                beerus.playArrivalVfx(sl);
            }
        }
        if (mode == 1 || mode == 2) {
            WhisEntity whis = ModEntities.WHIS.get().create(sl);
            if (whis != null) {
                whis.moveTo(this.getX() - 3.0D, this.getY(), this.getZ() + 2.0D, this.random.nextFloat() * 360.0F, 0.0F);
                whis.setTemporaryGuest(1800);
                sl.addFreshEntity(whis);
                whis.playArrivalVfx(sl);
            }
        }
        if (mode == 0) {
            sayToNearby(sl, "Chán quá đi~ Beerus ơi! Mau xuống đây chơi với ta một lát đi!");
        } else if (mode == 1) {
            sayToNearby(sl, "Whis ơi~ Mau mang ít đồ ngọt xuống đây cho ta và bạn nhỏ này đi!");
        } else {
            sayToNearby(sl, "Beerus và Whis ơi! Xuống đây đi dạo chung với ta nè~");
        }
    }

    private void runGuestErrand(ServerLevel sl) {
        var beeruses = sl.getEntitiesOfClass(BeerusEntity.class, this.getBoundingBox().inflate(24.0D));
        if (!beeruses.isEmpty() && this.random.nextBoolean()) {
            var hostiles = sl.getEntitiesOfClass(Mob.class, this.getBoundingBox().inflate(18.0D),
                    m -> m instanceof Enemy && m.isAlive());
            if (!hostiles.isEmpty()) {
                sayToNearby(sl, "Beerus ơi! Bọn quái kia ồn quá, xử lý giúp ta đi~");
                HakaiItem.executeHakai(sl, hostiles.get(0), beeruses.get(0));
            } else {
                sayToNearby(sl, "Beerus! Kiếm cho bạn của ta chút đồ lấp lánh đi nào~");
                ItemEntity gem = new ItemEntity(sl, beeruses.get(0).getX(), beeruses.get(0).getY() + 0.8D, beeruses.get(0).getZ(),
                        new ItemStack(this.random.nextBoolean() ? Items.DIAMOND : Items.EMERALD, 2));
                sl.addFreshEntity(gem);
            }
            return;
        }
        var whises = sl.getEntitiesOfClass(WhisEntity.class, this.getBoundingBox().inflate(24.0D));
        if (!whises.isEmpty()) {
            sayToNearby(sl, "Whis ơi~ Cho bạn nhỏ này ít bánh ngọt và sức mạnh đi!");
            for (ServerPlayer viewer : sl.players()) {
                if (viewer.distanceToSqr(this) <= 24.0D * 24.0D) {
                    viewer.heal(8.0F);
                    viewer.getFoodData().eat(6, 4.0F);
                    viewer.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 600, 1));
                    ItemEntity cake = new ItemEntity(sl, whises.get(0).getX(), whises.get(0).getY() + 0.8D, whises.get(0).getZ(),
                            new ItemStack(Items.COOKIE, 4));
                    sl.addFreshEntity(cake);
                    break;
                }
            }
        }
    }

    private void triggerEscortArrival(ServerLevel sl, int roll) {
        if (roll < 70) {
            WhisEntity whis = ModEntities.WHIS.get().create(sl);
            if (whis != null) {
                whis.moveTo(this.getX() + 2.5D, this.getY(), this.getZ() + 1.5D, 0.0F, 0.0F);
                whis.setTemporaryGuest(200);
                sl.addFreshEntity(whis);
                whis.playArrivalVfx(sl);
            }
            for (ServerPlayer viewer : sl.players()) {
                if (viewer.distanceToSqr(this) <= 24.0D * 24.0D) {
                    viewer.sendSystemMessage(Component.literal("§b§l[Thiên Sứ Whis] §f\"Thưa Ngài Zeno, đã đến giờ dùng trà chiều rồi ạ!\""));
                }
            }
        } else if (roll < 85) {
            for (int side : new int[]{-2, 2}) {
                ZenoGuardEntity guard = ModEntities.ZENO_GUARD.get().create(sl);
                if (guard != null) {
                    guard.moveTo(this.getX() + side, this.getY(), this.getZ() + 1.5D, 0.0F, 0.0F);
                    guard.setTemporaryEscort(200);
                    sl.addFreshEntity(guard);
                    guard.playArrivalVfx(sl);
                }
            }
            for (ServerPlayer viewer : sl.players()) {
                if (viewer.distanceToSqr(this) <= 24.0D * 24.0D) {
                    viewer.sendSystemMessage(Component.literal("§d[Hộ Vệ Toàn Vương] §f\"Thưa Ngài Toàn Vương, xin mời ngài hồi cung!\""));
                }
            }
        } else {
            DaishinkanEntity daishinkan = ModEntities.DAISHINKAN.get().create(sl);
            if (daishinkan != null) {
                daishinkan.moveTo(this.getX() + 2.5D, this.getY(), this.getZ() + 1.5D, 0.0F, 0.0F);
                daishinkan.setTemporaryEscort(200);
                sl.addFreshEntity(daishinkan);
                daishinkan.playArrivalVfx(sl);
            }
            for (ServerPlayer viewer : sl.players()) {
                if (viewer.distanceToSqr(this) <= 24.0D * 24.0D) {
                    viewer.sendSystemMessage(Component.literal("§b§l[Đại Thiên Sứ Daishinkan] §f\"Thưa Ngài Zeno, đã đến lúc xử lý công việc của 12 Vũ Trụ rồi ạ.\""));
                }
            }
        }

        this.escortPhaseTicks = 160; // 8 giây chờ
        if (!this.stayExtended) {
            sayToNearby(sl, "Ưm... Ta chưa muốn về đâu! Ta muốn chơi với bạn này thêm chút nữa cơ~");
            for (ServerPlayer viewer : sl.players()) {
                if (viewer.distanceToSqr(this) <= 24.0D * 24.0D) {
                    SageManager.sendCornerAlert(
                            viewer,
                            "Zeno muốn ở lại chơi thêm! Xin cho Toàn Vương ở lại (+90s)? (Nhấn Y)",
                            0xFFD946EF, 7500, true, ServerboundSageActionPacket.ACTION_DBS_ZENO_STAY
                    );
                }
            }
        }
    }

    private void finishWildDeparture(ServerLevel sl) {
        if (this.friendshipScore >= 2) {
            ServerPlayer nearest = null;
            double bestDist = Double.MAX_VALUE;
            for (ServerPlayer viewer : sl.players()) {
                double d = viewer.distanceToSqr(this);
                if (d <= 24.0D * 24.0D) {
                    viewer.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 3600, 3));
                    viewer.addEffect(new MobEffectInstance(MobEffects.LUCK, 3600, 2));
                    viewer.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 3600, 1));
                    if (d < bestDist) {
                        bestDist = d;
                        nearest = viewer;
                    }
                }
            }
            if (nearest != null) {
                dropWildGift(sl, nearest, true);
            }
            sayToNearby(sl, "Hôm nay chơi với bạn thân vui quá trời luôn~ Ta tặng bạn phước lành Toàn Vương trước khi về cung điện nhé!");
        } else {
            sayToNearby(sl, "Chơi thế đủ rồi ha~ Ta về cung điện đây, tạm biệt!");
        }
        startDeparture();
    }

    private void runRandomWildEvent(ServerLevel sl) {
        int roll = this.random.nextInt(3);
        if (roll == 0) {
            sayToNearby(sl, "Ưm... Tự nhiên bụng đói meo rồi nè~ Ai có đồ ăn ngon cho ta xin một miếng đi!");
        } else if (roll == 1) {
            // Hủy diệt vô tình siêu nhẹ: tối đa 2 quái vật thù địch gần đó, không phá block
            var hostiles = sl.getEntitiesOfClass(Mob.class, this.getBoundingBox().inflate(16.0D),
                    m -> m instanceof Enemy && m.isAlive());
            if (!hostiles.isEmpty()) {
                int count = Math.min(2, hostiles.size());
                for (int i = 0; i < count; i++) {
                    Mob target = hostiles.get(i);
                    sl.sendParticles(ParticleTypes.WITCH, target.getX(), target.getY() + target.getBbHeight() * 0.5, target.getZ(), 8, 0.3, 0.4, 0.3, 0.04);
                    target.discard();
                }
                sl.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.AMETHYST_BLOCK_BREAK, SoundSource.NEUTRAL, 1.0F, 1.4F);
                sayToNearby(sl, "Ơ kìa~ Ta mới phẩy tay nhẹ mà lỡ xóa mất quái vật gần đây rồi, hì hì!");
            }
        } else {
            // Đổi thời tiết (chỉ tạnh mưa) hoặc ban trọng lực nhẹ cục bộ 15s
            if (sl.isRaining() && this.random.nextBoolean()) {
                sl.setWeatherParameters(6000, 0, false, false);
                sayToNearby(sl, "Mưa ướt hết áo của ta rồi! Tạnh mưa ngay đi nào~");
            } else {
                for (ServerPlayer viewer : sl.players()) {
                    if (viewer.distanceToSqr(this) <= 24.0D * 24.0D) {
                        viewer.addEffect(new MobEffectInstance(MobEffects.JUMP, 300, 1));
                        viewer.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 300, 0));
                    }
                }
                sl.sendParticles(ParticleTypes.END_ROD, this.getX(), this.getY() + 1.0D, this.getZ(), 10, 0.5, 0.5, 0.5, 0.05);
                sayToNearby(sl, "Hì hì~ Ta cho chỗ này nhẹ bẫng luôn nè, nhảy thử xem vui lắm đó!");
            }
        }
    }

    private InteractionResult handleWildInteract(ServerLevel sl, Player player, ItemStack held) {
        if (held.has(DataComponents.FOOD)) {
            if (this.feedCooldown > 0) {
                sayTo(player, "Từ từ thôi nào~ Ta đang nhai chưa xong mà!");
                return InteractionResult.CONSUME;
            }
            if (!player.getAbilities().instabuild) {
                held.shrink(1);
            }
            this.feedCooldown = 60;
            this.friendshipScore++;
            if (player instanceof ServerPlayer sp) {
                this.adjustMood(10, sp, "Món ăn ngon quá đi mất~!");
            }
            sl.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.GENERIC_EAT, SoundSource.NEUTRAL, 1.0F, 1.3F);
            sl.sendParticles(ParticleTypes.HEART, this.getX(), this.getY() + 1.1D, this.getZ(), 8, 0.35, 0.35, 0.35, 0.04);
            sayTo(player, "Ngon quá đi mất~! Cảm ơn bạn nhé, ta tặng lại bạn món này nè!");
            dropWildGift(sl, player, false);
            return InteractionResult.CONSUME;
        }

        if (this.hideAndSeekTicks > 0) {
            this.hideAndSeekTicks = 0;
            this.hideAndSeekCooldown = 600;
            this.hideAndSeekPlayer = null;
            this.friendshipScore += 2;
            if (player instanceof ServerPlayer sp) {
                this.adjustMood(18, sp, "Chơi trốn tìm với bạn vui quá~!");
            }
            sl.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.PLAYER_LEVELUP, SoundSource.NEUTRAL, 1.0F, 1.6F);
            sl.sendParticles(ParticleTypes.FIREWORK, this.getX(), this.getY() + 1.0D, this.getZ(), 12, 0.4, 0.5, 0.4, 0.08);
            sayTo(player, "Á! Tìm thấy ta rồi hả?! Giỏi quá đi mất~ Nè, phần thưởng cho bạn thân nè!");
            dropWildGift(sl, player, true);
            return InteractionResult.CONSUME;
        }

        if (!this.wildWishGranted && this.friendshipScore >= 4 && player instanceof ServerPlayer sp) {
            this.wildWishGranted = true;
            this.setWishesLeft(1);
            sayTo(sp, "Hì hì~ Bạn vui tính quá đi mất! Hôm nay ta đặc cách ban cho bạn thân §e1 điều ước§f nhé!");
            ModMessages.sendToPlayer(new ClientboundOpenZenoGuiPacket(this.getId(), 1), sp);
            return InteractionResult.CONSUME;
        }

        if (this.hideAndSeekCooldown <= 0) {
            double angle = this.random.nextDouble() * Math.PI * 2.0D;
            double dist = 12.0D + this.random.nextDouble() * 6.0D;
            double nx = this.getX() + Math.cos(angle) * dist;
            double nz = this.getZ() + Math.sin(angle) * dist;
            int topY = sl.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (int) nx, (int) nz);
            if (topY > sl.getMinBuildHeight()) {
                this.teleportTo(nx, topY, nz);
                sl.playSound(null, nx, topY, nz, SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.NEUTRAL, 1.4F, 1.5F);
                sl.sendParticles(ParticleTypes.END_ROD, nx, topY + 0.8D, nz, 10, 0.4, 0.5, 0.4, 0.04);
                this.hideAndSeekTicks = 400;
                this.hideAndSeekPlayer = player.getUUID();
                sayTo(player, "Hì hì~ Chơi Trốn Tìm với ta nhé! Đố bạn tìm ra ta trong §e20 giây§f đó~");
                return InteractionResult.CONSUME;
            }
        }

        String greet = WILD_GREETINGS.get(this.random.nextInt(WILD_GREETINGS.size()));
        sayTo(player, greet);
        return InteractionResult.CONSUME;
    }

    private void dropWildGift(ServerLevel sl, Player player, boolean bigGift) {
        ItemStack gift;
        if (bigGift) {
            int r = this.random.nextInt(3);
            if (r == 0) {
                gift = new ItemStack(Items.TOTEM_OF_UNDYING);
            } else if (r == 1) {
                gift = new ItemStack(Items.DIAMOND, 3);
            } else {
                gift = new ItemStack(Items.GOLDEN_APPLE, 2);
            }
        } else {
            int r = this.random.nextInt(4);
            if (r == 0) {
                gift = new ItemStack(Items.COOKIE, 4);
            } else if (r == 1) {
                gift = new ItemStack(Items.GOLDEN_CARROT, 2);
            } else if (r == 2) {
                gift = new ItemStack(Items.EMERALD, 2);
            } else {
                player.giveExperiencePoints(50);
                sl.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.9F, 1.3F);
                return;
            }
        }
        ItemEntity drop = new ItemEntity(sl, this.getX(), this.getY() + 0.8D, this.getZ(), gift);
        drop.setPickUpDelay(5);
        sl.addFreshEntity(drop);
        sl.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.NEUTRAL, 0.9F, 1.4F);
    }

    private void ensureAndSyncPartner(ServerLevel sl) {
        ZenoEntity partner = null;
        Optional<UUID> pId = this.entityData.get(DATA_PARTNER_UUID);
        if (pId.isPresent() && sl.getEntity(pId.get()) instanceof ZenoEntity existing && existing.isAlive()) {
            partner = existing;
        }
        if (partner == null) {
            partner = ModEntities.ZENO.get().create(sl);
            if (partner != null) {
                partner.setPartner(true);
                partner.leaderUuid = this.getUUID();
                partner.moveTo(this.getX() + 1.6D, this.getY(), this.getZ(), this.getYRot(), this.getXRot());
                sl.addFreshEntity(partner);
                this.entityData.set(DATA_PARTNER_UUID, Optional.of(partner.getUUID()));
            }
        }
        if (partner != null) {
            partner.leaderUuid = this.getUUID();
            partner.setMoodScore(this.getMoodScore());
            partner.setPalaceHost(this.isPalaceHost());
            partner.palacePlaying = this.palacePlaying;
            if (this.isPalaceHost() && !this.palacePlaying) {
                partner.setNoAi(true);
            } else {
                partner.setNoAi(false);
            }
            partner.setSummoned(this.isSummoned());
            partner.entityData.set(DATA_ANIM_STATE, this.getAnimState());
            partner.entityData.set(DATA_ANIM_TICK, this.getAnimTick());

            // Giữ vị trí song hành kề bên Leader
            double yawRad = Math.toRadians(this.getYRot());
            double sideX = Math.cos(yawRad) * 1.55D;
            double sideZ = Math.sin(yawRad) * 1.55D;
            double tx = this.getX() + sideX;
            double ty = this.getY();
            double tz = this.getZ() + sideZ;
            if (partner.distanceToSqr(tx, ty, tz) > 36.0D) {
                partner.teleportTo(tx, ty, tz);
            } else {
                Vec3 delta = new Vec3(tx - partner.getX(), ty - partner.getY(), tz - partner.getZ());
                partner.setDeltaMovement(delta.scale(0.28D));
            }
            partner.setYRot(this.getYRot());
            partner.setYHeadRot(this.getYHeadRot());
        }
    }

    private void tickPartnerSync(ServerLevel sl) {
        if (this.leaderUuid == null || !(sl.getEntity(this.leaderUuid) instanceof ZenoEntity leader) || !leader.isAlive()) {
            this.discard();
            return;
        }
        this.setNoGravity(true);
    }

    private void updateMoodBossBar(ServerLevel sl) {
        if (this.moodBossBar == null) {
            this.moodBossBar = new ServerBossEvent(
                    Component.literal("§d§lSong Vương Zeno"),
                    BossEvent.BossBarColor.GREEN,
                    BossEvent.BossBarOverlay.NOTCHED_10
            );
        }
        ZenoMood mood = this.getMood();
        this.moodBossBar.setColor(mood.barColor);
        this.moodBossBar.setProgress(this.getMoodScore() / 100.0F);
        this.moodBossBar.setName(Component.literal("§d§lSong Vương Zeno §7— " + mood.chatColor + mood.label + " §f(" + this.getMoodScore() + "%)"));

        for (ServerPlayer sp : sl.players()) {
            if (sp.distanceToSqr(this) <= 32.0D * 32.0D) {
                this.moodBossBar.addPlayer(sp);
            } else {
                this.moodBossBar.removePlayer(sp);
            }
        }
    }

    private void tickHover(ServerLevel sl) {
        if (this.isPalaceHost() && !this.palacePlaying) {
            return;
        }
        this.setNoGravity(true);
        BlockPos below = this.blockPosition();
        int groundY = sl.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, below.getX(), below.getZ());
        double targetY = Math.max(groundY, this.getY() - 2.0D) + 0.45D + Math.sin(this.tickCount * 0.12D) * 0.12D;
        if (Math.abs(this.getY() - groundY) <= 4.5D) {
            double vy = Math.clamp((targetY - this.getY()) * 0.16D, -0.15D, 0.15D);
            Vec3 dm = this.getDeltaMovement();
            this.setDeltaMovement(dm.x, vy, dm.z);
        }
    }

    private void tickMoodDynamics(ServerLevel sl) {
        if (this.moodWarnCooldown > 0) this.moodWarnCooldown--;

        // Nếu người chơi đánh quái gần Zeno -> Zeno xem thích thú (+5 mood mỗi vài giây)
        if (this.tickCount % 40 == 0) {
            for (ServerPlayer viewer : sl.players()) {
                if (viewer.distanceToSqr(this) <= 22.0D * 22.0D && viewer.getLastHurtMobTimestamp() > 0
                        && (viewer.tickCount - viewer.getLastHurtMobTimestamp()) <= 30) {
                    this.adjustMood(5, viewer, null);
                    break;
                }
            }
        }

        if (this.isPalaceHost()) return;

        // Giảm dần tâm trạng khi không có gì vui
        this.moodDecayTicks++;
        if (this.moodDecayTicks >= 120) {
            this.moodDecayTicks = 0;
            int next = Math.max(0, this.getMoodScore() - 2);
            this.setMoodScore(next);

            ZenoMood mood = ZenoMood.fromScore(next);
            if ((mood == ZenoMood.BORED || mood == ZenoMood.ANGRY) && this.moodWarnCooldown <= 0) {
                this.moodWarnCooldown = 260;
                String alert = mood == ZenoMood.ANGRY
                        ? "CẢNH BÁO: Song Vương Zeno sắp nổi giận tạo Vùng Hư Vô (" + next + "%)! Hãy làm Ngài vui ngay!"
                        : "Song Vương Zeno đang thấy chán (" + next + "%). Hãy cho ăn, chơi trốn tìm hoặc chiến đấu mua vui!";
                for (ServerPlayer viewer : sl.players()) {
                    if (viewer.distanceToSqr(this) <= 28.0D * 28.0D) {
                        SageManager.sendCornerAlert(viewer, alert, mood.hexColor, 5500, false, 0);
                    }
                }
                if (mood == ZenoMood.BORED) {
                    sayTwinPair(sl, "Chán quá đi mất... Chẳng có gì vui hết à?", "Ừa, chán quá đi mất...");
                } else {
                    sayTwinPair(sl, "Bực mình rồi đó nha! Có khi xóa chỗ này cho đỡ chán!", "Ừa, xóa đi cho đỡ chán!");
                }
            }

            if (next == 0) {
                triggerSafeVoidZone(sl);
            }
        }
    }

    private void triggerSafeVoidZone(ServerLevel sl) {
        sayTwinPair(sl, "Hết chịu nổi rồi! Tạo Vùng Hư Vô thôi!", "Ừa, tạo Vùng Hư Vô rồi về thôi!");
        // Xóa mob thù địch trong bán kính 24m
        for (Mob mob : sl.getEntitiesOfClass(Mob.class, this.getBoundingBox().inflate(24.0D), m -> m instanceof Enemy && m.isAlive())) {
            ZenoEraseManager.scheduleEntityErase(sl, mob);
        }
        // Biến đổi một số block tự nhiên bề mặt bán kính 4 block thành Hắc Diện Thạch Khóc (có thể phục hồi bằng Tái Thiết Thực Tại)
        BlockPos center = this.blockPosition();
        for (int dx = -4; dx <= 4; dx++) {
            for (int dz = -4; dz <= 4; dz++) {
                if (dx * dx + dz * dz <= 16) {
                    BlockPos p = new BlockPos(center.getX() + dx, center.getY() - 1, center.getZ() + dz);
                    var st = sl.getBlockState(p);
                    if (!st.isAir() && st.getDestroySpeed(sl, p) >= 0.0F && sl.getBlockEntity(p) == null
                            && !st.is(Blocks.BEDROCK) && this.random.nextFloat() < 0.45F) {
                        com.minhphuc.weapons.content.zeno.ZenoPermanentSkillManager.recordVoidBlock(sl, p, st);
                        sl.setBlock(p, Blocks.CRYING_OBSIDIAN.defaultBlockState(), 3);
                    }
                }
            }
        }
        sl.sendParticles(ParticleTypes.WITCH, this.getX(), this.getY() + 1.0D, this.getZ(), 45, 2.5, 1.5, 2.5, 0.08);
        sl.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.WITHER_SPAWN, SoundSource.HOSTILE, 1.4F, 0.7F);
        startDeparture();
    }
}
