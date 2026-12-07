package com.minhphuc.weapons.content.divine;

import com.minhphuc.weapons.content.divine.DharmaWheelManager.DamageCategory;
import com.minhphuc.weapons.content.divine.DharmaWheelManager.WheelState;
import com.minhphuc.weapons.content.tensura.SageManager;
import com.minhphuc.weapons.init.ModItems;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * Mở rộng cơ chế Pháp Luân Bát Chánh cho sinh vật (Mob / Boss):
 * - Sở hữu khi nhặt/được trang bị Pháp Luân hoặc tỉ lệ nhỏ thức tỉnh trong điều kiện sinh tử (< 30% HP).
 * - Luôn ưu tiên xoay thích nghi để xuyên Phòng Ngự Tuyệt Đối (Uriel) của người chơi trước.
 * - Thích nghi đòn đánh theo ô nhớ FIFO (Mob thường: 2 ô / tối đa 75%; Boss/Ma Vương: 3 ô / tối đa 100% miễn nhiễm).
 * - Khi thích nghi đủ sâu sẽ học kỹ năng phản công tương ứng và để Raphael cảnh báo cho người chơi.
 */
public final class MobDharmaWheelHelper {

    public static final int MOB_NORMAL_MAX_SLOTS = 2;
    public static final int MOB_NORMAL_MAX_STAGE = 3; // 75%
    public static final int MOB_BOSS_MAX_SLOTS = 3;
    public static final int MOB_BOSS_MAX_STAGE = DharmaWheelManager.IMMUNITY_STAGE; // 100%
    public static final int URIEL_REQUIRED_SPINS = 3;
    public static final long MOB_SPIN_COOLDOWN_TICKS = 70L; // 3.5 giây

    private MobDharmaWheelHelper() {
    }

    public static boolean hasMobWheelItem(LivingEntity mob) {
        if (mob == null || mob instanceof Player) return false;
        return mob.getMainHandItem().is(ModItems.MAHORAGA_DHARMA_WHEEL.get())
                || mob.getOffhandItem().is(ModItems.MAHORAGA_DHARMA_WHEEL.get())
                || mob.getItemBySlot(EquipmentSlot.HEAD).is(ModItems.MAHORAGA_DHARMA_WHEEL.get());
    }

    public static boolean isBossOrDemonLordMob(LivingEntity mob) {
        if (mob == null) return false;
        if (mob.getTags().contains("TensuraDemonLordMob") || mob.getTags().contains("TensuraNamedMob")) {
            return true;
        }
        if (mob.getMaxHealth() >= 150.0F) {
            return true;
        }
        String cls = mob.getClass().getSimpleName();
        return cls.contains("Veldora") || cls.contains("Velgrynd") || cls.contains("Velzard")
                || cls.contains("Milim") || cls.contains("Chronoa") || cls.contains("ChaosDragon")
                || cls.contains("Charybdis") || cls.contains("Primordial") || cls.contains("DemonLord");
    }

    public static boolean isMobWheelActive(LivingEntity mob) {
        if (mob == null || mob instanceof Player) return false;
        WheelState state = DharmaWheelManager.STATES.get(mob.getUUID());
        return state != null && state.active && (hasMobWheelItem(mob) || state.awakenedInnate);
    }

    public static boolean hasMobBypassedUriel(LivingEntity mob) {
        if (!isMobWheelActive(mob)) return false;
        WheelState state = DharmaWheelManager.STATES.get(mob.getUUID());
        return state != null && state.urielBypassed;
    }

    public static void tickMob(LivingEntity mob) {
        if (mob == null || mob instanceof Player || mob.level().isClientSide() || !mob.isAlive()) return;
        WheelState state = DharmaWheelManager.STATES.get(mob.getUUID());
        boolean hasItem = (state != null || mob.tickCount % 20 == 0) && hasMobWheelItem(mob);
        if (state == null && !hasItem) {
            // Tránh cấp phát WheelState/CompoundTag mỗi tick cho hàng trăm mob bình thường không có Pháp Luân
            if (mob.tickCount > 2) return;
            if (!com.minhphuc.weapons.data.EntityDataHelper.getCustomData(mob).contains("DharmaWheelData")) {
                return;
            }
        }
        state = DharmaWheelManager.getOrLoadState(mob);
        if (hasItem && !state.active) {
            state.active = true;
            DharmaWheelManager.saveStateToEntity(mob, state);
            DharmaWheelManager.syncStateToNearby(mob, state);
        } else if (!hasItem && !state.awakenedInnate && state.active) {
            state.active = false;
            DharmaWheelManager.saveStateToEntity(mob, state);
            DharmaWheelManager.syncStateToNearby(mob, state);
            return;
        }

        if (!state.active) return;

        long now = mob.level().getGameTime();
        if (now % 60L == 0L) {
            DharmaWheelManager.syncStateToNearby(mob, state);
        }

        boolean isBoss = isBossOrDemonLordMob(mob);
        if (isBoss && now % 20L == 0L) {
            for (var entry : state.adaptations.entrySet()) {
                if (entry.getValue() >= DharmaWheelManager.IMMUNITY_STAGE) {
                    DharmaWheelManager.applyImmunityCleansing(mob, entry.getKey(), false);
                }
            }
        }

        // Thi triển kỹ năng đã học từ việc thích nghi
        if (mob instanceof Mob m && m.getTarget() instanceof LivingEntity target && target.isAlive()
                && !state.learnedSkills.isEmpty() && mob.distanceToSqr(target) <= 18.0D * 18.0D) {
            long cd = isBoss ? 100L : 140L;
            if (now - state.lastSkillCastTick >= cd) {
                state.lastSkillCastTick = now;
                castLearnedCounterSkill(mob, target, state, isBoss);
            }
        }
    }

    /**
     * Ưu tiên #1: Khi mob đánh trúng Phòng Ngự Tuyệt Đối (Uriel), xoay bánh xe để thích nghi xuyên qua.
     */
    public static void onMobHitUrielShield(LivingEntity mob, Player defender) {
        if (mob == null || mob instanceof Player || !isMobWheelActive(mob) || !(mob.level() instanceof ServerLevel sl)) {
            return;
        }
        WheelState state = DharmaWheelManager.getOrLoadState(mob);
        if (state.urielBypassed) return;

        long now = sl.getGameTime();
        if (now - state.lastSpinTick < MOB_SPIN_COOLDOWN_TICKS) return;

        state.lastSpinTick = now;
        state.totalRotations++;
        state.urielProgress = Math.min(URIEL_REQUIRED_SPINS, state.urielProgress + 1);
        if (state.urielProgress >= URIEL_REQUIRED_SPINS) {
            state.urielBypassed = true;
        }

        DharmaWheelManager.saveStateToEntity(mob, state);
        DharmaWheelManager.spawnSpinRing(sl, mob, state.urielBypassed);
        sl.playSound(null, mob.getX(), mob.getY(), mob.getZ(),
                SoundEvents.BELL_BLOCK, SoundSource.HOSTILE, 1.3F, state.urielBypassed ? 1.4F : 0.9F);
        DharmaWheelManager.syncStateToNearby(mob, state);

        if (defender instanceof ServerPlayer sp) {
            String mobName = SageManager.formatIndividual(mob);
            if (state.urielBypassed) {
                SageManager.sendCornerAlert(sp,
                        "Cảnh báo Khẩn: " + mobName + " đã thích nghi hoàn toàn và xuyên phá [Phòng Ngự Tuyệt Đối — Uriel]!",
                        0xFFFF4444, 5000, false);
            } else {
                SageManager.sendCornerAlert(sp,
                        "Phân tích: " + mobName + " đang ưu tiên xoay Bát Chánh để xuyên [Phòng Ngự Tuyệt Đối] (" + state.urielProgress + "/" + URIEL_REQUIRED_SPINS + ").",
                        0xFFFFAA00, 3500, false);
            }
        }
    }

    public static float onModifyMobIncomingDamage(LivingEntity mob, DamageSource source, float amount) {
        if (mob == null || mob instanceof Player || amount <= 0.0F || !(mob.level() instanceof ServerLevel sl)) {
            return amount;
        }

        WheelState state = DharmaWheelManager.getOrLoadState(mob);

        // Thử thức tỉnh trong điều kiện sinh tử (< 30% HP) nếu chưa từng roll
        tryAwakenMobOnLowHp(mob, state, source, amount, sl);

        if (!isMobWheelActive(mob)) {
            return amount;
        }

        boolean isBoss = isBossOrDemonLordMob(mob);
        int maxSlots = isBoss ? MOB_BOSS_MAX_SLOTS : MOB_NORMAL_MAX_SLOTS;
        int maxStage = isBoss ? MOB_BOSS_MAX_STAGE : MOB_NORMAL_MAX_STAGE;

        DamageCategory category = DharmaWheelManager.classifyDamage(source);
        EntityType<?> attackerType = (source.getEntity() instanceof LivingEntity living && living != mob)
                ? living.getType()
                : null;
        String skillKey = DharmaWheelManager.normalizeSkillKey(source);

        int catStage = Math.min(state.adaptations.getOrDefault(category, 0), maxStage);
        int entStage = attackerType != null ? Math.min(state.entityAdaptations.getOrDefault(attackerType, 0), maxStage) : 0;
        int skillStage = skillKey != null ? Math.min(state.skillAdaptations.getOrDefault(skillKey, 0), maxStage) : 0;
        int effectiveStage = Math.max(catStage, Math.max(entStage, skillStage));

        float reducedAmount = amount;
        if (effectiveStage >= DharmaWheelManager.IMMUNITY_STAGE) {
            reducedAmount = 0.0F;
        } else if (effectiveStage > 0) {
            reducedAmount = amount * (1.0F - 0.25F * effectiveStage);
        }

        long now = sl.getGameTime();
        if (effectiveStage >= DharmaWheelManager.IMMUNITY_STAGE && isBoss) {
            if (now - state.lastHealTick >= 30L) {
                state.lastHealTick = now;
                mob.heal(Math.min(10.0F, mob.getMaxHealth() * 0.02F));
            }
            DharmaWheelManager.applyImmunityCleansing(mob, category, false);
            sl.sendParticles(new DustParticleOptions(new Vector3f(1.0F, 0.85F, 0.25F), 1.3F),
                    mob.getX(), mob.getY() + mob.getBbHeight() * 0.6, mob.getZ(), 8, 0.4, 0.4, 0.4, 0.02);
            sl.playSound(null, mob.getX(), mob.getY(), mob.getZ(),
                    SoundEvents.SHIELD_BLOCK, SoundSource.HOSTILE, 0.8F, 1.4F);
        }

        boolean canAdvanceAny = catStage < maxStage
                || (attackerType != null && entStage < maxStage)
                || (skillKey != null && skillStage < maxStage);
        if (canAdvanceAny && now - state.lastSpinTick >= MOB_SPIN_COOLDOWN_TICKS) {
            advanceMobAdaptation(mob, state, source, category, attackerType, skillKey, maxSlots, maxStage, now, sl);
        }

        return effectiveStage >= DharmaWheelManager.IMMUNITY_STAGE ? 0.0F : reducedAmount;
    }

    private static void tryAwakenMobOnLowHp(LivingEntity mob, WheelState state, DamageSource source, float incomingDamage, ServerLevel sl) {
        if (state.active || state.awakenedInnate || state.awakeningRolled) return;
        if (!(mob instanceof Mob) || mob.getMaxHealth() < 10.0F) return;

        float postHp = mob.getHealth() - incomingDamage;
        if (postHp <= 0.0F || (postHp / mob.getMaxHealth()) > 0.30F) return;

        state.awakeningRolled = true;
        boolean isBoss = isBossOrDemonLordMob(mob);
        double chance = isBoss ? 0.05D : 0.015D;
        if (mob.getRandom().nextDouble() >= chance) {
            DharmaWheelManager.saveStateToEntity(mob, state);
            return;
        }

        state.awakenedInnate = true;
        state.active = true;
        mob.heal(Math.max(4.0F, mob.getMaxHealth() * 0.15F));
        DharmaWheelManager.saveStateToEntity(mob, state);
        DharmaWheelManager.spawnSpinRing(sl, mob, true);
        sl.playSound(null, mob.getX(), mob.getY(), mob.getZ(),
                SoundEvents.BELL_BLOCK, SoundSource.HOSTILE, 1.5F, 0.75F);
        DharmaWheelManager.syncStateToNearby(mob, state);

        String mobName = SageManager.formatIndividual(mob);
        for (ServerPlayer viewer : sl.players()) {
            if (viewer.distanceToSqr(mob) <= 32.0D * 32.0D) {
                SageManager.sendCornerAlert(viewer,
                        "Cảnh báo Hiếm: " + mobName + " trong cơn sinh tử đã thức tỉnh [Pháp Luân Bát Chánh]!",
                        0xFFFFD700, 5000, false);
            }
        }
    }

    private static void advanceMobAdaptation(LivingEntity mob, WheelState state, DamageSource source,
                                             DamageCategory category, EntityType<?> attackerType, String skillKey,
                                             int maxSlots, int maxStage, long now, ServerLevel sl) {
        if (!state.adaptations.containsKey(category) && state.adaptations.size() >= maxSlots) {
            DamageCategory oldest = state.adaptations.keySet().iterator().next();
            state.adaptations.remove(oldest);
        }
        int newCatStage = Math.min(maxStage, state.adaptations.getOrDefault(category, 0) + 1);
        state.adaptations.put(category, newCatStage);

        if (attackerType != null) {
            if (!state.entityAdaptations.containsKey(attackerType) && state.entityAdaptations.size() >= maxSlots) {
                EntityType<?> oldestEnt = state.entityAdaptations.keySet().iterator().next();
                state.entityAdaptations.remove(oldestEnt);
            }
            int newEntStage = Math.min(maxStage, state.entityAdaptations.getOrDefault(attackerType, 0) + 1);
            state.entityAdaptations.put(attackerType, newEntStage);
        }

        if (skillKey != null) {
            if (!state.skillAdaptations.containsKey(skillKey) && state.skillAdaptations.size() >= maxSlots) {
                String oldestSkill = state.skillAdaptations.keySet().iterator().next();
                state.skillAdaptations.remove(oldestSkill);
            }
            int newSkillStage = Math.min(maxStage, state.skillAdaptations.getOrDefault(skillKey, 0) + 1);
            state.skillAdaptations.put(skillKey, newSkillStage);
        }

        state.totalRotations++;
        state.lastSpinTick = now;

        boolean newlyImmune = (newCatStage == DharmaWheelManager.IMMUNITY_STAGE);
        boolean newlyLearnedSkill = false;
        if ((newCatStage >= maxStage || state.adaptations.size() >= maxSlots) && !state.learnedSkills.contains(category)) {
            state.learnedSkills.add(category);
            newlyLearnedSkill = true;
        }

        DharmaWheelManager.saveStateToEntity(mob, state);
        DharmaWheelManager.spawnSpinRing(sl, mob, newlyImmune || newlyLearnedSkill);
        sl.playSound(null, mob.getX(), mob.getY(), mob.getZ(),
                SoundEvents.ANVIL_LAND, SoundSource.HOSTILE, 0.55F, newlyImmune ? 1.5F : 1.15F);
        sl.playSound(null, mob.getX(), mob.getY(), mob.getZ(),
                SoundEvents.BELL_BLOCK, SoundSource.HOSTILE, 1.1F, newlyImmune ? 1.3F : 0.9F);
        DharmaWheelManager.syncStateToNearby(mob, state);

        if (source.getEntity() instanceof ServerPlayer attacker) {
            String mobName = SageManager.formatIndividual(mob);
            if (newlyImmune) {
                SageManager.sendCornerAlert(attacker,
                        "Cảnh báo: " + mobName + " đã thích nghi 100% với [" + category.displayName + "] — Đòn đánh này hiện vô dụng!",
                        0xFFFF5555, 4500, false);
            }
            if (newlyLearnedSkill) {
                SageManager.sendCornerAlert(attacker,
                        "Cảnh báo Tiến Hóa: " + mobName + " đã phân tích xong và học được kỹ năng phản công [" + getLearnedSkillName(category) + "]!",
                        0xFFCC66FF, 4500, false);
            }
        }
    }

    private static String getLearnedSkillName(DamageCategory category) {
        return switch (category) {
            case FIRE_HEAT -> "Hỏa Bộc Chi Thuật";
            case LIGHTNING, DRAGON_COSMIC -> "Thiên Lôi Trừng Phạt";
            case TENSURA_ABYSS, DARK_CURSE -> "Hư Vô Xung Kích";
            case DIVINE_HOLY -> "Thánh Quang Trừng Phạt";
            case EXPLOSION -> "Chấn Động Bộc Phá";
            case PROJECTILE, SONIC_VOID -> "Không Gian Trảm";
            default -> "Bát Chánh Kiếm Khí";
        };
    }

    private static void castLearnedCounterSkill(LivingEntity mob, LivingEntity target, WheelState state, boolean isBoss) {
        if (!(mob.level() instanceof ServerLevel sl)) return;
        List<DamageCategory> pool = new ArrayList<>(state.learnedSkills);
        if (pool.isEmpty()) return;
        DamageCategory chosen = pool.get(mob.getRandom().nextInt(pool.size()));
        float baseDamage = isBoss ? 12.0F : 7.0F;

        switch (chosen) {
            case FIRE_HEAT -> {
                target.igniteForSeconds(5.0F);
                target.hurt(sl.damageSources().inFire(), baseDamage);
                sl.sendParticles(ParticleTypes.FLAME, target.getX(), target.getY() + 1.0, target.getZ(), 20, 0.6, 0.6, 0.6, 0.08);
                sl.playSound(null, target.getX(), target.getY(), target.getZ(), SoundEvents.FIRECHARGE_USE, SoundSource.HOSTILE, 1.1F, 1.0F);
            }
            case LIGHTNING, DRAGON_COSMIC -> {
                LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(sl);
                if (bolt != null) {
                    bolt.moveTo(target.getX(), target.getY(), target.getZ());
                    bolt.setVisualOnly(true);
                    sl.addFreshEntity(bolt);
                }
                target.hurt(sl.damageSources().lightningBolt(), baseDamage + 2.0F);
            }
            case TENSURA_ABYSS, DARK_CURSE -> {
                target.addEffect(new MobEffectInstance(MobEffects.WITHER, 80, 1));
                target.hurt(sl.damageSources().magic(), baseDamage);
                sl.sendParticles(ParticleTypes.SMOKE, target.getX(), target.getY() + 1.0, target.getZ(), 18, 0.5, 0.5, 0.5, 0.06);
                sl.playSound(null, mob.getX(), mob.getY(), mob.getZ(), SoundEvents.WITHER_SHOOT, SoundSource.HOSTILE, 0.9F, 0.85F);
            }
            case DIVINE_HOLY -> {
                target.hurt(sl.damageSources().magic(), baseDamage + 2.0F);
                sl.sendParticles(ParticleTypes.END_ROD, target.getX(), target.getY() + 1.0, target.getZ(), 24, 0.4, 0.8, 0.4, 0.08);
                sl.playSound(null, target.getX(), target.getY(), target.getZ(), SoundEvents.BEACON_ACTIVATE, SoundSource.HOSTILE, 1.0F, 1.5F);
            }
            case EXPLOSION -> {
                Vec3 push = target.position().subtract(mob.position());
                if (push.lengthSqr() > 0.01D) {
                    push = push.normalize().scale(1.2D);
                    target.push(push.x, 0.45D, push.z);
                }
                target.hurt(sl.damageSources().mobAttack(mob), baseDamage);
                sl.sendParticles(ParticleTypes.EXPLOSION, target.getX(), target.getY() + 0.5, target.getZ(), 3, 0.4, 0.4, 0.4, 0.02);
                sl.playSound(null, target.getX(), target.getY(), target.getZ(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 0.9F, 1.2F);
            }
            default -> {
                target.hurt(sl.damageSources().mobAttack(mob), baseDamage);
                sl.sendParticles(ParticleTypes.SWEEP_ATTACK, target.getX(), target.getY() + 1.0, target.getZ(), 3, 0.3, 0.3, 0.3, 0.0);
                sl.playSound(null, mob.getX(), mob.getY(), mob.getZ(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.HOSTILE, 1.0F, 0.9F);
            }
        }
    }

    public static void onMobDeath(LivingEntity mob) {
        if (mob == null || mob instanceof Player) return;
        WheelState state = DharmaWheelManager.STATES.remove(mob.getUUID());
        if (state != null && state.awakenedInnate && !hasMobWheelItem(mob) && mob.level() instanceof ServerLevel sl) {
            double dropChance = isBossOrDemonLordMob(mob) ? 0.10D : 0.02D;
            if (mob.getRandom().nextDouble() < dropChance) {
                sl.addFreshEntity(new ItemEntity(sl, mob.getX(), mob.getY() + 0.5D, mob.getZ(),
                        new ItemStack(ModItems.MAHORAGA_DHARMA_WHEEL.get())));
            }
        }
    }
}
