package com.minhphuc.weapons.content.zeno;

import com.minhphuc.weapons.entity.zeno.ZenoEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Skill Xóa Sổ (do Zeno ban tặng, dùng 1 lần rồi biến mất):
 * Chỉ định bất kỳ sinh vật / Boss nào trước mặt -> Xóa sổ biến mất vĩnh viễn kèm hiệu ứng sọc dọc.
 */
public class ZenoEraseItem extends Item {

    public ZenoEraseItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide() || !(level instanceof ServerLevel sl) || !(player instanceof ServerPlayer sp)) {
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
        }

        if (sp.isShiftKeyDown()) {
            ZenoEraseManager.triggerPlayerUniverseErase(sl, sp);
            if (!sp.isCreative()) {
                stack.shrink(1);
            }
            return InteractionResultHolder.consume(stack);
        }

        double range = 40.0D;
        Vec3 eye = sp.getEyePosition(1.0F);
        Vec3 look = sp.getViewVector(1.0F);
        Vec3 end = eye.add(look.scale(range));
        AABB searchBox = sp.getBoundingBox().expandTowards(look.scale(range)).inflate(2.2D);
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(
                sp, eye, end, searchBox,
                e -> e instanceof LivingEntity && e != sp && !(e instanceof ZenoEntity) && e.isAlive(),
                range * range
        );

        if (hit == null || !(hit.getEntity() instanceof LivingEntity target)) {
            sp.displayClientMessage(Component.literal("§b[Xóa Sổ] §eNhắm vào sinh vật để xóa sổ, hoặc giữ Shift + Chuột Phải để Xóa Sổ Vũ Trụ!"), true);
            return InteractionResultHolder.fail(stack);
        }

        ZenoEraseManager.scheduleEntityErase(sl, target);
        sp.displayClientMessage(Component.literal("§b§l[Xóa Sổ] §fĐã xóa sổ §e" + target.getDisplayName().getString() + " §fkhỏi thực tại!"), true);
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
        tooltip.add(Component.literal("§b✦ Quyền Năng Toàn Vương — Xóa Sổ").withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.literal("§e[Chuột Phải vào mục tiêu] §fXóa sổ cá nhân tức thì (~0.5s)"));
        tooltip.add(Component.literal("§e[Shift + Chuột Phải / Không khí] §bXóa Sổ Vũ Trụ (Cinematic 3D Trái Đất)"));
        tooltip.add(Component.literal("§7(Dùng 1 lần rồi biến mất)"));
    }
}
