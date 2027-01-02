package com.minhphuc.weapons.content.dbs;

import com.minhphuc.weapons.content.tensura.MagiculesManager;
import com.minhphuc.weapons.content.tensura.SageManager;
import com.minhphuc.weapons.content.tensura.SkillNullificationAbility;
import com.minhphuc.weapons.data.EntityDataHelper;
import com.minhphuc.weapons.entity.ModEntities;
import com.minhphuc.weapons.entity.zeno.ZenoEntity;
import com.minhphuc.weapons.init.ModItems;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Kho 70 Điều Ước Tối Thượng của Toàn Vương Zeno tại Cung Điện Toàn Vương:
 * - Chỉ chọn được 1 điều ước mỗi chuyến thăm (quay về Trái Đất rồi lên lại để ước tiếp).
 * - Khi chọn xong: chạy mã ngôn ngữ thần bí ẩn trên chat + Raphael báo không thể học!
 */
public final class ZenoPalaceWishCatalog {

    public record Wish(String id, String name, String desc) {
    }

    public static final List<Wish> WISHES = build70Wishes();

    private static List<Wish> build70Wishes() {
        List<Wish> list = new ArrayList<>(70);
        list.add(new Wish("pal_ui", "★ Thức Tỉnh Bản Năng Vô Cực", "Mở khóa vĩnh viễn Ultra Instinct (tự né đòn & phản xạ tối thượng)"));
        list.add(new Wish("pal_perm_zeno_erase", "★ Học Vĩnh Viễn: Toàn Vương Xóa Sổ", "Mở khóa vĩnh viễn Xóa Sổ Đơn & Đa Mục Tiêu trong hệ thống [G]/[Z]"));
        list.add(new Wish("pal_perm_size_skill", "★ Học Vĩnh Viễn: Phóng To / Thu Nhỏ Vô Hạn", "Mở khóa vĩnh viễn chỉnh kích thước vô hạn trong hệ thống [G]/[Z]"));
        list.add(new Wish("pal_perm_reconstruct", "★ Học Vĩnh Viễn: Tái Thiết Thực Tại", "Khôi phục vùng hư vô & hồi sinh lực đồng minh trong [G]/[Z]"));
        list.add(new Wish("pal_perm_zeno_law", "★ Học Vĩnh Viễn: Luật Lệ Toàn Vương", "Đóng băng thời gian & vô hiệu hóa kẻ địch trong [G]/[Z]"));
        list.add(new Wish("pal_perm_best_friend", "★ Ấn Ký Bạn Thân Toàn Vương", "Miễn chết 1 lần & triệu hồi Hộ Vệ Toàn Vương trong [G]/[Z]"));
        list.add(new Wish("pal_perm_zeno_button", "★ Nút Toàn Vương Vĩnh Viễn", "Nhận Nút Triệu Hồi Song Vương + Hộ Vệ không bao giờ biến mất"));
        list.add(new Wish("pal_full_mythic", "★ Full Trang Bị Thần Thoại", "Nhận trọn bộ 4 món Giáp Thần Thoại + Nguyệt Quang Thần Tế Kiếm"));
        list.add(new Wish("pal_hakai_3", "★ Bộ 3 Quả Cầu Hakai", "Nhận 3 Quả Cầu Hủy Diệt Hakai của Thần Hủy Diệt"));
        list.add(new Wish("pal_whis_staff", "★ Quyền Trượng Thiên Sứ", "Nhận Quyền Trượng của Whis với 4 quyền năng tối cao"));
        list.add(new Wish("pal_zeno_btn", "★ Nút Triệu Hồi Toàn Vương", "Nhận Nút Triệu Hồi Zeno mang theo xuống Trái Đất"));
        list.add(new Wish("pal_erase_skill", "★ Quyền Năng Xóa Sổ (x2)", "Nhận 2 Skill Xóa Sổ từ Toàn Vương Zeno"));
        list.add(new Wish("pal_destr_skill", "★ Quyền Năng Phá Hủy (x2)", "Nhận 2 Skill Phá Hủy Hakai diện rộng"));
        list.add(new Wish("pal_super_db_1", "★ Ngọc Rồng Siêu Cấp (1★–3★)", "Nhận 3 viên Ngọc Rồng Siêu Cấp đầu tiên"));
        list.add(new Wish("pal_super_db_2", "★ Ngọc Rồng Siêu Cấp (4★–7★)", "Nhận 4 viên Ngọc Rồng Siêu Cấp còn lại"));
        list.add(new Wish("pal_earth_db_all", "★ Trọn Bộ 7 Ngọc Rồng Trái Đất", "Nhận đủ cả 7 viên Ngọc Rồng Trái Đất (1★–7★)"));
        list.add(new Wish("pal_dharma_wheel", "★ Pháp Luân Bát Chánh Mahoraga", "Nhận Pháp Luân Bát Chánh thích nghi vô hạn"));

        list.add(new Wish("pal_tdl", "Thức Tỉnh Chân Ma Vương", "Kích hoạt trạng thái Chân Ma Vương + bùng nổ Ma Tố"));
        list.add(new Wish("pal_mp_500k", "+500,000 Ma Tố Tối Đa", "Tăng vĩnh viễn 500,000 MP & hồi đầy 100%"));
        list.add(new Wish("pal_mp_1m", "+1,000,000 Ma Tố Tối Đa", "Tăng vĩnh viễn 1,000,000 MP & hồi đầy 100%"));
        list.add(new Wish("pal_clear_seals", "Giải Phong Ấn Toàn Vũ Trụ", "Xóa sạch mọi Phong Sát Kỹ Năng & hiệu ứng xấu"));
        list.add(new Wish("pal_scorch_core", "Lõi Chước Nhiệt Long Velgrynd", "Nhận Scorch Dragon Core"));
        list.add(new Wish("pal_frost_core", "Lõi Bạch Băng Long Velzard", "Nhận Frost Dragon Core"));
        list.add(new Wish("pal_dragon_seed", "Hạt Giống Ma Vương (Dragon Seed)", "Nhận Dragon Seed"));
        list.add(new Wish("pal_awakening_orb", "Ngọc Thức Tỉnh Ma Vương", "Nhận Demon Lord Awakening Orb"));
        list.add(new Wish("pal_primordial_tome", "Sách Cổ Khởi Nguyên Thủy Tổ", "Nhận Primordial Rebirth Tome"));
        list.add(new Wish("pal_stellar_remote", "Điều Khiển Vệ Tinh Quỹ Đạo", "Nhận Stellar Remote"));

        list.add(new Wish("pal_magisteel_phone", "Điện Thoại Ma Thép", "Nhận Magisteel Phone"));
        list.add(new Wish("pal_abyss_claw", "Vuốt Hắc Ám Tuyệt Vọng", "Nhận Abyssal Claw of Despair"));
        list.add(new Wish("pal_void_claw", "Vuốt Hư Vô Tai Ương", "Nhận Void Claw of Calamity"));
        list.add(new Wish("pal_dragon_radar", "Máy Dò Ngọc Rồng Siêu Cấp", "Nhận Dragon Radar"));
        list.add(new Wish("pal_totem_8", "Kho Totem Bất Tử (x8)", "Nhận 8 Totem of Undying"));
        list.add(new Wish("pal_ega_16", "Kho Táo Vàng Phù Phép (x16)", "Nhận 16 Enchanted Golden Apple"));
        list.add(new Wish("pal_nether_star_8", "Sao Nether Tinh Tú (x8)", "Nhận 8 Nether Star"));
        list.add(new Wish("pal_netherite_32", "Kho Báu Netherite (x32)", "Nhận 32 Thỏi Netherite"));
        list.add(new Wish("pal_diamond_64", "Kho Báu Kim Cương (x64)", "Nhận 64 Kim Cương"));
        list.add(new Wish("pal_emerald_64", "Kho Báu Ngọc Lục Bảo (x64)", "Nhận 64 Ngọc Lục Bảo"));

        list.add(new Wish("pal_exp_200", "200 Cấp Kinh Nghiệm Thần", "Tăng ngay 200 level XP"));
        list.add(new Wish("pal_exp_500", "500 Cấp Kinh Nghiệm Vũ Trụ", "Tăng ngay 500 level XP"));
        list.add(new Wish("pal_str_max", "Sức Mạnh Toàn Vương V (30p)", "Nhận Strength V trong 30 phút"));
        list.add(new Wish("pal_spd_max", "Tốc Độ Ánh Sáng V (30p)", "Nhận Speed V + Jump III trong 30 phút"));
        list.add(new Wish("pal_res_max", "Kháng Cự Tuyệt Đối IV (30p)", "Nhận Resistance IV trong 30 phút"));
        list.add(new Wish("pal_regen_max", "Tái Sinh Vĩnh Hằng IV (30p)", "Nhận Regeneration IV trong 30 phút"));
        list.add(new Wish("pal_abs_max", "Khiên Vàng Vũ Trụ V (30p)", "Nhận Absorption V trong 30 phút"));
        list.add(new Wish("pal_haste_max", "Đào Mỏ Siêu Tốc V (30p)", "Nhận Haste V trong 30 phút"));
        list.add(new Wish("pal_luck_max", "Vận May 12 Vũ Trụ V (30p)", "Nhận Luck V trong 30 phút"));
        list.add(new Wish("pal_hero_max", "Anh Hùng Toàn Vũ Trụ V (30p)", "Nhận Hero of the Village V trong 30 phút"));

        list.add(new Wish("pal_repair", "Phục Hồi Hoàn Hảo Trang Bị", "Sửa chữa 100% toàn bộ giáp & vũ khí"));
        list.add(new Wish("pal_full_heal", "Hồi Phục Tuyệt Đối Bản Thân", "Hồi đầy 100% HP, thức ăn & Ma Tố"));
        list.add(new Wish("pal_noir_pact", "Khế Ước Thủy Tổ Noir (Diablo)", "Nhận khế ước thức tỉnh Noir"));
        list.add(new Wish("pal_rouge_pact", "Khế Ước Thủy Tổ Rouge (Guy)", "Nhận khế ước thức tỉnh Rouge"));
        list.add(new Wish("pal_blanc_pact", "Khế Ước Thủy Tổ Blanc (Testarossa)", "Nhận khế ước thức tỉnh Blanc"));
        list.add(new Wish("pal_jaune_pact", "Khế Ước Thủy Tổ Jaune (Carrera)", "Nhận khế ước thức tỉnh Jaune"));
        list.add(new Wish("pal_violet_pact", "Khế Ước Thủy Tổ Violet (Ultima)", "Nhận khế ước thức tỉnh Violet"));
        list.add(new Wish("pal_bleu_pact", "Khế Ước Thủy Tổ Bleu (Raine)", "Nhận khế ước thức tỉnh Bleu"));
        list.add(new Wish("pal_vert_pact", "Khế Ước Thủy Tổ Vert (Misery)", "Nhận khế ước thức tỉnh Vert"));
        list.add(new Wish("pal_milim_contract", "Khế Ước Ma Vương Milim", "Nhận Milim Dragon Contract"));

        list.add(new Wish("pal_divine_helm", "Mũ Giáp Thần Thánh (Divine)", "Nhận Divine Helmet"));
        list.add(new Wish("pal_divine_chest", "Áo Giáp Thần Thánh (Divine)", "Nhận Divine Chestplate"));
        list.add(new Wish("pal_divine_legs", "Quần Giáp Thần Thánh (Divine)", "Nhận Divine Leggings"));
        list.add(new Wish("pal_divine_boots", "Giày Giáp Thần Thánh (Divine)", "Nhận Divine Boots"));
        list.add(new Wish("pal_moonlight", "Nguyệt Quang Thần Tế Kiếm", "Nhận Moonlight Sword"));
        list.add(new Wish("pal_velgrynd_fan", "Quạt Lông Chước Nhiệt Long", "Nhận Velgrynd Feather Fan"));
        list.add(new Wish("pal_velgrynd_scale", "Nghịch Lân Velgrynd", "Nhận Velgrynd Reverse Scale"));
        list.add(new Wish("pal_velzard_scale", "Nghịch Lân Velzard", "Nhận Velzard Reverse Scale"));
        list.add(new Wish("pal_eternal_frost", "Tinh Thể Băng Vĩnh Cửu", "Nhận Eternal Frost Crystal"));
        list.add(new Wish("pal_spirit_shrine", "Miếu Thờ Tinh Linh", "Nhận Spirit Shrine"));

        list.add(new Wish("pal_labyrinth_gate", "Cổng Mê Cung Tempest", "Nhận Labyrinth Gateway"));
        list.add(new Wish("pal_kubo_core", "Hạch Triệu Hồi Kubo", "Nhận Kubo Summon Core"));
        list.add(new Wish("pal_extinction_star", "Ngôi Sao Diệt Vong Taisui", "Nhận Extinction Star"));
        list.add(new Wish("pal_warding_earplugs", "Nút Tai Hộ Mệnh", "Nhận Warding Earplugs"));
        list.add(new Wish("pal_soul_milim", "Linh Hồn Ma Vương Milim", "Nhận Milim Soul"));
        list.add(new Wish("pal_soul_velgrynd", "Linh Hồn Velgrynd", "Nhận Velgrynd Soul"));
        list.add(new Wish("pal_soul_velzard", "Linh Hồn Velzard", "Nhận Velzard Soul"));
        list.add(new Wish("pal_soul_primordial", "Linh Hồn Ác Ma Nguyên Sơ", "Nhận Primordial Demon Soul"));
        list.add(new Wish("pal_candy_feast", "Đại Tiệc Bánh Kẹo Toàn Vương", "Nhận 64 Bánh Quy + 32 Bánh Bí Ngô + 16 Bánh Kem"));
        list.add(new Wish("pal_zeno_friend", "Danh Hiệu Bạn Thân Toàn Vương", "Hồi 100% mọi chỉ số + nhận Khối Ngọc Lục Bảo x16 & Pháo Hoa"));
        return List.copyOf(list);
    }

    private ZenoPalaceWishCatalog() {
    }

    public static boolean executeWish(ServerPlayer player, ZenoEntity zeno, String wishId) {
        if (player == null || zeno == null || !(player.level() instanceof ServerLevel sl)) return false;

        var data = EntityDataHelper.getCustomData(player);
        if (data.getBoolean("ZenoPalaceWishUsed")) {
            zeno.sayTo(player, "Bạn đã ước rồi mà! Phải chờ 1 năm nữa mới được ước tiếp nhé~ (Hoặc quay về Trái Đất rồi quay lại đây!)");
            return false;
        }

        Wish found = null;
        for (Wish w : WISHES) {
            if (w.id().equals(wishId)) {
                found = w;
                break;
            }
        }
        if (found == null) return false;

        // 1. Chạy mã ngôn ngữ thần vô nghĩa trên chat + Raphael báo không thể học!
        sendDivineLanguageSequence(player);

        // 2. Thực thi điều ước
        switch (wishId) {
            case "pal_ui" -> UltraInstinctManager.unlock(player);
            case "pal_perm_zeno_erase" -> com.minhphuc.weapons.content.zeno.ZenoPermanentSkillManager.unlockZenoErase(player);
            case "pal_perm_size_skill" -> com.minhphuc.weapons.content.zeno.ZenoPermanentSkillManager.unlockSizeSkill(player);
            case "pal_perm_reconstruct" -> com.minhphuc.weapons.content.zeno.ZenoPermanentSkillManager.unlockZenoReconstruct(player);
            case "pal_perm_zeno_law" -> com.minhphuc.weapons.content.zeno.ZenoPermanentSkillManager.unlockZenoLaw(player);
            case "pal_perm_best_friend" -> com.minhphuc.weapons.content.zeno.ZenoPermanentSkillManager.unlockBestFriendMark(player);
            case "pal_perm_zeno_button" -> give(player, new ItemStack(ModItems.PERMANENT_ZENO_BUTTON.get()));
            case "pal_full_mythic" -> {
                give(player, new ItemStack(ModItems.DIVINE_HELMET.get()));
                give(player, new ItemStack(ModItems.DIVINE_CHESTPLATE.get()));
                give(player, new ItemStack(ModItems.DIVINE_LEGGINGS.get()));
                give(player, new ItemStack(ModItems.DIVINE_BOOTS.get()));
                give(player, new ItemStack(ModItems.MOONLIGHT_SWORD.get()));
            }
            case "pal_hakai_3" -> give(player, new ItemStack(ModItems.HAKAI_ORB.get(), 3));
            case "pal_whis_staff" -> give(player, new ItemStack(ModItems.WHIS_STAFF.get()));
            case "pal_zeno_btn" -> give(player, new ItemStack(ModItems.ZENO_BUTTON.get()));
            case "pal_erase_skill" -> give(player, new ItemStack(ModItems.ZENO_ERASE_SKILL.get(), 2));
            case "pal_destr_skill" -> give(player, new ItemStack(ModItems.ZENO_DESTRUCTION_SKILL.get(), 2));
            case "pal_super_db_1" -> {
                give(player, new ItemStack(ModItems.SUPER_DRAGON_BALL_1.get()));
                give(player, new ItemStack(ModItems.SUPER_DRAGON_BALL_2.get()));
                give(player, new ItemStack(ModItems.SUPER_DRAGON_BALL_3.get()));
            }
            case "pal_super_db_2" -> {
                give(player, new ItemStack(ModItems.SUPER_DRAGON_BALL_4.get()));
                give(player, new ItemStack(ModItems.SUPER_DRAGON_BALL_5.get()));
                give(player, new ItemStack(ModItems.SUPER_DRAGON_BALL_6.get()));
                give(player, new ItemStack(ModItems.SUPER_DRAGON_BALL_7.get()));
            }
            case "pal_earth_db_all" -> {
                give(player, new ItemStack(ModItems.EARTH_DRAGON_BALL_1.get()));
                give(player, new ItemStack(ModItems.EARTH_DRAGON_BALL_2.get()));
                give(player, new ItemStack(ModItems.EARTH_DRAGON_BALL_3.get()));
                give(player, new ItemStack(ModItems.EARTH_DRAGON_BALL_4.get()));
                give(player, new ItemStack(ModItems.EARTH_DRAGON_BALL_5.get()));
                give(player, new ItemStack(ModItems.EARTH_DRAGON_BALL_6.get()));
                give(player, new ItemStack(ModItems.EARTH_DRAGON_BALL_7.get()));
            }
            case "pal_dharma_wheel" -> give(player, new ItemStack(ModItems.MAHORAGA_DHARMA_WHEEL.get()));
            case "pal_tdl" -> {
                data.putBoolean("TensuraTrueDemonLord", true);
                addMaxMp(player, 100_000L);
            }
            case "pal_mp_500k" -> {
                addMaxMp(player, 500_000L);
                MagiculesManager.restoreMagicules(player, MagiculesManager.getMaxMagicules(player));
            }
            case "pal_mp_1m" -> {
                addMaxMp(player, 1_000_000L);
                MagiculesManager.restoreMagicules(player, MagiculesManager.getMaxMagicules(player));
            }
            case "pal_clear_seals" -> {
                SkillNullificationAbility.clearEntitySeal(player);
                player.removeAllEffects();
            }
            case "pal_scorch_core" -> give(player, new ItemStack(ModItems.SCORCH_DRAGON_CORE.get()));
            case "pal_frost_core" -> give(player, new ItemStack(ModItems.FROST_DRAGON_CORE.get()));
            case "pal_dragon_seed" -> give(player, new ItemStack(ModItems.DRAGON_SEED.get()));
            case "pal_awakening_orb" -> give(player, new ItemStack(ModItems.DEMON_LORD_AWAKENING_ORB.get()));
            case "pal_primordial_tome" -> give(player, new ItemStack(ModItems.PRIMORDIAL_REBIRTH_TOME.get()));
            case "pal_stellar_remote" -> give(player, new ItemStack(ModItems.STELLAR_REMOTE.get()));
            case "pal_magisteel_phone" -> give(player, new ItemStack(ModItems.MAGISTEEL_PHONE.get()));
            case "pal_abyss_claw" -> give(player, new ItemStack(ModItems.ABYSSAL_CLAW_DESPAIR.get()));
            case "pal_void_claw" -> give(player, new ItemStack(ModItems.VOID_CLAW_CALAMITY.get()));
            case "pal_dragon_radar" -> give(player, new ItemStack(ModItems.DRAGON_RADAR.get()));
            case "pal_totem_8" -> give(player, new ItemStack(Items.TOTEM_OF_UNDYING, 8));
            case "pal_ega_16" -> give(player, new ItemStack(Items.ENCHANTED_GOLDEN_APPLE, 16));
            case "pal_nether_star_8" -> give(player, new ItemStack(Items.NETHER_STAR, 8));
            case "pal_netherite_32" -> give(player, new ItemStack(Items.NETHERITE_INGOT, 32));
            case "pal_diamond_64" -> give(player, new ItemStack(Items.DIAMOND, 64));
            case "pal_emerald_64" -> give(player, new ItemStack(Items.EMERALD, 64));
            case "pal_exp_200" -> player.giveExperienceLevels(200);
            case "pal_exp_500" -> player.giveExperienceLevels(500);
            case "pal_str_max" -> player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 36000, 4));
            case "pal_spd_max" -> {
                player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 36000, 4));
                player.addEffect(new MobEffectInstance(MobEffects.JUMP, 36000, 2));
            }
            case "pal_res_max" -> player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 36000, 3));
            case "pal_regen_max" -> player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 36000, 3));
            case "pal_abs_max" -> player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 36000, 4));
            case "pal_haste_max" -> player.addEffect(new MobEffectInstance(MobEffects.DIG_SPEED, 36000, 4));
            case "pal_luck_max" -> player.addEffect(new MobEffectInstance(MobEffects.LUCK, 36000, 4));
            case "pal_hero_max" -> player.addEffect(new MobEffectInstance(MobEffects.HERO_OF_THE_VILLAGE, 36000, 4));
            case "pal_repair" -> {
                for (ItemStack armor : player.getArmorSlots()) if (armor.isDamaged()) armor.setDamageValue(0);
                if (player.getMainHandItem().isDamaged()) player.getMainHandItem().setDamageValue(0);
            }
            case "pal_full_heal" -> {
                player.setHealth(player.getMaxHealth());
                player.getFoodData().eat(20, 20.0F);
                MagiculesManager.restoreMagicules(player, MagiculesManager.getMaxMagicules(player));
            }
            case "pal_noir_pact" -> give(player, new ItemStack(ModItems.PRIMORDIAL_PACT_NOIR_AWAKENED.get()));
            case "pal_rouge_pact" -> give(player, new ItemStack(ModItems.PRIMORDIAL_PACT_ROUGE_AWAKENED.get()));
            case "pal_blanc_pact" -> give(player, new ItemStack(ModItems.PRIMORDIAL_PACT_BLANC_AWAKENED.get()));
            case "pal_jaune_pact" -> give(player, new ItemStack(ModItems.PRIMORDIAL_PACT_JAUNE_AWAKENED.get()));
            case "pal_violet_pact" -> give(player, new ItemStack(ModItems.PRIMORDIAL_PACT_VIOLET_AWAKENED.get()));
            case "pal_bleu_pact" -> give(player, new ItemStack(ModItems.PRIMORDIAL_PACT_BLEU_AWAKENED.get()));
            case "pal_vert_pact" -> give(player, new ItemStack(ModItems.PRIMORDIAL_PACT_VERT_AWAKENED.get()));
            case "pal_milim_contract" -> give(player, new ItemStack(ModItems.MILIM_DRAGON_CONTRACT.get()));
            case "pal_divine_helm" -> give(player, new ItemStack(ModItems.DIVINE_HELMET.get()));
            case "pal_divine_chest" -> give(player, new ItemStack(ModItems.DIVINE_CHESTPLATE.get()));
            case "pal_divine_legs" -> give(player, new ItemStack(ModItems.DIVINE_LEGGINGS.get()));
            case "pal_divine_boots" -> give(player, new ItemStack(ModItems.DIVINE_BOOTS.get()));
            case "pal_moonlight" -> give(player, new ItemStack(ModItems.MOONLIGHT_SWORD.get()));
            case "pal_velgrynd_fan" -> give(player, new ItemStack(ModItems.VELGRYND_FEATHER_FAN.get()));
            case "pal_velgrynd_scale" -> give(player, new ItemStack(ModItems.VELGRYND_REVERSE_SCALE.get()));
            case "pal_velzard_scale" -> give(player, new ItemStack(ModItems.VELZARD_REVERSE_SCALE.get()));
            case "pal_eternal_frost" -> give(player, new ItemStack(ModItems.ETERNAL_FROST_CRYSTAL.get()));
            case "pal_spirit_shrine" -> give(player, new ItemStack(ModItems.SPIRIT_SHRINE.get()));
            case "pal_labyrinth_gate" -> give(player, new ItemStack(ModItems.LABYRINTH_GATEWAY.get()));
            case "pal_kubo_core" -> give(player, new ItemStack(ModItems.KUBO_SUMMON_CORE.get()));
            case "pal_extinction_star" -> give(player, new ItemStack(ModItems.EXTINCTION_STAR.get()));
            case "pal_warding_earplugs" -> give(player, new ItemStack(ModItems.WARDING_EARPLUGS.get()));
            case "pal_soul_milim" -> give(player, new ItemStack(ModItems.MILIM_SOUL.get()));
            case "pal_soul_velgrynd" -> give(player, new ItemStack(ModItems.VELGRYND_SOUL.get()));
            case "pal_soul_velzard" -> give(player, new ItemStack(ModItems.VELZARD_SOUL.get()));
            case "pal_soul_primordial" -> give(player, new ItemStack(ModItems.PRIMORDIAL_DEMON_SOUL.get()));
            case "pal_candy_feast" -> {
                give(player, new ItemStack(Items.COOKIE, 64));
                give(player, new ItemStack(Items.PUMPKIN_PIE, 32));
                give(player, new ItemStack(Items.CAKE, 16));
            }
            case "pal_zeno_friend" -> {
                player.setHealth(player.getMaxHealth());
                give(player, new ItemStack(Items.EMERALD_BLOCK, 16));
                give(player, new ItemStack(Items.FIREWORK_ROCKET, 32));
            }
            default -> {
                return false;
            }
        }

        data.putBoolean("ZenoPalaceWishUsed", true);
        sl.playSound(null, zeno.getX(), zeno.getY(), zeno.getZ(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.NEUTRAL, 1.5F, 1.1F);
        zeno.sayTo(player, "Điều ước §e[" + found.name() + "]§f xong rồi nhé! Muốn ước tiếp thì phải chờ 1 năm nữa nha~ (Hoặc về Trái Đất rồi quay lại đây!)");
        return true;
    }

    private static void sendDivineLanguageSequence(ServerPlayer player) {
        String glyphs = "神々・※❖∆ΩΨΦΞΛΘΣ∞⊕⊗◈◊✦✧✩✪";
        Random rng = new Random();
        for (int line = 0; line < 4; line++) {
            StringBuilder sb = new StringBuilder("§b§k");
            for (int c = 0; c < 36; c++) {
                sb.append(glyphs.charAt(rng.nextInt(glyphs.length())));
            }
            player.sendSystemMessage(Component.literal("§d[Ngôn Ngữ Thần] " + sb));
        }
        SageManager.sendCornerAlert(
                player,
                "Phân tích thất bại: Đây là Ngôn Ngữ Của Thần — Không thể giải mã hay học tập!",
                0xFFFF55AA, 6000, false
        );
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
