package com.minhphuc.weapons.content.dbs;

import com.minhphuc.weapons.entity.dbs.DragonBallEntity;
import net.minecraft.ChatFormatting;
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
import net.minecraft.world.phys.AABB;

import java.util.List;

/**
 * Máy Dò Ngọc Rồng (Dragon Radar): Quét tìm Ngọc Rồng gần nhất trong bán kính 256 block.
 */
public class DragonRadarItem extends Item {

    public DragonRadarItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide() || !(level instanceof ServerLevel sl) || !(player instanceof ServerPlayer sp)) {
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
        }

        List<DragonBallEntity> found = sl.getEntitiesOfClass(DragonBallEntity.class,
                new AABB(sp.position(), sp.position()).inflate(256.0D),
                DragonBallEntity::isAlive);

        sl.playSound(null, sp.getX(), sp.getY(), sp.getZ(), SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.PLAYERS, 0.9F, 1.8F);
        if (found.isEmpty()) {
            sp.displayClientMessage(Component.literal("§a[Dragon Radar] §7Không phát hiện tín hiệu Ngọc Rồng nào."), true);
            return InteractionResultHolder.success(stack);
        }

        DragonBallEntity nearest = found.get(0);
        double bestDist = sp.distanceToSqr(nearest);
        for (DragonBallEntity b : found) {
            double d = sp.distanceToSqr(b);
            if (d < bestDist) {
                bestDist = d;
                nearest = b;
            }
        }

        int dist = (int) Math.round(Math.sqrt(bestDist));
        String type = nearest.isSuperBall() ? "§eNgọc Siêu Cấp" : "§6Ngọc Trái Đất";
        sp.displayClientMessage(Component.literal("§a[Dragon Radar] §fPhát hiện " + type + " §c" + nearest.getStars() + "★ §7cách §b" + dist + "m §7(" + (int) nearest.getX() + ", " + (int) nearest.getY() + ", " + (int) nearest.getZ() + ")"), true);
        return InteractionResultHolder.success(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("§a✦ Máy Dò Ngọc Rồng (Dragon Radar)").withStyle(ChatFormatting.GREEN));
        tooltip.add(Component.literal("§e[Chuột Phải] §fQuét tín hiệu Ngọc Rồng trong bán kính 256m"));
    }
}
