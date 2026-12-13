package com.minhphuc.weapons.content.dbs;

import com.minhphuc.weapons.content.tensura.MagiculesManager;
import com.minhphuc.weapons.data.EntityDataHelper;
import com.minhphuc.weapons.entity.dbs.ShenronEntity;
import com.minhphuc.weapons.init.ModItems;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.List;

/**
 * Điều ước của Rồng Thần Trái Đất (Shenron) và Siêu Rồng Thần (Super Shenron).
 */
public final class DragonWishCatalog {

    public record Wish(String id, boolean superOnly, String name, String desc) {
    }

    public static final List<Wish> WISHES = List.of(
            // Điều ước Shenron Trái Đất
            new Wish("earth_power", false, "Ban Sức Mạnh Chiến Binh", "Tăng Sức Mạnh III + Hấp Thụ III trong 15 phút & +25,000 MP"),
            new Wish("earth_wealth", false, "Kho Báu Trái Đất", "Nhận 32 Kim Cương + 12 Thỏi Netherite + 8 Táo Vàng"),
            new Wish("earth_immortal", false, "Trường Sinh Bất Lão", "Nhận 4 Totem of Undying + Hồi Đầy Máu & Xóa Hiệu Ứng Xấu"),
            new Wish("earth_exp", false, "Kinh Nghiệm Vô Song", "Nhận ngay 150 Cấp Kinh Nghiệm"),
            new Wish("earth_zeno_hint", false, "Mảnh Vỡ Vũ Trụ", "Nhận Máy Dò Ngọc Rồng + 16 Ngọc Lục Bảo"),
            new Wish("earth_repair", false, "Phục Hồi Toàn Bộ Trang Bị", "Sửa 100% độ bền giáp và vũ khí đang mang"),
            new Wish("earth_mythic_set", false, "Full Trang Bị Thần Thoại", "Nhận trọn bộ 4 món Giáp Thần Thoại + Nguyệt Quang Thần Tế Kiếm"),
            new Wish("earth_size_skill", false, "Học Skill: Phóng To / Thu Nhỏ Vô Hạn", "Mở khóa vĩnh viễn kỹ năng chỉnh kích thước trong hệ thống [G]/[Z]"),

            // Điều ước Siêu Rồng Thần (Super Shenron)
            new Wish("super_ui", true, "★ Thức Tỉnh Bản Năng Vô Cực", "Mở khóa vĩnh viễn trạng thái Ultra Instinct (tự né đòn & hào quang bạc)"),
            new Wish("super_zeno_erase_perm", true, "★ Học Skill Vĩnh Viễn: Toàn Vương Xóa Sổ", "Mở khóa vĩnh viễn Xóa Sổ Đơn & Đa Mục Tiêu trong hệ thống [G]/[Z]"),
            new Wish("super_hakai", true, "★ Quyền Năng Hủy Diệt (Hakai)", "Nhận Quả Cầu Hakai xóa tan kẻ địch thành bụi tím"),
            new Wish("super_zeno_button", true, "★ Nút Triệu Hồi Toàn Vương", "Nhận ngay 1 Nút Triệu Hồi Toàn Vương Zeno"),
            new Wish("super_whis_staff", true, "★ Quyền Trượng Thiên Sứ", "Nhận Quyền Trượng của Whis (Du hành & Đảo Ngược Thời Gian)"),
            new Wish("super_mp_god", true, "★ Nguồn Ma Tố Thần Linh", "Tăng vĩnh viễn +250,000 MP tối đa & hồi đầy 100%"),
            new Wish("super_demon_lord", true, "★ Chân Ma Vương Tối Thượng", "Mở khóa Chân Ma Vương + Pháp Luân Bát Chánh")
    );

    private DragonWishCatalog() {
    }

    public static boolean executeWish(ServerPlayer player, ShenronEntity dragon, boolean isSuper, String wishId) {
        Wish found = null;
        for (Wish w : WISHES) {
            if (w.id().equals(wishId) && (!w.superOnly() || isSuper)) {
                found = w;
                break;
            }
        }
        if (found == null) return false;

        switch (wishId) {
            case "earth_power" -> {
                player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 18000, 2));
                player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 18000, 2));
                addMaxMp(player, 25_000L);
            }
            case "earth_wealth" -> {
                give(player, new ItemStack(Items.DIAMOND, 32));
                give(player, new ItemStack(Items.NETHERITE_INGOT, 12));
                give(player, new ItemStack(Items.GOLDEN_APPLE, 8));
            }
            case "earth_immortal" -> {
                give(player, new ItemStack(Items.TOTEM_OF_UNDYING, 4));
                player.setHealth(player.getMaxHealth());
                player.removeAllEffects();
            }
            case "earth_exp" -> player.giveExperienceLevels(150);
            case "earth_zeno_hint" -> {
                give(player, new ItemStack(ModItems.DRAGON_RADAR.get()));
                give(player, new ItemStack(Items.EMERALD, 16));
            }
            case "earth_repair" -> {
                for (ItemStack armor : player.getArmorSlots()) {
                    if (armor.isDamaged()) armor.setDamageValue(0);
                }
                if (player.getMainHandItem().isDamaged()) player.getMainHandItem().setDamageValue(0);
            }
            case "earth_mythic_set" -> {
                give(player, new ItemStack(ModItems.DIVINE_HELMET.get()));
                give(player, new ItemStack(ModItems.DIVINE_CHESTPLATE.get()));
                give(player, new ItemStack(ModItems.DIVINE_LEGGINGS.get()));
                give(player, new ItemStack(ModItems.DIVINE_BOOTS.get()));
                give(player, new ItemStack(ModItems.MOONLIGHT_SWORD.get()));
            }
            case "earth_size_skill" -> com.minhphuc.weapons.content.zeno.ZenoPermanentSkillManager.unlockSizeSkill(player);
            case "super_ui" -> UltraInstinctManager.unlock(player);
            case "super_zeno_erase_perm" -> com.minhphuc.weapons.content.zeno.ZenoPermanentSkillManager.unlockZenoErase(player);
            case "super_hakai" -> give(player, new ItemStack(ModItems.HAKAI_ORB.get(), 3));
            case "super_zeno_button" -> give(player, new ItemStack(ModItems.ZENO_BUTTON.get()));
            case "super_whis_staff" -> give(player, new ItemStack(ModItems.WHIS_STAFF.get()));
            case "super_mp_god" -> {
                addMaxMp(player, 250_000L);
                MagiculesManager.restoreMagicules(player, MagiculesManager.getMaxMagicules(player));
            }
            case "super_demon_lord" -> {
                EntityDataHelper.getCustomData(player).putBoolean("TensuraTrueDemonLord", true);
                give(player, new ItemStack(ModItems.MAHORAGA_DHARMA_WHEEL.get()));
            }
            default -> {
                return false;
            }
        }

        player.level().playSound(null, dragon.getX(), dragon.getY(), dragon.getZ(), SoundEvents.PLAYER_LEVELUP, SoundSource.NEUTRAL, 1.5F, 1.0F);
        player.displayClientMessage(Component.literal("§e§l[Rồng Thần] §fĐã ban điều ước: §b" + found.name()), true);
        return true;
    }

    private static void addMaxMp(ServerPlayer player, long bonus) {
        var data = EntityDataHelper.getCustomData(player);
        data.putLong("TensuraBonusMaxMp", Math.max(0L, data.getLong("TensuraBonusMaxMp")) + bonus);
    }

    private static void give(ServerPlayer player, ItemStack stack) {
        if (!player.getInventory().add(stack)) {
            player.level().addFreshEntity(new ItemEntity(player.level(), player.getX(), player.getY() + 0.5, player.getZ(), stack));
        }
    }
}
