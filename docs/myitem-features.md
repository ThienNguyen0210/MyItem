# MyItem — hướng dẫn tính năng

Sau khi thay JAR, khởi động lại Paper. Chạy /mi validate trước khi /mi reload. Menu đang mở sẽ đóng khi reload. Các tệp có sẵn trên máy chủ không bị ghi đè. Nếu muốn dùng cấu hình mẫu mới cho tệp đã tồn tại, chép thêm các mục từ src/main/resources vào cấu hình máy chủ.

## Lệnh và quyền

| Lệnh | Quyền | Công dụng |
| --- | --- | --- |
| /mi edit | myitem.edit | Mở bộ chỉnh vật phẩm đang cầm. Mỗi nút tiếp tục kiểm tra quyền lệnh của nó. |
| /mi template sword ember [player] | myitem.template | Tạo một bản mới, roll độc lập. Có thể chỉ định người nhận. |
| /mi set ember hoặc /mi set none | myitem.set | Gắn/tháo bộ. |
| /mi reforge → /mi reforge confirm | myitem.reforge | Xem giá, xác nhận trong 30 giây, giữ đúng món đó. |
| /mi socket | myitem.socket | Cầm một trang bị, chọn thao tác, chọn dụng cụ từ túi. Nhấn dụng cụ để dùng ngay. |
| /mi history | myitem.history | Xem các lần chỉnh sửa đã ghi trên món đang cầm. |
| /mi validate | myitem.validate | Đọc các file .yml và .yaml trên đĩa, báo lỗi trong chat và console. Không tự sửa. |
| /mi upgrade | myitem.upgrade | Xem trước thay đổi rồi nhấn nút nâng cấp. |
| /mi trans | myitem.transfer | Chuyển hóa. |

Các lệnh con khác dùng myitem.<tên-lệnh>. /mi help mở cho mọi người. myitem.admin có quyền tất cả các lệnh con /mi; các lệnh độc lập như /setname và /setlore dùng quyền riêng. myitem.editor-all là nhóm cho nhân viên chỉnh vật phẩm, gồm cả quyền quản lý passive. Không cấp quyền tạo đồ, storage hoặc chỉnh chỉ số cho người chơi thông thường.

## Mẫu, chỉ số và bộ

- templates/<type>.yml: mỗi khóa ngoài cùng là ID. Mẫu sẵn: sword, armor, bow, accessory, cùng ID ember. Dùng /mi template armor ember. File mẫu có ví dụ model-id, enchants, passives, abilities, skills. Có thể thêm unbreakable và jewelry-type. Không trùng một chỉ số ở stats và random-stats.
- random-stats.<stat>: min, max và decimals (0–4). Tẩy luyện thay phần đã roll, giữ phần chỉ số khác và tính hệ số cường hóa hiện tại. Giá ở config/items/reforge.yml hoặc reforge-cost trên mỗi mẫu. Nếu giá > 0 cần Vault và Economy.
- config/items/sets.yml: mốc 1–6 tính giáp đang mặc và hai tay, mỗi ô đếm một món. Các mốc cộng dồn, cùng hiệu ứng lấy cấp mạnh nhất, 0 là cấp I. Kiểm tra mỗi giây, hiệu ứng hết hạn sau tối đa 2,5 giây khi tháo. Hệ thống combo cũ vẫn độc lập.
- config.yml: history-limit mặc định 20 dòng, 0 tắt ghi, tối đa 100. Lưu bằng PDC theo món, không phải cơ sở dữ liệu kiểm toán độc lập.

## Nâng cấp và giao diện

- config/upgrades/settings.yml: pity.enabled, per-failure (điểm phần trăm), max-bonus và guarantee-after (0 tắt mốc). Mặc định +3 điểm/lần, tối đa +30, trượt 10 lần thì lần kế tiếp chắc chắn. Dùng bùa vẫn tính lần trượt; thành công xóa bộ đếm. Giao dịch bị từ chối không tính trượt.
- config/upgrades/upgrade-menu.yml: button.show-preview và dòng {status} trong button.lore. preview.line ở settings.yml nhận {stat}, {old}, {new}, {delta}, {fail}.
- config/menus/editor.yml: chỉnh slot và hình thức nút. Kỹ năng và nội tại: chuột trái gắn, phải gỡ. Nhập nội dung vào chat hoặc cancel. Lore: add <text>, remove <line>, set <line> <text>.
- config/menus/pages.yml: stats, ability, effect, element, storage và trang chọn dụng cụ socket. Chỉnh title, rows, filler, held, previous, next, info, back, content-slots. Các ô tính từ 0, không trùng nhau. entries.<ID> hỗ trợ material, name, lore (dòng {lore} chèn lore gốc) và custom-model-data. Với storage, {type} là loại đang duyệt. Các trang hiển thị bản sao, không thay đổi món thật theo giao diện.
- config/menus/socket.yml: bố cục xưởng. Khoan dùng DRILL_COMMON; ví dụ /mi gemstone give drill DRILL_COMMON Steve 1, /mi gemstone give gem ruby1 Steve 1, /mi gemstone give remover remover_basic Steve 1. Thêm mẫu ruby1 và remover_basic vào config/gems nếu dùng file từ bản cũ.
- /mi validate kiểm tra cú pháp toàn bộ YAML; kiểm tra sâu đường dẫn, slot, vật liệu, khoảng chỉ số, giá, mốc và một số tham chiếu cho các tính năng nêu trên. Không thực thi script, không thay thế kiểm thử gameplay trên Paper.
