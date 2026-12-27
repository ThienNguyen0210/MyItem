# Giám định theo số chữ số

Cầm một món chưa có damage. Dùng `/mi stats damage ??` với quyền myitem.stats, sau đó `/mi roll` với quyền myitem.roll để xem khoảng và xác nhận. GUI Stats cũng nhận dấu hỏi. Mỗi món chỉ giám định một lần; xem trước và hủy không sinh kết quả. Người chơi nhận đồ ẩn từ kho hoặc template chỉ cần quyền giám định.

## Giám định cả chồng

- Dùng /mi roll với tay trống rồi kéo một chồng có chỉ số ẩn vào ô trống hoặc Shift + nhấp. Cầm sẵn chồng hợp lệ sẽ tự đặt vào ô nếu auto-hand: true trong config/menus/roll.yml. Nhấc ra để đổi chồng. Chỉ ô held nhận vật phẩm; đóng hoặc hủy để lấy lại đồ chưa mở.
- /mi roll hoặc /mi roll all xử lý tối đa 64 món. /mi roll 3 chỉ xử lý 3 và trả phần còn lại trước. Mỗi món bốc riêng và có lịch sử riêng, kết quả có thể trùng. Shift + chuột phải nếu bật sẽ xử lý trực tiếp chồng tay chính.
- Mỗi kết quả dùng một ô, bỏ qua ô trang sức. Ví dụ mở 64 món với 36 ô trống sau khi đặt đồ: nhận ngay 36, còn 28 đã giám định lưu cùng dữ liệu người chơi. Cất đồ, dùng /mi roll claim để nhận tiếp. Không bốc lại khi nhận. Nhận hết trước khi mở lượt mới. Nếu hủy khi túi đầy, nhận lại đồ chưa mở bằng chính lệnh này.
- config/items/roll.yml: max-batch mặc định 64; tệp cũ có 36 tự dùng 64. Nếu chủ ý giới hạn 36, đặt batch-limit: 36. Quyền myitem.roll. Sau khi chỉnh dùng /mi validate và /mi reload.

## Đặt mẫu hiển thị ở lore/stats.yml

~~~yaml
damage: '&fDamage: &e{value}'
critical_chance: '&fChí mạng: &e{value}%'
~~~

Có thể dùng {value:0} hoặc vị trí căn lề khác như các dòng chỉ số thường. Với thiết lập trên, Damage: ?? có thể thành Damage: 43, còn Chí mạng: ?% có thể thành Chí mạng: 0%. Kết quả 0 được hiển thị và vẫn tính là đã giám định.

## Đặt dấu hỏi trong stats của Template hoặc Storage

~~~yaml
BLADE:
  material: DIAMOND_SWORD
  name: '&6Kiếm ẩn'
  lore:
    - '&7Kỷ vật của người thợ rèn.'
  stats:
    damage: '??'
    critical_chance: '?'
    health: '???'
~~~

- Đặt chuỗi trong dấu nháy. ? chọn số nguyên từ 0 đến 9, ?? từ 10 đến 99, ??? từ 100 đến 999. Hỗ trợ tới 9 dấu. Riêng knockback_resistance dùng 1 hoặc 2 dấu theo đơn vị % hiển thị, lưu theo hệ số 0–1.
- Không dùng cho class_require, level_require và durability. Không khai báo đồng thời cùng ID trong random-stats (chỉ số tẩy luyện) và stats ẩn. Chỉ số ẩn chưa cộng sức mạnh trước khi mở. Muốn dao động mỗi đòn, dùng /mi stats damage 50-55 thay cho giám định.
- Nếu dùng bố cục lore-format, hiển thị nhóm {stats} hoặc từng dòng như {stats:damage}. Với template có roll-on-create: true, món được mở chỉ số ngay khi tạo. Lệnh /mi roll mở config/menus/roll.yml; phím tắt Shift + chuột phải nếu được bật trong config/items/roll.yml vẫn giám định ngay.
- Ví dụ: /mi template mystery blade, /mi get MYSTERY ANCIENT_EDGE hoặc /mi template journey blade. Khi templates-only: true, mẫu Storage cần allow-storage: true.

## Nâng cấp từ bản đọc lore cũ

Sao lưu cấu hình máy chủ. Mục rules trong config/items/roll.yml cũ không còn được dùng. Xóa những dòng mô tả đánh dấu cũ và khai báo giá trị trong stats như trên. Dòng chỉ chứa dấu hỏi không còn chọn ngẫu nhiên loại chỉ số; phải chỉ rõ ID. Dấu hỏi do người chơi gõ vào lore thông thường chỉ là văn bản.

Nếu dùng các mẫu phát kèm, đối chiếu templates/mystery.yml, templates/rarity.yml, templates/journey.yml và items/MYSTERY.yml với bản mới trong JAR. Đặc biệt, ring có roll-on-create cần có ít nhất một chỉ số ẩn. Kiểm tra lại config/menus/roll.yml và config/items/roll.yml nếu muốn nhận chú thích mới. Chạy /mi validate rồi /mi reload. Vật phẩm cũ chưa giám định chỉ có dấu hỏi viết tay cần cấp lại từ mẫu mới hoặc thêm chỉ số ẩn bằng /mi stats trên từng món và xóa dòng mô tả thừa. Đồ đã giám định giữ dữ liệu cũ.
