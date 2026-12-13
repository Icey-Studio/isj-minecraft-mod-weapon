package com.minhphuc.weapons.entity.dbs;

import com.minhphuc.weapons.content.dbs.DragonBallDimensionManager;
import com.minhphuc.weapons.content.dbs.UltraInstinctManager;
import com.minhphuc.weapons.content.tensura.SageManager;
import com.minhphuc.weapons.network.ServerboundSageActionPacket;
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
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Thiên Sứ Whis (Angel Whis):
 * - Luôn né được 100% mọi đòn đánh (không mất máu, không đánh lại).
 * - Hay đi cùng Thần Hủy Diệt Beerus hoặc đi dạo riêng, thoại phong phú.
 * - Huấn luyện người chơi mở khóa Bản Năng Vô Cực & đưa người chơi du hành qua các chiều không gian.
 */
public class WhisEntity extends PathfinderMob {

    private static final List<String> LINES = List.of(
            "Ô hô hô~ Thật là một thế giới thú vị đấy chứ?",
            "Ngài Beerus lại ngủ quên nữa rồi... Đúng là hết cách với ngài ấy mà.",
            "Muốn chạm được vào ta ư? Cơ thể ngươi vẫn còn suy nghĩ nhiều quá đấy~",
            "Ở đây có món tráng miệng nào ngon không nhỉ? Bánh pudding chẳng hạn~",
            "Bản Năng Vô Cực là khi từng bộ phận cơ thể tự phản xạ mà không cần qua não bộ!"
    );

    private int chatCooldown = 200;
    private int temporaryLifeTicks = -1;
    private int playerHitCount = 0;
    private int playerHitResetTicks = 0;
    private int aggroPullCooldown = 120;

    public WhisEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        this.setPersistenceRequired();
        this.setInvulnerable(true);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 1000.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.28D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0D);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new WaterAvoidingRandomStrollGoal(this, 0.85D));
        this.goalSelector.addGoal(2, new LookAtPlayerGoal(this, Player.class, 10.0F));
        this.goalSelector.addGoal(3, new RandomLookAroundGoal(this));
    }

    public void setTemporaryGuest(int ticks) {
        this.temporaryLifeTicks = ticks;
    }

    public void playArrivalVfx(ServerLevel sl) {
        sl.sendParticles(ParticleTypes.END_ROD, this.getX(), this.getY() + 1.0D, this.getZ(), 20, 0.4, 0.9, 0.4, 0.06);
        sl.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.NEUTRAL, 1.3F, 1.4F);
        sl.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.BEACON_ACTIVATE, SoundSource.NEUTRAL, 0.9F, 1.7F);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level() instanceof ServerLevel sl) {
            if (this.playerHitResetTicks > 0) {
                this.playerHitResetTicks--;
                if (this.playerHitResetTicks == 0) this.playerHitCount = 0;
            }

            this.aggroPullCooldown--;
            if (this.aggroPullCooldown <= 0) {
                this.aggroPullCooldown = 120;
                for (Mob mob : sl.getEntitiesOfClass(Mob.class, this.getBoundingBox().inflate(12.0D),
                        m -> m instanceof Enemy && m.isAlive() && m.getTarget() == null)) {
                    if (this.random.nextFloat() < 0.20F) {
                        mob.setTarget(this);
                    }
                }
            }

            // Nếu có Beerus ở gần thì đi theo cạnh Beerus
            if (this.tickCount % 40 == 0) {
                var beerusList = sl.getEntitiesOfClass(BeerusEntity.class, new AABB(this.position(), this.position()).inflate(28.0D));
                if (!beerusList.isEmpty()) {
                    BeerusEntity beerus = beerusList.get(0);
                    if (this.distanceToSqr(beerus) > 25.0D) {
                        this.getNavigation().moveTo(beerus, 1.0D);
                    }
                }
            }
            this.chatCooldown--;
            if (this.chatCooldown <= 0) {
                this.chatCooldown = 340 + this.random.nextInt(260);
                String line = LINES.get(this.random.nextInt(LINES.size()));
                for (ServerPlayer p : sl.players()) {
                    if (p.distanceToSqr(this) <= 18.0D * 18.0D) {
                        p.sendSystemMessage(Component.literal("§b§l[Thiên Sứ Whis] §f\"" + line + "\""));
                    }
                }
            }

            if (this.temporaryLifeTicks > 0) {
                this.temporaryLifeTicks--;
                if (this.temporaryLifeTicks == 0) {
                    sl.sendParticles(ParticleTypes.END_ROD, this.getX(), this.getY() + 1.0D, this.getZ(), 16, 0.4, 0.8, 0.4, 0.06);
                    sl.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.BEACON_DEACTIVATE, SoundSource.NEUTRAL, 0.9F, 1.7F);
                    this.discard();
                }
            }
        }
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (this.level().isClientSide() || !(player instanceof ServerPlayer sp)) return InteractionResult.SUCCESS;

        var dim = sp.level().dimension();
        if (dim.equals(DragonBallDimensionManager.ZENO_PALACE_KEY)) {
            SageManager.sendCornerAlert(sp, "Whis: \"Ta đưa ngươi quay về Trái Đất nhé?\" (Nhấn Y để bay về)", 0xFF38BDF8, 7000, true, ServerboundSageActionPacket.ACTION_DBS_RETURN_EARTH);
            return InteractionResult.CONSUME;
        }

        if (dim.equals(DragonBallDimensionManager.BEERUS_PLANET_KEY)) {
            if (!UltraInstinctManager.isUnlocked(sp)) {
                UltraInstinctManager.unlock(sp);
                sp.sendSystemMessage(Component.literal("§b§l[Thiên Sứ Whis] §f\"Tuyệt lắm! Ngươi đã lĩnh ngộ được §bBản Năng Vô Cực (Ultra Instinct)§f rồi đấy!\""));
            } else if (sp.isShiftKeyDown()) {
                SageManager.sendCornerAlert(sp, "Whis: \"Ngươi muốn tới Cung Điện Toàn Vương Zeno không?\" (Y = Đi ngay)", 0xFFD946EF, 7000, true, ServerboundSageActionPacket.ACTION_DBS_GO_ZENO_WHIS);
            } else {
                SageManager.sendCornerAlert(sp, "Whis: \"Ngươi muốn về Trái Đất hay lên Cung Điện Zeno?\" (Y = Về Trái Đất | Shift+Click = Tới Zeno)", 0xFF38BDF8, 7000, true, ServerboundSageActionPacket.ACTION_DBS_RETURN_EARTH);
            }
            return InteractionResult.CONSUME;
        }

        // Ở Overworld: cho đồ ăn ngon hoặc Shift+Click để bay lên Hành Tinh Beerus
        var held = sp.getMainHandItem();
        if (held.is(Items.CAKE) || held.is(Items.PUMPKIN_PIE) || held.is(Items.COOKIE) || held.is(Items.GOLDEN_APPLE)) {
            if (!sp.isCreative()) held.shrink(1);
            sp.sendSystemMessage(Component.literal("§b§l[Thiên Sứ Whis] §f\"Ôi chao~ Ngon tuyệt cú mèo! Để ta đưa ngươi lên Hành Tinh Thần Hủy Diệt nhé!\""));
            DragonBallDimensionManager.travelWithPlasmaCinematic(sp, DragonBallDimensionManager.BEERUS_PLANET_KEY, false, DragonBallDimensionManager.CompanionType.WHIS);
            return InteractionResult.CONSUME;
        }

        if (this.temporaryLifeTicks > 0 && !sp.isShiftKeyDown()) {
            sp.setHealth(sp.getMaxHealth());
            sp.getFoodData().eat(20, 20.0F);
            sp.removeEffect(MobEffects.POISON);
            sp.removeEffect(MobEffects.WITHER);
            sp.removeEffect(MobEffects.WEAKNESS);
            sp.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
            sp.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 1200, 1));
            sp.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 1200, 1));
            sp.level().playSound(null, sp.getX(), sp.getY(), sp.getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0F, 1.5F);
            sp.sendSystemMessage(Component.literal("§b§l[Thiên Sứ Whis] §f\"Ô hô hô~ Để ta hồi phục và ban phước Thiên Sứ cho ngươi nhé! (Shift+Click để hỏi lên Hành Tinh Beerus)\""));
            return InteractionResult.CONSUME;
        }

        SageManager.sendCornerAlert(sp, "Whis: \"Ngươi muốn theo ta lên Hành Tinh Thần Hủy Diệt không?\" (Nhấn Y để khởi hành)", 0xFF38BDF8, 7000, true, ServerboundSageActionPacket.ACTION_DBS_GO_BEERUS);
        return InteractionResult.CONSUME;
    }

    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        return true;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        // Whis luôn né được 100%, không đánh lại
        if (this.level() instanceof ServerLevel sl) {
            double ox = (this.random.nextDouble() - 0.5D) * 2.5D;
            double oz = (this.random.nextDouble() - 0.5D) * 2.5D;
            this.teleportTo(this.getX() + ox, this.getY(), this.getZ() + oz);
            sl.sendParticles(ParticleTypes.END_ROD, this.getX(), this.getY() + 1.0, this.getZ(), 12, 0.3, 0.5, 0.3, 0.06);
            sl.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.NEUTRAL, 0.6F, 1.8F);
            if (source.getEntity() instanceof ServerPlayer sp) {
                this.playerHitCount++;
                this.playerHitResetTicks = 200;
                if (this.playerHitCount >= 3) {
                    this.playerHitCount = 0;
                    if (this.random.nextBoolean()) {
                        sp.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 4));
                        sp.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 100, 1));
                    } else {
                        sp.push(0.0D, 1.15D, 0.0D);
                        sp.hurtMarked = true;
                        sp.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 60, 0));
                    }
                    sp.sendSystemMessage(Component.literal("§b§l[Thiên Sứ Whis] §f\"Ô hô hô~ Ngươi có vẻ rảnh rỗi quá nhỉ? Nghỉ ngơi một chút đi nhé~\""));
                    return false;
                }
                sp.displayClientMessage(Component.literal("§b§l[Thiên Sứ Whis] §f\"Ô hô~ Chậm quá đấy, đòn đó không chạm nổi vào ta đâu!\""), true);
            } else if (source.getEntity() instanceof LivingEntity mob && !(mob instanceof BeerusEntity) && !(mob instanceof DaishinkanEntity)) {
                Vec3 push = mob.position().subtract(this.position()).normalize().scale(2.0D);
                mob.push(push.x, 0.65D, push.z);
            }
        }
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
