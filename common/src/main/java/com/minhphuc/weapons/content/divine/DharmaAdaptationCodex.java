package com.minhphuc.weapons.content.divine;

import java.util.List;

/**
 * Hệ thống 50 Tình Huống Thích Nghi & Thao Tác Chủ Động (Bát Chánh Ngũ Thập Pháp).
 * Tự động thích nghi theo từng tình huống thực tế gặp phải (môi trường, chiến đấu, kỹ năng, boss)
 * kết hợp 2 thao tác chủ động trực tiếp trên Pháp Luân Bát Chánh.
 */
public final class DharmaAdaptationCodex {

    private DharmaAdaptationCodex() {}

    public record AdaptationNode(int id, int branch, String triggerKey, String name, String summary) {}

    public static final String[] BRANCH_NAMES = {
            "§aNhánh 1: 15 Tình Huống Môi Trường & Trạng Thái (1–15)",
            "§cNhánh 2: 15 Tình Huống Chiến Đấu & Khắc Chế (16–30)",
            "§5Nhánh 3: 10 Tình Huống Kỹ Năng & Siêu Nhiên (31–40)",
            "§dNhánh 4: 10 Thao Tác Chủ Động & Vô Hạn (41–50)"
    };

    public static final List<AdaptationNode> NODES = List.of(
            // Nhánh 1: 15 Tình Huống Môi Trường & Trạng Thái
            new AdaptationNode(1, 1, "HUNGER", "Bất Đói Vĩnh Cửu", "Khi đói (< 14): tự hồi độ no & Saturation"),
            new AdaptationNode(2, 1, "POISON", "Kháng Độc Tuyệt Đối", "Khi trúng độc: tự giải & miễn nhiễm Poison/Nausea"),
            new AdaptationNode(3, 1, "WITHER", "Kháng Héo Mòn", "Khi dính Wither: tự giải & miễn nhiễm Héo Mòn"),
            new AdaptationNode(4, 1, "BLINDNESS", "Thị Giác Xuyên Màn Đêm", "Khi bị Mù/Tối: tự giải & cấp Night Vision"),
            new AdaptationNode(5, 1, "SLOWNESS", "Kháng Trì Trệ", "Khi bị Chậm/Đào Chậm: tự giải Slowness & Mining Fatigue"),
            new AdaptationNode(6, 1, "FIRE_LAVA", "Thích Nghi Lửa & Dung Nham", "Khi cháy/dính dung nham: kháng lửa & bơi dung nham"),
            new AdaptationNode(7, 1, "UNDERWATER", "Thích Nghi Thủy Vực", "Khi lặn nước: cấp Thở Nước & Bơi Siêu Tốc"),
            new AdaptationNode(8, 1, "FREEZE", "Thích Nghi Băng Giá", "Khi bị đóng băng (Velzard/Tuyết): miễn nhiễm đóng băng"),
            new AdaptationNode(9, 1, "FALL", "Xung Kích Đáp Đất", "Khi rơi từ trên cao: giảm/miễn rơi & nổ xung kích 5m"),
            new AdaptationNode(10, 1, "CRAMMING", "Kháng Đè Ép & Nghẹt Thở", "Khi kẹt tường/ép góc: miễn nhiễm InWall & Cramming"),
            new AdaptationNode(11, 1, "VOID", "Tự Thoát Hư Không", "Khi rơi xuống Void: dịch chuyển ngược lên mặt đất an toàn"),
            new AdaptationNode(12, 1, "LIGHTNING", "Hấp Thụ Sét Thành Ma Tố", "Khi bị sét đánh: nạp +1,500 MP & tăng Speed"),
            new AdaptationNode(13, 1, "EXPLOSION", "Hấp Thụ Nổ Thành Máu", "Khi trúng vụ nổ: hồi thêm +6 HP"),
            new AdaptationNode(14, 1, "DARK_CAVE", "Thần Nhãn Hang Sâu", "Khi vào vùng tối (ánh sáng < 4): tự bật Night Vision"),
            new AdaptationNode(15, 1, "LEVITATION", "Địa Chấn Trọng Lực", "Khi bị Levitation: tự hóa giải & kéo địch bay xuống đất"),

            // Nhánh 2: 15 Tình Huống Chiến Đấu & Khắc Chế
            new AdaptationNode(16, 2, "MELEE_KB", "Chống Đẩy Lùi Tuyệt Đối", "Khi trúng cận chiến: kháng Knockback"),
            new AdaptationNode(17, 2, "PROJECTILE", "Phản Ngược Đạn Tầm Xa", "Khi trúng tên/đạn: phản sát thương ngược về kẻ bắn"),
            new AdaptationNode(18, 2, "SNIPED", "Dịch Chuyển Phản Công", "Đang Sneak bị bắn >= 10m: tự lách ra sau lưng kẻ địch"),
            new AdaptationNode(19, 2, "SWARMED", "Hào Quang Áp Bức", "Khi bị >= 3 mob vây quanh 6m: làm chậm & đẩy lùi tất cả"),
            new AdaptationNode(20, 2, "SHIELDED_FOE", "Phá Khiên & Xóa Buff", "Đánh địch có khiên/Resistance/Absorption: xóa sạch ngay"),
            new AdaptationNode(21, 2, "UNDEAD_DEMON", "Thanh Tẩy Tà Ác", "Đánh Undead/Ác ma: nhân 1.5x sát thương"),
            new AdaptationNode(22, 2, "TRUE_DRAGON", "Cộng Hưởng Chân Long", "Gặp Veldora/Velgrynd/Velzard/Milim: giảm thêm 50% sát thương"),
            new AdaptationNode(23, 2, "BOSS_FOE", "Áp Chế Đại Boss", "Gặp Boss HP > 200: làm yếu & giảm 30% sát thương Boss"),
            new AdaptationNode(24, 2, "ANTI_PIERCE", "Chống Xuyên Giáp Tuyệt Đối", "Sau khi trúng đòn xuyên Uriel: chặn đòn xuyên tiếp theo"),
            new AdaptationNode(25, 2, "WORLD_CUT", "Chém Xuyên Quy Luật", "Đạt Vô Hạn Lv.3+: xuyên qua cả Phòng Ngự Tuyệt Đối Uriel"),
            new AdaptationNode(26, 2, "EVASION", "Né Đòn Tuyệt Đối", "Khi đã thích nghi: 15%–75% né hoàn toàn đòn đánh"),
            new AdaptationNode(27, 2, "MAGIC_COUNTER", "Phản Đòn Phép Thuật", "Khi bị đánh ở Vô Hạn: phản 4–40 sát thương phép"),
            new AdaptationNode(28, 2, "LIFESTEAL", "Hút Máu Thích Nghi", "Đánh loài đã thích nghi: hồi 12% sát thương thành HP"),
            new AdaptationNode(29, 2, "CLEAVE", "Đánh Lan Sóng Âm", "Đánh giữa đám đông: lan 40% sát thương ra quanh 3.5m"),
            new AdaptationNode(30, 2, "CRIT_REPAIR", "Bạo Kích & Sửa Thần Khí", "+25% sát thương cận chiến & hồi độ bền giáp/vũ khí khi xoay"),

            // Nhánh 3: 10 Tình Huống Kỹ Năng & Siêu Nhiên
            new AdaptationNode(31, 3, "SKILL_SEAL", "Phá Giải Phong Sát", "Bị Phong Sát Kỹ Năng: tự thích nghi & phá ấn sau 3s"),
            new AdaptationNode(32, 3, "ANTI_MAGIC", "Kháng Kết Giới Ma Pháp", "Trong Kháng Ma Kết Giới: duy trì ổn định không bị ngắt"),
            new AdaptationNode(33, 3, "ABYSS", "Thích Nghi Hư Vô & Hắc Hỏa", "Gặp Hư Vô/Hắc Hỏa: miễn nhiễm & đòn đánh kèm lửa 5s"),
            new AdaptationNode(34, 3, "COSMIC", "Thích Nghi Long Năng", "Gặp Dragon Nova/Siêu Tân Tinh/Quỹ Đạo: miễn nhiễm 100%"),
            new AdaptationNode(35, 3, "HOLY", "Thích Nghi Thánh Quang", "Gặp Linh Tử/Jacob/Thần Khí: miễn nhiễm 100%"),
            new AdaptationNode(36, 3, "CURSE", "Thích Nghi Nguyền Chú", "Gặp Tà Khí/Thái Tuế/Kubo: giải nguyền & đòn đánh gây Wither"),
            new AdaptationNode(37, 3, "MAGIC_SHIELD", "Khiên Vàng Hấp Thụ", "Trúng Ma thuật/Độc: tự nạp Khiên Vàng Absorption"),
            new AdaptationNode(38, 3, "SONIC_BOOM", "Kháng Sóng Âm Warden", "Trúng Sonic Boom: miễn nhiễm & hồi Ma tố"),
            new AdaptationNode(39, 3, "LOW_MP", "Chuyển Hóa Ma Tố Khẩn Cấp", "Khi Ma tố < 10%: chuyển sát thương nhận vào thành +2,000 MP"),
            new AdaptationNode(40, 3, "LETHAL_HIT", "Xoay Khẩn Cấp Chống Tử", "Sắp trúng đòn kết liễu: tiêu 5,000 MP sống sót & tăng nấc"),

            // Nhánh 4: 10 Thao Tác Chủ Động & Cảnh Giới Vô Hạn
            new AdaptationNode(41, 4, "ACT_SHOCKWAVE", "[Thao Tác] Xung Kích Bát Chánh", "Cầm Vòng + Shift+Chuột Phải: Hất tung & giải giáp 12m"),
            new AdaptationNode(42, 4, "ACT_SIPHON", "[Thao Tác] Hấp Tinh Ma Tố", "Cầm Vòng + Shift+Chuột Trái: Hút HP & MP từ địch quanh 16m"),
            new AdaptationNode(43, 4, "INF_ENTITY", "Bộ Nhớ Sinh Vật Vô Hạn", "Chân Ma Vương: ghi nhớ không giới hạn mọi loài Mob & Boss"),
            new AdaptationNode(44, 4, "INF_SKILL", "Bộ Nhớ Kỹ Năng Vô Hạn", "Chân Ma Vương: ghi nhớ không giới hạn mọi Skill & Vũ khí"),
            new AdaptationNode(45, 4, "COUNTER_SCALE", "Nhân Sát Thương Đánh Trả", "Vô Hạn Lv.N: +20%/cấp (tối đa +200%) lên loài đã thích nghi"),
            new AdaptationNode(46, 4, "STATUS_IMMUNE", "Bất Tử Trạng Thái", "Khi đạt Vô Hạn: tự xóa toàn bộ debuff bất lợi mỗi giây"),
            new AdaptationNode(47, 4, "HYPER_SPIN", "Vòng Xoay Siêu Tốc", "Ở Vô Hạn: giảm cooldown xoay xuống 1.0s (20 ticks) khi giao chiến"),
            new AdaptationNode(48, 4, "LIGHTNING_STRIKE", "Đòn Đánh Thiên Lôi", "Khi đã thích nghi Sét: đòn đánh gọi thiên lôi (4s CD)"),
            new AdaptationNode(49, 4, "FROST_STRIKE", "Đòn Đánh Băng Phong", "Khi đã thích nghi Băng/Môi trường: đóng băng mục tiêu 3s"),
            new AdaptationNode(50, 4, "SINGULARITY", "Bát Chánh Quy Nhất", "Thích nghi >= 12 mục: x2 hồi phục HP/MP & cường hóa toàn diện")
    );
}
