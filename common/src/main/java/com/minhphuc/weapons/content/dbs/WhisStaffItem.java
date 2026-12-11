package com.minhphuc.weapons.content.dbs;

import com.minhphuc.weapons.content.tensura.MagiculesManager;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Quyền Trượng Thiên Sứ (Whis's Staff) với 4 quyền năng:
 * 1. [Chuột Phải]: Du hành qua Cột Plasma 3D 4 chặng (Trái Đất → Vũ Trụ Vô Tận → Hành Tinh Beerus → Cung Điện Zeno → Trái Đất).
 * 2. [Shift + Chuột Phải]: Đảo Ngược Thời Gian (hồi đầy HP/MP, giải hiệu ứng xấu, hồi phục đồng minh).
 * 3. [Đánh trúng mục tiêu]: Sóng Gõ Quyền Trượng đẩy lùi & xóa buff Kháng Cự / Hấp Thụ.
 * 4. [Nội tại]: Tự động né 35% đòn đánh (75% nếu đã mở khóa Ultra Instinct).
 */
public class WhisStaffItem extends Item {

    public WhisStaffItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide() || !(level instanceof ServerLevel sl) || !(player instanceof ServerPlayer sp)) {
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
        }

        if (sp.isShiftKeyDown()) {
            // Quyền năng 2: Đảo Ngược Thời Gian
            sp.setHealth(sp.getMaxHealth());
            sp.getFoodData().eat(20, 20.0F);
            sp.removeAllEffects();
            MagiculesManager.restoreMagicules(sp, MagiculesManager.getMaxMagicules(sp));
            for (LivingEntity ally : sl.getEntitiesOfClass(LivingEntity.class, sp.getBoundingBox().inflate(12.0D), e -> e.isAlive())) {
                if (!(ally instanceof net.minecraft.world.entity.monster.Enemy)) {
                    ally.setHealth(ally.getMaxHealth());
                }
            }
            sl.sendParticles(ParticleTypes.END_ROD, sp.getX(), sp.getY() + 1.0, sp.getZ(), 40, 1.0, 1.0, 1.0, 0.06);
            sl.playSound(null, sp.getX(), sp.getY(), sp.getZ(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 1.4F, 1.8F);
            sp.displayClientMessage(Component.literal("§b§l[Đảo Ngược Thời Gian] §fĐã tua ngược thực tại — hồi phục toàn bộ HP/MP & đồng minh!"), true);
            sp.getCooldowns().addCooldown(this, 100);
            return InteractionResultHolder.consume(stack);
        }

        // Quyền năng 1: Du hành 4 chiều không gian liên hoàn
        var dim = sl.dimension();
        if (dim.equals(DragonBallDimensionManager.ZENO_PALACE_KEY)) {
            DragonBallDimensionManager.travelWithPlasmaCinematic(sp, Level.OVERWORLD, false, DragonBallDimensionManager.CompanionType.WHIS);
        } else if (dim.equals(DragonBallDimensionManager.BEERUS_PLANET_KEY)) {
            DragonBallDimensionManager.travelWithPlasmaCinematic(sp, DragonBallDimensionManager.ZENO_PALACE_KEY, true, DragonBallDimensionManager.CompanionType.WHIS);
        } else if (dim.equals(DragonBallDimensionManager.OUTER_SPACE_KEY)) {
            DragonBallDimensionManager.travelWithPlasmaCinematic(sp, DragonBallDimensionManager.BEERUS_PLANET_KEY, false, DragonBallDimensionManager.CompanionType.WHIS);
        } else {
            DragonBallDimensionManager.travelWithPlasmaCinematic(sp, DragonBallDimensionManager.OUTER_SPACE_KEY, false, DragonBallDimensionManager.CompanionType.WHIS);
        }
        sp.getCooldowns().addCooldown(this, 80);
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        // Quyền năng 3: Sóng Gõ Quyền Trượng
        target.removeEffect(MobEffects.DAMAGE_RESISTANCE);
        target.removeEffect(MobEffects.ABSORPTION);
        Vec3 push = target.position().subtract(attacker.position());
        if (push.lengthSqr() > 0.01D) {
            push = push.normalize().scale(2.2D);
            target.push(push.x, 0.65D, push.z);
        }
        return super.hurtEnemy(stack, target, attacker);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("§b✦ Quyền Trượng Thiên Sứ (Whis Staff)").withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.literal("§e[Chuột Phải] §fDu hành (Trái Đất → Vũ Trụ → Beerus → Zeno → Trái Đất)"));
        tooltip.add(Component.literal("§e[Shift + Chuột Phải] §bĐảo Ngược Thời Gian §7(Hồi 100% HP/MP & đồng minh)"));
        tooltip.add(Component.literal("§e[Tấn Công] §7Sóng gõ đẩy lùi & xóa giáp ảo | §dNội tại: Tự động né 35% (75% với UI)"));
    }
}
