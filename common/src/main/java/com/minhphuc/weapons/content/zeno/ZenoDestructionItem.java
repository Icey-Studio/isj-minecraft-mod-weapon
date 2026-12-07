package com.minhphuc.weapons.content.zeno;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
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
 * Skill Phá Hủy — Hakai (do Zeno ban tặng, dùng 1 lần rồi biến mất):
 * Giải phóng cầu Hủy Diệt cực đại tại điểm nhìn, phá hủy địa hình và xóa sổ mọi kẻ địch.
 */
public class ZenoDestructionItem extends Item {

    public ZenoDestructionItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide() || !(level instanceof ServerLevel sl) || !(player instanceof ServerPlayer sp)) {
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
        }

        ZenoEraseManager.castDestructionSphere(sl, sp);
        if (!sp.isCreative()) {
            stack.shrink(1);
        }
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("§5✦ Quyền Năng Toàn Vương — Phá Hủy (Hakai)").withStyle(ChatFormatting.DARK_PURPLE));
        tooltip.add(Component.literal("§e[Chuột Phải] §fPhóng cầu Hủy Diệt phá tan địa hình & kẻ địch diện rộng"));
        tooltip.add(Component.literal("§7(Dùng 1 lần rồi biến mất)"));
    }
}
