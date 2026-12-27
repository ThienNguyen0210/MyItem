# MyItem — tổ chức mã Java

Thư mục gốc: `src/main/java/org/ThienNguyen/`. Khi sửa một tính năng, bắt đầu từ `feature/<tên>/`. Tìm theo tên lệnh trong `command/MyItemRouter.java` nếu chưa biết tính năng thuộc đâu.

## Các phần dùng chung

- `Main.java`: bật, tắt plugin, nạp lại cấu hình, cung cấp các dịch vụ đang dùng.
- `core/config/`: khai báo đường dẫn trong `PluginConfigs`, chuyển cấu hình cũ trong `ConfigMigration`.
- `core/bootstrap/ListenerRegistry.java`: đăng ký listener khi bật plugin.
- `core/language/`: sử dụng bản dịch trong `resources/languages/`.
- `command/`: đăng ký lệnh Bukkit, điều phối lệnh con, gợi ý tham số và trợ giúp.
- `ui/`: phân trang và xử lý sự kiện GUI dùng chung. Menu riêng nằm trong từng tính năng.
- `integration/`: tích hợp plugin bên ngoài. `API/StatBoostAPI.java`: API cộng chỉ số.

## Tra cứu tính năng

| Package trong feature/ | Trách nhiệm |
| --- | --- |
| ability | Gắn ability, menu và đăng ký các implementation trong builtin/ |
| combat | Xử lý sát thương, cache chiến đấu, công thức phòng thủ, chữ nổi |
| combo | Hiệu ứng bộ trang bị |
| consumable | Vật phẩm tiêu thụ |
| durability, expiration | Độ bền và thời hạn vật phẩm |
| effect, element | Buff/debuff và nguyên tố |
| enchant, evolution | Phù phép và tiến hóa |
| experience, mana | Kinh nghiệm và năng lượng |
| gem | Khoan lỗ, khảm và tháo ngọc |
| itemedit | Sửa thuộc tính, model, vật liệu, tên, nhãn sở hữu, kiểm tra vật phẩm |
| jewelry | Lệnh rpginv, trang sức và lưu SQLite qua JewelryRepository |
| loot | Vật phẩm rơi từ mob |
| lore | Định dạng lore và phẩm chất |
| particle, tooltip | Hiệu ứng hạt và khung hiển thị |
| passive | Nội tại, trigger/, mechanic/, editor/ và editor/gui/ |
| skill | Kỹ năng, provider/ và weapon/ |
| station | Đồng bộ vật phẩm bằng mã station |
| stats | Chỉnh chỉ số, menu, tính chỉ số và các thuộc tính trong attribute/ |
| storage | Cơ sở dữ liệu item, kho YAML và menu duyệt |
| upgrade | Cường hóa, đá nâng cấp, bảo vệ và chuyển hóa |

## Thêm lệnh hoặc tính năng

1. Đặt logic và menu trong package tính năng. Ví dụ: `feature/gem/GemCommands.java`.
2. Liên kết lệnh con bằng `bind` trong `MyItemRouter`. Tab cấp đầu lấy trực tiếp từ router. Với tham số, sửa `MyItemTabCompleter` và bổ sung mô tả trong `CommandHelp`.
3. Với lệnh Bukkit cấp cao, khai báo trong `plugin.yml` và `CommandRegistry`. Đăng ký sự kiện một lần trong `ListenerRegistry`.
4. Nếu thêm YAML, đặt tệp trong nhóm phù hợp của resources và khai báo đường dẫn ở `PluginConfigs`. Giữ nguyên khóa PDC và ID dùng trong dữ liệu người chơi.
5. Build bằng JDK 21 và `mvn clean package`. Kiểm tra cả bản thường lẫn bản ProGuard trong target/.
