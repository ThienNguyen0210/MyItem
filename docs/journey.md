# Hành trình Lò Rồng

**Bật nguồn đồ khi cần:** Bản mẫu tắt thưởng săn quái. Trong config/combat/mob-drops.yml đặt settings.enabled: true. Trong config/items/journey.yml đặt enabled: true dưới từng bảng hunts muốn dùng (lost_cache, dungeon_core, wither_trial, dragon_trial). Chạy /mi validate và /mi reload. /mi hunt chỉ liệt kê bảng đang hoạt động.

Nếu nâng cấp từ mẫu cũ, hãy đối chiếu templates/journey.yml và thay các dòng ẩn viết tay bằng giá trị '?' hoặc '??' trong stats. Xem [hướng dẫn giám định](roll.md).

## Chơi từ đầu

1. Mở /mi forge và bấm la bàn hoặc dùng /mi hunt. Hạ Zombie, Skeleton hoặc Husk: mỗi lượt có 12% cơ hội nhận một trong năm món, cộng 1 điểm phần trăm mỗi cấp Looting. Chậm nhất lượt hợp lệ thứ 8 trúng bảng; không bảo đảm trúng đúng món còn thiếu.
2. Cầm một món rồi /mi roll. Sau khi xác nhận, xem /mi compare: giáp đối chiếu với ô đang mặc, vũ khí đối chiếu tay phụ. /mi compare 2 dùng ô hotbar thứ hai làm mốc. Cột trái là món cũ, cột phải là món đang cầm. Số liệu là tổng thuộc tính trên từng món (kể cả Tier, ngọc và cấp nguyên tố, khoảng lấy trung bình); không phải DPS sau giáp hoặc tổng buff của nhân vật.
3. Cầm món dư và /mi salvage. Chỉ chấp nhận các di vật đã giám định trong pieces hoặc Storage MYSTERY có dấu nguồn. Tháo ngọc trước. Xác nhận sẽ phá hủy món, gồm cấp nâng và lỗ trống. Nhận 2 mảnh ở Common, cộng 1 mỗi bậc kế tiếp. Nguyên liệu có ID template riêng, không dùng tên hiển thị để tính tiền.
4. /mi craft mở 8 công thức: kiếm 4 mảnh, mũ 4, áo 6, quần 5, ủng 3; đá nâng cấp 1, khoan 2, Ruby 3. Trang bị mới cần giám định. /mi craft blade đi thẳng đến xác nhận. Không mất nguyên liệu khi thiếu đồ hoặc không có chỗ cho thành phẩm.
5. /mi upgrade dùng đá, /mi socket khoan và khảm, /mi reforge thay dòng random-stats gốc của template. Cần Vault và plugin kinh tế khi các thao tác này có phí. Khảm và tẩy luyện là tùy chọn.
6. /mi ascend nâng một bậc với xác suất 100%, thay thưởng Tier và giữ dòng gốc, ngọc, cấp cường hóa. Mốc mặc định: Uncommon 2 mảnh; Rare 4; Epic cần +1, 6 mảnh và 1 tinh hạch; Mythic cần +2, 8 mảnh, 2 tinh hạch và 1 tâm hỏa; Legend cần +3, 12 mảnh, 3 tinh hạch và 2 tâm hỏa.
7. Blaze và Wither Skeleton rơi tinh hạch (20%, bảo hiểm lượt thứ 5). Khi người hạ Wither đang dùng ít nhất 3 món Rare trở lên, nhận thêm tâm hỏa. Khi hạ Ender Dragon với đủ 5 món Epic trở lên, nhận huy hiệu. Bốn món giáp phải đang mặc đúng vị trí và kiếm phải ở tay chính lúc boss chết. Đây là yêu cầu cho thưởng thêm, không chặn người khác đánh boss hay nhận đồ gốc.

## Cài đặt

- Thay JAR, khởi động lại và cấp myitem.journey cho nhóm tham gia. Ví dụ LuckPerms: /lp group default permission set myitem.journey true. Mặc định OP. Quyền nhóm gồm forge, hunt, compare, salvage, craft, ascend, roll, upgrade, socket, reforge; không có lệnh cấp vật phẩm hay chỉnh Tier. Quyền myitem.hunt cần để nhận phần thưởng hành trình.
- config/items/journey.yml: điều kiện, giá, vật phẩm và bảng thưởng; config/menus/forge.yml: các nút và xác nhận; templates/journey.yml: mẫu trang bị và nguyên liệu. Cần bật MobDrop, giám định và giữ bộ ember, bảng Tier cùng các ID công cụ tương ứng. Để tắt hành trình, đặt enabled: false trong journey.yml. Sửa xong chạy /mi validate và /mi reload.
- Ví dụ dungeon_elite mặc định tắt, chỉ dùng khi đã cấu hình MythicMobs, ID quái và thế giới đúng. Không tự tạo bản đồ dungeon hay triệu hồi boss. Giới hạn số món mỗi lần hạ theo config/combat/mob-drops.yml vẫn áp dụng.
- Thử nhanh với admin: /mi template journey blade, /mi template journey scrap, /mi template journey core. Hãy thử túi đầy, thiếu nguyên liệu, đổi món trước khi xác nhận và kiểm tra tiến độ sau khi tháo một món giáp.

## Bảng so sánh trang bị

Cầm một món đã giám định ở tay chính, dùng /myitem compare hoặc /mi compare. Rê chuột lên hai món để đọc lore gốc, lên sách giữa để xem tổng kết và lên từng biểu tượng để xem chênh lệch. Xanh là tăng, đỏ là giảm, xám là bằng nhau. Dùng phễu để lọc và mũi tên để chuyển trang.

Chọn món cũ bằng /mi compare offhand, /mi compare 2 hoặc nhấn một bản xem trước trên hàng cuối. Nút giáp tự chọn lại giáp cùng loại đang mặc hoặc tay phụ. Nếu ô mốc trống, giao diện vẫn cho chọn từ thanh nhanh. Không cần di chuyển vật phẩm.

Chỉnh config/menus/compare.yml rồi /mi validate và /mi reload. Các ô phải khác nhau; stats.slots quyết định số chỉ số mỗi trang. Ví dụ đổi stats.up.name thành '&a▲ {label}: {before} → {after} ({delta})' và đặt tên Việt trong stats.labels. Dùng {stat} để lấy dòng có giá trị mới từ lore/stats.yml. Quyền: myitem.compare.

## Tùy chỉnh /myitem craft

Mở config/menus/craft.yml để chỉnh cả sổ công thức (book) và xác nhận (confirm). Hàng đánh số từ trên xuống, ô đầu tiên là 0. Chọn thứ tự ID trong entries rồi đặt các vị trí tương ứng trong book.slots. Khi hết ô, phần còn lại sang trang mới. ID mới trong config/items/journey.yml → recipes tự xếp sau và dùng recipe nếu chưa có icon riêng.

Ví dụ ghép vào mục entries để đổi biểu tượng kiếm và dòng xác nhận:

~~~yaml
entries:
  blade:
    material: NETHERITE_SWORD
    custom-model-data: 101
    name: '&6⚔ {name}'
    lore:
      - '{ingredients}'
      - '{status}'
    result:
      name: '&eNhận 1 × {name}'
~~~

Thành phẩm và chi phí vẫn lấy từ config/items/journey.yml. Các biểu tượng là bản xem trước. Dùng /mi validate và /mi reload. Thử /mi craft blade, quay lại đúng trang, hủy, xác nhận khi thiếu nguyên liệu và xác nhận khi đủ nguyên liệu. Quyền: myitem.craft.
