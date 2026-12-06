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
            if (player.isShiftKeyDown()) {
                DharmaWheelManager.castDharmaShockwave(serverPlayer.serverLevel(), serverPlayer);
            } else {
                DharmaWheelManager.toggleWheel(serverPlayer);
            }
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("§6✦ Pháp Khí Bát Chánh — Mahoraga (50 Tình Huống)").withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.literal("§e[Chuột Phải] §fBật / Tắt Pháp Luân trên đỉnh đầu"));
        tooltip.add(Component.literal("§e[Shift + Chuột Phải] §bXung Kích Bát Chánh §7(Hất tung & giải giáp 12m)"));
        tooltip.add(Component.literal("§e[Shift + Chuột Trái] §dHấp Tinh Ma Tố §7(Hút HP & MP từ địch 16m)"));
        tooltip.add(Component.literal("§7• §fNgười thường: §7Tối đa §e2 ô nhớ§7, giảm sát thương tới §e75% (Nấc 3)"));
        tooltip.add(Component.literal("§7• §dChân Ma Vương: §7Mở khóa §d§lVòng Vô Hạn §7— Thích nghi vô hạn §bNhóm + Sinh vật + Kỹ năng"));
    }
}
