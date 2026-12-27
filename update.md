# MyItem — Nhật ký thay đổi

## 2026-12-27 — Đồng bộ thư mục MyItem lên GitHub

- Bổ sung `media/` và các sản phẩm build hiện có trong `target/` (gồm `target/release/`) vào nhánh `main`. Git mặc định bỏ qua `target/` theo `.gitignore`. Giữ tệp phiên làm việc cá nhân `.idea/workspace.xml` trên máy.
- Đối chiếu danh sách file với Git trước khi commit. Thao tác này không yêu cầu thay đổi lệnh, quyền hoặc YAML. Các JAR là bản có sẵn trong thư mục, chưa thử chạy trên máy chủ ở bước đồng bộ này.

## 2026-12-27 — Trailer tiếng Việt • MyItem 5.0

- Đang dựng video tổng hợp từ phiên làm việc, các mục cũ trong update.md và docs/. Dùng myitem.png làm nền.
- Kiểm tra: đang chờ xuất video 5.0.

## 2026-12-27 — MyItem 4.3 • Tổng hợp bản cập nhật trên nhánh main

- Gom các thay đổi hiện có của dự án, gồm hệ thống RPG, 20 ability mới và giao diện 160 mẫu Storage. Hướng dẫn nâng cấp JAR và YAML nằm ở các mục bên dưới. Thao tác Git không yêu cầu thêm lệnh, quyền hay cấu hình trong game.
- Kiểm tra trước khi đóng gói mã nguồn: Maven build thành công, StorageChecks đạt, 20/20 ability đăng ký được trước và sau khi nạp lại. Chưa thử trực tiếp trên máy chủ Paper.

## 2026-12-27 — MyItem 5.0 • Phát hành Universal JAR

- Đổi phiên bản Maven, plugin.yml, mô tả plugin, đường dẫn kiểm thử JAR, ví dụ kiểm tra liên kết và tài liệu cài đặt sang 5.0. Giữ nguyên lịch sử 4.3 bên dưới.
- Bản 5.0 tổng hợp kho 160 mẫu, thẻ RPG, GUI chế tạo/so sánh, giám định 64 món, Tier, trang sức, Lò Rồng, năng lực và chế độ nguyên tố cơ bản. Tác động thế giới và các tính năng nguyên tố nâng cao cần được bật trong YAML.
- Dừng máy chủ, sao lưu plugins/MyItem, chuyển JAR cũ ra ngoài plugins, chỉ cài target/release/MyItem-5.0.jar. Giữ YAML và SQLite hiện có; khởi động, chạy /mi validate. Xem docs/paper-compatibility.md. Không đổi lệnh hay quyền khi tăng phiên bản.
- Kiểm tra: 84/84 lượt đạt trên 7 Paper API (1.21, 1.21.1, 1.21.4, 1.21.8, 1.21.11, 26.4, 26.4.1). Đối chiếu phiên bản trong plugin.yml và tài nguyên đóng gói. SHA-256: AED1A31CD006A5ECE2A212073664615E1773399D83EED6EAA6588581D681086E. Chưa kiểm thử trực tiếp bằng client Minecraft.

## 2026-12-27 — MyItem 4.3 • Nguyên tố mặc định chỉ tăng và giảm sát thương

- elements/settings.yml mặc định enabled: false. Sửa chế độ cơ bản để vẫn giảm sát thương theo cấp phòng thủ cùng hệ, giới hạn kháng và tính elemental_damage/elemental_defense. Giữ Text Display. Tắt sẵn phản ứng, trạng thái, tích lũy, khiên, thanh thông báo, truyền hệ và cộng hưởng. Bổ sung ví dụ trong YAML và docs/elements.md.
- Thay JAR và khởi động lại. Server cũ đặt enabled: false trong elements/settings.yml để áp dụng. Muốn mở rộng: đặt true rồi bật từng mục features; truyền hệ/cộng hưởng chỉnh thêm ở elements/infusions.yml. /mi validate và /mi reload sau khi chỉnh. Không đổi lệnh hay quyền.
- Kiểm tra: 84/84 lượt đạt trên 7 Paper API (1.21, 1.21.1, 1.21.4, 1.21.8, 1.21.11, 26.4 và 26.4.1), gồm tính sát thương, kháng, trần kháng, mặc định tắt và bật lại tính năng nâng cao. SHA-256: 6C27CFD3294D51384BC0FCDC8650F3EE0F0A5E793F2DE7E4852AC6B28F8F289B. Chưa thử trực tiếp trên máy chủ Minecraft.

## 2026-12-27 — MyItem 4.3 • Giám định kéo thả 64 món và nhận kết quả khi túi đầy

- /mi roll mở GUI có ô đặt chồng thật, hỗ trợ kéo thả, Shift + nhấp và tự đặt từ tay chính. /mi roll all, /mi roll <số lượng> và phím tắt hỗ trợ 64 món. Kết quả độc lập; phần chưa mở trả trước. Dữ liệu chờ nhận lưu trên người chơi, nhận từng đợt bằng /mi roll claim khi có chỗ. Hủy hoặc đóng trả lại đầu vào. Giữ quyền myitem.roll.
- Thay JAR và khởi động lại. config/menus/roll.yml: held là ô nhập, auto-hand mặc định true. config/items/roll.yml: max-batch 64, tự xử lý mặc định 36 cũ, batch-limit: 36 nếu cần giới hạn riêng. Cập nhật help, Tab và docs/roll.md.
- Kiểm tra: 84/84 lượt đạt trên 7 Paper API, gồm 64 kết quả độc lập, tràn túi, nhận tiếp, giữ phần dư và lỗi giữa lượt. SHA-256: 09BFF2A9446006BB138FD50100E83E81133DC7ACA30C7913AF9663F2559576EB. Chưa thử kéo thả và đăng nhập lại trên Paper thật.

## 2026-12-27 — MyItem 4.3 • Mặc định tắt tác động lên thế giới, giữ Text Display

- Thêm config/world-effects.yml: công tắc mặc định tắt cho đặt/phá khối, nội tại khi phá khối, nổ và TNT, sét, triệu hồi, thực thể trang trí, đạn/bình thuốc, thả vật phẩm từ nội tại, lệnh, script và kỹ năng MythicMobs. Kiểm tra trước khi trừ mana, hồi chiêu hay dùng vật phẩm chạy lệnh. Có chú thích tiếng Việt và ví dụ bật từng nhóm.
- Tắt các mẫu rơi đồ, tự nhặt, thưởng săn quái, hồ sơ quái, ảnh hưởng môi trường, đánh lan/vùng nguyên tố, hạt trang bị, chí mạng, hiệu ứng và thông báo tiến hóa. Chuyển điều kiện tự cấp khiên boss thành ví dụ có dấu #. /mi hunt chỉ giới thiệu các bảng thực sự đang chạy. Giữ text-display.enabled: true ở config/display/damage-numbers.yml.
- Nâng cấp: sao lưu rồi thay JAR và khởi động lại. File mới được tạo tự động, các YAML đã tồn tại giữ cấu hình cũ. Đối chiếu danh sách ở cuối config/world-effects.yml với các file cũ để áp dụng mặc định mới. /mi validate và /mi reload sau khi chỉnh. Các công tắc áp dụng cho lần kích hoạt mới. Không đổi quyền. Hướng dẫn trong docs/mob-drops.md, docs/journey.md và docs/elements.md.
- Kiểm tra: 84/84 lượt đạt trên 7 Paper API (1.21, 1.21.1, 1.21.4, 1.21.8, 1.21.11, 26.4, 26.4.1), gồm mặc định tắt, bật lại từng nhóm, đồ rơi, Text Display và kiểm tra YAML đóng gói. SHA-256: 8C6CFC12334F4A7B156711A3B450CE167FC0F99809BE0D4838AFF9D9E8509C67. Chưa thử trên máy chủ Minecraft.

## 2026-12-27 — MyItem 4.3 • Làm mới thẻ vật phẩm mẫu trong Storage

- Đổi bố cục `storage_rpg` dùng chung cho 160 mẫu thuộc 19 nhóm. Tám bộ họa tiết theo `card.accent`: bạc, băng, biển, lửa, cổ vật, mặt trời, rừng và tinh tú. Đặt truyện ngắn dưới danh hiệu; ngắt lại các câu mẫu theo chiều rộng thẻ. Mục Thông Tin hiển thị phẩm chất một lần (ưu tiên Tier thật) và loại trang bị. Cuối thẻ dùng ấn riêng hoặc “Kết Thúc” khi ấn trùng tên phụ.
- `lore/storage.yml`: chỉnh `palette`, `themes`, `reflow-story`, `sections` và `stat-lines`. Dòng chỉ số dùng biểu tượng màu, tên xám và giá trị theo từng loại, phần thưởng Tier màu vàng. Chỉ hiện nhóm có dữ liệu. Các chỉ số thiếu mẫu riêng dùng `lore/stats.yml`.
- Nâng cấp: sao lưu `plugins/MyItem/lore/storage.yml`, dừng Paper, thay `target/MyItem-4.3.jar` và cập nhật `plugins/MyItem/lore/storage.yml` từ `src/main/resources/lore/storage.yml`. Khởi động lại và dùng `/mi validate`, `/mi browse` hoặc `/mi get SWORD FIRE_DRAGON` để xem bản mới. Lần sau chỉnh khung dùng `/mi reload` rồi lấy lại vật phẩm. Giữ nguyên thư mục `items/` của máy chủ. Không cần đổi quyền.
- Kiểm tra: `mvn -o package` và `StorageChecks` đạt trên Paper API 1.21, gồm 160 thẻ, 19 nhóm, 8 mẫu giám định, Tier, nguyên tố và bảo toàn kho có sẵn. Chưa đối chiếu trực tiếp ký tự trang trí và độ rộng dòng trên client Minecraft.

## 2026-12-27 — MyItem 4.3 • 20 ability mới có hiệu ứng particle chuyển màu

Thêm 20 class riêng trong `src/main/java/org/ThienNguyen/feature/ability/builtin/`, đăng ký trong `AbilityManager` và thêm biểu tượng, mô tả, công thức vào menu `/mi ability`. Mỗi ID dưới đây cũng là tên file Java (thêm `.java`). `ParticleAbility` dùng chung phần hẹn giờ, vẽ hạt và đánh dấu sát thương kỹ năng.

**Cách dùng:** Cầm vật phẩm ở tay chính, mở `/mi ability` hoặc dùng `/mi ability <ID> <cấp> <tỉ lệ %>`, ví dụ `/mi ability SAKURA_FAN 3 100`. Quyền `myitem.ability`. Mặc định kích hoạt khi đánh (`attack`). Nếu đổi sang kích hoạt khi bị đánh trong `config/skills/ability-targets.yml`, dùng `defense` cho chiêu 1–14 và `defense_self` cho chiêu 15–20.

**Danh sách:** 10 chiêu đơn mục tiêu, 4 chiêu đánh lan và 6 chiêu hỗ trợ. Trong bảng, n = cấp − 1, giới hạn từ 0 đến 9. Các tỉ lệ sát thương tính theo sức đánh truyền vào ability.

| # | ID | Tên | Hiệu ứng và tác dụng | Công thức |
|---|---|---|---|---|
| 1 | `ECLIPSE_FANG` | Nanh Nhật Thực | Hai lưỡi trăng tím khép lại. Sát thương tăng 50% khi địch còn tối đa 35% máu. | 28% + 7% × n |
| 2 | `COMET_LOOM` | Thiên Tinh Dệt Lưới | Ba sao chổi đan vào nhau rồi lao xuống. Đứng càng xa, đòn đánh càng mạnh. | 22% + 6% × n + 2% mỗi khối (tối đa 12 khối) |
| 3 | `AMBER_HOURGLASS` | Đồng Hồ Hổ Phách | Đồng hồ cát xoay quanh địch. Thưởng khi mục tiêu gần như đứng yên theo chiều ngang. | 24% + 7% × n, thưởng 18% sát thương gốc |
| 4 | `SKY_HARPOON` | Lao Xuyên Không | Mũi lao xanh xuyên lên từ mặt đất. Thưởng khi địch không chạm đất. | 27% + 6% × n, thưởng 22% sát thương gốc |
| 5 | `CINDER_MOTH` | Điệp Hỏa | Bướm lửa vỗ cánh, gây thêm sát thương lên mục tiêu đang cháy. | 25% + 7% × n, thưởng 20% sát thương gốc |
| 6 | `PEARL_TIDE` | Triều Ngọc | Sóng ngọc cuộn quanh địch và siết lại. Thưởng khi địch ở trong nước. | 29% + 6% × n, thưởng 25% sát thương gốc |
| 7 | `IVORY_CHECKMATE` | Chiếu Bí Bạch Ngà | Khung cờ ngà thu hẹp. Địch càng nhiều giáp, đòn đánh càng mạnh. | 24% + 6% × n + 1,2% mỗi điểm giáp (tối đa 20 điểm) |
| 8 | `VIPER_KNOT` | Kết Xà Độc | Nút thắt lục quang siết địch. Thưởng khi mục tiêu đang trúng độc. | 26% + 7% × n, thưởng 25% sát thương gốc |
| 9 | `RUBY_PULSE` | Nhịp Tim Hồng Ngọc | Trái tim đỏ đập hai nhịp. Bạn càng mất nhiều máu, đòn đánh càng mạnh. | 22% + 6% × n + tối đa 32% theo tỉ lệ máu đã mất |
| 10 | `NIGHT_DIAL` | Dạ Thời Kế | Kim đồng hồ tím quay trọn vòng. Thưởng vào ban đêm (13000–22999 tick). | 26% + 6% × n, thưởng 16% sát thương gốc |
| 11 | `SAKURA_FAN` | Phiến Anh Đào | Sáu cánh hoa bung nở. Lan 90% sát thương tới tối đa 6 quái trong 2 khối. | 25% + 5% × n |
| 12 | `THUNDER_COMPASS` | La Bàn Lôi Quang | Bốn tia sét vươn dài. Lan 45% sát thương tới tối đa 6 quái trong 4 khối. | 22% + 5% × n |
| 13 | `MAGMA_CROWN` | Vương Miện Dung Nham | Vương miện lửa giáng xuống. Lan 100% sát thương tới tối đa 6 quái trong 1,5 khối. | 31% + 6% × n |
| 14 | `ORBITAL_HARP` | Đàn Sao Quỹ Đạo | Sáu dây đàn tím rung và tỏa ra. Lan 65% sát thương tới tối đa 6 quái trong 3 khối. | 26% + 5% × n |
| 15 | `ZEPHYR_WINGS` | Cánh Gió Tây | Đôi cánh xanh ngọc mở sau lưng, tăng tốc chạy cho bạn. | Tốc độ I: 40 + 5 × n tick |
| 16 | `JADE_CITADEL` | Thành Ngọc Bích | Sáu tấm khiên lục giác xoay quanh bạn, giảm sát thương nhận vào. | Kháng sát thương I: 25 + 4 × n tick |
| 17 | `SPRING_CHALICE` | Chén Suối Xuân | Ánh xanh vàng xoắn thành chiếc chén, hồi máu dần cho bạn. | Hồi phục I: 60 + 10 × n tick |
| 18 | `PHOENIX_MANTLE` | Áo Choàng Phượng Hoàng | Năm lông đuôi phượng xòe ra sau lưng, dập lửa và bảo vệ bạn khỏi lửa. | Kháng lửa I: 50 + 10 × n tick |
| 19 | `CLOUD_STAIR` | Thang Mây | Thang xoắn bằng mây giúp bạn nhảy cao và tiếp đất nhẹ. | Nhảy cao I: 50 + 5 × n tick; rơi chậm I: 70 + 5 × n tick |
| 20 | `DEW_BELL` | Chuông Sương Mai | Chuông pha lê đung đưa, giải độc và giúp bạn thở dưới nước. | Thở dưới nước I: 80 + 10 × n tick |

**Khi kích hoạt:** 9 khung hình cách nhau 2 tick, tối đa 36 điểm chuyển màu mỗi khung và 10 hạt kết thúc. Chiêu 1–14 bám mục tiêu, đánh một lần ở khung cuối. Chiêu 11–14 chỉ lan sang tối đa 6 quái `Monster` khác trong tầm nhìn người dùng. Chiêu 15–20 hỗ trợ người dùng ngay khung đầu. Dừng hiệu ứng khi người dùng hoặc đối tượng hiển thị chết, mất hiệu lực hoặc đổi thế giới.

**Nâng cấp:** Sao lưu dữ liệu, dừng Paper, thay JAR bằng `target/MyItem-4.3.jar`. Nếu đã có `plugins/MyItem/lore/abilities.yml`, chép 20 mục mới từ `src/main/resources/lore/abilities.yml` vào dưới khóa `abilities:` hiện có để hiện lore tiếng Việt. Khởi động lại rồi chạy `/mi validate`.

**Kiểm tra:** `mvn -o package` thành công. JAR có đủ 20 class, mỗi ID có một đăng ký và một mục menu. Đọc YAML trong JAR, đủ `{level}` và `{chance}` cho cả 20 ID. Tra đúng 20/20 class khi nạp lần đầu và sau `AbilityManager.clearAbilities()` với Paper API 1.21. Chưa thử trực tiếp trên Paper với client Minecraft để xác nhận hình ảnh, sát thương, thời gian miễn sát thương giữa các đòn và tải khi nhiều người cùng kích hoạt.

## 2026-12-27 — MyItem 4.3 • Tùy chỉnh GUI /myitem craft

- Thêm config/menus/craft.yml cho sổ công thức và xác nhận. Chỉnh tiêu đề, hàng, ô, thứ tự ID, nền, nhóm trang trí, các nút, vật liệu, model, tên và lore từng công thức. Hỗ trợ phân trang, quay lại, đếm nguyên liệu có/cần/thiếu và số công thức đủ vật liệu.
- /mi craft và /mi craft <id> dùng chung giao diện mới, quyền myitem.craft. Thay JAR và khởi động lại để tạo file. Nếu đã chỉnh xác nhận chung trong forge.yml, chuyển phần trình bày chế tạo mong muốn sang craft.yml. Công thức thật ở config/items/journey.yml. Hướng dẫn trong docs/journey.md; sau khi sửa dùng /mi validate và /mi reload.
- Kiểm tra: 84/84 lượt kiểm tra đạt trên 7 Paper API (1.21, 1.21.1, 1.21.4, 1.21.8, 1.21.11, 26.4, 26.4.1), gồm thứ tự ID, kế thừa icon, số nguyên liệu, trùng ô và vượt biên. Universal JAR SHA-256: A87154CF1689927538973B63EC3A116B2773D6C5FF94DD32EAEDDFD20A3951E0. Chưa thử GUI trực tiếp trên máy chủ Minecraft.

## 2026-12-27 — MyItem 4.3 • GUI so sánh trang bị cho /myitem compare

- /myitem compare và /mi compare mở giao diện chỉ xem: món cũ/mới, tổng kết tăng giảm, từng chỉ số có chênh lệch, lọc thay đổi và chuyển trang. Chọn mốc bằng tay phụ, giáp tự động, ô 1–9 hoặc nhấn trên hàng thanh nhanh. Giữ quyền myitem.compare.
- Thay JAR, khởi động lại để sinh config/menus/compare.yml. Tùy chỉnh tiêu đề, ô, tên, mô tả, vật liệu, mã model, bộ lọc và màu. Xem docs/journey.md. Sau khi chỉnh dùng /mi validate và /mi reload.
- Kiểm tra: 84/84 lượt kiểm tra đạt trên 7 Paper API (1.21, 1.21.1, 1.21.4, 1.21.8, 1.21.11, 26.4, 26.4.1), gồm chênh lệch, làm tròn, ô trùng, vượt biên và biến hiển thị. Universal JAR SHA-256: 6B8DDC87869D252C68157D42734947F1CF3AFE7CA85645F9735DB324AACB0E03. Chưa thao tác trực tiếp bằng client Minecraft.

## 2026-12-27 — MyItem 4.3 • Tắt phí Vault cho /mi upgrade

- Thêm vault: 0 ở cấp gốc của config/upgrades/settings.yml để miễn tiền mọi cấp, kể cả khi có bảng giá riêng và hệ số Tier. GUI hiển thị phí 0 và lượt cường hóa bỏ qua bước thanh toán. Vẫn cần đá và áp dụng tỉ lệ thành công. vault: 1 hoặc thiếu khóa dùng bảng giá cũ; phí cuối bằng 0 cũng bỏ qua Vault.
- Kiểm tra giá trị 0/1 trong /mi validate. Thêm chú thích YAML và docs/upgrade-menus.md. Thay JAR, đặt vault: 0 rồi khởi động lại. Các lần chỉnh sau dùng /mi reload. Quyền giữ nguyên; chuyển cấp dùng transfer.yml → settings.cost.
- Kiểm tra: 84/84 lượt kiểm tra đạt trên 7 Paper API (1.21, 1.21.1, 1.21.4, 1.21.8, 1.21.11, 26.4, 26.4.1), gồm tắt phí mọi cấp, hệ số Tier, miễn riêng một cấp, cấu hình cũ và đầu vào sai. Universal JAR SHA-256: 5B0C16EAF2701BEB2ECC0E259D86F54BEB9D11C4B1A00BBC7C791697627AF9DC. Chưa thử GUI trên máy chủ thật.

## 2026-12-27 — MyItem 4.3 • Ưu tiên lệnh người chơi trong /mi help

- Sắp xếp lại 75 mục trợ giúp theo mức độ sử dụng dự kiến. Ưu tiên /rpginv, /mi roll, /mi upgrade, /mi socket, /mi forge; tiếp theo là tìm, so sánh và phát triển đồ. Các lệnh chỉnh sửa, quản trị, đồng bộ và xử lý dữ liệu cũ nằm ở các trang sau.
- Lọc theo quyền trước khi chia trang, 5 lệnh/trang. Thay JAR và khởi động lại, không cần chỉnh YAML hay cấp lại quyền.
- Kiểm tra: đối chiếu đủ 75 mục; 84/84 lượt kiểm tra đạt trên 7 Paper API (1.21, 1.21.1, 1.21.4, 1.21.8, 1.21.11, 26.4, 26.4.1). Universal JAR SHA-256: A5EDB7D4196ACCBE41B3352263658B0BA567C26C386146DCE0ACD9C8283D383C. Chưa kiểm tra giao diện trong game.

## 2026-12-27 — MyItem 4.3 • Cú pháp /mi tiers add <tiers>

- Gán phẩm chất bằng /mi tiers add <tiers>, ví dụ /mi tiers add legend. Cú pháp nhập thẳng ID cũ, thiếu ID hoặc dư đối số chỉ báo hướng dẫn. Tab gợi ý thao tác trước, sau add mới gợi ý ID từ lore/tiers.yml theo quyền myitem.tiers.set.
- Cập nhật /mi help, chú thích YAML, docs/tiers.md, docs/storage.md và TEST-028 trong docs/gameplay-checks.md. Thay JAR, khởi động lại và thêm add vào các lệnh gán Tier trong script cũ. Không cần đổi quyền hay dữ liệu vật phẩm.
- Kiểm tra: 84/84 lượt đạt trên 7 Paper API (1.21, 1.21.1, 1.21.4, 1.21.8, 1.21.11, 26.4, 26.4.1), gồm cú pháp, đối số và quyền. Universal JAR SHA-256: C1AB00326FEBEF099B26FEFA81F85D0FD905C2740B34CEFE6E028FFA3B6691F6. Chưa thử trực tiếp với client Minecraft.

## 2026-12-27 — MyItem 4.3 • Khuếch đại chỉ số gốc theo Tier và hiển thị {tiers}

- lore/tiers.yml: thêm amplify-percent cho từng phẩm chất. Mẫu common/uncommon/rare/epic/mythic/legend dùng 0/3/5/10/15/20%. Thưởng tính trên chỉ số dương có sẵn của từng món, cộng bonuses và affix cùng ID. Không tự cấp chỉ số còn thiếu. Giữ riêng dữ liệu gốc để đổi/gỡ Tier. Đồng bộ combat, thuộc tính, trang sức, nguyên tố, khoảng theo đòn, đạn, /mi compare và xem trước cường hóa.
- lore/stats.yml và stat-ranges.damage-line trong config.yml: +{value} +{tiers} tách số gốc và điểm tăng ngay trên cùng dòng; thiếu {tiers} thì gộp tổng. Ẩn cụm thưởng khi không có điểm tăng hoặc chưa giám định. {tier} trong bố cục chỉ là tên; bỏ các dòng thưởng riêng. Bổ sung chú thích tiếng Việt, ví dụ và docs/tiers.md.
- Nâng cấp: thay JAR, khởi động lại. Sao lưu YAML, thêm amplify-percent trong từng Tier (mặc định 0 nếu thiếu), chọn cách hiển thị từng dòng rồi /mi validate, /mi reload và /mi tiers refresh trên đồ cũ. /mi tiers info xem mức tăng; reroll chỉ bốc trong các chỉ số phù hợp. Giữ các quyền hiện tại.
- Kiểm tra: Universal JAR đạt 84/84 lượt chạy (12 bộ trên Paper API 1.21, 1.21.1, 1.21.4, 1.21.8, 1.21.11, 26.4, 26.4.1), gồm dạng tách/gộp, số ẩn, lọc affix, nhiều khoảng độc lập và snapshot đạn. SHA-256: 2E0559B658E435D0656669EBB2F826059CB6D075A6B4433D76A80D617DA1AB1F. Chưa thử gameplay và tooltip trên máy chủ thật.

## 2026-12-27 — MyItem 4.3 • Sửa lỗi combat getCategory trên Paper 1.21.x

- Bỏ lời gọi LivingEntity.getCategory() trong ElementEngine.calculate gây UnsupportedOperationException ở Paper 1.21.8. Tra tag minecraft:undead khi nạp cấu hình, dùng tag sensitive_to_smite nếu registry thiếu tag undead. Chỉ kiểm tra loại mục tiêu khi nguyên tố có undead-bonus và tối đa một lần mỗi lượt tính. Hỗ trợ cả trạng thái tùy chỉnh; khi tắt trạng thái hoặc không có thưởng thì bỏ qua.
- Rà soát toàn bộ src/main, không còn lời gọi getCategory hoặc EntityCategory. Bổ sung kiểm tra quy tắc thưởng và chặn API này ở tools/CheckPaperLinks.java vì chữ ký vẫn tồn tại nhưng ném lỗi khi chạy. Công cụ phát hiện lại lỗi trên bản JAR cũ; JAR mới đạt 12 bộ kiểm tra trên 7 API (1.21, 1.21.1, 1.21.4, 1.21.8, 1.21.11, 26.4, 26.4.1). Chưa trực tiếp đánh Iron Golem và Zombie trên máy chủ thật.
- Thay target/release/MyItem-4.3.jar rồi khởi động lại. Không đổi lệnh, quyền hoặc YAML.

## 2026-12-27 — MyItem 4.3 • Thẻ RPG cho 160 mẫu Storage và giám định theo chồng

- Đổi 160 mẫu trong 19 tệp items/ sang storage_rpg: tên hai tông màu, tiêu đề căn giữa, truyện ngắn, nhóm thông tin có dữ liệu thật, cột số và ấn cuối thẻ. Chỉnh card theo ID, bố cục ở lore/storage.yml; dùng chung lore/stats.yml. So sánh với bản trước: giữ vật liệu, chỉ số, phù phép và nguyên tố. Bảo toàn cấu hình card và lore khi ghi lại Storage.
- /mi roll và /mi roll all giám định chồng tay chính, /mi roll <số lượng> mở một phần. GUI báo số món và ô trống. Mỗi món có lượt bốc riêng. Kiểm tra chủ, nguồn, quyền, số lượng và chỗ trống trước khi ghi cả kết quả. Không đủ ô thì giữ nguyên chồng. max-batch mặc định 36 trong config/items/roll.yml. Phím tắt nếu bật áp dụng cho cả chồng. Giữ quyền myitem.roll.
- Thay JAR và khởi động lại để có lore/storage.yml. Server cũ sao lưu và ghép mẫu từ src/main/resources/items/ hoặc target/storage-rpg-samples.zip; không tự ghi đè kho. Chạy /mi validate, /mi reload. Xem docs/storage.md, docs/roll.md.
- Đã build lại cùng một JAR và chạy 12 bộ kiểm tra trên 7 Paper API (84/84), gồm 160 thẻ, cột chỉ số, giám định từng phần/toàn chồng, thiếu ô và lỗi giữa lượt. Chưa xác minh hiển thị font hoặc thao tác túi thực tế bằng client Minecraft.

## 2026-12-27 — MyItem 4.3 • Icon riêng cho từng loại và mẫu trong kho

- /mi browse và /mi storage browse hiển thị 19 biểu tượng khác nhau theo TYPE, có tên tiếng Việt và số lượng mẫu. Loại tự tạo dùng vật liệu của mẫu đầu tiên theo ID, loại rỗng dùng biểu tượng dự phòng.
- Thêm config/menus/storage-icons.yml: chỉnh material, name, lore và custom-model-data theo loại hoặc theo TYPE/ID. Hỗ trợ {type}, {count} trên trang loại và {lore} trong từng mẫu. Thao tác nhận hoặc sửa vẫn dùng vật phẩm gốc. Hướng dẫn ở docs/storage.md.
- Nâng cấp: thay JAR và khởi động lại để tạo file mới. Sau khi chỉnh dùng /mi validate và /mi reload. Giữ nguyên lệnh và quyền.
- Đối chiếu đủ 19 TYPE với 19 vật liệu khác nhau. Build JAR chung, 12 bộ kiểm tra trên 7 Paper API (84/84 đạt). Chưa mở GUI trực tiếp bằng client Minecraft.

## 2026-12-27 — MyItem 4.3 • Giám định theo số dấu hỏi trong stats

- Bỏ cơ chế tìm dòng lore theo regex, rules và pool giám định. Admin nhập /mi stats damage ??, dùng GUI Stats hoặc đặt damage: '??' trong stats của Template/Storage. Dữ liệu ẩn lưu riêng, chưa tính vào chiến đấu. Cả lúc ẩn và khi mở đều dùng lore/stats.yml với {value} hoặc {value:0}.
- /mi roll chọn giá trị nguyên một lần khi xác nhận: ? = 0–9, ?? = 10–99, ??? = 100–999; hỗ trợ đến 9 dấu, riêng knockback_resistance dùng 1–2 dấu theo %. Giữ hiển thị số 0. Cập nhật Tab, GUI, validate, mẫu Journey, Mystery, Rarity, Storage và tài liệu docs/roll.md. Quyền cũ giữ nguyên.
- Nâng cấp: sao lưu YAML, cập nhật templates/mystery.yml, templates/rarity.yml, templates/journey.yml và items/MYSTERY.yml, đặc biệt mẫu tự giám định. Cấu hình rules cũ bị bỏ qua. Chạy /mi validate và /mi reload. Đồ đã mở vẫn đọc được, đồ chỉ có lore dấu hỏi cần cấp lại hoặc đặt giá trị ẩn bằng lệnh.
- Đã build JAR chung và chạy 12 bộ kiểm tra trên 7 Paper API (84/84 đạt), gồm 9.000 lượt chọn số mỗi phiên bản, hai biên, hiển thị 0, màu, định dạng tùy chỉnh, mẫu Storage/Journey và kiểm tra văn bản lore không tự sinh chỉ số. Chưa thử trực tiếp trên server Paper.

## 2026-12-27 — MyItem 4.3 • Hành trình Lò Rồng • săn quái, chế tạo và nâng Tier

- /mi forge tập hợp săn đồ, giám định, so sánh, phân rã, chế tạo, cường hóa, khảm, tẩy luyện và nâng phẩm chất. /mi hunt hiển thị tiến độ bộ, tỉ lệ cơ bản, bảo hiểm và điều kiện thưởng. /mi compare [offhand|1-9] so món mới với tay phụ, giáp đang mặc hoặc hotbar, có Tier, ngọc và cấp nguyên tố.
- /mi salvage phân rã di vật hợp lệ đã giám định; /mi craft [id] có 8 công thức; /mi ascend nâng Tier bằng nguyên liệu và điều kiện cấp. Xác nhận GUI kiểm tra lại quyền, đồ cầm tay, nguyên liệu và chỗ trống. Dùng ID template, không khớp theo tên hiển thị.
- Thêm 5 mảnh bộ Tro Rồng thuộc ember, nguyên liệu riêng, thưởng theo tiến độ khi hạ Wither và Ender Dragon. Tích hợp MobDrop, có mẫu cho dungeon MythicMobs tùy chọn. Xem docs/journey.md.
- Nâng cấp: thay JAR, khởi động lại, cấp myitem.journey (mặc định OP) cho nhóm chơi; điều chỉnh config/items/journey.yml, config/menus/forge.yml và templates/journey.yml, chạy /mi validate rồi /mi reload. Phí cường hóa, khoan và tẩy dùng cấu hình hiện tại và Vault khi có phí.
- Đã build Universal JAR, chạy 12 bộ kiểm tra trên 7 Paper API (84/84). JourneyChecks kiểm tra bảng thưởng, 5 mẫu giám định, 8 công thức, trừ nhiều stack, ngưỡng Tier và điều kiện boss. Chưa thử trên server đang chạy với client, Vault, MythicMobs hoặc cân bằng tỉ lệ thực tế.

## 2026-12-27 — MyItem 4.3 • GUI giám định, tẩy luyện, an toàn dữ liệu và sát thương khi đổi đồ

- GUI Stats nhận khoảng của 24 chỉ số chiến đấu, hiện hai đầu và trung bình. Preview cường hóa dùng cùng cách tính hai đầu như lúc áp dụng, kể cả trượt, bảo vệ và cấp 0. Bỏ cập nhật cache thừa.
- /mi roll và /mi reforge mở menu xác nhận tại config/menus/roll.yml và reforge.yml. Kiểm tra quyền, chủ, món trên tay, giá và thời hạn tẩy luyện. Hỗ trợ giám định Storage qua allow-storage, giữ dấu hỏi khi chuyển LoreFormat, gán vị trí phù hợp cho chỉ số giám định. Giữ auto-lore khi lưu đè và tách dòng tự sinh.
- Lọc /mi help và Tab theo quyền. /rpginv, myitem.tiers.info và myitem.tiers.list mặc định mở. /rpginv type, untype cần myitem.jewelry.edit. Quyền phẩm chất: myitem.tiers.set, myitem.tiers.reroll, myitem.tiers.admin. myitem.tiers cũ vẫn toàn quyền. Giám định và tẩy luyện dùng myitem.roll, myitem.reforge.
- Tách ô kho trang sức khỏi ô túi khi tính stat và combat. Điều khiển click/Shift-click, chặn kéo thả và các thao tác không hỗ trợ, kiểm tra đúng ô và chủ. Ghi giao dịch SQLite từng ô trước khi chuyển đồ; từ chối dữ liệu lỗi, không quét ghi lại GUI khi đóng. Lưu/xóa SQLite trả kết quả thật; /mi legacy delete ID confirm xác nhận riêng. Kiểm tra cấu hình, dựng trước template và Storage khi reload, làm mới cache sau khi nạp.
- Đổi trang bị: gộp refresh sau 1 tick, xử lý lượt chờ trước combat. Lưu chỉ số, khoảng, nguyên tố và kỹ năng trang bị tại sự kiện bắn cung/nỏ để giảm ảnh hưởng khi đổi vũ khí trước lúc đạn trúng.
- Nâng cấp: sao lưu items/, items.db và jewelry.db, thay JAR rồi khởi động lại. Kiểm tra quyền cũ và loại trang sức vong-tay/day-chuyen nếu bật ô trong túi. Xem docs/gameplay-checks.md.
- JAR chung đạt 11 bộ kiểm tra trên 7 Paper API (77/77), gồm kiểm tra khoảng, snapshot đổi vũ khí, bố cục GUI, phân quyền Tier, ô trang sức và mẫu Storage. Thử thêm SQLite JDBC với hai CSDL tạm: từ chối lưu rỗng/xóa lỗi, rollback, bản ghi hỏng và bảo toàn ô khác. Chưa thử tương tác GUI thật, Vault, đăng xuất, reload tích hợp hoặc bắn cung trên máy chủ Paper đang chạy.

## 2026-12-27 — MyItem 4.3 • Rà soát trải nghiệm người chơi và các luồng cập nhật

- Đối chiếu mã và cấu hình các cập nhật từ định dạng YAML, giám định, khoảng chỉ số, Tier, MobDrop và cache đến lệnh, Storage, JAR chung và 160 mẫu. Đợt này là kiểm tra, chưa sửa mã, quyền hay cấu hình; không cần nâng cấp JAR.
- Ưu tiên cao: /rpginv dùng chung quyền mở kho và đổi loại; myitem.tiers cho xem lẫn sửa; chỉ số trang sức có thể phụ thuộc nhầm ô túi thường; Storage MYSTERY không có template_id khi bật templates-only. Kiểm tra thêm luồng đổi trang bị trước lúc đạn trúng.
- Cần cải thiện: GUI Stats chưa nhận min-max, xem trước cường hóa hiển thị trung bình, mẫu lore common không có {lore}, /mi help không lọc quyền, khác biệt giữa lệnh SQLite một ID và Storage TYPE ID, auto-lore khi lưu đè và reload lỗi giữa chừng.
- Chạy lại 11 bộ kiểm tra trên cùng JAR phát hành với 7 Paper API (1.21, 1.21.1, 1.21.4, 1.21.8, 1.21.11, 26.4, 26.4.1): 77/77 lượt đạt. Đây là kiểm tra ngoài server. Chưa đo TPS/MSPT hoặc thử tương tác GUI, tài khoản không OP, giao dịch Vault, tích hợp MythicMobs và dữ liệu thực trên Paper.

## 2026-12-27 — MyItem 4.3 • 160 mẫu Storage trong 19 nhóm

- Thêm 19 tệp YAML có hướng dẫn tiếng Việt trong src/main/resources/items/: 68 vũ khí, 8 khiên, 32 món giáp, 24 trang sức, 8 dụng cụ, 8 di vật giám định và 12 nguyên liệu. Có kiếm theo sáu phẩm chất, trang bị bộ Hỏa Long, nguyên tố và phù phép. Danh mục kèm lệnh: docs/storage-samples.md.
- Hỗ trợ auto-lore: true khi nạp mẫu Storage để dùng chung định dạng chỉ số, nguyên tố và phẩm chất. lore-format được ưu tiên. Thử /mi browse, /mi get SWORD FIRE_DRAGON hoặc /mi get MYSTERY ANCIENT_EDGE rồi /mi roll. Dùng quyền Storage và giám định hiện có.
- Nâng cấp: thay JAR và khởi động lại. storage.install-samples mặc định true. Khi cài lần đầu, chỉ chép tệp loại còn thiếu, không ghi đè kho đã có (kể cả khác hoa thường). items/.samples-v1 đánh dấu đã cài; mẫu đã xóa không tự quay lại. Có thể chép thủ công ID cần dùng vào loại đã có rồi /mi storage reload.
- Build JAR chung, chạy 11 bộ kiểm tra trên 7 Paper API từ 1.21 đến 26.4.1. Đã kiểm tra 160 mẫu trong JAR, tên chỉ số lưu, nguyên tố, dòng thưởng kiếm, ô trang sức, giám định, cài lần đầu, bảo toàn loại tùy chỉnh và không cài lại mẫu đã xóa. Chưa thử GUI, vật phẩm thực tế hoặc cân bằng chiến đấu trên server.

## 2026-12-27 — MyItem 4.3 • Giám định dùng chung định dạng chỉ số

- /mi roll và roll-on-create lấy mẫu theo ID tại lore/stats.yml cho cả dòng cố định và pool nếu bỏ format hoặc đặt format: '{stats}'. Dùng chung cách render của /mi stats cho màu hex, căn lề, %, khoảng và kháng bật lùi. Khi tạo lại lore, đọc mẫu hiện tại và giữ giá trị đã giám định.
- config/items/roll.yml: mẫu damage bật match-stat-lore để nhận thêm dòng ⚔ Sát Thương +?? theo định dạng đang dùng. Regex Sát thương: ?? và ????? vẫn hoạt động. Hướng dẫn: docs/roll.md.
- Không đổi lệnh hay quyền. Với cấu hình cũ, xóa format riêng ở quy tắc và pool hoặc thay bằng '{stats}' rồi /mi validate và /mi reload. Các mẫu riêng và dòng đã lưu theo định dạng cũ vẫn được hỗ trợ.
- Đã build một JAR và chạy 11 bộ kiểm tra trên 7 Paper API từ 1.21 đến 26.4.1. RollChecks kiểm tra định dạng mặc định, nhóm bắt, ghi đè pool, đổi mẫu, ký tự đặc biệt, % và ánh xạ ID. Chưa thử trên máy chủ thật.

## 2026-12-27 — MyItem 4.3 • Một JAR cho Paper 1.21.x và 26.4

- Thống nhất build Maven: dùng mvn clean package trên JDK 21, API tối thiểu 1.21, bytecode Java 21. Bỏ profile paper26; ProGuard chuyển sang profile obfuscate tùy chọn. Bản cài đặt chung: MyItem-4.3.jar.
- Sửa 6 tham chiếu nhị phân không tương thích khi Sound, Attribute và Biome đổi từ enum sang interface. Dùng Keyed cho khóa thuộc tính/biome, so sánh qua Objects.equals, lấy danh sách âm thanh từ hằng số của API đang chạy và lưu kết quả tra cứu. Cập nhật kiểm tra đóng gói, thêm tools/CheckPaperLinks.java và hướng dẫn docs/paper-compatibility.md.
- Cài đặt: dừng server, đưa JAR MyItem cũ ra khỏi plugins/, chép duy nhất MyItem-4.3.jar rồi khởi động lại. Paper 1.21.x dùng Java 21, Paper 26.4.x dùng Java 25. Không đổi lệnh, quyền hoặc cấu hình gameplay.
- Kiểm tra cùng một JAR trên API 1.21, 1.21.1, 1.21.4, 1.21.8, 1.21.11, 26.4 và 26.4.1: 11 bộ kiểm tra mỗi bản đều đạt, đối chiếu 12.053 tham chiếu mỗi bản không phát hiện lỗi. Chưa xác minh trên máy chủ đang chạy, mọi bản vá 1.21.x hoặc phiên bản cụ thể của các plugin tích hợp.

## 2026-12-27 — MyItem 4.3 • Kho vật phẩm TYPE ID và nhóm lệnh /mi

- Dùng Storage trong items/<TYPE>.yml làm kho cho /mi create, save, get, give, browse, list, edit và delete theo TYPE ID. Tự tạo tệp khi lưu mẫu mới; thêm confirm khi ghi đè hoặc xóa. /mi edit TYPE ID lấy bản sao vào tay trống và mở GUI; lưu lại bằng /mi save TYPE ID confirm. GUI kho có nhấp trái nhận, phải sửa. Nạp kho bằng /mi storage reload hoặc /mi reload storage.
- /mi name, lore, model, material, attribute, flag, unbreakable và các nhóm owner, skill, particle, effect, upgrade dùng lại trình xử lý cũ. Bổ sung trợ giúp và gợi ý Tab. myitem.storage quản trị kho, myitem.give cấp đồ, sửa mẫu cần thêm myitem.edit. Giữ quyền của lệnh gốc.
- Cache danh sách TYPE/ID, đọc không phân biệt hoa thường. Tách mẫu trùng ID khác TYPE. Kiểm tra tên và YAML, ghi tệp tạm trước khi thay thế. Lưu số lượng và dữ liệu riêng Paper bằng native-data khi cần. MobDrop dùng storage: TYPE/ID, tiến hóa nhận TYPE/ID.
- Nâng cấp: sao lưu items/ và items.db, thay JAR và khởi động lại. /mi storage import TYPE ID chép từng mẫu SQLite sang YAML, cần myitem.storage + myitem.load hoặc admin. Giữ /mi save ID, /mi load ID [player], /mi delete ID của SQLite. Xem docs/storage.md và config.yml.
- Build Paper 1.21 và 26.4, biên dịch API 26.4.1. CommandSyntaxChecks và StorageChecks kiểm tra định tuyến, tệp mẫu, lỗi YAML, tên trùng và giữ tệp cũ khi ghi lỗi; các bộ kiểm tra hồi quy đạt. Chưa thử GUI, cấp vật phẩm, nhập SQLite hoặc khôi phục ItemStack đặc biệt trên server thực tế.

## 2026-12-27 — MyItem 4.3 • Tối ưu làm mới trang bị, hiệu ứng và trạng thái nguyên tố

- Quét tĩnh 503 tệp src, trong đó có 403 tệp Java chính. Tập trung vào công việc lặp theo trang bị, theo người chơi và theo tick; không chỉnh hệ thống particle.
- CombatCacheListener: dùng lại dữ liệu ItemMeta/PDC trong mỗi lượt tính thay vì gọi getter đọc meta riêng cho 30 chỉ số trang bị và 28 chỉ số trang sức. Dùng chung tập khóa cho khoảng, nguyên tố tấn công/phòng thủ và danh sách socket cho ngọc. Đối chiếu khóa lưu và trường kết quả với mã trước tối ưu.
- StatsListener: dùng bộ nhớ đệm slot, layout trang sức và giá trị ngọc, tránh tháo/gắn lại attribute giống hệt. Kiểm tra điều kiện MMOCore/Fabled từ dữ liệu đã đọc và bỏ truy vấn cấp khi không yêu cầu. Giảm cấp phát cho bộ đồ và hiệu ứng định kỳ; giới hạn cache hiệu ứng ở 256 chuỗi thông dụng.
- Gộp lịch xóa cache nội tại khi bấm kho nhiều lần trong cùng tick, bỏ lần cập nhật chỉ số thừa khi đồ hết hạn. Vòng lặp nguyên tố dùng lại danh sách tạm, chỉ xử lý trạng thái đến hạn gây sát thương/hết hiệu lực, chỉ lấy tọa độ cho loại phụ thuộc di chuyển.
- Không thay lệnh, quyền hay cấu hình. Thay JAR đúng bản rồi khởi động lại. Build và kiểm tra Paper 1.21, 26.4; biên dịch thêm với API 26.4.1. RefreshChecks đạt 10.000 lượt đọc lặp mỗi bản và kiểm tra đổi cấu hình/loại cache. RollChecks, RangeChecks, TierChecks, DropChecks, AuditChecks, RoadmapChecks, PlusChecks, ElementChecks đạt.
- Chưa đo TPS, MSPT, GC trên server thật. Cần so sánh bằng spark cùng số người, trang bị, quái và thời lượng. Việc lưu trang sức SQLite đồng bộ vẫn là điểm cần đo thêm nếu thao tác kho gây khựng.

## 2026-12-27 — MyItem 4.3 • MobDrop: bảng thưởng, bảo hiểm và tự nhặt

- Viết lại config/combat/mob-drops.yml theo từng bảng, kèm chú thích tiếng Việt và ví dụ. Mẫu mới bật zombie_hunt: 5% nhận 1–3 thỏi sắt, mỗi cấp Looting tay chính cộng 1 điểm %. Ba mẫu săn đồ hiếm, boss và ALL mặc định tắt. Hướng dẫn và cách thử: docs/mob-drops.md.
- Hỗ trợ quái Vanilla, MythicMobs và ALL từng nhóm; lọc theo người hạ, cấp kinh nghiệm, thế giới, tag, quyền, máu tối đa. Tỉ lệ theo máu và Looting, chọn nhiều phần thưởng theo trọng số không lặp mục. Có bảo hiểm, thời gian chờ riêng từng người và bảng, thông báo, giới hạn số lượng. Nguồn material, id từ /mi save, storage, template và tùy chọn tier-pool.
- Lập chỉ mục khi nạp YAML. Nạp trước tối đa 512 ID SQLite được tham chiếu, cập nhật cache khi lưu, xóa và reload. Bỏ quét vật phẩm gần xác quái và tác vụ trễ từng lần hạ. Đồ bị lọc và phần dư khi đầy túi ở lại trong danh sách rơi. Bỏ qua người chơi chết và sự kiện đã hủy.
- Nâng cấp: thay JAR đúng bản và khởi động lại. Giữ được danh sách Vanilla/MythicMobs cũ; sao lưu rồi ghép tables nếu cần, tránh khai báo trùng thưởng. /mi validate kiểm tra bảng bật, nguồn YAML và cảnh báo ID chưa lưu; /mi reload sau khi chỉnh. Không thêm lệnh hay quyền bắt buộc. permission trong từng bảng là điều kiện tùy chọn.
- Đã build, kiểm tra JAR Paper 1.21 và 26.4; biên dịch thêm với API 26.4.1. DropChecks chạy 20.000 lượt chọn mỗi bản, kiểm tra trọng số, số lượng, điều kiện, bảo hiểm, giới hạn tỉ lệ, nguồn, bảng cũ và dữ liệu sai. RollChecks, RangeChecks, TierChecks, AuditChecks, RoadmapChecks, PlusChecks và ElementChecks đạt. Chưa đo TPS hay thử túi đầy, MythicMobs và lưu tiến độ trực tiếp trên server.

## 2026-12-27 — MyItem 4.3 • Phẩm chất trang bị và dòng thưởng

- Nâng cấp lore/tiers.yml với sáu phẩm chất, cộng chỉ số cố định và bốc các dòng thưởng riêng theo trọng số. Thưởng được cộng vào cache chiến đấu của trang bị và trang sức trước hệ số %, kết hợp được với damage theo khoảng. Dòng ngẫu nhiên lưu trên vật phẩm, không bốc lại theo từng đòn. Hỗ trợ lore thường, tooltip và {tier} nhiều dòng.
- /mi tiers <id|list|info|random|refresh|reroll|none> dùng myitem.tiers hoặc myitem.admin. Có gợi ý lệnh, ghi lịch sử khi thay đổi, làm mới cache và kiểm tra cấu hình. Template nhận tier hoặc tier-pool; thêm templates/rarity.yml với blade và relic. Giám định /mi roll độc lập với dòng thưởng.
- Thêm trần cường hóa theo phẩm chất, thưởng điểm % trước bảo hiểm, hệ số phí cường hóa và tẩy luyện. Kiểm tra trần khi gán phẩm chất và chuyển cấp trước khi thu phí. Giá và tỉ lệ trong menu dùng chính sách phẩm chất.
- Nâng cấp: thay JAR, sao lưu và ghép cấu hình mẫu lore/tiers.yml, giữ các ID đang sử dụng. File cũ chỉ có display-name vẫn dùng được ở chế độ hiển thị. Chạy /mi validate, /mi reload và /mi tiers refresh trên món cũ để cập nhật. Xem docs/tiers.md.
- Đã build và kiểm tra tài nguyên cho Paper 1.21 và 26.4, biên dịch với API 26.4.1. TierChecks đạt 10.000 lượt tạo mẫu mỗi bản, kiểm tra danh sách cho phép, trọng số, lưu/đọc dòng, slot, cộng dồn với khoảng, chính sách giá/cấp, lore và tương thích cũ. RollChecks, RangeChecks, AuditChecks, RoadmapChecks, PlusChecks và ElementChecks đều đạt. Chưa thử combat, menu và giao dịch Vault trên server đang chạy.

## 2026-12-27 — MyItem 4.3 • Khoảng chỉ số theo từng đòn

- /myitem stats damage 50-55 (hoặc /mi stats damage 50-55 [slot]) hiển thị Sát thương: 50->55. Có 24 chỉ số chiến đấu nhận min-max, bao gồm khoảng thập phân đến 4 chữ số. Đặt lại bằng một số để bỏ khoảng. Quyền myitem.stats như cũ.
- Chọn đều cả hai đầu, độc lập cho từng trang bị hợp lệ. Cache dùng trung bình cho thông tin tĩnh, khi tính đòn thay phần trung bình bằng giá trị vừa chọn. Hệ số phần trăm áp dụng đúng một lần; cộng sát thương gốc, xử lý chí mạng, giáp, khiên và hiển thị trên cùng kết quả. Cường hóa điều chỉnh cả hai đầu. Đã xử lý chuyển đổi lore thường, lore giám định, định dạng và tooltip; hỗ trợ cả tên cũ Accuracy trong lore/stats.yml.
- Nâng cấp: thay JAR và khởi động lại. Muốn tùy chỉnh, chép mục stat-ranges ở cuối config.yml mẫu vào cấu hình đang dùng. format: '{min}->{max}' chỉnh dấu nối, damage-line chỉnh dòng sát thương. /mi reload rồi tạo lại dòng chỉ số trên đồ cũ. Hướng dẫn và danh sách ID: docs/stat-ranges.md.
- Đã build Paper 1.21, 26.4 và biên dịch với API 26.4.1. RangeChecks chạy 20.000 lượt mỗi bản, kiểm tra biên, số lẻ, cộng dồn, hệ số, xóa cache và khớp lore. RollChecks, AuditChecks, RoadmapChecks, PlusChecks và ElementChecks đều đạt. Chưa kiểm tra đòn đánh và hiển thị trực tiếp trên server.

## 2026-12-27 — MyItem 4.3 • Giám định chỉ số ẩn theo lore

- Thêm /mi roll cho món duy nhất ở tay chính. Quyền myitem.roll mặc định dành cho OP; myitem.admin cũng dùng được. Có thể bật Shift + chuột phải vào không khí hoặc đặt roll-on-create: true trong template để tự giám định khi tạo.
- config/items/roll.yml cho phép so khớp regex sau khi bỏ màu, lấy nhóm bắt, chỉnh định dạng, khoảng min/max, số lẻ và trọng số. Mẫu Sát thương: ?? chỉ roll damage (30–60); ????? chọn cả loại và giá trị từ danh sách cho phép. Chỉ số được ghi vào dữ liệu trang bị và hiển thị lại trên lore. Mỗi món chỉ giám định một lần; bỏ qua chỉ số đã có trong pool, hủy cả lượt nếu các dòng xung đột hoặc vượt giới hạn.
- Tích hợp kiểm tra cấu hình, tải lại, lịch sử, cập nhật lore và tooltip. Thêm hướng dẫn docs/roll.md và mẫu templates/mystery.yml: /mi template mystery blade để thử lệnh, /mi template mystery ring để thử tự động.
- Nâng cấp: thay JAR đúng phiên bản rồi khởi động lại. Nếu thiếu mẫu, chép templates/mystery.yml từ resources. Xem config/items/roll.yml, cấp myitem.roll nếu cần, chạy /mi validate rồi /mi reload sau khi sửa. Nên bật templates-only nếu người chơi được tự sửa lore.
- Kiểm tra: build Paper 1.21 và 26.4, kiểm tra tài nguyên đóng gói, chạy RollChecks với 1.000 lượt có seed mỗi phiên bản cùng AuditChecks, RoadmapChecks, PlusChecks và ElementChecks; biên dịch thêm với API 26.4.1. Chưa thử tương tác, hiển thị và lưu vật phẩm trên server đang chạy.

## 2026-12-27 — MyItem 4.3 • Định dạng YAML và hướng dẫn trong cấu hình

- Chuyển các nhóm khóa và danh sách viết gộp thành từng dòng thụt lề trong src/main/resources, gồm cả các ví dụ đang chú thích. Bổ sung hướng dẫn tiếng Việt cho 88 tệp, đơn vị thời gian, cách tính tỉ lệ, vị trí ô, ví dụ lệnh, liên kết giữa các nhóm tính năng. Giữ danh sách trống ở dạng [] để không biến thành null.
- config.yml có mục tra nhanh theo nhu cầu và cách tắt tính năng ít dùng. elements/buildup.yml giải thích từng giá trị mặc định và cách ghi đè riêng cho hệ Băng. Sửa hướng dẫn sai về lệnh cấp đá và cách tính bảo hiểm.
- Tách ba mẫu nội tại có khóa trùng trong passives/examples/example.yml. Mẫu thorn_counter giữ tên file cũ; hai mẫu còn lại ở 11_heavy_strike_combo.yml và 12_execute_then_celebrate.yml cùng thư mục. Mỗi tệp một ID, không tự kích hoạt trên máy chủ.
- Kiểm tra với SnakeYAML 2.2: đối chiếu 6.157 nút dữ liệu, dùng ba khối gốc làm ba mẫu độc lập. Kiểu, giá trị, thứ tự và mã script khớp. Đã build và chạy AuditChecks, RoadmapChecks, PlusChecks, ElementChecks cho Paper 1.21 và 26.4; kiểm tra biên dịch 26.4.1. Chưa thử trên server đang chạy.
- Không đổi lệnh, quyền hay thông số gameplay. Máy chủ đã dùng bản cũ cần sao lưu và đối chiếu tệp mẫu với cấu hình đang dùng để nhận chú thích; thay JAR không tự ghi đè YAML đã có.

## 2026-12-27 — MyItem 4.3 • Tách bản Paper 26.4 và Paper 1.21

- Thêm profile Maven `paper26` dùng Paper API `26.4.build.71-alpha` với JDK 25, đóng gói riêng tại `target/paper26/MyItem-4.3-paper26.jar`. Build mặc định giữ API 1.21 và JDK 21. Maven thay api-version theo profile, chỉ lọc plugin.yml; không thay placeholder YAML gameplay. Loại Bukkit 1.13 bắc cầu từ VaultAPI để trình biên dịch chỉ dùng API Paper đã chọn.
- Thay lớp truy cập thuộc tính trực tiếp GENERIC_* bằng PaperAttributes đọc registry; dùng chung cho chiến đấu, chỉ số, kỹ năng, passive, tích hợp, /attribute và dữ liệu kho. PaperNames chuyển tên CHAIN/IRON_CHAIN và âm thanh sói, dùng khi đọc YAML, menu và hiệu ứng. Giới hạn máu sói triệu hồi theo giá trị tối đa thực tế. Điều chỉnh kiểm tra tài nguyên theo JAR của từng profile.
- Cách nâng cấp và ma trận kiểm tra: [docs/paper-compatibility.md](docs/paper-compatibility.md). Chỉ đặt một bản MyItem trong plugins. Bản Paper 26 không dùng ProGuard 7.4.2 vì thư viện Java 25 không tương thích với phiên bản ProGuard này. Không có thay đổi lệnh hoặc quyền. Bản sao nguồn: Documents/MyItem-paper-backup-20261227-141659.
- Đã build Maven với Paper 1.21 và Paper 26.4, chạy riêng AuditChecks, RoadmapChecks, PlusChecks, ElementChecks trên hai classpath, kiểm tra tài nguyên 86 YAML. Biên dịch thêm với API 26.4.1 build 91 beta. Chưa khởi động máy chủ Paper thật hoặc kiểm tra tích hợp plugin bên ngoài trên máy chủ.

## 2026-12-27 — Rà soát lệnh và đề xuất gameplay

- Đối chiếu `plugin.yml`, `MyItemRouter`, `CommandHelp`, `MyItemTabCompleter` và các handler: 11 lệnh chính, 45 lệnh con `/mi`. Không thấy lệnh Web/AI cũ còn đăng ký. `/mi sync update` cập nhật vật phẩm theo mã Station, khác với trình cập nhật plugin đã gỡ.
- Đề xuất, chưa triển khai: lọc trợ giúp theo quyền, gom lệnh cấp đồ và các cặp thêm/gỡ, giữ tên cũ làm bí danh, ưu tiên so sánh trang bị và thử sát thương. Cần phân biệt kho YAML, cơ sở dữ liệu và mẫu tạo đồ khi đổi cú pháp.
- Chỉ rà soát tĩnh và ghi nhật ký; không có log sử dụng thực tế để kết luận tần suất. Không đổi mã Java, cấu hình, quyền hay JAR; không cần nâng cấp máy chủ.

## 2026-12-27 — MyItem 4.3 • Rà soát và vá logic nguyên tố

- Đòn thường của mob, kể cả projectile có nguồn sống, dùng attack-elements trong profile khi được cấu hình. Giữ mob không cấu hình ở hành vi thường. Cập nhật xử lý nguồn của DoT, vùng, truyền hệ và API LivingEntity, giữ các chữ ký Player. Chỉ gọi giao diện, thông báo, PAPI và trigger sở hữu bởi người chơi đúng đối tượng.
- Thêm công tắc tùy chọn features.{shields,reactions,statuses,buildup,mob-attacks,visuals} ở elements/settings.yml. Giảm tra cứu khi không dùng hệ, khiên và trạng thái; cache ngắn hạn lần dò khiên không khớp, dọn theo vòng đời. Tách hệ số kháng mục tiêu khỏi hao khiên và tính lại phần tràn/hiển thị; sửa phản sát thương kích hoạt lại, sát thương 0 bị nâng lên mức tối thiểu, reset di chuyển khi làm mới chảy máu, tích lũy 0 và thời điểm hồi khiên sau khi nhàn rỗi.
- Kiểm tra yêu cầu trang bị trước khi cộng kháng/cộng hưởng; giới hạn cộng cấp, sửa đọc ID và alias, từ chối vòng alias. Tách nguồn cấp nguyên tố của ngọc mới để tháo không còn cộng vĩnh viễn. Giữ nguyên dữ liệu gốc của đồ khảm từ bản cũ chưa có dấu nguồn; cần kiểm tra thủ công. Không áp hồi chiêu cho infusion bị từ chối. /mi reload và /rpginv reload báo lỗi khi nạp cấu hình thất bại, giữ cache module cũ.
- Không đổi quyền. Sao lưu dữ liệu và thay một JAR khi dừng server. Xem [docs/elements.md](docs/elements.md) để bật mob tùy chọn, cấu hình nhẹ và kiểm thử. Backup: Documents/MyItem-element-audit-20261227-140514.
- Kiểm tra: Maven đóng gói thường và ProGuard thành công; chạy riêng AuditChecks (29 kiểm tra biên), RoadmapChecks, PlusChecks và ElementChecks. 86 YAML, git diff --check đạt trên các đường dẫn đã kiểm tra. Chưa chạy Paper/MythicMobs thực, chưa đo TPS/MSPT.

## 2026-12-27 — MyItem 4.3 • Hoàn thiện các nhóm tính năng nguyên tố trong lộ trình 4.4–4.7

- Thêm khiên YAML theo tag, loại mob hoặc MythicMobs, hệ số khắc chế, sát thương tràn, hồi khiên và suy yếu khi vỡ. Hai mẫu fire_shield và ice_guard. Tính hao cho đòn chính và ghi nhận khi sự kiện không bị hủy. Tiến độ dùng bar.mode, mặc định sendmess.
- Thêm elements/environment.yml: điều kiện thế giới, dimension, thời tiết, thời điểm, biome, ngập nước, lộ thiên và gần lava; nhân sát thương và tích lũy theo từng hệ. Cache ngắn hạn theo vị trí, giới hạn vùng kiểm tra lava.
- Thêm /elements, /elements codex, /mi elements, /mi codex (myitem.elements, mặc định mọi người), /mi shield (myitem.shield) và /mi elementdebug (myitem.elementdebug, hai quyền quản trị mặc định OP). Cấu hình menu đọc, bách khoa và trace giới hạn thời gian ở elements/gui.yml. Cập nhật help, tab, /mi validate.
- Thêm 10 trigger nguyên tố, lọc condition.event-id trong YAML và Passive Editor; action ELEMENT_SHIELD, APPLY_ELEMENT, ELEMENT_STATUS, ADD_BUILDUP. API công khai org.ThienNguyen.API.ElementAPI cho snapshot, danh sách hệ/khiên, truyền hệ, aura, trạng thái và tích lũy. Mẫu trong passives/examples/10_ice_guard.yml của JAR.
- Nâng cấp: thay một JAR khi server đã dừng, khởi động lại Paper, kiểm tra /mi validate. Nếu đã có thư mục elements/shields, chủ động chép mẫu muốn dùng. Xem [docs/elements.md](docs/elements.md). Bản sao nguồn: Documents/MyItem-roadmap-20261227-135537.
- Kiểm tra: Maven build thường và ProGuard đạt; chạy riêng RoadmapChecks, PlusChecks, ElementChecks. Đối chiếu 86 YAML, 45 lệnh con, quy tắc khiên/môi trường, menu, bộ lọc Passive, API và hồi quy. Chưa kiểm thử gameplay trên Paper, tích hợp MythicMobs thực hay đo hiệu năng máy chủ.

## 2026-12-27 — MyItem 4.3 • Khắc chế, cộng hưởng, truyền hệ và công thức

- Thêm elements/profiles/: mẫu cho Zombie, Blaze, Drowned, Iron Golem, Wither, boss MythicMobs/tag và trang bị. Hỗ trợ kháng, điểm yếu, miễn hệ, miễn trạng thái/phản ứng và ngưỡng tích lũy riêng. damage-taken dương là nhận thêm, resistance dương là kháng.
- Thêm elements/resonances/ với các mốc Hỏa 10/25/50/75/100 và cộng hưởng nhiều hệ. Hỗ trợ chỉ số, passive, sát thương lan và truyền trạng thái. Tính lại khi làm mới cache trang bị, gồm trang sức và ngọc.
- Thêm elements/infusions.yml, chuyển một phần vật lý sang hệ được chọn theo ưu tiên, giới hạn tổng, cộng dồn và thời gian. Nguồn từ template, ngọc, trang sức, skill, consumable, passive ELEMENT_INFUSION. Có mẫu passives/fire_deity.yml và templates/dragon.yml.
- Thêm elements/types/dragon_soul.yml làm mẫu tạo hệ riêng bằng YAML, tích hợp menu, lệnh, lore, template, hiển thị, kháng, chí mạng và phản ứng. Cập nhật /mi validate. Không cần cấp quyền mới.
- Tiến độ tích lũy và phản ứng dùng elements/settings.yml → bar.mode: sendmess mặc định, bossbar, actionbar hoặc none. BossBar hết hạn tự dọn, cấu hình cũ thiếu mode vẫn dùng chat.
- Thêm elements/formulas.yml: công thức damage, resistance, critical, mastery, reaction, buildup, duration, armor, magic-defense. Hỗ trợ PlaceholderAPI của người đánh và mục tiêu, số có màu, %, dấu phân tách, fallback. Biên dịch trước, dùng đường tính trực tiếp cho công thức mặc định, cache LRU có TTL theo UUID và token, giới hạn cache biểu thức passive và dọn khi thoát/reload. Không cache kết quả cuối mỗi đòn.
- Nâng cấp: sao lưu, thay JAR khi tắt server và khởi động lại. Đọc [docs/elements.md](docs/elements.md), bổ sung bar.mode nếu muốn đổi kênh, chạy /mi validate rồi /mi reload. Bản sao lưu nguồn: Documents/MyItem-element-plus-20261227-134428.
- Kiểm tra: Maven đóng gói JAR thường và ProGuard thành công. Chạy riêng PlusChecks và ElementChecks, đọc 81 YAML, kiểm tra công thức, cache, profile, cộng hưởng, truyền hệ, chế độ hiển thị và hồi quy. 10.000 lần đọc cùng khóa trong TTL chỉ gọi hàm giả lập render 1 lần. Chưa đo TPS/MSPT, chưa thử gameplay hoặc expansion PAPI/MythicMobs thực trên Paper.

## 2026-12-27 — MyItem 4.3 • Phản ứng, trạng thái, tích lũy và tinh thông nguyên tố

- Thêm engine ở `feature/element/engine/` với 11 phản ứng hai chiều, 12 hệ có trạng thái/tích lũy và 15 trạng thái gồm cả đóng băng, phá giáp và cháy mạnh. Thêm vòng xử lý trạng thái, vùng sát thương, giới hạn lan, miễn nhiễm khống chế, thanh tích lũy và dọn dữ liệu khi thoát/chết/unload/reload. Phản ứng chỉ xét aura từ đòn trước, không kích hoạt từ sát thương phụ của engine.
- Sửa phòng thủ cùng hệ trước đây luôn tính cấp 0. Tích hợp 12 stat trong ảnh với /mi stats, menu, lore, trang bị, trang sức, ngọc, combo, template và API. Áp dụng giảm hồi máu, giảm cấp buff MyItem, khóa kích hoạt skill/ability và tinh thông trên phần thưởng phản ứng.
- Thêm `elements/{settings,statuses,buildup,reactions,stats}.yml`, hỗ trợ cấu hình cặp/chiều/ưu tiên, thời gian theo tick, PvP/PvE/boss, alias, ngưỡng, công thức tinh thông và tên hiển thị. Mở rộng /mi validate. Mẫu mới `templates/elemental.yml`: tide, frost, ward. Không thêm quyền, dùng quyền lệnh hiện có.
- Cài đặt: sao lưu dữ liệu, thay JAR khi máy chủ dừng, khởi động Paper để sinh tệp mới. Chạy /mi validate rồi /mi reload sau khi chỉnh. Xem [hướng dẫn và kịch bản thử](docs/elements.md).
- Đã build Maven thường/ProGuard và chạy kiểm tra độc lập: YAML, tài nguyên JAR, phản ứng thuận/ngược, cooldown, hết hạn, tích lũy/miễn nhiễm, công thức, cache và tham chiếu sai. Chưa thử gameplay trên Paper. Bản sao lưu trước khi sửa: Documents/MyItem-elements-20261227-133714.

## 2026-12-27 — MyItem 4.3 • Mở rộng hệ thống vật phẩm

**Trạng thái:** Maven build thành công cả bản thường và ProGuard. Chưa kiểm thử trực tiếp trên máy chủ Paper.

### Kiểm tra và sửa lỗi cuối đợt

- Sửa lỗi `/mi validate` nhận nhầm ID nút `buttons.lore` là danh sách mô tả. Tệp mặc định hợp lệ; nếu nhập sai kiểu mô tả của nút, lỗi sẽ chỉ đúng `buttons.lore.lore`.
- Đối chiếu 41 lệnh con và 40 quyền riêng (help công khai). Đã đọc 61 tệp YAML, đối chiếu tài nguyên trong cả hai JAR, kiểm tra tỉ lệ bảo hiểm, 1.000 lượt roll, biên thập phân, khoảng ngược, trang có slot trùng, cấu hình mẫu và các trường hợp YAML sai. Bộ kiểm tra riêng chạy ngoài Maven; Maven chưa có test tự động tích hợp.
- Quy ước bảo trì: ghi từng đợt thay đổi vào `update.md` ở gốc dự án, mục mới ở đầu và giữ lịch sử. Đã ghi quy ước trong `AGENTS.md`.

### Lệnh, giao diện và phân quyền

- Thêm 7 lệnh con, nâng tổng số từ 34 lên 41: `edit`, `template`, `set`, `reforge`, `socket`, `history`, `validate`. Cập nhật `/mi help` và gợi ý tham số.
- `/mi edit` mở trình chỉnh vật phẩm trên tay. Các nút dẫn tới chỉnh chỉ số, ability, hiệu ứng, nguyên tố, skill, tên, lore, passive, bộ trang bị, ngọc, cường hóa và lịch sử. Có thể gắn/gỡ skill hoặc passive bằng chuột trái/phải, nhập qua chat và hủy bằng `cancel`.
- `/mi socket` cho chọn thao tác khoan, khảm, tháo ngọc hoặc xóa lỗ trống, sau đó chọn dụng cụ trong túi. Dùng chung logic với thao tác kéo thả. Kiểm tra lại vật phẩm và dụng cụ trước khi áp dụng, kiểm tra tiền khoan, trả ngọc sau khi gỡ thành công và thả phần dư nếu túi đầy. Bổ sung mẫu `ruby1`, `remover_basic`, `socket_remover_basic`.
- Thêm `config/menus/editor.yml`, `socket.yml` và `pages.yml`. Các trang Stats, Ability, Effect, Element, Storage và chọn dụng cụ hỗ trợ chỉnh tiêu đề, hàng, vị trí nội dung, nút điều hướng, nền và ghi đè icon theo ID. Menu dùng `InventoryHolder`, hiển thị bản sao, chặn lấy đồ trang trí và kiểm tra vật phẩm đang cầm khi tương tác/nhập chat. Đóng menu và hủy chờ nhập khi reload.
- Chuyển kiểm tra quyền từ lệnh gốc `/mi` sang từng lệnh con và lọc TabComplete theo quyền. `/mi help` mở cho mọi người. `myitem.admin` dùng tất cả lệnh con; mặc định OP. `/mi trans` dùng `myitem.transfer`; các lệnh con khác dùng `myitem.<tên-lệnh>`. `myitem.edit` chỉ mở menu, từng nút kiểm tra quyền tương ứng. `myitem.editor-all` là nhóm quyền dành cho nhân viên chỉnh đồ.

### Mẫu, tẩy luyện, bộ và lịch sử

- `/mi template <type> <id> [player]` tạo vật phẩm mới từ `templates/<type>.yml`. Có mẫu `ember` cho sword, armor, bow, accessory. Hỗ trợ material, tên, lore, model, phù phép, unbreakable, loại trang sức, chỉ số, skill, ability, passive và bộ trang bị. Mỗi lần tạo roll độc lập theo `random-stats` với `min`, `max`, `decimals` (0–4).
- `/mi reforge` báo giá, `/mi reforge confirm` xác nhận trong 30 giây với đúng vật phẩm và giá đã xem. Chỉ roll lại phần ngẫu nhiên theo mẫu, có tính hệ số cường hóa. Mặc định 500 trong `config/items/reforge.yml`, có thể đặt `reforge-cost` riêng. Phí dương cần Vault và Economy.
- `/mi set <id|none>` gắn/gỡ bộ. `config/items/sets.yml` định nghĩa mốc 1–6 món trên giáp và hai tay. Mốc cộng dồn; cùng hiệu ứng chọn cấp mạnh nhất. Kiểm tra mỗi giây, hiệu ứng hết sau tối đa 2,5 giây khi tháo. Combo cũ hoạt động riêng.
- `/mi history` đọc nhật ký PDC của món đang cầm: thời gian, người thao tác, chỉnh sửa, cường hóa, chuyển hóa, tẩy luyện và ngọc. `config.yml` → `history-limit` mặc định 20 dòng, tối đa 100, đặt 0 để tắt ghi. Bản sao vật phẩm có thể mang cùng lịch sử.

### Cường hóa và kiểm tra YAML

- Nút cường hóa hiển thị chỉ số trước/sau, chênh lệch, giá, tỉ lệ và kết quả khi trượt có/không dùng bùa. Dùng chung công thức làm tròn với xử lý nâng cấp. Chỉnh `button.show-preview` trong `config/upgrades/upgrade-menu.yml` và `preview` trong `config/upgrades/settings.yml`.
- Thêm `pity` trên từng trang bị: mặc định tăng 3 điểm phần trăm mỗi lần trượt, tối đa cộng 30 điểm. Sau 10 lần trượt, lần kế tiếp chắc chắn thành công. Bùa vẫn tính lần trượt; giao dịch bị từ chối không tăng đếm; thành công xóa đếm. `guarantee-after: 0` tắt mốc đảm bảo.
- `/mi validate` đọc `.yml` và `.yaml` trên đĩa, báo tên file, đường dẫn khóa hoặc lỗi cú pháp. Kiểm tra thêm bố cục menu, vật liệu, giá, tỉ lệ, khoảng roll và một số tham chiếu của mẫu/bộ. Không thực thi script. Không tự ghi đè YAML.

### Cập nhật máy chủ

1. Sao lưu thư mục dữ liệu MyItem. Thay JAR khi máy chủ đã dừng rồi khởi động lại Paper. Đối chiếu các file YAML đã tồn tại với bản mẫu vì chúng không tự bị ghi đè.
2. Cấp quyền theo vai trò. Kiểm tra `/mi validate`, sửa lỗi nếu có rồi `/mi reload`. Thử `/mi template sword ember`, `/mi edit`, `/mi reforge`, `/mi socket`, `/mi upgrade` và `/mi history` trên máy chủ thử nghiệm.
3. Hướng dẫn: [Tính năng vật phẩm](docs/myitem-features.md) · [Cường hóa và chuyển hóa](docs/upgrade-menus.md). Bản sao nguồn trước đợt này: `Documents/MyItem-features-20261227-132755`.

## 2026-12-27 — Rà soát command và GUI nâng cấp

- Rà soát 10 lệnh chính, 34 lệnh con. Sửa tra cứu kho theo loại + ID, xử lý túi đầy, kiểm tra giá trị số, ID, trigger, thời hạn, vật liệu, quyền và hướng dẫn lệnh. Đồng bộ TabComplete với dữ liệu đã đăng ký.
- Tách `config/upgrades/upgrade-menu.yml` và `transfer-menu.yml`: tiêu đề, kích thước, slot, trang trí, model, lore, trạng thái và âm thanh. Phân biệt từ chối giao dịch với nâng cấp thất bại, kiểm tra kết quả thanh toán, giữ tên gốc khi hạ cấp, hoàn trả đồ khi đóng/reload.
- Kiểm tra ở đợt này: Maven đóng gói thành công, 26 kiểm tra menu/ngôn ngữ/JAR đạt. Chưa chạy trên Paper.

## 2026-12-27 — Tổ chức lại Java

- Gom mã theo 25 nhóm tính năng ban đầu dưới `feature/`. Tách `core`, `command`, `ui`, `integration`. Giữ `Main` và `API.StatBoostAPI`. Chuyển xử lý 34 lệnh con từ `MyItemCommand` sang `MyItemRouter` và handler theo tính năng. Tách SQL trang sức, công thức phòng thủ, các ability có sẵn; cập nhật ProGuard.
- Đã biên dịch, kiểm tra đường dẫn package, đối chiếu lệnh và thử 7 trường hợp công thức phòng thủ. Xem [kiến trúc Java](docs/java-architecture.md). Tích hợp dùng tên class nội bộ cũ cần đổi import.

## 2026-12-27 — Tổ chức lại YAML

- Chia tài nguyên thành `config/`, `languages/`, `lore/`, `passives/`, `scripts/`. Tách trang sức và chữ sát thương khỏi `config.yml`, chuyển kho `ManagerItem` sang `items`. Thêm `ConfigMigration` để chuyển file cũ, giữ file đích khi xung đột và sao lưu cấu hình trước khi tách.
- Kiểm tra ở đợt này: đọc 50 YAML, đối chiếu 32 đường dẫn, thử chuyển đổi, chạy lại và xử lý file trùng tên trên bản sao.

## 2026-12-27 — Dọn Web và AI

- Gỡ module AI, Gemini, EULA, Web API, đồng bộ chỉ số ra ngoài, tải cập nhật và các lệnh `ai`, `getai`, `editor`, `connect`, `update`, `version`. Bỏ dependency `org.json` và POM phát sinh. Chuyển trình chỉnh passive HTML ra bản sao lưu.
- Tách quản lý cấu hình, đăng ký lệnh/listener, lệnh trang sức và trợ giúp khỏi `Main`. Khai báo lệnh `passiveeditor` trong `plugin.yml`. Kiểm tra JAR thường và ProGuard sau build.
