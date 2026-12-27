# Kiểm tra sau khi cập nhật MyItem

Sao lưu items/, items.db, jewelry.db và cấu hình trước khi thay JAR. Khởi động lại để nạp plugin.yml và hai menu mới. /mi validate kiểm tra YAML; /mi reload nạp lại sau khi sửa. Với cấu hình cũ, đối chiếu tên loại ở jewelry.player-slots với jewelry.slots nếu bật ô trang sức trong túi. Tên mẫu mới là nhan, vong-tay và day-chuyen.

## Kiểm tra bằng tài khoản không OP

1. /mi help và Tab chỉ gợi ý các lệnh phù hợp. /rpginv, /mi tiers info và /mi tiers list mặc định mở. /rpginv type cần myitem.jewelry.edit; người chỉ được xem không được gán hoặc bốc lại phẩm chất. Không cấp myitem.tiers cũ cho nhóm chỉ xem. Cấp riêng myitem.roll và myitem.reforge nếu dùng hai menu.
2. /rpginv: nhấp trái/phải đeo hoặc tháo một món, Shift-click đeo một món từ chồng hoặc tháo về ô trống. Thử sai loại, sai chủ, đầy túi, kéo thả, double-click, phím số, đổi tay, ném đồ, đóng menu, đăng xuất rồi đăng nhập. So sánh tổng số lượng ở tay, túi và kho. Thử đặt một món thường trong ô túi 19 trong khi đeo dây chuyền tại ô GUI 19.
3. Cấp MYSTERY ANCIENT_EDGE, thử /mi loreformat common rồi /mi roll. Kiểm tra dấu hỏi, hủy, đổi tay, xác nhận, thử lại lần hai. Menu: config/menus/roll.yml. Mẫu Storage được nhận khi templates-only và allow-storage cùng bật. Khi giám định, giáp nhận đúng ô mặc, khiên dùng tay phụ và vũ khí dùng tay chính.
4. /mi template rarity blade, /mi reforge: đối chiếu thông tin và chi phí với Vault. Thử thiếu tiền, đóng GUI, đổi đồ và chờ hơn 30 giây. Chỉ random-stats gốc của template được tẩy. Menu: config/menus/reforge.yml. Lệnh /mi reforge confirm chỉ dùng với báo giá còn hạn và cùng vật phẩm, ô tay, template, giá.
5. GUI Stats: nhập damage 50-55 rồi thử sai 55-50. Với hệ số 10%, preview lên cấp là 55->60.5; khi có bảo vệ hoặc đang cấp 0, thất bại giữ 50->55. Hai số Δ là mức tăng của hai đầu. Thử bắn cung rồi đổi sang kiếm trước khi trúng để đối chiếu damage, nguyên tố và chí mạng.
6. Lưu đè mẫu auto-lore bằng /mi save TYPE ID confirm, nạp lại kho, kiểm tra các dòng tự sinh không trùng. Thử tệp lỗi trên server thử nghiệm, sửa lỗi rồi reload. SQLite cũ dùng /mi legacy delete ID confirm để xác nhận xóa; Storage dùng /mi delete TYPE ID confirm.

## TEST-028 — Reroll và refresh Tier

Cầm một món có chỉ số trong pool của legend (ví dụ lifesteal). Thử Tab sau /mi tiers add để chọn ID trong lore/tiers.yml.

~~~text
/mi tiers add legend
/mi tiers info
/mi tiers refresh
/mi tiers reroll
/mi tiers none
~~~

Kiểm tra refresh giữ kết quả, reroll bốc lại thưởng phù hợp và none trả về chỉ số gốc. Nếu thiếu ID hoặc nhập dư đối số, món trên tay phải giữ nguyên.
