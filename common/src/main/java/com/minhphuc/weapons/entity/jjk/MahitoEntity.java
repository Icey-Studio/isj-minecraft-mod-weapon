package com.minhphuc.weapons.entity.jjk;

import com.minhphuc.weapons.config.SkillVisualConfig;
import com.minhphuc.weapons.data.EntityDataHelper;
import com.minhphuc.weapons.init.ModItems;
import com.minhphuc.weapons.network.ClientboundCinematicSkillPacket;
import com.minhphuc.weapons.network.ModMessages;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.List;

/**
 * MAHITO (JUJUTSU KAISEN)
 * - Phase 1 (2,200 HP): Dạng thường, Roi Tay 10m, Búa Khổng Lồ, Biến Hình Mob thành Người Biến Hình, Tách Phân Thân né đòn.
 * - Phase 2 (<45% HP): Bản Thể Tức Sát Linh Hồn (giáp đen bóng, tăng sát thương & giáp).
 * - Kháng 70% sát thương vật lý thường (chỉ sát thương Ma Pháp / Linh Hồn / Kỹ năng đánh thấm 100%).
 * - Bành Trướng Lãnh Địa 3D: Tự Bế Viên Đốn Khỏa (16m).
 * - Có thể tự spawn hiếm ở Overworld ban đêm; đánh bại rơi Hạt Nhân Vô Vi (mở khóa Skill Vĩnh Viễn).
 */
public class MahitoEntity extends Monster {

    private static final EntityDataAccessor<Boolean> DATA_PHASE2 =
            SynchedEntityData.defineId(MahitoEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> DATA_ARM_FORM =
            SynchedEntityData.defineId(MahitoEntity.class, EntityDataSerializers.INT);

    private static final DustParticleOptions SOUL_CYAN_DUST = new DustParticleOptions(new Vector3f(0.35F, 0.85F, 0.92F), 1.5F);
    private static final DustParticleOptions CURSE_PURPLE_DUST = new DustParticleOptions(new Vector3f(0.55F, 0.18F, 0.78F), 1.6F);

    private final ServerBossEvent bossEvent = new ServerBossEvent(
            Component.literal("§3§l[NGUYỀN HỒN ĐẶC CẤP] §f§lMahito"),
            BossEvent.BossBarColor.PURPLE,
            BossEvent.BossBarOverlay.NOTCHED_10
    );

    private int skillCooldown = 40;
    private int skillRot = 0;
    private int splitCooldown = 0;
    private int armAnimTicks = 0;
    private int domainTicks = 0;
    private Vec3 domainCenter = null;

    public MahitoEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.xpReward = 2200;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 2200.0D)
                .add(Attributes.ATTACK_DAMAGE, 26.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.36D)
                .add(Attributes.ARMOR, 14.0D)
                .add(Attributes.ARMOR_TOUGHNESS, 8.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.75D)
                .add(Attributes.FOLLOW_RANGE, 40.0D);
    }

    public static boolean checkMahitoSpawnRules(EntityType<MahitoEntity> type, ServerLevelAccessor level,
                                                MobSpawnType reason, BlockPos pos, RandomSource random) {
        if (level.getDifficulty() == Difficulty.PEACEFUL) return false;
        if (reason == MobSpawnType.SPAWN_EGG || reason == MobSpawnType.COMMAND) return true;
        if (level.getLevel().isDay() && pos.getY() > 55) return false;
        if (random.nextInt(10) != 0) return false;
        return level.getEntitiesOfClass(MahitoEntity.class, new AABB(pos).inflate(160.0D)).isEmpty()
                && Monster.checkMonsterSpawnRules(type, level, reason, pos, random);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_PHASE2, false);
        builder.define(DATA_ARM_FORM, 0);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.25D, true));
        this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.85D));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 12.0F));
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
        this.targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, Villager.class, true));
    }

    public boolean isPhase2() {
        return this.entityData.get(DATA_PHASE2);
    }

    public int getArmForm() {
        return this.entityData.get(DATA_ARM_FORM);
    }

    private void triggerArmForm(int form, int ticks) {
        this.entityData.set(DATA_ARM_FORM, form);
        this.armAnimTicks = ticks;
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
        if (this.splitCooldown > 0) this.splitCooldown--;
        if (this.armAnimTicks > 0) {
            this.armAnimTicks--;
            if (this.armAnimTicks == 0) this.entityData.set(DATA_ARM_FORM, 0);
        }

        // Phase 2: Bản Thể Tức Sát Linh Hồn (<45% HP)
        if (!isPhase2() && this.getHealth() <= this.getMaxHealth() * 0.45F) {
            this.entityData.set(DATA_PHASE2, true);
            this.bossEvent.setName(Component.literal("§5§l[BẢN THỂ TỨC SÁT LINH HỒN] §f§lMahito"));
            this.bossEvent.setColor(BossEvent.BossBarColor.RED);
            var arm = this.getAttribute(Attributes.ARMOR);
            if (arm != null) arm.setBaseValue(28.0D);
            var spd = this.getAttribute(Attributes.MOVEMENT_SPEED);
            if (spd != null) spd.setBaseValue(0.45D);
            var atk = this.getAttribute(Attributes.ATTACK_DAMAGE);
            if (atk != null) atk.setBaseValue(40.0D);

            sl.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.WITHER_SPAWN, SoundSource.HOSTILE, 1.6F, 1.3F);
            sl.sendParticles(CURSE_PURPLE_DUST, this.getX(), this.getY() + 1.1D, this.getZ(), 40, 1.0, 1.2, 1.0, 0.08);
            for (ServerPlayer sp : sl.getEntitiesOfClass(ServerPlayer.class, this.getBoundingBox().inflate(28.0D))) {
                sp.sendSystemMessage(Component.literal("§5§l[MAHITO] §f\"Ta đã tìm thấy bản chất thật sự của linh hồn mình rồi!!\""));
            }
        }

        // Lãnh Địa Tự Bế Viên Đốn Khỏa đang duy trì
        if (this.domainTicks > 0 && this.domainCenter != null) {
            this.domainTicks--;
            // Hiệu ứng sương tím & lửa linh hồn bên trong lãnh địa mỗi 2 ticks
            if (this.domainTicks % 2 == 0) {
                for (int p = 0; p < 5; p++) {
                    double ang = this.random.nextDouble() * Math.PI * 2.0D;
                    double rad = 2.0D + this.random.nextDouble() * 13.0D;
                    double px = this.domainCenter.x + Math.cos(ang) * rad;
                    double pz = this.domainCenter.z + Math.sin(ang) * rad;
                    double py = this.domainCenter.y + 0.3D + this.random.nextDouble() * 4.5D;
                    sl.sendParticles(CURSE_PURPLE_DUST, px, py, pz, 1, 0.25D, 0.35D, 0.25D, 0.02D);
                    if (p == 0) {
                        sl.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, px, this.domainCenter.y + 0.2D, pz, 1, 0.15D, 0.4D, 0.15D, 0.02D);
                    }
                }
            }
            // Khóa vùng & xung Vô Vi Chuyển Biến lên mọi kẻ địch bị nhốt bên trong
            AABB domBox = new AABB(this.domainCenter, this.domainCenter).inflate(16.5D);
            for (LivingEntity le : sl.getEntitiesOfClass(LivingEntity.class, domBox,
                    e -> e != this && e.isAlive() && !e.getTags().contains("MahitoTransfigured"))) {
                double distSq = le.position().distanceToSqr(this.domainCenter);
                if (distSq > 14.5D * 14.5D && distSq <= 16.5D * 16.5D) {
                    Vec3 pullIn = this.domainCenter.subtract(le.position()).normalize().scale(0.38D);
                    le.push(pullIn.x, 0.05D, pullIn.z);
                }
                if (this.domainTicks % 12 == 0 && distSq <= 16.0D * 16.0D) {
                    le.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 25, 3));
                    le.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 25, 1));
                    le.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 30, 0));
                    le.hurt(sl.damageSources().indirectMagic(this, this), isPhase2() ? 20.0F : 13.0F);
                    sl.sendParticles(SOUL_CYAN_DUST, le.getX(), le.getEyeY(), le.getZ(), 8, 0.35, 0.35, 0.35, 0.03);
                    sl.sendParticles(CURSE_PURPLE_DUST, le.getX(), le.getY() + 0.8D, le.getZ(), 6, 0.4, 0.5, 0.4, 0.02);
                    sl.playSound(null, le.getX(), le.getY(), le.getZ(), SoundEvents.SOUL_ESCAPE.value(), SoundSource.HOSTILE, 0.7F, 0.75F);
                }
            }
        }

        LivingEntity target = this.getTarget();
        if (target == null || !target.isAlive()) return;

        // Chạm mob thường xung quanh biến thành Người Biến Hình (mỗi 50 ticks)
        if (this.tickCount % 50 == 0) {
            List<Mob> fodder = sl.getEntitiesOfClass(Mob.class, this.getBoundingBox().inflate(8.0D),
                    m -> m != this && m.isAlive() && !(m instanceof MahitoEntity)
                            && !m.getTags().contains("MahitoTransfigured") && m.getMaxHealth() <= 60.0F);
            if (!fodder.isEmpty()) {
                transfigureMob(sl, fodder.get(0), target);
            }
        }

        this.skillCooldown--;
        if (this.skillCooldown <= 0) {
            this.skillCooldown = isPhase2() ? 38 : 52;
            castNextSkill(sl, target);
        }
    }

    private void castNextSkill(ServerLevel sl, LivingEntity target) {
        int choice = this.skillRot % 4;
        this.skillRot++;
        switch (choice) {
            case 0 -> { // 1. Roi Tay Biến Hình (10m Whip Strike)
                triggerArmForm(1, 20);
                Vec3 dir = target.getEyePosition().subtract(this.getEyePosition()).normalize();
                sl.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.HOSTILE, 1.5F, 0.7F);
                for (int s = 2; s <= 10; s += 2) {
                    Vec3 pt = this.getEyePosition().add(dir.scale(s));
                    sl.sendParticles(SOUL_CYAN_DUST, pt.x, pt.y, pt.z, 6, 0.25, 0.25, 0.25, 0.02);
                }
                if (this.distanceTo(target) <= 10.5D) {
                    target.hurt(sl.damageSources().indirectMagic(this, this), isPhase2() ? 38.0F : 24.0F);
                    Vec3 push = dir.scale(1.2D);
                    target.push(push.x, 0.35D, push.z);
                }
            }
            case 1 -> { // 2. Búa Khổng Lồ (Giant Hammer Slam AoE 6m)
                triggerArmForm(2, 24);
                sl.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.ANVIL_LAND, SoundSource.HOSTILE, 1.4F, 0.65F);
                sl.sendParticles(CURSE_PURPLE_DUST, this.getX(), this.getY() + 0.5, this.getZ(), 24, 2.5, 0.4, 2.5, 0.05);
                for (LivingEntity le : sl.getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(6.0D),
                        e -> e != this && e.isAlive() && !e.getTags().contains("MahitoTransfigured"))) {
                    le.hurt(sl.damageSources().mobAttack(this), isPhase2() ? 42.0F : 28.0F);
                    le.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 1));
                    le.push(0.0D, 0.55D, 0.0D);
                }
            }
            case 2 -> { // 3. Phân Thân Đa Trọng (Triệu hồi 2 Người Biến Hình)
                sl.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.EVOKER_CAST_SPELL, SoundSource.HOSTILE, 1.3F, 1.2F);
                for (int i = 0; i < 2; i++) {
                    spawnTransfiguredMinion(sl, this.position().add(this.random.nextGaussian() * 2.0, 0.2, this.random.nextGaussian() * 2.0), target);
                }
            }
            case 3 -> { // 4. Bành Trướng Lãnh Địa: Tự Bế Viên Đốn Khỏa (16m 3D Hands)
                if (this.domainTicks > 0) return;
                this.domainCenter = this.position();
                this.domainTicks = 100; // 5 giây
                ModMessages.sendToPlayers(sl.players(), new ClientboundCinematicSkillPacket(
                        SkillVisualConfig.SKILL_MAHITO_DOMAIN, this.getUUID(), this.domainCenter, new Vec3(0, 1, 0), 100,
                        ClientboundCinematicSkillPacket.ACTION_START, 1.0F
                ));
                sl.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.WARDEN_ROAR, SoundSource.HOSTILE, 1.8F, 0.75F);
                for (ServerPlayer sp : sl.getEntitiesOfClass(ServerPlayer.class, this.getBoundingBox().inflate(24.0D))) {
                    sp.sendSystemMessage(Component.literal("§5§l[BÀNH TRƯỚNG LÃNH ĐỊA] §d\"Tự Bế Viên Đốn Khỏa!\""));
                }
            }
        }
    }

    private void transfigureMob(ServerLevel sl, Mob victim, LivingEntity target) {
        Vec3 pos = victim.position();
        victim.discard();
        sl.sendParticles(SOUL_CYAN_DUST, pos.x, pos.y + 1.0, pos.z, 20, 0.4, 0.6, 0.4, 0.05);
        sl.playSound(null, pos.x, pos.y, pos.z, SoundEvents.SOUL_ESCAPE.value(), SoundSource.HOSTILE, 1.2F, 0.8F);
        spawnTransfiguredMinion(sl, pos, target);
    }

    public static void spawnTransfiguredMinion(ServerLevel sl, Vec3 pos, LivingEntity target) {
        Zombie minion = EntityType.ZOMBIE.create(sl);
        if (minion == null) return;
        minion.moveTo(pos.x, pos.y, pos.z, 0.0F, 0.0F);
        minion.addTag("MahitoTransfigured");
        minion.setCustomName(Component.literal("§3[Người Biến Hình]"));
        minion.setCustomNameVisible(true);
        minion.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 1200, 1));
        minion.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 1200, 1));
        minion.setTarget(target);
        sl.addFreshEntity(minion);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!this.level().isClientSide() && this.level() instanceof ServerLevel sl) {
            boolean isSoulOrMagic = source.is(DamageTypeTags.BYPASSES_ARMOR)
                    || source.is(DamageTypes.INDIRECT_MAGIC)
                    || source.is(DamageTypes.MAGIC)
                    || source.is(DamageTypes.SONIC_BOOM)
                    || source.is(DamageTypes.FELL_OUT_OF_WORLD);

            if (!isSoulOrMagic && source.getEntity() instanceof ServerPlayer sp) {
                ItemStack held = sp.getMainHandItem();
                boolean hasSoulWeapon = EntityDataHelper.getCustomData(sp).getBoolean("TensuraTrueDemonLord")
                        || held.is(ModItems.TAKAMURA_KATANA.get())
                        || held.is(ModItems.MOONLIGHT_SWORD.get());
                if (!hasSoulWeapon) {
                    amount *= 0.30F; // Kháng 70% sát thương vật lý thường
                    if (this.tickCount % 40 == 0) {
                        sp.displayClientMessage(Component.literal("§3[Vô Vi Chuyển Biến] §7Đòn vật lý thường chỉ gây 30% sát thương — hãy dùng Kỹ Năng / Ma Pháp / Vũ Khí Thần Thoại!"), true);
                    }
                }
            }

            // Tách thân né đòn khi trúng chiêu mạnh (>= 25 DMG)
            if (amount >= 25.0F && this.splitCooldown <= 0 && !source.is(DamageTypes.FELL_OUT_OF_WORLD)) {
                this.splitCooldown = 90;
                Vec3 side = new Vec3((this.random.nextDouble() - 0.5D) * 8.0D, 0.0D, (this.random.nextDouble() - 0.5D) * 8.0D);
                sl.sendParticles(ParticleTypes.SMOKE, this.getX(), this.getY() + 1.0, this.getZ(), 18, 0.4, 0.6, 0.4, 0.05);
                this.teleportTo(this.getX() + side.x, this.getY(), this.getZ() + side.z);
                sl.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.HOSTILE, 1.1F, 1.5F);
            }
        }
        return super.hurt(source, amount);
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
        super.dropCustomDeathLoot(level, source, recentlyHit);
        this.spawnAtLocation(new ItemStack(ModItems.IDLE_TRANSFIGURATION_CORE.get(), 1));
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("MahitoPhase2", isPhase2());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.entityData.set(DATA_PHASE2, tag.getBoolean("MahitoPhase2"));
    }
}
