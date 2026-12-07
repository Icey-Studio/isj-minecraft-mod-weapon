package com.minhphuc.weapons.content.zeno;

import com.minhphuc.weapons.entity.ModEntities;
import com.minhphuc.weapons.entity.zeno.ZenoEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.UUID;

/**
 * Nút Triệu Hồi Toàn Vương Zeno:
 * - Tìm được ở Sáng Tạo hoặc rương cực hiếm.
 * - Lần bấm 1 triệu hồi Zeno (liên kết 3 điều ước). Nếu đi xa khi chưa hết 3 điều ước, bấm lại để gọi Zeno tới ngay.
 * - Sau khi Zeno thực hiện xong cả 3 điều ước, nút biến mất vĩnh viễn.
 */
public class ZenoButtonItem extends Item {

    private static final String TAG_ZENO_UUID = "LinkedZenoUuid";
    private static final String TAG_WISHES_LEFT = "ZenoWishesLeft";

    public ZenoButtonItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide() || !(level instanceof ServerLevel sl) || !(player instanceof ServerPlayer sp)) {
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
        }

        CustomData customData = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY);
        CompoundTag tag = customData.copyTag();

        Vec3 look = sp.getLookAngle().multiply(1.0D, 0.0D, 1.0D);
        if (look.lengthSqr() < 0.01D) look = new Vec3(0.0D, 0.0D, 1.0D);
        Vec3 spawnPos = sp.position().add(look.normalize().scale(2.2D));

        if (tag.hasUUID(TAG_ZENO_UUID)) {
            UUID linkedId = tag.getUUID(TAG_ZENO_UUID);
            int wishesLeft = tag.contains(TAG_WISHES_LEFT) ? tag.getInt(TAG_WISHES_LEFT) : 3;
            if (wishesLeft <= 0) {
                stack.shrink(1);
                return InteractionResultHolder.consume(stack);
            }

            Entity existing = sl.getEntity(linkedId);
            if (existing instanceof ZenoEntity zeno && zeno.isAlive()) {
                zeno.teleportTo(spawnPos.x, sp.getY(), spawnPos.z);
                zeno.triggerArrival();
                zeno.sayTo(sp, "Ta tới ngay đây nè! Vẫn còn §e" + zeno.getWishesLeft() + "§f điều ước đó nha~");
                return InteractionResultHolder.sidedSuccess(stack, false);
            }

            // Zeno ở chiều khác hoặc bị unload -> triệu hồi lại Zeno với đúng số điều ước còn lại
            ZenoEntity recalled = spawnLinkedZeno(sl, sp, spawnPos, wishesLeft);
            if (recalled != null) {
                tag.putUUID(TAG_ZENO_UUID, recalled.getUUID());
                tag.putInt(TAG_WISHES_LEFT, wishesLeft);
                stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
                recalled.sayTo(sp, "Ủa bạn đi đâu vậy? Ta qua đây rồi nè (còn §e" + wishesLeft + "§f điều ước)!");
            }
            return InteractionResultHolder.sidedSuccess(stack, false);
        }

        ZenoEntity zeno = spawnLinkedZeno(sl, sp, spawnPos, 3);
        if (zeno != null) {
            tag.putUUID(TAG_ZENO_UUID, zeno.getUUID());
            tag.putInt(TAG_WISHES_LEFT, 3);
            stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
            zeno.sayTo(sp, "Ồ~ Là bạn bấm nút gọi ta hả? Ta có thể làm giúp bạn §e3 việc§f nhé! Click tay không vào ta đi~");
        }
        return InteractionResultHolder.sidedSuccess(stack, false);
    }

    private static ZenoEntity spawnLinkedZeno(ServerLevel sl, ServerPlayer owner, Vec3 pos, int wishesLeft) {
        ZenoEntity zeno = ModEntities.ZENO.get().create(sl);
        if (zeno == null) return null;
        zeno.moveTo(pos.x, owner.getY(), pos.z, owner.getYRot() + 180.0F, 0.0F);
        zeno.setSummoned(true);
        zeno.setOwnerUuid(owner.getUUID());
        zeno.setWishesLeft(wishesLeft);
        zeno.triggerArrival();
        sl.addFreshEntity(zeno);
        return zeno;
    }

    public static void syncButtonWishes(ServerPlayer player, UUID zenoUuid, int wishesLeft) {
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack st = player.getInventory().getItem(i);
            if (st.getItem() instanceof ZenoButtonItem) {
                CompoundTag tag = st.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
                if (tag.hasUUID(TAG_ZENO_UUID) && tag.getUUID(TAG_ZENO_UUID).equals(zenoUuid)) {
                    tag.putInt(TAG_WISHES_LEFT, wishesLeft);
                    st.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
                }
            }
        }
    }

    public static void consumeLinkedButton(ServerPlayer player, UUID zenoUuid) {
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack st = player.getInventory().getItem(i);
            if (st.getItem() instanceof ZenoButtonItem) {
                CompoundTag tag = st.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
                if (tag.hasUUID(TAG_ZENO_UUID) && tag.getUUID(TAG_ZENO_UUID).equals(zenoUuid)) {
                    st.shrink(1);
                    return;
                }
            }
        }
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        CompoundTag tag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        tooltip.add(Component.literal("§d✦ Nút Triệu Hồi Toàn Vương Zeno").withStyle(ChatFormatting.LIGHT_PURPLE));
        if (tag.hasUUID(TAG_ZENO_UUID)) {
            int left = tag.contains(TAG_WISHES_LEFT) ? tag.getInt(TAG_WISHES_LEFT) : 3;
            tooltip.add(Component.literal("§eĐã liên kết §7— Còn §a" + left + "/3 §7điều ước (Bấm để gọi Zeno tới)"));
        } else {
            tooltip.add(Component.literal("§7Dùng 1 lần (biến mất sau khi hoàn tất 3 điều ước của Zeno)"));
        }
    }
}
