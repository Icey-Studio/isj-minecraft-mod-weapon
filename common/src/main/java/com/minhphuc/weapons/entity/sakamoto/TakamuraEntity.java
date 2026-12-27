package com.minhphuc.weapons.entity.sakamoto;

import com.minhphuc.weapons.config.SkillVisualConfig;
import com.minhphuc.weapons.content.zeno.ZenoPermanentSkillManager;
import com.minhphuc.weapons.data.EntityDataHelper;
import com.minhphuc.weapons.init.ModItems;
import com.minhphuc.weapons.network.ClientboundCinematicSkillPacket;
import com.minhphuc.weapons.network.ClientboundOpenTakamuraPacket;
import com.minhphuc.weapons.network.ModMessages;
import net.minecraft.core.particles.DustParticleOptions;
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
import net.minecraft.world.BossEvent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.List;
import java.util.UUID;

/**
 * TAKAMURA (SAKAMOTO DAYS)
 * - Trung lập cho đến khi bị tấn công hoặc khi người chơi chọn chế độ qua menu Chuột Phải:
 *   1. Luyện Tập Kiếm Đạo (Không chết, tăng thanh Thông Thạo Kiếm Đạo -> Buff vĩnh viễn)
 *   2. Thách Đấu Sinh Tử (Full Boss 2 Phase, 6 Tuyệt Kỹ + 3 Nội Tại Phản Ứng)
 * - Tự động rút kiếm quét sạch mob thù địch lại gần trong 0.5s.
 * - Đánh bại ở Sinh Tử: Rớt Katana Takamura + mở khóa Skill Vĩnh Viễn "Vô Thanh Nhất Trảm" (chết không mất).
 */
public class TakamuraEntity extends Monster {

    public static final int MODE_NEUTRAL = 0;
    public static final int MODE_TRAINING = 1;
    public static final int MODE_DEATHMATCH = 2;

    private static final EntityDataAccessor<Integer> DATA_MODE =
            SynchedEntityData.defineId(TakamuraEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_PHASE2 =
            SynchedEntityData.defineId(TakamuraEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_SWORD_DRAWN =
            SynchedEntityData.defineId(TakamuraEntity.class, EntityDataSerializers.BOOLEAN);

    private static final DustParticleOptions CRIMSON_SLASH_DUST = new DustParticleOptions(new Vector3f(0.85F, 0.12F, 0.18F), 1.6F);
    private static final DustParticleOptions SILVER_SLASH_DUST = new DustParticleOptions(new Vector3f(0.92F, 0.95F, 1.0F), 1.5F);

    private final ServerBossEvent bossEvent = new ServerBossEvent(
            Component.literal("§7§l[ORDER] §f§lTakamura"),
            BossEvent.BossBarColor.WHITE,
            BossEvent.BossBarOverlay.NOTCHED_10
    );

    private UUID trainerUuid;
    private int skillCooldown = 30;
    private int skillRot = 0;
    private int counterCooldown = 0;
    private int drawAnimTicks = 0;

    // Delayed Silent Iai Slash
    private Vec3 pendingCutStart;
    private Vec3 pendingCutEnd;
    private int pendingCutTicks = 0;

    public TakamuraEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.xpReward = 2500;
        this.setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 2800.0D)
                .add(Attributes.ATTACK_DAMAGE, 38.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.42D)
                .add(Attributes.ARMOR, 22.0D)
                .add(Attributes.ARMOR_TOUGHNESS, 12.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0D)
                .add(Attributes.FOLLOW_RANGE, 48.0D);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_MODE, MODE_NEUTRAL);
        builder.define(DATA_PHASE2, false);
        builder.define(DATA_SWORD_DRAWN, false);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.35D, true));
        this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.75D));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 12.0F));
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
    }

    public int getCombatMode() {
        return this.entityData.get(DATA_MODE);
    }

    public void setCombatMode(int mode) {
        this.entityData.set(DATA_MODE, mode);
        if (mode == MODE_NEUTRAL) {
            this.setTarget(null);
            this.bossEvent.setVisible(false);
        } else {
            this.bossEvent.setVisible(true);
            this.bossEvent.setName(mode == MODE_TRAINING
                    ? Component.literal("§b§l[LUYỆN TẬP] §f§lSư Phụ Takamura")
                    : Component.literal(isPhase2() ? "§4§l[SÁT Ý BÙNG NỔ] §f§lTakamura" : "§7§l[ORDER] §f§lTakamura"));
            this.bossEvent.setColor(mode == MODE_TRAINING ? BossEvent.BossBarColor.BLUE : (isPhase2() ? BossEvent.BossBarColor.RED : BossEvent.BossBarColor.WHITE));
        }
    }

    public boolean isPhase2() {
        return this.entityData.get(DATA_PHASE2);
    }

    public boolean isSwordDrawn() {
        return this.entityData.get(DATA_SWORD_DRAWN);
    }

    public void triggerSwordDraw(int ticks) {
        this.entityData.set(DATA_SWORD_DRAWN, true);
        this.drawAnimTicks = Math.max(this.drawAnimTicks, ticks);
    }

    public void startTraining(ServerPlayer player) {
        this.trainerUuid = player.getUUID();
        this.setHealth(this.getMaxHealth());
        setCombatMode(MODE_TRAINING);
        this.setTarget(player);
        triggerSwordDraw(40);
        int mastery = EntityDataHelper.getCustomData(player).getInt("TakamuraSwordMastery");
        player.sendSystemMessage(Component.literal("§b§l[TAKAMURA - LUYỆN TẬP] §f\"...Hãy rút kiếm ra. Ta sẽ không lấy mạng ngươi trong buổi tập này.\" §7(Thông Thạo: §e" + mastery + "%§7)"));
    }

    public void startDeathmatch(ServerPlayer player) {
        this.trainerUuid = null;
        setCombatMode(MODE_DEATHMATCH);
        this.setTarget(player);
        triggerSwordDraw(60);
        if (this.level() instanceof ServerLevel sl) {
            sl.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.WITHER_SPAWN, SoundSource.HOSTILE, 1.1F, 1.4F);
        }
        player.sendSystemMessage(Component.literal("§4§l[TAKAMURA - SINH TỬ] §f\"...Ngươi nghĩ ta đã già yếu lú lẫn rồi sao?\""));
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (!this.level().isClientSide() && player instanceof ServerPlayer sp) {
            if (getCombatMode() == MODE_DEATHMATCH) {
                sp.displayClientMessage(Component.literal("§c⚠ Takamura đang ở trạng thái Thách Đấu Sinh Tử!"), true);
                return InteractionResult.PASS;
            }
            int mastery = EntityDataHelper.getCustomData(sp).getInt("TakamuraSwordMastery");
            ModMessages.sendToPlayer(new ClientboundOpenTakamuraPacket(this.getId(), mastery), sp);
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.sidedSuccess(this.level().isClientSide());
    }

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        this.bossEvent.addPlayer(player);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        this.bossEvent.removePlayer(player);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (this.level().isClientSide() || !(this.level() instanceof ServerLevel sl)) return;

        this.bossEvent.setProgress(this.getHealth() / this.getMaxHealth());
        if (this.counterCooldown > 0) this.counterCooldown--;
        if (this.drawAnimTicks > 0) {
            this.drawAnimTicks--;
            if (this.drawAnimTicks == 0 && getCombatMode() == MODE_NEUTRAL) {
                this.entityData.set(DATA_SWORD_DRAWN, false);
            }
        }

        // Xóa hiệu ứng bất lợi (ý chí kiếm đạo tuyệt đối)
        if (this.tickCount % 10 == 0 && !this.getActiveEffects().isEmpty()) {
            this.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
            this.removeEffect(MobEffects.WEAKNESS);
            this.removeEffect(MobEffects.BLINDNESS);
            this.removeEffect(MobEffects.POISON);
            this.removeEffect(MobEffects.WITHER);
        }

        // 1) Nội tại: Tự chém đôi mọi đạn đạo thù địch bay tới (mỗi 2 ticks)
        if (this.tickCount % 2 == 0) {
            List<Projectile> projectiles = sl.getEntitiesOfClass(Projectile.class, this.getBoundingBox().inflate(4.5D),
                    p -> p.isAlive() && p.getOwner() != this);
            for (Projectile proj : projectiles) {
                triggerSwordDraw(25);
                sl.sendParticles(ParticleTypes.SWEEP_ATTACK, proj.getX(), proj.getY(), proj.getZ(), 1, 0, 0, 0, 0);
                sl.sendParticles(ParticleTypes.CRIT, proj.getX(), proj.getY(), proj.getZ(), 6, 0.15, 0.15, 0.15, 0.1);
                sl.playSound(null, proj.getX(), proj.getY(), proj.getZ(), SoundEvents.ANVIL_PLACE, SoundSource.HOSTILE, 0.5F, 2.0F);
                proj.discard();
            }
        }

        // 2) Tự động quét sạch mob thù địch lại gần trong 0.5s (kể cả khi Trung lập)
        if (this.tickCount % 10 == 0) {
            List<Mob> nearbyHostiles = sl.getEntitiesOfClass(Mob.class, this.getBoundingBox().inflate(7.5D),
                    m -> m != this && m.isAlive() && m instanceof Enemy && !(m instanceof TakamuraEntity));
            if (!nearbyHostiles.isEmpty()) {
                triggerSwordDraw(30);
                sl.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.HOSTILE, 1.4F, 1.7F);
                for (Mob mob : nearbyHostiles) {
                    mob.hurt(sl.damageSources().mobAttack(this), 180.0F);
                    sl.sendParticles(ParticleTypes.SWEEP_ATTACK, mob.getX(), mob.getEyeY(), mob.getZ(), 1, 0.2, 0.2, 0.2, 0.0);
                }
            }
        }

        // 3) Delayed Silent Iai Slash explosion
        if (this.pendingCutTicks > 0) {
            this.pendingCutTicks--;
            if (this.pendingCutTicks == 0 && this.pendingCutStart != null && this.pendingCutEnd != null) {
                executeDelayedCut(sl);
            }
        }

        // 4) Kiểm tra Phase 2 (<50% HP trong Sinh Tử)
        if (getCombatMode() == MODE_DEATHMATCH && !isPhase2() && this.getHealth() <= this.getMaxHealth() * 0.50F) {
            this.entityData.set(DATA_PHASE2, true);
            this.bossEvent.setName(Component.literal("§4§l[SÁT Ý BÙNG NỔ] §f§lTakamura"));
            this.bossEvent.setColor(BossEvent.BossBarColor.RED);
            sl.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.WITHER_BREAK_BLOCK, SoundSource.HOSTILE, 1.8F, 1.3F);
            sl.sendParticles(CRIMSON_SLASH_DUST, this.getX(), this.getY() + 1.2D, this.getZ(), 35, 1.2D, 1.0D, 1.2D, 0.1D);
            var speedAttr = this.getAttribute(Attributes.MOVEMENT_SPEED);
            if (speedAttr != null) {
                speedAttr.setBaseValue(0.52D);
            }
        }

        LivingEntity target = this.getTarget();
        if (getCombatMode() == MODE_NEUTRAL || target == null || !target.isAlive()) {
            if (getCombatMode() == MODE_TRAINING && (target == null || !target.isAlive())) {
                setCombatMode(MODE_NEUTRAL);
            }
            return;
        }

        // 5) Chuỗi 6 Tuyệt Kỹ trong chiến đấu
        this.skillCooldown--;
        if (this.skillCooldown <= 0) {
            boolean training = (getCombatMode() == MODE_TRAINING);
            this.skillCooldown = training ? 65 : (isPhase2() ? 34 : 46);
            castNextSkill(sl, target, training);
        }
    }

    private void castNextSkill(ServerLevel sl, LivingEntity target, boolean training) {
        triggerSwordDraw(35);
        int maxSkills = (!training && this.getHealth() <= this.getMaxHealth() * 0.30F) ? 6 : 5;
        int choice = this.skillRot % maxSkills;
        this.skillRot++;

        switch (choice) {
            case 0 -> { // 1. Nhất Trảm Vô Thanh (Delayed 0.4s Space Cut)
                Vec3 dir = target.getEyePosition().subtract(this.getEyePosition()).normalize();
                this.pendingCutStart = this.getEyePosition();
                this.pendingCutEnd = this.getEyePosition().add(dir.scale(16.0D));
                this.pendingCutTicks = 8; // 0.4s
                this.setDeltaMovement(dir.scale(1.6D));
                this.hurtMarked = true;
                ModMessages.sendToPlayers(sl.players(), new ClientboundCinematicSkillPacket(
                        SkillVisualConfig.SKILL_TAKAMURA_SLASH, this.getUUID(), this.pendingCutStart, dir, 18,
                        ClientboundCinematicSkillPacket.ACTION_START, 1.1F
                ));
                sl.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.TRIDENT_THROW.value(), SoundSource.HOSTILE, 1.4F, 1.9F);
            }
            case 1 -> { // 2. Loạn Trảm Không Gian (12-16 Slash Cage)
                Vec3 c = target.position().add(0, 1.0D, 0);
                ModMessages.sendToPlayers(sl.players(), new ClientboundCinematicSkillPacket(
                        SkillVisualConfig.SKILL_TAKAMURA_SLASH, this.getUUID(), c, this.getLookAngle(), 24,
                        ClientboundCinematicSkillPacket.ACTION_START, -1.8F
                ));
                sl.playSound(null, c.x, c.y, c.z, SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.HOSTILE, 1.8F, 0.9F);
                dealControlledDamage(sl, target, training ? 14.0F : (isPhase2() ? 55.0F : 40.0F), !training);
            }
            case 2 -> { // 3. Trảm Không Xuyên Tòa Nhà (Horizon Cleave 35m)
                Vec3 dir = target.getEyePosition().subtract(this.getEyePosition()).normalize();
                ModMessages.sendToPlayers(sl.players(), new ClientboundCinematicSkillPacket(
                        SkillVisualConfig.SKILL_TAKAMURA_SLASH, this.getUUID(), this.getEyePosition().add(dir.scale(1.5)), dir, 22,
                        ClientboundCinematicSkillPacket.ACTION_START, 1.8F
                ));
                sl.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.HOSTILE, 2.0F, 1.4F);
                AABB box = new AABB(this.getEyePosition(), this.getEyePosition().add(dir.scale(35.0D))).inflate(3.0D);
                for (LivingEntity le : sl.getEntitiesOfClass(LivingEntity.class, box, e -> e != this && e.isAlive())) {
                    dealControlledDamage(sl, le, training ? 16.0F : (isPhase2() ? 65.0F : 46.0F), !training);
                }
            }
            case 3 -> { // 4. Cắt Đứt Kết Giới & Phá Khiên
                if (this.distanceTo(target) > 6.0D) {
                    Vec3 behind = target.position().subtract(target.getLookAngle().multiply(1, 0, 1).normalize().scale(2.2D));
                    this.teleportTo(behind.x, target.getY(), behind.z);
                }
                if (target instanceof Player p && p.isBlocking()) {
                    p.disableShield();
                }
                sl.playSound(null, target.getX(), target.getY(), target.getZ(), SoundEvents.SHIELD_BREAK, SoundSource.HOSTILE, 1.5F, 1.2F);
                dealControlledDamage(sl, target, training ? 12.0F : 48.0F, true);
            }
            case 4 -> { // 5. Liên Hoàn Bạt Đao (7-Step Flash)
                Vec3 base = target.position();
                double ang = this.random.nextDouble() * Math.PI * 2.0D;
                this.teleportTo(base.x + Math.cos(ang) * 3.0D, base.y, base.z + Math.sin(ang) * 3.0D);
                this.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, target.getEyePosition());
                sl.sendParticles(SILVER_SLASH_DUST, target.getX(), target.getEyeY(), target.getZ(), 18, 0.8D, 0.8D, 0.8D, 0.05D);
                sl.playSound(null, target.getX(), target.getY(), target.getZ(), SoundEvents.PLAYER_ATTACK_CRIT, SoundSource.HOSTILE, 1.5F, 1.6F);
                dealControlledDamage(sl, target, training ? 14.0F : (isPhase2() ? 58.0F : 42.0F), isPhase2());
            }
            case 5 -> { // 6. Tối Thượng: Lưỡi Kiếm Của Thần Chết (24m)
                Vec3 c = this.position().add(0, 1.2D, 0);
                ModMessages.sendToPlayers(sl.players(), new ClientboundCinematicSkillPacket(
                        SkillVisualConfig.SKILL_TAKAMURA_SLASH, this.getUUID(), c, this.getLookAngle(), 32,
                        ClientboundCinematicSkillPacket.ACTION_START, -2.8F
                ));
                sl.playSound(null, c.x, c.y, c.z, SoundEvents.WARDEN_SONIC_BOOM, SoundSource.HOSTILE, 2.0F, 1.5F);
                for (LivingEntity le : sl.getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(24.0D), e -> e != this && e.isAlive())) {
                    dealControlledDamage(sl, le, 95.0F, true);
                }
            }
        }
    }

    private void executeDelayedCut(ServerLevel sl) {
        Vec3 diff = pendingCutEnd.subtract(pendingCutStart);
        double len = diff.length();
        if (len < 0.1D) return;
        Vec3 dir = diff.scale(1.0D / len);
        sl.playSound(null, pendingCutEnd.x, pendingCutEnd.y, pendingCutEnd.z, SoundEvents.GLASS_BREAK, SoundSource.HOSTILE, 1.4F, 1.8F);
        AABB box = new AABB(pendingCutStart, pendingCutEnd).inflate(2.5D);
        boolean training = (getCombatMode() == MODE_TRAINING);
        for (LivingEntity le : sl.getEntitiesOfClass(LivingEntity.class, box, e -> e != this && e.isAlive())) {
            Vec3 rel = le.getEyePosition().subtract(pendingCutStart);
            double proj = rel.dot(dir);
            if (proj >= 0.0D && proj <= len && rel.subtract(dir.scale(proj)).lengthSqr() <= 6.25D) {
                dealControlledDamage(sl, le, training ? 15.0F : (isPhase2() ? 60.0F : 42.0F), !training);
            }
        }
    }

    private void dealControlledDamage(ServerLevel sl, LivingEntity target, float amount, boolean pierce) {
        if (getCombatMode() == MODE_TRAINING && target instanceof ServerPlayer trainee) {
            // Không bao giờ giết chết người chơi trong lúc Luyện Tập!
            if (trainee.getHealth() - amount <= 2.0F) {
                trainee.setHealth(Math.max(6.0F, trainee.getMaxHealth() * 0.60F));
                trainee.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 60, 1));
                addTrainingMastery(trainee, 8);
                trainee.sendSystemMessage(Component.literal("§b§l[TAKAMURA] §f\"...Dừng tay. Ngươi đã tiến bộ một chút rồi đấy.\" §7(Hồi phục & +8% Thông Thạo)"));
                return;
            }
            target.hurt(sl.damageSources().mobAttack(this), amount);
            return;
        }
        target.hurt(sl.damageSources().mobAttack(this), amount);
        if (pierce) {
            target.hurt(sl.damageSources().indirectMagic(this, this), amount * 0.35F);
        }
    }

    @Override
    public boolean doHurtTarget(net.minecraft.world.entity.Entity entity) {
        triggerSwordDraw(25);
        if (!this.level().isClientSide() && this.level() instanceof ServerLevel sl && entity instanceof LivingEntity le) {
            dealControlledDamage(sl, le, getCombatMode() == MODE_TRAINING ? 12.0F : (isPhase2() ? 48.0F : 34.0F), isPhase2());
            return true;
        }
        return super.doHurtTarget(entity);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!this.level().isClientSide() && this.level() instanceof ServerLevel sl) {
            if (source.getEntity() instanceof ServerPlayer attacker) {
                if (getCombatMode() == MODE_NEUTRAL) {
                    // Người chơi chủ động tấn công -> Lập tức vào Thách Đấu Sinh Tử!
                    startDeathmatch(attacker);
                } else if (getCombatMode() == MODE_TRAINING && attacker.getUUID().equals(this.trainerUuid)) {
                    addTrainingMastery(attacker, 5);
                }

                // Nội tại Phản Xạ Sát Ý: Tốc biến ra sau lưng phản đòn Iaijutsu
                if (this.counterCooldown <= 0 && getCombatMode() != MODE_NEUTRAL && this.random.nextFloat() <= 0.45F) {
                    this.counterCooldown = 45;
                    triggerSwordDraw(30);
                    Vec3 behind = attacker.position().subtract(attacker.getLookAngle().multiply(1, 0, 1).normalize().scale(2.0D));
                    this.teleportTo(behind.x, attacker.getY(), behind.z);
                    sl.sendParticles(SILVER_SLASH_DUST, attacker.getX(), attacker.getEyeY(), attacker.getZ(), 14, 0.5, 0.5, 0.5, 0.05);
                    sl.playSound(null, attacker.getX(), attacker.getY(), attacker.getZ(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.HOSTILE, 1.5F, 1.8F);
                    dealControlledDamage(sl, attacker, getCombatMode() == MODE_TRAINING ? 10.0F : 32.0F, false);
                }
            }
        }
        boolean res = super.hurt(source, amount);
        if (res && getCombatMode() == MODE_TRAINING && this.getHealth() <= this.getMaxHealth() * 0.25F) {
            this.setHealth(this.getMaxHealth());
            if (this.level() instanceof ServerLevel sl && this.trainerUuid != null) {
                ServerPlayer trainee = sl.getServer().getPlayerList().getPlayer(this.trainerUuid);
                if (trainee != null) {
                    addTrainingMastery(trainee, 15);
                    setCombatMode(MODE_NEUTRAL);
                    trainee.sendSystemMessage(Component.literal("§a§l[HOÀN TẤT HIỆP ĐẤU TẬP] §fTakamura thu kiếm vào vỏ. (+15% Thông Thạo Kiếm Đạo!)"));
                }
            }
        }
        return res;
    }

    public static void addTrainingMastery(ServerPlayer player, int delta) {
        CompoundTag data = EntityDataHelper.getCustomData(player);
        int before = data.getInt("TakamuraSwordMastery");
        int after = Math.min(100, before + delta);
        data.putInt("TakamuraSwordMastery", after);
        applyMasteryBonuses(player);
        if (before < 100 && after >= 100) {
            player.sendSystemMessage(Component.literal("§6§l[KIẾM ĐẠO VIÊN MÃN] §fBạn đã đạt 100% Thông Thạo Kiếm Đạo cùng Takamura! Nhận buff vĩnh viễn +15% Sát Thương & Tốc Đánh!"));
        }
    }

    public static void applyMasteryBonuses(ServerPlayer player) {
        int mastery = EntityDataHelper.getCustomData(player).getInt("TakamuraSwordMastery");
        if (mastery <= 0) return;
        double ratio = Math.min(1.0D, mastery / 100.0D);
        var atkId = ResourceLocation.fromNamespaceAndPath("weapons", "takamura_mastery_atk");
        var spdId = ResourceLocation.fromNamespaceAndPath("weapons", "takamura_mastery_spd");
        var atk = player.getAttribute(Attributes.ATTACK_DAMAGE);
        if (atk != null) {
            atk.removeModifier(atkId);
            atk.addTransientModifier(new AttributeModifier(atkId, 6.0D * ratio, AttributeModifier.Operation.ADD_VALUE));
        }
        var spd = player.getAttribute(Attributes.ATTACK_SPEED);
        if (spd != null) {
            spd.removeModifier(spdId);
            spd.addTransientModifier(new AttributeModifier(spdId, 0.35D * ratio, AttributeModifier.Operation.ADD_VALUE));
        }
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
        super.dropCustomDeathLoot(level, source, recentlyHit);
        this.spawnAtLocation(new ItemStack(ModItems.TAKAMURA_KATANA.get(), 1));
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (!this.level().isClientSide() && this.level() instanceof ServerLevel sl) {
            if (source.getEntity() instanceof ServerPlayer killer) {
                ZenoPermanentSkillManager.unlockTakamuraSlash(killer);
            } else {
                for (ServerPlayer sp : sl.getEntitiesOfClass(ServerPlayer.class, this.getBoundingBox().inflate(24.0D))) {
                    ZenoPermanentSkillManager.unlockTakamuraSlash(sp);
                }
            }
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("TakamuraMode", getCombatMode());
        tag.putBoolean("TakamuraPhase2", isPhase2());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setCombatMode(tag.getInt("TakamuraMode"));
        this.entityData.set(DATA_PHASE2, tag.getBoolean("TakamuraPhase2"));
    }
}
