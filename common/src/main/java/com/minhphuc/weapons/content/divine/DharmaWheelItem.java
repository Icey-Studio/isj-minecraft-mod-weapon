package com.minhphuc.weapons.content.divine;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * Pháp Luân Bát Chánh của Mahoraga (Eight-Handled Sword Divergent Sila Divine General Mahoraga's Dharma Wheel).
 * Vật phẩm kích hoạt dành riêng cho Chân Ma Vương (True Demon Lord).
 */
public class DharmaWheelItem extends Item {

    public DharmaWheelItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand usedHand) {
        ItemStack stack = player.getItemInHand(usedHand);
        if (!level.isClientSide() && player instanceof ServerPlayer serverPlayer) {
            DharmaWheelManager.toggleWheel(serverPlayer);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("§6✦ Pháp Khí Bát Chánh — Mahoraga").withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.literal("§cYêu cầu: §dChân Ma Vương (True Demon Lord)"));
        tooltip.add(Component.literal("§e[Chuột Phải] §fBật / Tắt Pháp Luân trên đỉnh đầu"));
        tooltip.add(Component.literal("§7• Xoay 45° sau mỗi đòn để thích nghi: §e25% → 50% → 75% → §a100% Miễn nhiễm"));
        tooltip.add(Component.literal("§7• Ghi nhớ tối đa §b4 nhóm sát thương §7cùng lúc (Vanilla & Mod)"));
        tooltip.add(Component.literal("§7• Khi đạt 100%: Tự hồi phục HP & Ma tố khi trúng đòn tương ứng"));
    }
}
