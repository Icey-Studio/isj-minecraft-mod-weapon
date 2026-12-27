package com.minhphuc.weapons.content.jjk;

import com.minhphuc.weapons.content.zeno.ZenoPermanentSkillManager;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * HẠT NHÂN VÔ VI (IDLE TRANSFIGURATION CORE)
 * - Rơi khi đánh bại Mahito.
 * - Chuột Phải để hấp thụ và mở khóa vĩnh viễn kỹ năng "Vô Vi Chuyển Biến" (chết không mất).
 */
public class IdleTransfigurationCoreItem extends Item {

    public IdleTransfigurationCoreItem(Properties properties) {
        super(properties);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide() && player instanceof ServerPlayer sp) {
            if (ZenoPermanentSkillManager.hasIdleTransfiguration(sp)) {
                sp.displayClientMessage(Component.literal("§3[Vô Vi Chuyển Biến] §fBạn đã lĩnh hội kỹ năng vĩnh viễn này từ trước!"), true);
                return InteractionResultHolder.pass(stack);
            }
            ZenoPermanentSkillManager.unlockIdleTransfiguration(sp);
            if (!sp.getAbilities().instabuild) {
                stack.shrink(1);
            }
            ServerLevel sl = (ServerLevel) level;
            sl.playSound(null, sp.getX(), sp.getY(), sp.getZ(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 1.5F, 1.2F);
            sl.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, sp.getX(), sp.getY() + 1.0, sp.getZ(), 30, 0.5, 0.7, 0.5, 0.08);
            return InteractionResultHolder.sidedSuccess(stack, false);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("§3§l[JUJUTSU KAISEN - NGUYỀN HỒN ĐẶC CẤP]"));
        tooltip.add(Component.literal("§fHạt nhân linh hồn kết tinh từ Mahito."));
        tooltip.add(Component.literal("§e⚡ [Chuột Phải] §aMở khóa vĩnh viễn Skill §dVô Vi Chuyển Biến §a(chết không mất)!"));
    }
}
