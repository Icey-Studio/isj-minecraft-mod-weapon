package com.minhphuc.weapons.content.darkgathering;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.List;

/**
 * HUYẾT THẦN ĐAN (BLOOD GOD ELIXIR)
 * Chế tạo từ Trái Tim Bị Cắt + Bộ Não Bị Cắt + Phôi Vàng + Chai Thủy Tinh.
 * Hồi 100% HP, thanh tẩy hiệu ứng bất lợi, ban Buff Tăng Tốc + Kháng Đòn + Sức Mạnh 45s.
 */
public class BloodGodElixirItem extends Item {

    public BloodGodElixirItem(Properties properties) {
        super(properties.stacksTo(16).rarity(Rarity.EPIC));
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide() && player instanceof ServerPlayer sp) {
            sp.setHealth(sp.getMaxHealth());
            List<MobEffectInstance> toRemove = new ArrayList<>();
            for (MobEffectInstance eff : sp.getActiveEffects()) {
                if (eff.getEffect().value().getCategory() == MobEffectCategory.HARMFUL) {
                    toRemove.add(eff);
                }
            }
            for (MobEffectInstance eff : toRemove) {
                sp.removeEffect(eff.getEffect());
            }

            int dur = 900; // 45 giây
            sp.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, dur, 1));
            sp.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, dur, 1));
            sp.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, dur, 2));
            sp.addEffect(new MobEffectInstance(MobEffects.REGENERATION, dur, 1));

            ServerLevel sl = (ServerLevel) level;
            sl.playSound(null, sp.getX(), sp.getY(), sp.getZ(), SoundEvents.GENERIC_DRINK, SoundSource.PLAYERS, 1.2F, 1.1F);
            sl.playSound(null, sp.getX(), sp.getY(), sp.getZ(), SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 0.9F, 1.4F);
            sl.sendParticles(ParticleTypes.HEART, sp.getX(), sp.getY() + 1.0, sp.getZ(), 20, 0.5, 0.6, 0.5, 0.08);
            sp.displayClientMessage(Component.literal("§c§l[HUYẾT THẦN ĐAN] §aHồi phục 100% sinh lực, thanh tẩy bất lợi & kích hoạt Buff 45s!"), true);

            if (!sp.getAbilities().instabuild) {
                stack.shrink(1);
            }
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("§c§l[DƯỢC PHẨM MA TỐ TỐI THƯỢNG]"));
        tooltip.add(Component.literal("§7Tinh luyện từ Trái Tim & Bộ Não bị cắt."));
        tooltip.add(Component.literal("§e⚡ [Chuột Phải] §aHồi 100% HP, xóa hiệu ứng xấu + Buff Tốc/Kháng/Sức Mạnh 45s."));
    }
}
