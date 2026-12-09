package com.minhphuc.weapons.entity.dbs;

import com.minhphuc.weapons.content.dbs.DragonWishCatalog;
import com.minhphuc.weapons.content.tensura.SageManager;
import com.minhphuc.weapons.network.ClientboundOpenDragonWishPacket;
import com.minhphuc.weapons.network.ModMessages;
import com.minhphuc.weapons.network.ServerboundSageActionPacket;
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
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;
import java.util.UUID;

/**
 * Thực thể Rồng Thần (Shenron Trái Đất & Siêu Rồng Thần Vàng).
 * - Khi triệu hồi bằng 7 Ngọc Rồng: bay lơ lửng oai nghiêm ban điều ước rồi biến mất.
 * - Khi ở chế độ CosmicAmbient trong Cung Điện Zeno: bay lượn ở xa ngoài vũ trụ (chỉ thấy phần đầu/thân).
 */
public class ShenronEntity extends Mob {

    private static final EntityDataAccessor<Boolean> DATA_IS_SUPER =
            SynchedEntityData.defineId(ShenronEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_COSMIC_AMBIENT =
            SynchedEntityData.defineId(ShenronEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> DATA_WISHES_LEFT =
            SynchedEntityData.defineId(ShenronEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Optional<UUID>> DATA_OWNER_UUID =
            SynchedEntityData.defineId(ShenronEntity.class, EntityDataSerializers.OPTIONAL_UUID);

    private double orbitAngle = 0.0D;
    private double orbitCenterX = 0.0D;
    private double orbitCenterZ = 500.0D;
    private int wishPromptCooldown = 15;

    public ShenronEntity(EntityType<? extends Mob> type, Level level) {
        super(type, level);
        this.setNoGravity(true);
        this.setInvulnerable(true);
        this.setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 2000.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0D);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_IS_SUPER, false);
        builder.define(DATA_COSMIC_AMBIENT, false);
        builder.define(DATA_WISHES_LEFT, 1);
        builder.define(DATA_OWNER_UUID, Optional.empty());
    }

    public boolean isSuperShenron() {
        return this.entityData.get(DATA_IS_SUPER);
    }

    public void setSuperShenron(boolean isSuper) {
        this.entityData.set(DATA_IS_SUPER, isSuper);
    }

    public boolean isCosmicAmbient() {
        return this.entityData.get(DATA_COSMIC_AMBIENT);
    }

    public void setCosmicAmbient(boolean ambient, double cx, double cz) {
        this.entityData.set(DATA_COSMIC_AMBIENT, ambient);
        this.orbitCenterX = cx;
        this.orbitCenterZ = cz;
    }

    public int getWishesLeft() {
        return this.entityData.get(DATA_WISHES_LEFT);
    }

    public void setWishesLeft(int wishes) {
        this.entityData.set(DATA_WISHES_LEFT, Math.max(0, wishes));
    }

    public Optional<UUID> getOwnerUuid() {
        return this.entityData.get(DATA_OWNER_UUID);
    }

    public void setOwnerUuid(@Nullable UUID uuid) {
        this.entityData.set(DATA_OWNER_UUID, Optional.ofNullable(uuid));
    }

    @Override
    public void tick() {
        super.tick();
        this.setDeltaMovement(Vec3.ZERO);
        if (this.level().isClientSide()) return;

        if (isCosmicAmbient()) {
            // Bay lượn chậm ở rất xa ngoài vũ trụ Cung Điện Zeno
            this.orbitAngle += 0.004D;
            double radius = 155.0D;
            double nx = this.orbitCenterX + Math.cos(this.orbitAngle) * radius;
            double nz = this.orbitCenterZ + Math.sin(this.orbitAngle) * radius;
            double ny = 105.0D + Math.sin(this.orbitAngle * 2.0D) * 14.0D;
            float yaw = (float) Math.toDegrees(Math.atan2(-Math.sin(this.orbitAngle), Math.cos(this.orbitAngle)));
            this.moveTo(nx, ny, nz, yaw, 0.0F);
            return;
        }

        if (this.tickCount > 3600) {
            // Tự biến mất sau 3 phút nếu không ai ước
            vanishIntoLight();
            return;
        }

        // Tự động nhắc qua Raphael [Y]/[N] để mở bảng điều ước Rồng Thần ngay lập tức (hoặc mỗi 15 giây)
        if (this.getWishesLeft() > 0 && this.getOwnerUuid().isPresent() && this.level() instanceof ServerLevel sl) {
            this.wishPromptCooldown--;
            if (this.wishPromptCooldown <= 0) {
                this.wishPromptCooldown = 300; // 15 giây
                var owner = sl.getServer().getPlayerList().getPlayer(this.getOwnerUuid().get());
                if (owner != null && owner.level() == sl && owner.distanceToSqr(this) <= 40.0D * 40.0D
                        && owner.containerMenu == owner.inventoryMenu) {
                    SageManager.sendCornerAlert(
                            owner,
                            (isSuperShenron() ? "Siêu Rồng Thần" : "Rồng Thần Shenron") + " đang chờ ban điều ước (" + getWishesLeft() + "). Mở bảng điều ước?",
                            isSuperShenron() ? 0xFFFFD43B : 0xFF22C55E,
                            7000, true, ServerboundSageActionPacket.ACTION_DBS_OPEN_SHENRON_WISH
                    );
                }
            }
        }
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND || isCosmicAmbient()) return InteractionResult.PASS;
        if (this.level().isClientSide()) return InteractionResult.SUCCESS;

        if (this.getOwnerUuid().isPresent() && !this.getOwnerUuid().get().equals(player.getUUID())) {
            player.displayClientMessage(Component.literal("§e[Rồng Thần] §cChỉ người triệu hồi mới có thể nêu điều ước!"), true);
            return InteractionResult.CONSUME;
        }
        if (this.getWishesLeft() <= 0) {
            vanishIntoLight();
            return InteractionResult.CONSUME;
        }
        if (player instanceof ServerPlayer sp) {
            ModMessages.sendToPlayer(new ClientboundOpenDragonWishPacket(this.getId(), isSuperShenron(), getWishesLeft()), sp);
        }
        return InteractionResult.CONSUME;
    }

    public void handleWish(ServerPlayer player, String wishId) {
        if (isCosmicAmbient() || getWishesLeft() <= 0) return;
        if (getOwnerUuid().isPresent() && !getOwnerUuid().get().equals(player.getUUID())) return;

        if (!DragonWishCatalog.executeWish(player, this, isSuperShenron(), wishId)) return;

        int left = Math.max(0, getWishesLeft() - 1);
        setWishesLeft(left);
        if (left <= 0) {
            player.sendSystemMessage(Component.literal(isSuperShenron()
                    ? "§e§l[SIÊU RỒNG THẦN] §f\"Điều ước đã hoàn thành... Ta đi đây!\""
                    : "§a§l[RỒNG THẦN SHENRON] §f\"Điều ước của ngươi đã thành hiện thực. Hẹn gặp lại!\""
            ));
            vanishIntoLight();
        }
    }

    private void vanishIntoLight() {
        if (this.level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.END_ROD, this.getX(), this.getY() + 2.0, this.getZ(), 100, 3.0, 4.0, 3.0, 0.12);
            sl.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.BEACON_DEACTIVATE, SoundSource.NEUTRAL, 1.8F, 0.8F);
        }
        this.discard();
    }

    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        return true;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double dist) {
        return false;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("IsSuper", isSuperShenron());
        tag.putBoolean("CosmicAmbient", isCosmicAmbient());
        tag.putInt("WishesLeft", getWishesLeft());
        tag.putDouble("OrbitCenterX", this.orbitCenterX);
        tag.putDouble("OrbitCenterZ", this.orbitCenterZ);
        getOwnerUuid().ifPresent(id -> tag.putUUID("OwnerUuid", id));
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setSuperShenron(tag.getBoolean("IsSuper"));
        setCosmicAmbient(tag.getBoolean("CosmicAmbient"), tag.getDouble("OrbitCenterX"), tag.getDouble("OrbitCenterZ"));
        if (tag.contains("WishesLeft")) setWishesLeft(tag.getInt("WishesLeft"));
        if (tag.hasUUID("OwnerUuid")) setOwnerUuid(tag.getUUID("OwnerUuid"));
    }
}
