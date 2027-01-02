package com.minhphuc.weapons.content.zeno;

import com.minhphuc.weapons.content.tensura.MagiculesManager;
import com.minhphuc.weapons.content.tensura.SkillNullificationAbility;
import com.minhphuc.weapons.data.EntityDataHelper;
import com.minhphuc.weapons.entity.ModEntities;
import com.minhphuc.weapons.entity.zeno.ZenoEntity;
import com.minhphuc.weapons.init.ModItems;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;

import java.util.List;

/**
 * Kho 56 Điều Ước của Toàn Vương Zeno (6 Tab, gồm 3 điều ước bắt buộc).
 */
public final class ZenoWishCatalog {

    public enum Category {
        SUPREME("Tối Thượng"),
        POWER("Sức Mạnh"),
        ARMAMENT("Thần Khí"),
        WORLD("Thế Giới"),
        SUMMON("Triệu Hồi"),
        FUN("Zeno Vui Nhộn");

        public final String title;

        Category(String title) {
            this.title = title;
        }
    }

    public record WishEntry(String id, Category category, String name, String desc) {
    }

    public static final List<WishEntry> WISHES = List.of(
            // === TAB 1: TỐI THƯỢNG (9) ===
            new WishEntry("grant_erase_skill", Category.SUPREME, "★ Tặng Skill: Xóa Sổ", "Nhận 1 lần Skill Xóa Sổ — chỉ định sinh vật biến mất vĩnh viễn"),
            new WishEntry("learn_zeno_erase_perm", Category.SUPREME, "★ Học Vĩnh Viễn: Toàn Vương Xóa Sổ", "Mở khóa vĩnh viễn Xóa Sổ Đơn & Đa Mục Tiêu trong hệ thống [G]/[Z]"),
            new WishEntry("learn_size_skill_perm", Category.SUPREME, "★ Học Vĩnh Viễn: Phóng To / Thu Nhỏ Vô Hạn", "Mở khóa vĩnh viễn chỉnh kích thước vô hạn trong hệ thống [G]/[Z]"),
            new WishEntry("learn_zeno_reconstruct_perm", Category.SUPREME, "★ Học Vĩnh Viễn: Tái Thiết Thực Tại", "Khôi phục vùng bị xóa & hồi phục toàn bộ đồng minh trong [G]/[Z]"),
            new WishEntry("learn_zeno_law_perm", Category.SUPREME, "★ Học Vĩnh Viễn: Luật Lệ Toàn Vương", "Đóng băng thời gian & vô hiệu hóa kẻ địch 6s trong [G]/[Z]"),
            new WishEntry("learn_best_friend_mark_perm", Category.SUPREME, "★ Ấn Ký Bạn Thân Toàn Vương", "Miễn chết 1 lần (hồi chiêu 5p) & triệu hồi Hộ Vệ bảo kê trong [G]/[Z]"),
            new WishEntry("start_zeno_tournament", Category.SUPREME, "★ Mở Đấu Trường Toàn Vương", "Khởi động 3 đợt Giải Đấu Sức Mạnh để nhận Nút Toàn Vương Vĩnh Viễn"),
            new WishEntry("gift_full_mythic_set", Category.ARMAMENT, "★ Full Trang Bị Thần Thoại", "Nhận trọn bộ 4 món Giáp Thần Thoại + Nguyệt Quang Thần Tế Kiếm"),
            new WishEntry("universe_erase", Category.SUPREME, "★ Hủy Diệt Tất Cả", "Zeno bay lên xóa sổ mọi sinh vật quanh vũ trụ (không phá khối)"),
            new WishEntry("grant_destruction_skill", Category.SUPREME, "★ Tặng Skill: Phá Hủy", "Nhận 1 lần Cầu Hakai hủy diệt cực đại cả địa hình & kẻ địch"),
            new WishEntry("true_demon_lord", Category.SUPREME, "Thức Tỉnh Chân Ma Vương", "Kích hoạt trạng thái Chân Ma Vương & Ma Tố bùng nổ"),
            new WishEntry("full_magicules", Category.SUPREME, "Ma Tố Vô Hạn Đầy Bình", "Hồi đầy 100% Ma Tố hiện tại và tăng thêm +50,000 MP tối đa"),
            new WishEntry("clear_all_seals", Category.SUPREME, "Giải Trừ Mọi Phong Ấn", "Xóa sạch Phong Sát Kỹ Năng, Nguyền Chú và hiệu ứng xấu"),
            new WishEntry("godly_regen", Category.SUPREME, "Ban Phúc Bất Tử Tạm Thời", "Hồi đầy HP/Đói + Kháng Cự IV + Hấp Thụ V trong 5 phút"),
            new WishEntry("purge_hostiles", Category.SUPREME, "Xóa Sổ Quái Vật Xung Quanh", "Zeno vẫy tay xóa sổ toàn bộ quái vật thù địch trong 40m"),
            new WishEntry("zeno_blessing_totem", Category.SUPREME, "Bùa Hộ Mệnh Toàn Vương", "Nhận 3 Totem of Undying + 8 Táo Vàng Phù Phép"),

            // === TAB 2: SỨC MẠNH (10) ===
            new WishEntry("mp_boost_25k", Category.POWER, "+25,000 Ma Tố Tối Đa", "Gia tăng vĩnh viễn 25,000 dung lượng Ma Tố"),
            new WishEntry("mp_boost_100k", Category.POWER, "+100,000 Ma Tố Tối Đa", "Gia tăng đại lượng 100,000 dung lượng Ma Tố"),
            new WishEntry("strength_surge", Category.POWER, "Sức Mạnh Toàn Vương", "Nhận Sức Mạnh IV trong 10 phút"),
            new WishEntry("speed_surge", Category.POWER, "Thần Tốc Ánh Sáng", "Nhận Tốc Độ IV + Nhảy Cao III trong 10 phút"),
            new WishEntry("haste_god", Category.POWER, "Đào Mỏ Siêu Thanh", "Nhận Nhanh Nhẹn IV trong 15 phút"),
            new WishEntry("fire_ice_immunity", Category.POWER, "Miễn Nhiễm Môi Trường", "Kháng Lửa + Thở Dưới Nước + Nhìn Đêm trong 20 phút"),
            new WishEntry("exp_100", Category.POWER, "Ban 100 Cấp Kinh Nghiệm", "Tăng ngay lập tức 100 level XP"),
            new WishEntry("full_heal", Category.POWER, "Hồi Phục Toàn Thân", "Hồi 100% Máu, Thức Ăn và xóa mọi hiệu ứng bất lợi"),
            new WishEntry("luck_blessing", Category.POWER, "Vận May Vũ Trụ", "Nhận May Mắn V trong 20 phút khi mở rương/câu cá"),
            new WishEntry("hero_village", Category.POWER, "Anh Hùng Của 12 Vũ Trụ", "Nhận Anh Hùng Làng V trong 30 phút"),

            // === TAB 3: THẦN KHÍ (10) ===
            new WishEntry("gift_dharma_wheel", Category.ARMAMENT, "Ban Pháp Luân Bát Chánh", "Nhận Pháp Luân Bát Chánh của Mahoraga"),
            new WishEntry("gift_scorch_core", Category.ARMAMENT, "Lõi Chước Nhiệt Long", "Nhận Scorch Dragon Core"),
            new WishEntry("gift_frost_core", Category.ARMAMENT, "Lõi Bạch Băng Long", "Nhận Frost Dragon Core"),
            new WishEntry("gift_dragon_seed", Category.ARMAMENT, "Hạt Giống Ma Vương", "Nhận Dragon Seed"),
            new WishEntry("gift_magisteel_phone", Category.ARMAMENT, "Điện Thoại Ma Thép", "Nhận Magisteel Phone"),
            new WishEntry("gift_stellar_remote", Category.ARMAMENT, "Điều Khiển Vệ Tinh", "Nhận Stellar Remote"),
            new WishEntry("gift_abyss_claw", Category.ARMAMENT, "Vuốt Hắc Ám Tuyệt Vọng", "Nhận Abyssal Claw of Despair"),
            new WishEntry("gift_void_claw", Category.ARMAMENT, "Vuốt Hư Vô Tai Ương", "Nhận Void Claw of Calamity"),
            new WishEntry("gift_netherite_pack", Category.ARMAMENT, "Kho Báu Netherite", "Nhận 16 Thỏi Netherite + 32 Kim Cương"),
            new WishEntry("repair_all_gear", Category.ARMAMENT, "Sửa Chữa Toàn Bộ Trang Bị", "Phục hồi 100% độ bền giáp và vũ khí đang mang"),

            // === TAB 4: THẾ GIỚI (9) ===
            new WishEntry("set_day", Category.WORLD, "Triệu Hồi Bình Minh", "Chuyển thời gian thế giới sang buổi sáng đẹp trời"),
            new WishEntry("set_night", Category.WORLD, "Triệu Hồi Màn Đêm", "Chuyển thời gian thế giới sang nửa đêm đầy sao"),
            new WishEntry("clear_weather", Category.WORLD, "Quang Mây Tạnh Ráo", "Xóa tan mưa bão, trả lại bầu trời trong xanh"),
            new WishEntry("thunder_storm", Category.WORLD, "Gọi Bão Sấm Sét", "Triệu hồi cơn bão sấm sét toàn thế giới"),
            new WishEntry("tp_home_spawn", Category.WORLD, "Dịch Chuyển Về Điểm Hồi Sinh", "Đưa bạn về giường/điểm hồi sinh an toàn"),
            new WishEntry("tp_sky_high", Category.WORLD, "Bay Lên Tầng Mây", "Nâng bạn lên cao +50 block kèm Chậm Rơi 30s"),
            new WishEntry("light_area", Category.WORLD, "Thắp Sáng Vùng Đất", "Đặt đuốc/đèn sáng tức thì và ban Nhìn Đêm"),
            new WishEntry("feed_all_players", Category.WORLD, "Tiệc Toàn Vương (All Players)", "Hồi đầy máu và thức ăn cho mọi người chơi trong thế giới"),
            new WishEntry("zeno_escort_shield", Category.WORLD, "Kết Giới An Toàn 60s", "Đẩy lùi mọi mob lại gần trong 60 giây"),

            // === TAB 5: TRIỆU HỒI (9) ===
            new WishEntry("summon_primordial", Category.SUMMON, "Triệu Hồi Ác Ma Nguyên Sơ", "Gọi 1 Ác Ma Nguyên Sơ ra trước mặt để thử sức"),
            new WishEntry("summon_kubo", Category.SUMMON, "Triệu Hồi Kubo", "Gọi Kubo xuất hiện gần bạn"),
            new WishEntry("summon_veldora", Category.SUMMON, "Triệu Hồi Bạo Phong Long Veldora", "Gọi Veldora xuất hiện để giao đấu"),
            new WishEntry("summon_velgrynd", Category.SUMMON, "Triệu Hồi Chước Nhiệt Long Velgrynd", "Gọi Velgrynd xuất hiện"),
            new WishEntry("summon_velzard", Category.SUMMON, "Triệu Hồi Bạch Băng Long Velzard", "Gọi Velzard xuất hiện"),
            new WishEntry("summon_milim", Category.SUMMON, "Triệu Hồi Ma Vương Milim", "Gọi Milim Nava xuất hiện"),
            new WishEntry("summon_chronoa", Category.SUMMON, "Triệu Hồi Dũng Sĩ Chronoa", "Gọi Chronoa xuất hiện"),
            new WishEntry("summon_iron_golem_squad", Category.SUMMON, "Đội Vệ Binh Thép (x4)", "Triệu hồi 4 Iron Golem bảo vệ bạn"),
            new WishEntry("summon_wolf_pack", Category.SUMMON, "Bầy Sói Thuần Hóa (x5)", "Triệu hồi 5 Sói đã thuần hóa theo bạn"),

            // === TAB 6: ZENO VUI NHỘN (9) ===
            new WishEntry("fun_praise_zeno", Category.FUN, "Khen Zeno Dễ Thương!", "Zeno rất vui và tặng bạn 16 Kim Cương + Lời chúc"),
            new WishEntry("fun_be_friends", Category.FUN, "Kết Bạn Với Toàn Vương", "Zeno gọi bạn là bạn thân và tặng 1 Ngọc Lục Bảo may mắn"),
            new WishEntry("fun_candy", Category.FUN, "Xin Kẹo Vũ Trụ", "Zeno chia cho bạn 32 Bánh Quy & 16 Bánh Bí Ngô"),
            new WishEntry("fun_hide_and_seek", Category.FUN, "Rủ Zeno Chơi Trốn Tìm", "Zeno dịch chuyển ngẫu nhiên quanh bạn rồi cười khúc khích"),
            new WishEntry("fun_fireworks", Category.FUN, "Bắn Pháo Hoa 12 Vũ Trụ", "Zeno bắn loạt pháo hoa & hạt sao rực rỡ quanh bạn"),
            new WishEntry("fun_jukebox", Category.FUN, "Nghe Nhạc Cung Điện Zeno", "Zeno tặng bạn Đĩa Nhạc Pigstep + Máy Hát"),
            new WishEntry("fun_pet_cat", Category.FUN, "Xin 1 Chú Mèo Thần Tài", "Triệu hồi 1 chú Mèo đã thuần hóa"),
            new WishEntry("fun_spin_dance", Category.FUN, "Xem Zeno Nhảy Múa", "Zeno xoay tròn nhảy nhót vui vẻ và phát hạt cầu vồng"),
            new WishEntry("fun_extra_luck", Category.FUN, "Thử Vận May Toàn Vương", "Ngẫu nhiên nhận 1 phần quà bất ngờ từ 12 Vũ Trụ")
    );

    private ZenoWishCatalog() {
    }

    public static WishEntry findById(String id) {
        for (WishEntry w : WISHES) {
            if (w.id().equals(id)) return w;
        }
        return null;
    }

    public static boolean executeWish(ServerPlayer player, ZenoEntity zeno, String wishId) {
        if (player == null || zeno == null || !(player.level() instanceof ServerLevel sl)) return false;
        WishEntry entry = findById(wishId);
        if (entry == null) return false;

        switch (wishId) {
            // === 3 BẮT BUỘC ===
            case "grant_erase_skill" -> {
                giveItem(player, new ItemStack(ModItems.ZENO_ERASE_SKILL.get()));
                zeno.sayTo(player, "Đây nè~ Cầm lấy [Skill Xóa Sổ] đi, chỉ định ai là người đó biến mất luôn đó!");
            }
            case "learn_zeno_erase_perm" -> {
                ZenoPermanentSkillManager.unlockZenoErase(player);
                zeno.sayTo(player, "Hì hì~ Ta dạy luôn cho bạn skill [Toàn Vương: Xóa Sổ] vĩnh viễn nhé!");
            }
            case "learn_size_skill_perm" -> {
                ZenoPermanentSkillManager.unlockSizeSkill(player);
                zeno.sayTo(player, "Nè~ Dùng skill [Phóng To / Thu Nhỏ Vô Hạn] trong bảng [G]/[Z] vui lắm đó!");
            }
            case "learn_zeno_reconstruct_perm" -> {
                ZenoPermanentSkillManager.unlockZenoReconstruct(player);
                zeno.sayTo(player, "Hì hì~ Ta dạy bạn quyền năng [Tái Thiết Thực Tại] để sửa lại mọi thứ luôn nè!");
            }
            case "learn_zeno_law_perm" -> {
                ZenoPermanentSkillManager.unlockZenoLaw(player);
                zeno.sayTo(player, "Nè~ Dùng [Luật Lệ Toàn Vương] là mọi kẻ xấu đứng im hết luôn đó!");
            }
            case "learn_best_friend_mark_perm" -> {
                ZenoPermanentSkillManager.unlockBestFriendMark(player);
                zeno.sayTo(player, "Từ giờ bạn là Bạn Thân của Song Vương rồi nha! Không ai được làm hại bạn đâu!");
            }
            case "start_zeno_tournament" -> {
                ZenoTournamentManager.startTournament(sl, player, zeno);
            }
            case "gift_full_mythic_set" -> {
                giveItem(player, new ItemStack(ModItems.DIVINE_HELMET.get()));
                giveItem(player, new ItemStack(ModItems.DIVINE_CHESTPLATE.get()));
                giveItem(player, new ItemStack(ModItems.DIVINE_LEGGINGS.get()));
                giveItem(player, new ItemStack(ModItems.DIVINE_BOOTS.get()));
                giveItem(player, new ItemStack(ModItems.MOONLIGHT_SWORD.get()));
                zeno.sayTo(player, "Trọn bộ Trang Bị Thần Thoại nè~ Mặc vào nhìn oách cực kỳ luôn!");
            }
            case "universe_erase" -> {
                zeno.sayTo(player, "Ừm~ Vậy thì... XÓA SỔ TẤT CẢ ĐI NHÉ!");
                zeno.startUniverseErase(false);
            }
            case "grant_destruction_skill" -> {
                giveItem(player, new ItemStack(ModItems.ZENO_DESTRUCTION_SKILL.get()));
                zeno.sayTo(player, "Quả cầu [Phá Hủy] này mạnh lắm nha, ném là bay hết mọi thứ luôn~!");
            }

            // === TỐI THƯỢNG ===
            case "true_demon_lord" -> {
                EntityDataHelper.getCustomData(player).putBoolean("TensuraTrueDemonLord", true);
                addBonusMaxMp(player, 20_000L);
                MagiculesManager.restoreMagicules(player, 50_000L);
                zeno.sayTo(player, "Chúc mừng nhé! Giờ bạn trông ngầu như Chân Ma Vương rồi đó~");
            }
            case "full_magicules" -> {
                addBonusMaxMp(player, 50_000L);
                MagiculesManager.restoreMagicules(player, MagiculesManager.getMaxMagicules(player));
                zeno.sayTo(player, "Nạp đầy Ma Tố rồi nè!");
            }
            case "clear_all_seals" -> {
                SkillNullificationAbility.clearEntitySeal(player);
                player.removeAllEffects();
                zeno.sayTo(player, "Xong! Mọi thứ phiền phức biến mất hết rồi nhé~");
            }
            case "godly_regen" -> {
                player.setHealth(player.getMaxHealth());
                player.getFoodData().eat(20, 20.0F);
                player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 6000, 3));
                player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 6000, 4));
                player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 6000, 2));
                zeno.sayTo(player, "Ta ban cho bạn lớp bảo vệ siêu cứng luôn!");
            }
            case "purge_hostiles" -> {
                AABB area = player.getBoundingBox().inflate(40.0D);
                for (LivingEntity mob : sl.getEntitiesOfClass(LivingEntity.class, area,
                        e -> e != player && !(e instanceof ZenoEntity) && !(e instanceof Player) && e.isAlive())) {
                    ZenoEraseManager.scheduleEntityErase(sl, mob);
                }
                zeno.sayTo(player, "Quái vật phiền phức quá ha? Xóa sạch hết rồi đó~!");
            }
            case "zeno_blessing_totem" -> {
                giveItem(player, new ItemStack(Items.TOTEM_OF_UNDYING, 3));
                giveItem(player, new ItemStack(Items.ENCHANTED_GOLDEN_APPLE, 8));
                zeno.sayTo(player, "Đừng có chết dễ dàng quá nha~");
            }

            // === SỨC MẠNH ===
            case "mp_boost_25k" -> {
                addBonusMaxMp(player, 25_000L);
                MagiculesManager.restoreMagicules(player, 25_000L);
            }
            case "mp_boost_100k" -> {
                addBonusMaxMp(player, 100_000L);
                MagiculesManager.restoreMagicules(player, 100_000L);
            }
            case "strength_surge" -> player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 12000, 3));
            case "speed_surge" -> {
                player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 12000, 3));
                player.addEffect(new MobEffectInstance(MobEffects.JUMP, 12000, 2));
            }
            case "haste_god" -> player.addEffect(new MobEffectInstance(MobEffects.DIG_SPEED, 18000, 3));
            case "fire_ice_immunity" -> {
                player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 24000, 0));
                player.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, 24000, 0));
                player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 24000, 0));
            }
            case "exp_100" -> player.giveExperienceLevels(100);
            case "full_heal" -> {
                player.setHealth(player.getMaxHealth());
                player.getFoodData().eat(20, 20.0F);
                player.removeAllEffects();
            }
            case "luck_blessing" -> player.addEffect(new MobEffectInstance(MobEffects.LUCK, 24000, 4));
            case "hero_village" -> player.addEffect(new MobEffectInstance(MobEffects.HERO_OF_THE_VILLAGE, 36000, 4));

            // === THẦN KHÍ ===
            case "gift_dharma_wheel" -> giveItem(player, new ItemStack(ModItems.MAHORAGA_DHARMA_WHEEL.get()));
            case "gift_scorch_core" -> giveItem(player, new ItemStack(ModItems.SCORCH_DRAGON_CORE.get()));
            case "gift_frost_core" -> giveItem(player, new ItemStack(ModItems.FROST_DRAGON_CORE.get()));
            case "gift_dragon_seed" -> giveItem(player, new ItemStack(ModItems.DRAGON_SEED.get()));
            case "gift_magisteel_phone" -> giveItem(player, new ItemStack(ModItems.MAGISTEEL_PHONE.get()));
            case "gift_stellar_remote" -> giveItem(player, new ItemStack(ModItems.STELLAR_REMOTE.get()));
            case "gift_abyss_claw" -> giveItem(player, new ItemStack(ModItems.ABYSSAL_CLAW_DESPAIR.get()));
            case "gift_void_claw" -> giveItem(player, new ItemStack(ModItems.VOID_CLAW_CALAMITY.get()));
            case "gift_netherite_pack" -> {
                giveItem(player, new ItemStack(Items.NETHERITE_INGOT, 16));
                giveItem(player, new ItemStack(Items.DIAMOND, 32));
            }
            case "repair_all_gear" -> {
                for (ItemStack armor : player.getArmorSlots()) {
                    if (armor.isDamaged()) armor.setDamageValue(0);
                }
                if (player.getMainHandItem().isDamaged()) player.getMainHandItem().setDamageValue(0);
                if (player.getOffhandItem().isDamaged()) player.getOffhandItem().setDamageValue(0);
            }

            // === THẾ GIỚI ===
            case "set_day" -> sl.setDayTime(1000L);
            case "set_night" -> sl.setDayTime(14000L);
            case "clear_weather" -> sl.setWeatherParameters(12000, 0, false, false);
            case "thunder_storm" -> sl.setWeatherParameters(0, 6000, true, true);
            case "tp_home_spawn" -> {
                var pos = player.getRespawnPosition();
                if (pos != null) {
                    player.teleportTo(pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5);
                } else {
                    var worldSpawn = sl.getSharedSpawnPos();
                    player.teleportTo(worldSpawn.getX() + 0.5, worldSpawn.getY() + 1.0, worldSpawn.getZ() + 0.5);
                }
            }
            case "tp_sky_high" -> {
                player.teleportTo(player.getX(), player.getY() + 50.0D, player.getZ());
                player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 600, 0));
            }
            case "light_area" -> {
                giveItem(player, new ItemStack(Items.SEA_LANTERN, 32));
                player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 12000, 0));
            }
            case "feed_all_players" -> {
                for (ServerPlayer sp : sl.players()) {
                    sp.setHealth(sp.getMaxHealth());
                    sp.getFoodData().eat(20, 20.0F);
                    sp.displayClientMessage(Component.literal("§d§l[Toàn Vương Zeno] §fĐã ban tiệc hồi phục cho tất cả mọi người!"), true);
                }
            }
            case "zeno_escort_shield" -> {
                player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 1200, 4));
                for (Mob m : sl.getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(18.0D))) {
                    var push = m.position().subtract(player.position()).normalize().scale(2.5D);
                    m.push(push.x, 0.7D, push.z);
                }
            }

            // === TRIỆU HỒI ===
            case "summon_primordial" -> spawnNear(sl, player, ModEntities.PRIMORDIAL_DEMON.get(), 1);
            case "summon_kubo" -> spawnNear(sl, player, ModEntities.KUBO.get(), 1);
            case "summon_veldora" -> spawnNear(sl, player, ModEntities.VELDORA.get(), 1);
            case "summon_velgrynd" -> spawnNear(sl, player, ModEntities.VELGRYND.get(), 1);
            case "summon_velzard" -> spawnNear(sl, player, ModEntities.VELZARD.get(), 1);
            case "summon_milim" -> spawnNear(sl, player, ModEntities.MILIM.get(), 1);
            case "summon_chronoa" -> spawnNear(sl, player, ModEntities.CHRONOA.get(), 1);
            case "summon_iron_golem_squad" -> spawnNear(sl, player, EntityType.IRON_GOLEM, 4);
            case "summon_wolf_pack" -> {
                for (int i = 0; i < 5; i++) {
                    var wolf = EntityType.WOLF.create(sl);
                    if (wolf != null) {
                        wolf.moveTo(player.getX() + (i - 2), player.getY(), player.getZ() + 2, 0, 0);
                        wolf.tame(player);
                        sl.addFreshEntity(wolf);
                    }
                }
            }

            // === VUI NHỘN ===
            case "fun_praise_zeno" -> {
                giveItem(player, new ItemStack(Items.DIAMOND, 16));
                zeno.sayTo(player, "Hì hì! Bạn thật biết nói chuyện đó nha~ Tặng kim cương nè!");
            }
            case "fun_be_friends" -> {
                giveItem(player, new ItemStack(Items.EMERALD_BLOCK, 2));
                zeno.sayTo(player, "Từ giờ chúng ta là bạn thân nhé! Hứa đó!");
            }
            case "fun_candy" -> {
                giveItem(player, new ItemStack(Items.COOKIE, 32));
                giveItem(player, new ItemStack(Items.PUMPKIN_PIE, 16));
                zeno.sayTo(player, "Ăn bánh cùng Toàn Vương nào~!");
            }
            case "fun_hide_and_seek" -> {
                double rx = player.getX() + (sl.random.nextDouble() - 0.5D) * 14.0D;
                double rz = player.getZ() + (sl.random.nextDouble() - 0.5D) * 14.0D;
                zeno.plasmaTeleportTo(rx, player.getY(), rz);
                zeno.sayTo(player, "Ủa tìm thấy ta chưa nè~ Hì hì!");
            }
            case "fun_fireworks" -> {
                sl.sendParticles(ParticleTypes.FIREWORK, zeno.getX(), zeno.getY() + 1.5, zeno.getZ(), 80, 3.0, 2.5, 3.0, 0.25);
                sl.playSound(null, zeno.getX(), zeno.getY(), zeno.getZ(), SoundEvents.FIREWORK_ROCKET_LARGE_BLAST, SoundSource.PLAYERS, 1.5F, 1.2F);
                zeno.sayTo(player, "Woa~ Đẹp quá đi mất!!");
            }
            case "fun_jukebox" -> {
                giveItem(player, new ItemStack(Items.JUKEBOX));
                giveItem(player, new ItemStack(Items.MUSIC_DISC_PIGSTEP));
            }
            case "fun_pet_cat" -> {
                var cat = EntityType.CAT.create(sl);
                if (cat != null) {
                    cat.moveTo(player.getX() + 1.5, player.getY(), player.getZ() + 1.5, 0, 0);
                    cat.tame(player);
                    sl.addFreshEntity(cat);
                }
            }
            case "fun_spin_dance" -> {
                sl.sendParticles(ParticleTypes.END_ROD, zeno.getX(), zeno.getY() + 0.8, zeno.getZ(), 40, 1.0, 0.8, 1.0, 0.08);
                zeno.sayTo(player, "La la la~ Vui quá xá là vui!");
            }
            case "fun_extra_luck" -> {
                ItemStack[] gifts = {
                        new ItemStack(Items.NETHER_STAR),
                        new ItemStack(Items.ENCHANTED_GOLDEN_APPLE, 3),
                        new ItemStack(Items.DIAMOND_BLOCK, 4),
                        new ItemStack(ModItems.DRAGON_SEED.get())
                };
                giveItem(player, gifts[sl.random.nextInt(gifts.length)]);
                zeno.sayTo(player, "Quà bí mật từ Vũ Trụ thứ 7 đó~");
            }
            default -> {
                return false;
            }
        }

        sl.playSound(null, zeno.getX(), zeno.getY(), zeno.getZ(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 1.2F, 1.35F);
        player.displayClientMessage(Component.literal("§d§l[Toàn Vương Zeno] §fĐã thực hiện: §e" + entry.name()), true);
        return true;
    }

    private static void addBonusMaxMp(ServerPlayer player, long bonus) {
        var data = EntityDataHelper.getCustomData(player);
        data.putLong("TensuraBonusMaxMp", Math.max(0L, data.getLong("TensuraBonusMaxMp")) + bonus);
    }

    private static void giveItem(ServerPlayer player, ItemStack stack) {
        if (!player.getInventory().add(stack)) {
            player.level().addFreshEntity(new ItemEntity(player.level(), player.getX(), player.getY() + 0.5, player.getZ(), stack));
        }
    }

    private static void spawnNear(ServerLevel sl, ServerPlayer player, EntityType<?> type, int count) {
        for (int i = 0; i < count; i++) {
            var entity = type.create(sl);
            if (entity != null) {
                double ox = (sl.random.nextDouble() - 0.5D) * 6.0D;
                double oz = (sl.random.nextDouble() - 0.5D) * 6.0D;
                entity.moveTo(player.getX() + ox, player.getY(), player.getZ() + oz, player.getYRot(), 0.0F);
                sl.addFreshEntity(entity);
            }
        }
    }
}
