package com.minhphuc.weapons.content.sakamoto;

import com.minhphuc.weapons.config.SkillVisualConfig;
import com.minhphuc.weapons.network.ClientboundCinematicSkillPacket;
import com.minhphuc.weapons.network.ModMessages;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * KATANA CỦA TAKAMURA (SAKAMOTO DAYS)
 * - Vũ khí kiếm đạo tối thượng rơi từ Takamura ở Thách Đấu Sinh Tử.
 * - Nội tại khi cầm: Tự động chém rụng đạn đạo thù địch bay tới.
 * - Chuột Phải: Sóng Kiếm Khí 35m (Trảm Không).
 * - Shift + Chuột Phải: Loạn Trảm Không Gian (Lồng lưới chém 3D bán kính 10m).
 */
public class TakamuraKatanaItem extends SwordItem {

    public TakamuraKatanaItem(Properties properties) {
        super(Tiers.NETHERITE, properties.attributes(SwordItem.createAttributes(Tiers.NETHERITE, 18, -2.0F)));
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slotId, boolean isSelected) {
        if (level.isClientSide() || !isSelected || !(entity instanceof ServerPlayer player)) return;
        if (player.tickCount % 2 != 0) return;

        // Nội tại: Tự động chém rụng đạn đạo thù địch trong bán kính 3.8m
        ServerLevel sl = (ServerLevel) level;
        List<Projectile> incoming = sl.getEntitiesOfClass(Projectile.class, player.getBoundingBox().inflate(3.8D),
                p -> p.isAlive() && p.getOwner() != player);
        for (Projectile proj : incoming) {
            if (sl.random.nextFloat() <= 0.60F) {
                sl.sendParticles(ParticleTypes.SWEEP_ATTACK, proj.getX(), proj.getY(), proj.getZ(), 1, 0, 0, 0, 0);
                sl.sendParticles(ParticleTypes.CRIT, proj.getX(), proj.getY(), proj.getZ(), 6, 0.15, 0.15, 0.15, 0.08);
                sl.playSound(null, proj.getX(), proj.getY(), proj.getZ(), SoundEvents.ANVIL_PLACE, SoundSource.PLAYERS, 0.45F, 2.0F);
                proj.discard();
            }
        }
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide() && player instanceof ServerPlayer sp) {
            ServerLevel sl = (ServerLevel) level;
            if (sp.isShiftKeyDown()) {
                castOmnidirectionalCage(sl, sp);
                sp.getCooldowns().addCooldown(this, 35);
            } else {
                castHorizonCleave(sl, sp);
                sp.getCooldowns().addCooldown(this, 18);
            }
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    public static void castHorizonCleave(ServerLevel sl, ServerPlayer sp) {
        Vec3 eye = sp.getEyePosition();
        Vec3 dir = sp.getLookAngle().normalize();
        double range = 35.0D;

        ModMessages.sendToPlayers(sl.players(), new ClientboundCinematicSkillPacket(
                SkillVisualConfig.SKILL_TAKAMURA_SLASH,
                sp.getUUID(),
                eye.add(dir.scale(1.5D)),
                dir,
                22,
                ClientboundCinematicSkillPacket.ACTION_START,
                1.4F
        ));

        sl.playSound(null, sp.getX(), sp.getY(), sp.getZ(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.8F, 1.6F);
        sl.playSound(null, sp.getX(), sp.getY(), sp.getZ(), SoundEvents.TRIDENT_THROW.value(), SoundSource.PLAYERS, 1.4F, 1.8F);

        AABB box = new AABB(eye, eye.add(dir.scale(range))).inflate(3.2D);
        for (LivingEntity target : sl.getEntitiesOfClass(LivingEntity.class, box, e -> isValidTarget(sp, e))) {
            Vec3 rel = target.getEyePosition().subtract(eye);
            double proj = rel.dot(dir);
            if (proj >= 0.0D && proj <= range) {
                double perpSq = rel.subtract(dir.scale(proj)).lengthSqr();
                if (perpSq <= 3.0D * 3.0D) {
                    target.hurt(sl.damageSources().playerAttack(sp), 48.0F);
                    target.hurt(sl.damageSources().indirectMagic(sp, sp), 18.0F);
                    sl.sendParticles(ParticleTypes.SWEEP_ATTACK, target.getX(), target.getEyeY(), target.getZ(), 2, 0.3, 0.3, 0.3, 0.0);
                }
            }
        }
    }

    public static void castOmnidirectionalCage(ServerLevel sl, ServerPlayer sp) {
        double radius = 10.0D;
        Vec3 center = sp.position().add(0.0D, 1.2D, 0.0D);

        ModMessages.sendToPlayers(sl.players(), new ClientboundCinematicSkillPacket(
                SkillVisualConfig.SKILL_TAKAMURA_SLASH,
                sp.getUUID(),
                center,
                sp.getLookAngle().normalize(),
                26,
                ClientboundCinematicSkillPacket.ACTION_START,
                -2.0F
        ));

        sl.playSound(null, sp.getX(), sp.getY(), sp.getZ(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 2.0F, 0.85F);
        sl.playSound(null, sp.getX(), sp.getY(), sp.getZ(), SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.PLAYERS, 1.2F, 1.7F);

        AABB box = sp.getBoundingBox().inflate(radius);
        for (LivingEntity target : sl.getEntitiesOfClass(LivingEntity.class, box, e -> isValidTarget(sp, e))) {
            if (target.position().distanceToSqr(sp.position()) <= radius * radius) {
                target.invulnerableTime = 0;
                target.hurt(sl.damageSources().playerAttack(sp), 62.0F);
                target.hurt(sl.damageSources().indirectMagic(sp, sp), 24.0F);
                sl.sendParticles(ParticleTypes.SWEEP_ATTACK, target.getX(), target.getEyeY(), target.getZ(), 3, 0.4, 0.4, 0.4, 0.0);
            }
        }
    }

    private static boolean isValidTarget(ServerPlayer sp, LivingEntity e) {
        if (e == null || e == sp || !e.isAlive() || e.isSpectator()) return false;
        if (e instanceof Villager) return false;
        return !(e instanceof TamableAnimal ta && ta.isTame() && sp.getUUID().equals(ta.getOwnerUUID()));
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("§7§l[SAKAMOTO DAYS - THANH KIẾM CỦA ORDER]"));
        tooltip.add(Component.literal("§fKatana sắc bén đến mức cắt đứt cả không gian và đạn đạo."));
        tooltip.add(Component.literal("§7- §bNội tại: §fTự động chém rơi đạn đạo bay tới khi cầm trên tay"));
        tooltip.add(Component.literal("§7- §eChuột Phải: §fTrảm Không (Sóng Kiếm Khí 35m)"));
        tooltip.add(Component.literal("§7- §dShift + Chuột Phải: §fLoạn Trảm Không Gian (Lưới Chém 3D 10m)"));
    }
}
