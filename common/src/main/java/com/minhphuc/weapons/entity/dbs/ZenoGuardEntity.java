package com.minhphuc.weapons.entity.dbs;

import com.minhphuc.weapons.content.zeno.ZenoEraseManager;
import com.minhphuc.weapons.content.zeno.ZenoMood;
import com.minhphuc.weapons.entity.zeno.ZenoEntity;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * 2 Hộ Vệ Toàn Vương đứng hai bên ngai vàng và bảo kê Zeno / chủ nhân Ấn Ký Bạn Thân.
 */
public class ZenoGuardEntity extends PathfinderMob {

    private int temporaryLifeTicks = -1;
    private int guardActionCooldown = 0;
    @Nullable
    private UUID protectedPlayerUuid = null;

    public ZenoGuardEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        this.setPersistenceRequired();
        this.setInvulnerable(true);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new LookAtPlayerGoal(this, Player.class, 10.0F));
        this.goalSelector.addGoal(2, new RandomLookAroundGoal(this));
    }

    public void setTemporaryEscort(int ticks) {
        this.temporaryLifeTicks = ticks;
    }

    public void setProtectedPlayerUuid(@Nullable UUID uuid) {
        this.protectedPlayerUuid = uuid;
    }

    public void playArrivalVfx(ServerLevel sl) {
        sl.sendParticles(ParticleTypes.END_ROD, this.getX(), this.getY() + 1.0D, this.getZ(), 16, 0.4, 0.8, 0.4, 0.04);
        sl.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.BEACON_POWER_SELECT, SoundSource.NEUTRAL, 1.0F, 1.6F);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level() instanceof ServerLevel sl && this.temporaryLifeTicks > 0) {
            this.temporaryLifeTicks--;
            if (this.temporaryLifeTicks == 0) {
                sl.sendParticles(ParticleTypes.END_ROD, this.getX(), this.getY() + 1.0D, this.getZ(), 12, 0.3, 0.7, 0.3, 0.04);
                this.discard();
                return;
            }
        }
        if (this.level() instanceof ServerLevel sl) {
            if (this.guardActionCooldown > 0) this.guardActionCooldown--;
            if (this.guardActionCooldown <= 0) {
                this.guardActionCooldown = 25;
                // Trừng phạt quái vật thù địch lại gần Zeno hoặc người được bảo hộ
                for (Mob enemy : sl.getEntitiesOfClass(Mob.class, this.getBoundingBox().inflate(10.0D),
                        m -> m instanceof Enemy && m.isAlive())) {
                    ZenoEraseManager.scheduleEntityErase(sl, enemy);
                    break;
                }
                // Nếu Zeno gần đó đang Bored/Angry -> đẩy lùi người chơi tiến quá sát để bảo vệ Zeno
                var zenos = sl.getEntitiesOfClass(ZenoEntity.class, this.getBoundingBox().inflate(10.0D), z -> !z.isPartner());
                if (!zenos.isEmpty()) {
                    ZenoEntity z = zenos.get(0);
                    if (z.getMood() == ZenoMood.BORED || z.getMood() == ZenoMood.ANGRY) {
                        for (ServerPlayer sp : sl.players()) {
                            if (!sp.isCreative() && sp.distanceToSqr(z) < 9.0D && !sp.getUUID().equals(this.protectedPlayerUuid)) {
                                Vec3 push = sp.position().subtract(z.position()).normalize().scale(0.9D);
                                sp.setDeltaMovement(push.x, 0.35D, push.z);
                                sp.hurtMarked = true;
                                sp.displayClientMessage(Component.literal("§d[Hộ Vệ Toàn Vương] §c\"Ngài Zeno đang không vui, xin giữ khoảng cách!\""), true);
                            }
                        }
                    }
                }
            }
        }
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 2000.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0D);
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (!this.level().isClientSide()) {
            player.sendSystemMessage(Component.literal("§d[Hộ Vệ Toàn Vương] §f\"Xin giữ lễ nghi trước mặt Ngài Zeno.\""));
        }
        return InteractionResult.sidedSuccess(this.level().isClientSide());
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
    public void kill() {
    }

    @Override
    public boolean removeWhenFarAway(double dist) {
        return false;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("TempLifeTicks", this.temporaryLifeTicks);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("TempLifeTicks")) {
            this.temporaryLifeTicks = tag.getInt("TempLifeTicks");
        }
    }
}
