package com.minhphuc.weapons.content.zeno;

import com.minhphuc.weapons.entity.ModEntities;
import com.minhphuc.weapons.entity.dbs.ZenoGuardEntity;
import com.minhphuc.weapons.entity.zeno.ZenoEntity;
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
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Nút Toàn Vương Vĩnh Viễn:
 * - Phần thưởng khi vô địch Đấu Trường Toàn Vương hoặc đạt tình bạn tối thượng với Zeno.
 * - Không biến mất sau khi dùng (hồi chiêu 60 giây), triệu hồi Song Vương Zeno + 2 Hộ Vệ Toàn Vương.
 */
public class PermanentZenoButtonItem extends Item {

    public PermanentZenoButtonItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide() || !(level instanceof ServerLevel sl) || !(player instanceof ServerPlayer sp)) {
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
        }

        if (sp.getCooldowns().isOnCooldown(this) && !sp.isCreative()) {
            sp.displayClientMessage(Component.literal("§d[Nút Toàn Vương Vĩnh Viễn] §7Đang hồi chiêu..."), true);
            return InteractionResultHolder.fail(stack);
        }
        sp.getCooldowns().addCooldown(this, 1200); // 60 giây

        Vec3 look = sp.getLookAngle().multiply(1.0D, 0.0D, 1.0D);
        if (look.lengthSqr() < 0.01D) look = new Vec3(0.0D, 0.0D, 1.0D);
        Vec3 spawnPos = sp.position().add(look.normalize().scale(2.4D));

        ZenoEntity zeno = ModEntities.ZENO.get().create(sl);
        if (zeno != null) {
            zeno.moveTo(spawnPos.x, sp.getY(), spawnPos.z, sp.getYRot() + 180.0F, 0.0F);
            zeno.setSummoned(true);
            zeno.setOwnerUuid(sp.getUUID());
            zeno.setWishesLeft(3);
            zeno.setMoodScore(85);
            zeno.triggerArrival();
            sl.addFreshEntity(zeno);
            zeno.sayTwinPair(sl, "Bạn thân gọi bọn ta tới chơi hả?!", "Tới ngay đây nè~ Có 3 điều ước cho bạn đó!");
        }

        for (int side : new int[]{-2, 2}) {
            ZenoGuardEntity guard = ModEntities.ZENO_GUARD.get().create(sl);
            if (guard != null) {
                guard.moveTo(spawnPos.x + side, sp.getY(), spawnPos.z + 1.2D, sp.getYRot() + 180.0F, 0.0F);
                guard.setTemporaryEscort(1200);
                guard.setProtectedPlayerUuid(sp.getUUID());
                sl.addFreshEntity(guard);
                guard.playArrivalVfx(sl);
            }
        }
        return InteractionResultHolder.sidedSuccess(stack, false);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("§d✦ Nút Toàn Vương Vĩnh Viễn (Bạn Thân)").withStyle(ChatFormatting.LIGHT_PURPLE));
        tooltip.add(Component.literal("§eTriệu hồi Song Vương Zeno + 2 Hộ Vệ Toàn Vương (Hồi chiêu 60s)"));
        tooltip.add(Component.literal("§7Không bao giờ biến mất sau khi sử dụng"));
    }
}
