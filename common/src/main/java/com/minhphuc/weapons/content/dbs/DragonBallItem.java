package com.minhphuc.weapons.content.dbs;

import com.minhphuc.weapons.entity.ModEntities;
import com.minhphuc.weapons.entity.dbs.DragonBallEntity;
import com.minhphuc.weapons.entity.dbs.ShenronEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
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
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Vật phẩm Ngọc Rồng (1★–7★) loại Trái Đất hoặc Siêu Cấp.
 * - Chuột phải đặt Ngọc Rồng 3D xuống đất.
 * - Shift + Chuột phải khi mang đủ 7 viên (1★–7★) trong túi đồ -> Triệu hồi trực tiếp Rồng Thần 3D!
 */
public class DragonBallItem extends Item {

    private final boolean isSuper;
    private final int stars;

    public DragonBallItem(Properties properties, boolean isSuper, int stars) {
        super(properties);
        this.isSuper = isSuper;
        this.stars = stars;
    }

    public boolean isSuperBall() {
        return isSuper;
    }

    public int getStars() {
        return stars;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide() || !(level instanceof ServerLevel sl) || !(player instanceof ServerPlayer sp)) {
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
        }

        if (sp.isShiftKeyDown()) {
            // Kiểm tra đủ 7 viên 1★–7★ trong túi
            int[] slots = new int[7];
            for (int s = 1; s <= 7; s++) {
                slots[s - 1] = findStarSlot(sp, isSuper, s);
                if (slots[s - 1] == -1) {
                    sp.displayClientMessage(Component.literal("§6[Ngọc Rồng] §cBạn cần đủ cả 7 viên (" + (isSuper ? "Siêu Cấp" : "Trái Đất") + " 1★–7★) để triệu hồi nhanh!"), true);
                    return InteractionResultHolder.fail(stack);
                }
            }
            if (!sp.isCreative()) {
                for (int slot : slots) {
                    sp.getInventory().getItem(slot).shrink(1);
                }
            }
            if (!isSuper) sl.setDayTime(15000L);
            Vec3 look = sp.getLookAngle().multiply(1, 0, 1).normalize();
            Vec3 pos = sp.position().add(look.scale(isSuper ? 8.0D : 5.0D));
            ShenronEntity dragon = ModEntities.SHENRON.get().create(sl);
            if (dragon != null) {
                dragon.moveTo(pos.x, sp.getY() + (isSuper ? 6.0D : 2.5D), pos.z, sp.getYRot() + 180.0F, 0.0F);
                dragon.setSuperShenron(isSuper);
                dragon.setOwnerUuid(sp.getUUID());
                dragon.setWishesLeft(isSuper ? 2 : 1);
                sl.addFreshEntity(dragon);
            }
            sl.playSound(null, sp.getX(), sp.getY(), sp.getZ(), SoundEvents.ENDER_DRAGON_GROWL, SoundSource.NEUTRAL, 2.0F, isSuper ? 0.65F : 0.9F);
            return InteractionResultHolder.consume(stack);
        }

        // Đặt Ngọc Rồng 3D xuống thế giới
        HitResult hit = sp.pick(6.0D, 0.0F, false);
        Vec3 placePos = hit.getType() == HitResult.Type.BLOCK
                ? hit.getLocation().add(0, 0.05, 0)
                : sp.position().add(sp.getLookAngle().scale(2.0D));
        BlockPos bp = BlockPos.containing(placePos);

        DragonBallEntity ball = ModEntities.DRAGON_BALL.get().create(sl);
        if (ball != null) {
            ball.moveTo(placePos.x, Math.max(bp.getY(), placePos.y), placePos.z, 0.0F, 0.0F);
            ball.setSuperBall(isSuper);
            ball.setStars(stars);
            sl.addFreshEntity(ball);
            if (!sp.isCreative()) {
                stack.shrink(1);
            }
            sl.playSound(null, placePos.x, placePos.y, placePos.z, SoundEvents.AMETHYST_BLOCK_PLACE, SoundSource.BLOCKS, 1.0F, 1.2F);
        }
        return InteractionResultHolder.consume(stack);
    }

    private static int findStarSlot(ServerPlayer sp, boolean isSuper, int star) {
        Item target = DragonBallEntity.getItemFor(isSuper, star);
        for (int i = 0; i < sp.getInventory().getContainerSize(); i++) {
            if (sp.getInventory().getItem(i).is(target)) {
                return i;
            }
        }
        return -1;
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return isSuper;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal((isSuper ? "§e✦ Ngọc Rồng Siêu Cấp " : "§6✦ Ngọc Rồng Trái Đất ") + stars + "★")
                .withStyle(isSuper ? ChatFormatting.YELLOW : ChatFormatting.GOLD));
        tooltip.add(Component.literal("§7[Chuột Phải] Đặt Ngọc Rồng xuống đất"));
        tooltip.add(Component.literal("§7[Shift + Chuột Phải] Triệu hồi Rồng Thần nếu đủ 7 viên 1★–7★"));
    }
}
