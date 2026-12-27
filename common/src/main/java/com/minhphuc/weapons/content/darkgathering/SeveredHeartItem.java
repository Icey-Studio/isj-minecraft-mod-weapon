package com.minhphuc.weapons.content.darkgathering;

import com.minhphuc.weapons.data.ItemStackDataHelper;
import com.minhphuc.weapons.init.ModItems;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;

import java.util.List;

public class SeveredHeartItem extends Item {

    public SeveredHeartItem(Properties properties) {
        super(properties.stacksTo(1).rarity(Rarity.EPIC).fireResistant());
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }

    @Override
    public Component getName(ItemStack stack) {
        String entityName = ItemStackDataHelper.getString(stack, "EntityName");
        if (entityName != null && !entityName.isEmpty()) {
            return Component.literal("§c§lTrái Tim: §e" + entityName);
        }
        return Component.translatable(this.getDescriptionId(stack));
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("§4§l[TRÁI TIM BỊ TÁCH RỜI]"));
        tooltip.add(Component.literal("§7Bị cắt lìa khỏi cơ thể bởi"));
        tooltip.add(Component.literal("§b§lTuyệt Kĩ Chém Xuyên Thời Gian§7."));
        tooltip.add(Component.literal(""));

        String entityName = ItemStackDataHelper.getString(stack, "EntityName");
        String entityType = ItemStackDataHelper.getString(stack, "EntityType");
        if (entityName != null && !entityName.isEmpty()) {
            tooltip.add(Component.literal("§fNguyên chủ: §e" + entityName));
        }
        if (entityType != null && !entityType.isEmpty()) {
            tooltip.add(Component.literal("§7Chủng loài: §b" + entityType));
        }

        tooltip.add(Component.literal(""));
        tooltip.add(Component.literal("§c⚠️ Sinh vật mất tim sẽ tử vong sau §420 giây §c(người chơi) hoặc §47 giây §c(quái vật)"));
        tooltip.add(Component.literal("§cnếu không được điều trị bằng Thánh Quang hoặc Thị Thực!"));
        tooltip.add(Component.literal("§e✦ Chuột Phải: §fTự cấy ghép hóa giải án tử, HOẶC hấp thụ tinh hoa (+40% HP, Buff Kháng/Hồi 60s; Tim Boss: +2 Max HP vĩnh viễn tới +40 HP)."));
        tooltip.add(Component.literal("§d✦ Shift + Chuột Phải (tay phụ cầm Bộ Não): §fDung hợp triệu hồi Đồng Minh Sinh Học chiến đấu 2 phút!"));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (CuuTheCurseManager.hasCurse(player)) {
            if (!level.isClientSide()) {
                CuuTheCurseManager.cure(player, "Tự Cấy Ghép Lại Trái Tim");
                player.heal(player.getMaxHealth() * 0.50F);
                player.displayClientMessage(
                        Component.literal("§a§l[CẤY GHÉP THÀNH CÔNG] §fBạn đã kịp thời cấy ghép lại Trái Tim! Hóa giải án tử và hồi 50% sinh lực! ✨❤️"),
                        true
                );
                if (level instanceof ServerLevel sl) {
                    sl.sendParticles(ParticleTypes.HEART, player.getX(), player.getY() + 1.0D, player.getZ(), 15, 0.4D, 0.4D, 0.4D, 0.05D);
                    sl.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, player.getX(), player.getY() + 1.0D, player.getZ(), 20, 0.3D, 0.5D, 0.3D, 0.1D);
                }
                level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.PLAYER_BURP, SoundSource.PLAYERS, 1.2F, 1.0F);
                level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 2.0F, 1.4F);
            }
            if (!player.getAbilities().instabuild) {
                held.shrink(1);
            }
            return InteractionResultHolder.sidedSuccess(held, level.isClientSide());
        }

        if (!level.isClientSide() && player instanceof net.minecraft.server.level.ServerPlayer sp) {
            ServerLevel sl = (ServerLevel) level;
            ItemStack offhand = sp.getOffhandItem();
            if (sp.isShiftKeyDown() && hand == InteractionHand.MAIN_HAND && offhand.is(ModItems.SEVERED_BRAIN.get())) {
                SeveredOrganHelper.summonBioAlly(sl, sp, held, offhand);
                return InteractionResultHolder.sidedSuccess(held, false);
            }

            // Hấp thụ tinh hoa Trái Tim
            sp.heal(sp.getMaxHealth() * 0.40F);
            sp.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.DAMAGE_RESISTANCE, 1200, 1));
            sp.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.REGENERATION, 1200, 1));

            String typeId = ItemStackDataHelper.getString(held, "EntityType");
            boolean isBoss = SeveredOrganHelper.isBossType(typeId);
            String bonusMsg = "";
            if (isBoss) {
                var data = com.minhphuc.weapons.data.EntityDataHelper.getCustomData(sp);
                int cur = data.getInt(SeveredOrganHelper.TAG_BOSS_HEARTS);
                if (cur < SeveredOrganHelper.MAX_BOSS_ORGANS) {
                    data.putInt(SeveredOrganHelper.TAG_BOSS_HEARTS, cur + 1);
                    SeveredOrganHelper.applyOrganPermanentBonuses(sp);
                    bonusMsg = " §6[+2 Max HP Vĩnh Viễn (" + (cur + 1) + "/" + SeveredOrganHelper.MAX_BOSS_ORGANS + ")]";
                }
            }

            sl.sendParticles(ParticleTypes.HEART, sp.getX(), sp.getY() + 1.0D, sp.getZ(), 18, 0.4D, 0.5D, 0.4D, 0.08D);
            sl.playSound(null, sp.getX(), sp.getY(), sp.getZ(), SoundEvents.GENERIC_EAT, SoundSource.PLAYERS, 1.0F, 1.0F);
            sp.displayClientMessage(Component.literal("§c§l[HẤP THỤ TRÁI TIM] §aHồi 40% HP + Buff Kháng/Hồi 60s!" + bonusMsg), true);

            if (!sp.getAbilities().instabuild) {
                held.shrink(1);
            }
            return InteractionResultHolder.sidedSuccess(held, false);
        }
        return InteractionResultHolder.sidedSuccess(held, level.isClientSide());
    }

    public static ItemStack createForEntity(LivingEntity entity) {
        ItemStack stack = new ItemStack(ModItems.SEVERED_HEART.get());
        String name = entity.getName().getString();
        String typeId = BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).toString();
        ItemStackDataHelper.putString(stack, "EntityName", name);
        ItemStackDataHelper.putString(stack, "EntityType", typeId);
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> {
            tag.putUUID("EntityUUID", entity.getUUID());
        });
        return stack;
    }
}
