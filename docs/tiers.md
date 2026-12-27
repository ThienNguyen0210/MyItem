# Phẩm chất trang bị

Quyền xem: myitem.tiers.info và myitem.tiers.list. Đặt/gỡ: myitem.tiers.set. Tạo lại dòng thưởng miễn phí: myitem.tiers.reroll. Quyền myitem.tiers cũ và myitem.tiers.admin đều có toàn quyền.

Cầm đúng một món ở tay chính. Cú pháp: `/mi tiers add <tiers>`. Dùng /mi tiers list để xem ID, /mi tiers add epic để gán và /mi tiers info để kiểm tra. Quyền myitem.tiers cho phép trực tiếp đổi phẩm chất và tạo lại dòng ngẫu nhiên, dành cho quản trị viên. Để phát đồ cho người chơi, dùng /mi template rarity blade <tên>.

## Cách tính và cách đọc lore

Mỗi món tự tính phần tăng từ chỉ số gốc dương hiện có. Phần tăng = gốc × amplify-percent / 100 + điểm bonuses cùng ID + affix cùng ID đã bốc. Không cộng thêm lên ngọc, buff, hệ số pct_*, yêu cầu sử dụng, độ bền hay kháng bật lùi. Các hệ số chung được áp dụng sau. Gỡ Tier trả về chỉ số gốc hiện tại, kể cả sau khi cường hóa hoặc tẩy luyện.

Ví dụ EPIC mẫu có amplify-percent: 10 và bonuses.damage: 4. Kiếm có damage: 100 nhận 10 + 4 = 14 điểm. Trong lore/stats.yml, chọn **một** trong hai dòng:

~~~yaml
# Hiện số gốc và phần tăng: Sát thương: +100 +14
damage: '&fSát thương: &a+{value} &6+{tiers}'
# Hoặc gộp tổng: Sát thương: +114
# damage: '&fSát thương: &a+{value}'
~~~

- {value:0} và {value:24} cũng dùng được. Không có thưởng thì cụm +{tiers} hoặc (+{tiers}%) tự ẩn. {tier} trong lore/format.yml chỉ hiện tên phẩm chất.
- Với 50-55, mỗi đòn bốc số gốc rồi tính thưởng trên đúng số đó. Trong config.yml, stat-ranges.damage-line có {tiers} sẽ hiện 50->55 +9->9.5; bỏ cụm thưởng sẽ hiện 59->64.5. /mi compare dùng giá trị trung bình gốc của khoảng.
- /mi template rarity relic có hai chỉ số ẩn. Chỉ sau /mi roll, các số dương đã mở mới được khuếch đại. /mi reforge đổi random-stats, giữ affix. /mi tiers refresh giữ các affix đã lưu; /mi tiers reroll bốc lại tối đa affix-count chỉ số có sẵn trong pool, kể cả chỉ số đang ẩn. /mi tiers none gỡ phẩm chất.
- /mi template rarity blade chọn rare, epic, mythic, legend theo trọng số 14:6:2:1. /mi tiers random chọn trên toàn bộ danh sách. Trọng số 0 tắt chọn ngẫu nhiên.
- Giới hạn nâng là mức nhỏ hơn giữa trần chung và trần phẩm chất. Đổi sang phẩm chất có trần thấp hơn cấp hiện tại hoặc chuyển cấp quá trần bị từ chối. Thưởng thành công tính theo điểm phần trăm sau đá và trước bảo hiểm. Ví dụ epic: 40% thành 42%, phí gốc 500 thành 550.

## Tùy chỉnh

Trong lore/tiers.yml, thêm một mục dưới tiers. Dùng ID thuộc 24 chỉ số trong docs/stat-ranges.md hoặc ID chỉ số nguyên tố. ID trong pool phải có định nghĩa ở affixes, không trùng bonuses. Ví dụ:

~~~yaml
  hunter:
    display-name: '&a[Thợ săn]'
    weight: 3
    amplify-percent: 10
    bonuses:
      damage: 3
    affix-count: 1
    pool:
      - critical_chance
      - lifesteal
    upgrade:
      max-level: 10
      chance-bonus: 2
      cost-multiplier: 1.1
    reforge-multiplier: 1.2
~~~

Trong template, dùng tier: hunter hoặc danh sách tier-pool như templates/rarity.yml, không dùng cả hai. Muốn chỉ nhân theo phần trăm, bỏ bonuses, affix-count và pool.

## Máy chủ nâng cấp từ bản cũ

Sao lưu lore/tiers.yml, lore/stats.yml và config.yml. Giữ ID cũ và thêm amplify-percent vào từng Tier muốn khuếch đại (0–10000; thiếu là 0%). Các mục lines.bonus và lines.affix cũ không còn tạo dòng riêng. Thưởng cho chỉ số không có trên món không còn hiệu lực. Mẫu cũ thiếu {tiers} sẽ tự gộp tổng. Chỉ có display-name thì phẩm chất vẫn chỉ hiển thị tên. Chạy /mi validate rồi /mi reload. Dùng /mi tiers refresh trên từng món cũ để cập nhật lore và khởi tạo dòng thưởng nếu món chưa từng có dữ liệu dòng thưởng. Khi đổi khoảng hoặc trọng số, giá trị đã bốc vẫn giữ nguyên. Nếu xóa ID khỏi pool hoặc giảm số dòng, các dòng không còn hợp lệ sẽ ngừng cộng; dùng reroll nếu muốn chọn lại theo cấu hình mới.
