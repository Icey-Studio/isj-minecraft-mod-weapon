package com.minhphuc.weapons.network;

import com.minhphuc.weapons.data.EntityDataHelper;
import dev.architectury.networking.NetworkManager;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.block.Blocks;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

public class ServerboundGuideBookGiftPacket {

    private static final String TAG_CLAIMED = "GuideBookRandomGiftClaimed";

    public ServerboundGuideBookGiftPacket() {
    }

    public ServerboundGuideBookGiftPacket(FriendlyByteBuf buf) {
    }

    public void encode(FriendlyByteBuf buf) {
    }

    public void handle(Supplier<NetworkManager.PacketContext> ctx) {
        ctx.get().queue(() -> {
            if (!(ctx.get().getPlayer() instanceof ServerPlayer sp)) return;
            var data = EntityDataHelper.getCustomData(sp);
            if (!sp.isCreative() && data.getBoolean(TAG_CLAIMED)) {
                sp.displayClientMessage(Component.literal("§c[Thần Thư] §eBạn đã nhận quà ngẫu nhiên miễn phí của thế giới này rồi!"), true);
                sp.level().playSound(null, sp.getX(), sp.getY(), sp.getZ(), SoundEvents.VILLAGER_NO, SoundSource.PLAYERS, 1.0F, 1.0F);
                return;
            }

            ItemStack reward = rollRandomItem(sp);
            if (reward.isEmpty()) return;

            if (!sp.isCreative()) {
                data.putBoolean(TAG_CLAIMED, true);
            }

            if (!sp.getInventory().add(reward.copy())) {
                sp.level().addFreshEntity(new ItemEntity(sp.level(), sp.getX(), sp.getY() + 0.5D, sp.getZ(), reward.copy()));
            }
            sp.level().playSound(null, sp.getX(), sp.getY(), sp.getZ(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 1.0F, 1.4F);
            sp.sendSystemMessage(Component.literal("§6§l[QUÀ TỪ THẦN THƯ] §fBạn nhận được ngẫu nhiên: ")
                    .append(reward.getHoverName()));
        });
    }

    private static ItemStack rollRandomItem(ServerPlayer sp) {
        List<Item> commonPool = new ArrayList<>();
        List<Item> rarePool = new ArrayList<>();
        List<Item> epicPool = new ArrayList<>();

        for (Item item : BuiltInRegistries.ITEM) {
            if (item == Items.AIR || item instanceof SpawnEggItem) continue;
            if (item instanceof BlockItem bi) {
                var b = bi.getBlock();
                if (b == Blocks.BEDROCK || b == Blocks.BARRIER || b == Blocks.COMMAND_BLOCK
                        || b == Blocks.CHAIN_COMMAND_BLOCK || b == Blocks.REPEATING_COMMAND_BLOCK
                        || b == Blocks.STRUCTURE_BLOCK || b == Blocks.STRUCTURE_VOID
                        || b == Blocks.JIGSAW || b == Blocks.LIGHT || b == Blocks.END_PORTAL_FRAME) {
                    continue;
                }
            }
            ResourceLocation id = BuiltInRegistries.ITEM.getKey(item);
            if (id.getPath().contains("spawn_egg")) continue;

            Rarity r = item.components().getOrDefault(net.minecraft.core.component.DataComponents.RARITY, Rarity.COMMON);
            if (r == Rarity.EPIC) {
                epicPool.add(item);
            } else if (r == Rarity.UNCOMMON || r == Rarity.RARE) {
                rarePool.add(item);
            } else {
                commonPool.add(item);
            }
        }

        double roll = sp.getRandom().nextDouble();
        List<Item> chosenPool;
        if (roll < 0.10D && !epicPool.isEmpty()) {
            chosenPool = epicPool;
        } else if (roll < 0.35D && !rarePool.isEmpty()) {
            chosenPool = rarePool;
        } else {
            chosenPool = !commonPool.isEmpty() ? commonPool : (!rarePool.isEmpty() ? rarePool : epicPool);
        }
        if (chosenPool.isEmpty()) return new ItemStack(Items.DIAMOND);
        Item picked = chosenPool.get(sp.getRandom().nextInt(chosenPool.size()));
        return new ItemStack(picked, 1);
    }
}
