package com.minhphuc.weapons.entity.dbs;

import com.minhphuc.weapons.entity.ModEntities;
import com.minhphuc.weapons.init.ModItems;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Thực thể Ngọc Rồng 3D đặt trong thế giới:
 * - Ngọc Rồng Trái Đất: nhỏ (~0.45 block).
 * - Ngọc Rồng Siêu Cấp: khổng lồ (~2.0 block, có thể lơ lửng trên trời Hành Tinh Beerus).
 * Khi tụ đủ 7 viên (1★–7★) cùng loại gần nhau và người chơi click phải -> Triệu hồi Rồng Thần 3D!
 */
public class DragonBallEntity extends Entity {

    private static final EntityDataAccessor<Boolean> DATA_IS_SUPER =
            SynchedEntityData.defineId(DragonBallEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> DATA_STARS =
            SynchedEntityData.defineId(DragonBallEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_FLOATING_DECOR =
            SynchedEntityData.defineId(DragonBallEntity.class, EntityDataSerializers.BOOLEAN);

    public DragonBallEntity(EntityType<?> type, Level level) {
        super(type, level);
        this.blocksBuilding = true;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(DATA_IS_SUPER, false);
        builder.define(DATA_STARS, 1);
        builder.define(DATA_FLOATING_DECOR, false);
    }

    public boolean isSuperBall() {
        return this.entityData.get(DATA_IS_SUPER);
    }

    public void setSuperBall(boolean isSuper) {
        this.entityData.set(DATA_IS_SUPER, isSuper);
        this.refreshDimensions();
    }

    public int getStars() {
        return this.entityData.get(DATA_STARS);
    }

    public void setStars(int stars) {
        this.entityData.set(DATA_STARS, Math.clamp(stars, 1, 7));
    }

    public boolean isFloatingDecor() {
        return this.entityData.get(DATA_FLOATING_DECOR);
    }

    public void setFloatingDecor(boolean decor) {
        this.entityData.set(DATA_FLOATING_DECOR, decor);
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        float s = isSuperBall() ? 2.0F : 0.45F;
        return EntityDimensions.scalable(s, s);
    }

    @Override
    public boolean isPickable() {
        return true;
    }

    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        return true;
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level() instanceof ServerLevel sl && this.tickCount % 12 == 0) {
            sl.sendParticles(ParticleTypes.END_ROD, this.getX(), this.getY() + (isSuperBall() ? 1.0 : 0.25), this.getZ(),
                    1, isSuperBall() ? 0.6 : 0.15, isSuperBall() ? 0.6 : 0.15, isSuperBall() ? 0.6 : 0.15, 0.01);
        }
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND || this.level().isClientSide() || !(this.level() instanceof ServerLevel sl)) {
            return InteractionResult.sidedSuccess(this.level().isClientSide());
        }
        if (isFloatingDecor()) {
            player.displayClientMessage(Component.literal("§6§l[Ngọc Rồng Siêu Cấp " + getStars() + "★] §fQuả cầu khổng lồ lơ lửng quanh Hành Tinh Thần Hủy Diệt!"), true);
            return InteractionResult.CONSUME;
        }

        if (player.isShiftKeyDown()) {
            // Nhặt lại vào túi đồ
            ItemStack drop = new ItemStack(getItemFor(isSuperBall(), getStars()));
            if (!player.getInventory().add(drop)) {
                sl.addFreshEntity(new ItemEntity(sl, this.getX(), this.getY() + 0.3, this.getZ(), drop));
            }
            this.discard();
            return InteractionResult.CONSUME;
        }

        // Kiểm tra xem quanh đây (8m) đã đủ 7 viên 1★–7★ cùng loại chưa
        List<DragonBallEntity> nearby = sl.getEntitiesOfClass(DragonBallEntity.class,
                new AABB(this.position(), this.position()).inflate(8.0D),
                b -> b.isAlive() && !b.isFloatingDecor() && b.isSuperBall() == this.isSuperBall());
        Set<Integer> stars = new HashSet<>();
        for (DragonBallEntity b : nearby) {
            stars.add(b.getStars());
        }

        if (stars.size() < 7) {
            player.displayClientMessage(Component.literal("§6[Ngọc Rồng] §eHiện có §f" + stars.size() + "/7 §eviên "
                    + (isSuperBall() ? "Siêu Cấp" : "Trái Đất") + " ở đây! (Shift + Chuột Phải để nhặt lại)"), true);
            return InteractionResult.CONSUME;
        }

        summonDragonFromBalls(sl, player, nearby, this.isSuperBall());
        return InteractionResult.CONSUME;
    }

    public static void summonDragonFromBalls(ServerLevel sl, Player summoner, List<DragonBallEntity> balls, boolean isSuper) {
        Set<Integer> consumedStars = new HashSet<>();
        double cx = 0, cy = 0, cz = 0;
        int count = 0;
        for (DragonBallEntity b : balls) {
            if (consumedStars.add(b.getStars())) {
                cx += b.getX();
                cy += b.getY();
                cz += b.getZ();
                count++;
                b.discard();
                if (consumedStars.size() >= 7) break;
            }
        }
        if (count == 0) return;
        cx /= count;
        cy /= count;
        cz /= count;

        // Làm tối bầu trời nếu ở Overworld
        if (!isSuper) {
            sl.setDayTime(15000L);
        }

        ShenronEntity dragon = ModEntities.SHENRON.get().create(sl);
        if (dragon != null) {
            dragon.moveTo(cx, cy + (isSuper ? 6.0D : 2.5D), cz, summoner.getYRot() + 180.0F, 0.0F);
            dragon.setSuperShenron(isSuper);
            dragon.setOwnerUuid(summoner.getUUID());
            dragon.setWishesLeft(isSuper ? 2 : 1);
            sl.addFreshEntity(dragon);
        }

        sl.sendParticles(ParticleTypes.END_ROD, cx, cy + 2.0, cz, 80, 2.0, 4.0, 2.0, 0.12);
        sl.playSound(null, cx, cy, cz, SoundEvents.ENDER_DRAGON_GROWL, SoundSource.NEUTRAL, 2.2F, isSuper ? 0.65F : 0.9F);
        if (summoner instanceof ServerPlayer sp) {
            sp.displayClientMessage(Component.literal(isSuper
                    ? "§e§l[SIÊU RỒNG THẦN] §f\"Hỡi kẻ đã gom đủ 7 Ngọc Rồng Siêu Cấp... Hãy nói điều ước của ngươi!\""
                    : "§a§l[RỒNG THẦN SHENRON] §f\"Kẻ đã triệu hồi ta... Hãy nêu lên điều ước của ngươi!\""), false);
        }
    }

    public static Item getItemFor(boolean isSuper, int stars) {
        int s = Math.clamp(stars, 1, 7);
        if (isSuper) {
            return switch (s) {
                case 1 -> ModItems.SUPER_DRAGON_BALL_1.get();
                case 2 -> ModItems.SUPER_DRAGON_BALL_2.get();
                case 3 -> ModItems.SUPER_DRAGON_BALL_3.get();
                case 4 -> ModItems.SUPER_DRAGON_BALL_4.get();
                case 5 -> ModItems.SUPER_DRAGON_BALL_5.get();
                case 6 -> ModItems.SUPER_DRAGON_BALL_6.get();
                default -> ModItems.SUPER_DRAGON_BALL_7.get();
            };
        }
        return switch (s) {
            case 1 -> ModItems.EARTH_DRAGON_BALL_1.get();
            case 2 -> ModItems.EARTH_DRAGON_BALL_2.get();
            case 3 -> ModItems.EARTH_DRAGON_BALL_3.get();
            case 4 -> ModItems.EARTH_DRAGON_BALL_4.get();
            case 5 -> ModItems.EARTH_DRAGON_BALL_5.get();
            case 6 -> ModItems.EARTH_DRAGON_BALL_6.get();
            default -> ModItems.EARTH_DRAGON_BALL_7.get();
        };
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        setSuperBall(tag.getBoolean("IsSuper"));
        setStars(tag.contains("Stars") ? tag.getInt("Stars") : 1);
        setFloatingDecor(tag.getBoolean("FloatingDecor"));
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putBoolean("IsSuper", isSuperBall());
        tag.putInt("Stars", getStars());
        tag.putBoolean("FloatingDecor", isFloatingDecor());
    }
}
