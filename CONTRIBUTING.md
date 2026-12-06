# 🤝 HƯỚNG DẪN ĐÓNG GÓP PHÁT TRIỂN (CONTRIBUTING GUIDELINES)
## Bản Mod: `Weapons Mod — Mythical Armament & Tensura`

Cảm ơn bạn đã quan tâm và muốn đóng góp phát triển cho **Weapons Mod**! Dự án luôn chào đón các ý tưởng sáng tạo, tối ưu hóa hiệu năng, thêm boss sử thi và kỹ năng Anime đỉnh cao.

---

## 🛠️ Yêu Cầu Môi Trường (Prerequisites)

* **JDK**: Java Development Kit 21 (OpenJDK / Eclipse Temurin 21 khuyến nghị).
* **IDE**: IntelliJ IDEA (khuyến nghị có cài đặt Minecraft Development plugin) hoặc VS Code.
* **Build System**: Gradle 8.8 (sử dụng `./gradlew` tích hợp sẵn trong repo).
* **Nền tảng**: Architectury Loom (Fabric 1.21.1).

---

## 🚀 Quy Trình Đóng Góp (Contribution Workflow)

1. **Fork Repository**:
   Nhấn nút **Fork** ở góc trên cùng bên phải giao diện GitHub.
2. **Clone mã nguồn về máy**:
   ```bash
   git clone https://github.com/YOUR_USERNAME/isj-minecraft-mod-weapon.git
   cd isj-minecraft-mod-weapon
   ```
3. **Tạo nhánh phát triển mới**:
   ```bash
   git checkout -b feat/ten-tinh-nang-moi
   ```
4. **Quy chuẩn lập trình bắt buộc**:
   * Tuân thủ các nguyên tắc thiết kế và kiến trúc được ghi chép chi tiết trong thư mục `docs/`:
     * [Mô Hình Kiến Trúc](docs/ARCHITECTURE_MODEL.md)
     * [Quy Tắc Nghiệp Vụ](docs/BUSINESS_RULES.md)
     * [Mẫu Thiết Kế](docs/DESIGN_PATTERNS.md)
     * [Quy Chuẩn Clean Code & Zero Lag](docs/CLEAN_CODE.md)
     * [Nguyên Tắc Thiết Kế](docs/DESIGN_PRINCIPLES.md)
     * [Quy Ước Đặt Tên](docs/NAMING_CONVENTIONS.md)
   * Không spawn Entity bừa bãi khi tạo hiệu ứng kỹ năng; sử dụng tính toán hình học hạt trực tiếp hoặc ItemDisplay/BlockDisplay nhẹ.
   * Tuyệt đối không gán `lightLevel 15` cho các khối sinh ra diện rộng (như kết giới, tường vòm) để tránh gây nghẽn Lighting Engine của máy chủ.
   * Mọi vòng lặp định kỳ (aiStep, tick) phải có throttle (10-20 ticks), kiểm tra người chơi ở gần (`hasNearbyAlivePlayer`) trước khi phát hạt và âm thanh.
5. **Kiểm tra biên dịch & Build**:
   Trước khi commit, bắt buộc kiểm tra xem dự án có biên dịch 100% không có lỗi trên tất cả các module:
   ```bash
   ./gradlew build -x test
   ```
6. **Quy Chuẩn Commit (Atomic & Conventional Commits bằng Tiếng Việt)**:
   Toàn bộ commit message phải viết bằng **Tiếng Việt** theo chuẩn [Conventional Commits](https://www.conventionalcommits.org/):
   * `feat(bat-chanh): mở khóa Vòng Vô Hạn với 50 tình huống thích nghi và 2 thao tác chủ động`
   * `feat(azathoth): thêm Chuyển Hóa Toàn Bộ thành Ma Tố vô hạn và tuyệt kỹ 39 Hư Vô Phóng Thích`
   * `fix(raphael): sửa giám định EP dùng MagiculesManager và đồng bộ 0s cooldown`
   * `refactor(items): loại bỏ 12 item shikigami_guardian dư thừa và gộp code lặp`
   * `docs(tai-lieu): cập nhật README, Sách hướng dẫn, CONTRIBUTING và LICENSE tiếng Việt`
   * Mỗi commit phải có tính **Atomic** (chỉ giải quyết duy nhất một vấn đề hoàn chỉnh, biên dịch pass độc lập).
7. **Tạo Pull Request (Chuẩn PR Tiếng Việt)**:
   Mở PR trên GitHub bằng công cụ `gh` CLI hoặc Web UI:
   * Tiêu đề PR tuân thủ Conventional Commits bằng Tiếng Việt.
   * Mô tả PR (PR Body) đầy đủ các phần: `## 📌 Tóm Tắt`, `## ⚔️ Tính Năng Chính & Atomic Commits`, `## ⚡ Kiến Trúc Zero-Lag`, `## 🧪 Kiểm Tra & Trạng Thái Build`.

---

## 🐞 Báo Lỗi & Góp Ý Ý Tưởng

Mọi vấn đề hoặc ý tưởng nâng cấp xin vui lòng mở Issue tại:
👉 [GitHub Issues](https://github.com/MinhPhuc00ne/isj-minecraft-mod-weapon/issues)
