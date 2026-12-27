# MyItem 5.0 — Trailer tiếng Việt

Video đồ họa minh họa dựa trên myitem.png, các thay đổi trong phiên làm việc, update.md và tài liệu trong docs/. Dùng các mốc chương trong MP4 để tua tới tính năng cần xem.

- **00:00 · MyItem 5.0** — Từ mảnh di vật đến vũ khí huyền thoại.  BẢN CẬP NHẬT TOÀN DIỆN
- **00:07 · 160 vật phẩm mẫu** — 19 nhóm, mỗi nhóm một biểu tượng.  /mi browse
- **00:15 · Huyết Nguyệt** — Tám kiểu thẻ RPG. Lore chỉ hiện những nhóm có dữ liệu.  /mi get SWORD BLOOD_MOON
- **00:22 · Tạo dấu ấn riêng** — Sửa tên, lore, vật liệu và model. Lưu món đồ theo loại và ID.  /mi edit
- **00:30 · Một mẫu, nhiều kết quả** — Template bốc chỉ số khi tạo. Storage lưu bản sao theo TYPE và ID.  /mi template sword ember
- **00:37 · Mỗi đòn một con số** — 24 chỉ số hỗ trợ khoảng. Mỗi đòn bốc lại trong giới hạn đã đặt.  /mi stats damage 50-55
- **00:45 · Giải mã dấu hỏi** — Số dấu hỏi cho biết số chữ số. Kết quả chỉ được bốc khi xác nhận.  /mi stats damage ??
- **00:52 · 64 món một lượt** — Kéo cả chồng vào ô hoặc Shift + nhấp. Mỗi món có kết quả riêng.  /mi roll all
- **01:00 · Túi đầy? Nhận sau.** — Ví dụ: 36 món vào túi, 28 món chờ nhận. Chỉ số đã bốc được giữ lại.  /mi roll claim
- **01:07 · Sức mạnh của Tier** — EPIC tăng 10% và cộng 4 điểm. Kiếm có 100 sát thương sẽ đạt 114.  /mi tiers add epic
- **01:15 · Thưởng ngay trên chỉ số** — Dùng {tiers} để tách phần tăng. Bỏ biến này để hiển thị tổng.  lore/stats.yml
- **01:22 · Giữ hay bốc lại?** — Refresh giữ affix. Reroll chọn lại thưởng. Tẩy luyện đổi chỉ số ngẫu nhiên gốc.  /mi tiers reroll
- **01:30 · Đặt hai món cạnh nhau** — So với giáp đang mặc, tay phụ hoặc thanh nhanh. Lọc riêng chỉ số thay đổi.  /mi compare
- **01:37 · Cường hóa có bảo hiểm** — Xem trước cả hai đầu khoảng. Trượt tăng cơ hội lượt sau. Chuyển cấp qua GUI.  /mi upgrade
- **01:45 · Cường hóa miễn phí** — Đặt vault: 0 để bỏ phí mọi cấp. Vẫn cần đá và vẫn xét tỉ lệ thành công.  config/upgrades/settings.yml
- **01:52 · Khảm ngọc, ghép bộ** — Khoan lỗ, khảm hoặc tháo ngọc. Đeo trang sức đúng ô và mở thưởng theo bộ.  /mi socket     /rpginv
- **02:00 · Từ mảnh vỡ đến lưỡi kiếm** — Phân rã di vật đã giám định. Đổi bốn mảnh lấy Kiếm Tro Rồng trong tám công thức mẫu.  /mi forge
- **02:07 · Sổ chế tạo của bạn** — Tùy chỉnh cả hai màn hình: vị trí, nền, model, nguyên liệu còn thiếu và nút xác nhận.  config/menus/craft.yml
- **02:15 · Bước lên phẩm chất mới** — Nộp nguyên liệu và đạt cấp yêu cầu. Giữ chỉ số gốc, ngọc và cấp cường hóa.  /mi ascend
- **02:22 · Chọn phần thưởng** — Bật từng bảng rơi. Đặt trọng số, Looting, mốc bảo hiểm và điều kiện thưởng boss.  /mi hunt
- **02:30 · 20 chiêu thức mới** — Hiệu ứng hạt chuyển màu. Mười chiêu đơn mục tiêu, bốn đánh lan và sáu hỗ trợ.  /mi ability
- **02:37 · Phiến Anh Đào** — Sáu cánh hoa bung nở. Sát thương lan tới sáu quái trong phạm vi hai khối.  /mi ability SAKURA_FAN 3 100
- **02:45 · Tấn công và phòng thủ** — Mặc định chỉ tính sát thương và kháng. Phòng thủ Lửa cấp 5 giảm 10% phần Lửa.  /mi element attack FIRE 10
- **02:52 · Khi Thủy gặp Băng** — Bật chế độ nâng cao để dùng phản ứng, trạng thái và tích lũy. Có 11 phản ứng mẫu.  elements/settings.yml
- **03:00 · Tự xây luật chiến đấu** — 15 trạng thái, khiên, truyền hệ và cộng hưởng. Tùy chỉnh kháng của boss và thời tiết.  /elements codex
- **03:07 · Thế giới do bạn chọn** — Đặt phá khối, TNT, sét, triệu hồi và script mặc định tắt. Số sát thương nổi vẫn bật.  config/world-effects.yml
- **03:15 · Đúng lệnh, đúng quyền** — Help ưu tiên lệnh thường dùng. Tab lọc theo quyền. Lịch sử đi cùng từng vật phẩm.  /mi help     /mi history
- **03:22 · Giữ kho đồ qua nâng cấp** — Tách cấu hình YAML, có chú thích tiếng Việt. Nhập kho SQLite cũ và kiểm tra trước khi nạp lại.  /mi validate     /mi reload
- **03:30 · Đổi kiếm sau khi bắn** — Mũi tên giữ chỉ số lúc rời cung. Gộp cập nhật trang bị và sửa lỗi nhận diện quái trên Paper.  Paper 1.21.8   /   Entity Tags
- **03:37 · Một JAR, hai dòng Paper** — Cấu trúc Java theo tính năng. API nguyên tố, công thức và PlaceholderAPI cho máy chủ tùy chỉnh.  MyItem-5.0.jar
- **03:45 · MyItem 5.0** — Cầm kiếm lên. Viết tiếp hành trình của bạn.  THIENDEV     /     PAPER EDITION
