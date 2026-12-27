# MobDrop — thiết lập và thử trong game

**Mặc định:** Không thay đổi đồ rơi, tự nhặt hoặc phát thưởng. Để thử bảng Zombie, đặt settings.enabled: true và tables.zombie_hunt.enabled: true trong config/combat/mob-drops.yml rồi /mi validate và /mi reload. Bật thêm settings.auto-inventory để tự nhặt thưởng và settings.auto-all-drops nếu muốn tự nhặt cả đồ gốc.

Mở config/combat/mob-drops.yml. Tất cả bảng mẫu đều tắt. Bảng mythic: ALL còn cần settings.apply-global-mythic-drops: true. Trên server cũ, sao lưu trước khi ghép mục tables vào file đang dùng. Không sao chép thêm một mục settings nếu file đã có. Các danh sách Vanilla và MythicMobs cũ vẫn được xét riêng. Tránh giữ cả hai quy tắc nếu chỉ muốn một lần xét thưởng.

## Ví dụ: boss luôn thả một món

Thêm mục dưới đây vào tables, ngang hàng zombie_hunt. Với ID MythicMobs, thay vanilla bằng mythic và dùng tên nội bộ. Vanilla và MythicMobs là hai nhóm riêng.

~~~yaml
  boss_reward:
    vanilla:
      - WITHER
    require-player: true
    chance: 100
    cooldown-seconds: 120
    rolls: 1
    rewards:
      - material: DIAMOND
        amount:
          min: 2
          max: 4
        weight: 9
      - template: mystery/blade
        amount: 1
        weight: 1
        message: '&6{player} nhận kiếm từ {mob}!'
~~~

Khi đủ điều kiện, 90% nhận kim cương và 10% nhận kiếm. Muốn chắc chắn có kim cương và có thêm 10% cơ hội nhận kiếm, dùng hai bảng tự xét chance riêng. Nhiều mục trong cùng một bảng được bốc theo trọng số, không chọn lại cùng mục trong một lượt. Tăng rolls lên 2 ở ví dụ này sẽ nhận cả hai.

## Thứ tự xử lý

1. Xét bảng riêng của loại quái, sau đó đến ALL của đúng nhóm. Đặt apply-global-mythic-drops: true để bật ALL của MythicMobs. Không xử lý người chơi chết.
2. Kiểm tra người hạ, thế giới, toàn bộ tag, quyền, cấp kinh nghiệm, máu tối đa và thời gian chờ. Hạ quái khi chưa đủ điều kiện không tăng bộ đếm bảo hiểm.
3. Cộng điểm phần trăm: chance + floor(máu tối đa / per-health) × bonus-chance + cấp Looting tay chính × looting-bonus, giới hạn 0–100. guarantee-on: 30 bảo đảm bảng trúng chậm nhất vào lượt hợp lệ thứ 30, không bảo đảm một món cụ thể trong bảng.
4. Bốc các mục, chọn số lượng, áp dụng trần max-items-per-kill. Mỗi bản template được tạo riêng. Có thể đặt tier-pool trên từng mục. Khi trao được ít nhất một phần thưởng, đặt lại bảo hiểm và bắt đầu hồi chiêu theo người chơi và ID bảng. Dữ liệu này lưu trên người chơi.
5. Nếu tự nhặt, phần không đủ chỗ được trả lại danh sách rơi của quái. auto-all-drops chỉ xét vật phẩm có sẵn trong sự kiện. Các món bị lọc vẫn rơi trên đất. Đồ do plugin khác tạo trực tiếp trong thế giới không bị quét.

## Kiểm tra sau khi cài

- Dùng /mi validate, xem cả cảnh báo thiếu ID /mi save. Chạy /mi reload sau khi sửa. Các ví dụ enabled: false chỉ được kiểm tra khi bật.
- Thử chance: 100 với túi trống, túi đầy và túi chỉ còn một ô đang chứa 63 thỏi sắt. Đếm tổng vật phẩm trong túi và dưới đất.
- Để thử bảo hiểm, đặt chance: 0, looting-bonus: 0 và guarantee-on: 3, không dùng health-scaling. Hạ ba quái hợp lệ. Thử lại với hai người chơi để kiểm tra tiến độ riêng.
- Dùng /mi save <id> cho nguồn id, hoặc tạo items/<type>.yml cho storage: type/id. Template dùng templates/<type>.yml. Không cần MythicMobs để chạy bảng vanilla.
