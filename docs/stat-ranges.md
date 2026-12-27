# Chỉ số theo khoảng

Cầm một món rồi chạy /myitem stats damage 50-55 (hoặc /mi stats damage 50-55 mainhand). Lore mặc định là **Sát thương: 50->55**. Mỗi đòn đánh thường nhận thêm một giá trị từ 50 đến 55, gồm cả hai đầu. /mi stats damage 52 đặt lại thành một số cố định. /mi stats damage 10% đặt phần trăm riêng.

## Cấu hình hiển thị

Trong config.yml, đổi format và giữ cả hai biến. Có thể đặt damage-line: '' để dùng mẫu damage trong lore/stats.yml. Với đồ dùng định dạng giám định riêng, phần số vẫn dùng format bên dưới. Sau /mi reload, định dạng mới có hiệu lực khi dòng lore được tạo lại.

~~~yaml
stat-ranges:
  format: '{min} ~ {max}'
  damage-line: '&fSát thương: &e{value}'
~~~

## Cách tính

- 50-55 chọn đều trong sáu số nguyên. 1.5-2.5 chọn theo bước 0.1. Hai đầu không âm, tối đa 1 tỷ, tối đa 4 chữ số sau dấu chấm. Không thêm % vào sau khoảng. Với critical_chance 5-10, đơn vị vốn đã là điểm phần trăm.
- Từng món hợp lệ được chọn riêng khi xử lý đòn đánh. Ví dụ kiếm 50-55, trang sức +10 và bonus damage 20%: nếu kiếm ra 53, phần cộng là (53 + 10) × 1.2 = 75.6. Đòn gốc 7 thành 82.6 trước các hệ số PvE/PvP, chí mạng và phòng thủ nếu không có hiệu ứng khác. Các loại sát thương vẫn theo quy tắc riêng, ví dụ bow_damage chỉ cộng cho đạn bắn.
- Cache và các nơi đọc chỉ số tĩnh dùng trung bình (52.5). Cường hóa điều chỉnh cả hai đầu theo cùng tỉ lệ. /mi roll là giám định một lần, khác với khoảng đổi theo đòn.

## ID nhận min-max

damage, bow_damage, true_damage, magic_damage, death_damage, pve_damage, pvp_damage, all_damage, critical_chance, critical_damage, penetration, armor_pen, accuracy, lifesteal, deep_wound, armor, magic_defense, damage_reduction, pve_defense, pvp_defense, all_defense, block_rate, dodge_rate, thorns.
