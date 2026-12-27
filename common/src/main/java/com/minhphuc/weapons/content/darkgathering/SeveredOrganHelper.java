package com.minhphuc.weapons.content.darkgathering;

import com.minhphuc.weapons.data.EntityDataHelper;
import com.minhphuc.weapons.data.ItemStackDataHelper;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Xử lý tận dụng Trái Tim Bị Cắt & Bộ Não Bị Cắt:
 * - Phân bậc Mob thường vs Boss theo EntityType.
 * - Cộng chỉ số vĩnh viễn có trần giới hạn (+40 HP từ Tim Boss, +20 DMG từ Não Boss).
 * - Dung hợp Tim + Não (Shift + Chuột Phải) triệu hồi Đồng Minh Sinh Học trong 2 phút.
 */
public final class SeveredOrganHelper {

    public static final String TAG_BOSS_HEARTS = "SeveredBossHeartsAbsorbed";
    public static final String TAG_BOSS_BRAINS = "SeveredBossBrainsAbsorbed";
    public static final int MAX_BOSS_ORGANS = 20;
    public static final String TAG_BIO_ALLY = "WeaponsBioAlly";
    private static final String TAG_BIO_EXPIRE = "WeaponsBioAllyExpireTick";
    private static final String TAG_BIO_OWNER = "WeaponsBioAllyOwner";

    private static final Set<String> BOSS_TYPE_IDS = Set.of(
            "minecraft:warden", "minecraft:wither", "minecraft:ender_dragon",
            "weapons:milim", "weapons:velgrynd", "weapons:velzard",
            "weapons:primordial_demon", "weapons:chronoa", "weapons:hinata",
            "weapons:mariabell", "weapons:charybdis", "weapons:orc_disaster_geld",
            "weapons:chaos_dragon", "weapons:kubo", "weapons:demon_lord_kubo",
            "weapons:cuu_the_quyen_hien", "weapons:ta_kinh_dai_tang",
            "weapons:marbas", "weapons:vo_nguyet_minh_phoi",
            "weapons:takamura", "weapons:mahito"
    );

    private SeveredOrganHelper() {}

    public static boolean isBossType(String entityTypeId) {
        if (entityTypeId == null || entityTypeId.isEmpty()) return false;
        return BOSS_TYPE_IDS.contains(entityTypeId);
    }

    public static void applyOrganPermanentBonuses(ServerPlayer player) {
        if (player == null) return;
        CompoundTag data = EntityDataHelper.getCustomData(player);
        int bossHearts = Math.min(MAX_BOSS_ORGANS, Math.max(0, data.getInt(TAG_BOSS_HEARTS)));
        int bossBrains = Math.min(MAX_BOSS_ORGANS, Math.max(0, data.getInt(TAG_BOSS_BRAINS)));

        var hpId = ResourceLocation.fromNamespaceAndPath("weapons", "severed_boss_heart_hp");
        var dmgId = ResourceLocation.fromNamespaceAndPath("weapons", "severed_boss_brain_dmg");

        var hpAttr = player.getAttribute(Attributes.MAX_HEALTH);
        if (hpAttr != null) {
            hpAttr.removeModifier(hpId);
            if (bossHearts > 0) {
                hpAttr.addTransientModifier(new AttributeModifier(hpId, bossHearts * 2.0D, AttributeModifier.Operation.ADD_VALUE));
            }
        }
        var dmgAttr = player.getAttribute(Attributes.ATTACK_DAMAGE);
        if (dmgAttr != null) {
            dmgAttr.removeModifier(dmgId);
            if (bossBrains > 0) {
                dmgAttr.addTransientModifier(new AttributeModifier(dmgId, bossBrains * 1.0D, AttributeModifier.Operation.ADD_VALUE));
            }
        }
    }

    public static boolean summonBioAlly(ServerLevel level, ServerPlayer player, ItemStack heartStack, ItemStack brainStack) {
        String typeId = ItemStackDataHelper.getString(heartStack, "EntityType");
        String entityName = ItemStackDataHelper.getString(heartStack, "EntityName");
        EntityType<?> targetType = null;
        if (typeId != null && !typeId.isEmpty()) {
            ResourceLocation rl = ResourceLocation.tryParse(typeId);
            if (rl != null && BuiltInRegistries.ENTITY_TYPE.containsKey(rl)) {
                targetType = BuiltInRegistries.ENTITY_TYPE.get(rl);
            }
        }
        if (targetType == null || targetType == EntityType.PLAYER) {
            targetType = EntityType.IRON_GOLEM;
        }

        Entity created = targetType.create(level);
        Mob ally;
        if (created instanceof Mob m) {
            ally = m;
        } else {
            if (created != null) created.discard();
            ally = EntityType.IRON_GOLEM.create(level);
            if (ally == null) return false;
        }

        Vec3 spawnPos = player.position().add(player.getLookAngle().multiply(1, 0, 1).normalize().scale(2.5D));
        ally.moveTo(spawnPos.x, player.getY() + 0.2D, spawnPos.z, player.getYRot(), 0.0F);
        ally.addTag(TAG_BIO_ALLY);
        EntityDataHelper.getCustomData(ally).putLong(TAG_BIO_EXPIRE, level.getGameTime() + 2400L);
        EntityDataHelper.getCustomData(ally).putUUID(TAG_BIO_OWNER, player.getUUID());
        ally.setCustomName(Component.literal("§d[Đồng Minh Sinh Học] §e" + (entityName != null && !entityName.isEmpty() ? entityName : ally.getName().getString())));
        ally.setCustomNameVisible(true);
        ally.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 2400, 1));
        ally.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 2400, 1));
        level.addFreshEntity(ally);

        if (!player.getAbilities().instabuild) {
            heartStack.shrink(1);
            brainStack.shrink(1);
        }

        level.playSound(null, spawnPos.x, spawnPos.y, spawnPos.z, SoundEvents.EVOKER_CAST_SPELL, SoundSource.PLAYERS, 1.4F, 1.1F);
        level.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, spawnPos.x, spawnPos.y + 1.0, spawnPos.z, 25, 0.5, 0.7, 0.5, 0.1);
        player.displayClientMessage(Component.literal("§d§l[DUNG HỢP SINH HỌC] §aĐã tái tạo §e" + ally.getCustomName().getString() + " §achiến đấu bảo vệ bạn trong 2 phút!"), true);
        return true;
    }

    public static void tickBioAllies(ServerLevel level) {
        if (level.getGameTime() % 10L != 0L) return;
        long now = level.getGameTime();
        for (ServerPlayer sp : level.players()) {
            List<Mob> allies = level.getEntitiesOfClass(Mob.class, sp.getBoundingBox().inflate(40.0D),
                    m -> m.isAlive() && m.getTags().contains(TAG_BIO_ALLY));
            for (Mob ally : allies) {
                CompoundTag tag = EntityDataHelper.getCustomData(ally);
                long expire = tag.getLong(TAG_BIO_EXPIRE);
                if (expire > 0 && now >= expire) {
                    level.sendParticles(ParticleTypes.SMOKE, ally.getX(), ally.getY() + 1.0, ally.getZ(), 16, 0.4, 0.5, 0.4, 0.04);
                    ally.discard();
                    continue;
                }
                UUID ownerId = tag.hasUUID(TAG_BIO_OWNER) ? tag.getUUID(TAG_BIO_OWNER) : null;
                if (ally.getTarget() != null && ownerId != null && ally.getTarget().getUUID().equals(ownerId)) {
                    ally.setTarget(null);
                }
                if (ally.getTarget() == null || !ally.getTarget().isAlive()) {
                    List<LivingEntity> hostiles = level.getEntitiesOfClass(LivingEntity.class, ally.getBoundingBox().inflate(20.0D),
                            e -> e != ally && e.isAlive() && e instanceof Enemy && !e.getTags().contains(TAG_BIO_ALLY));
                    if (!hostiles.isEmpty()) {
                        ally.setTarget(hostiles.get(0));
                    }
                }
            }
        }
    }
}
