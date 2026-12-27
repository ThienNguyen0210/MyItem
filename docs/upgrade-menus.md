# Cường hóa và chuyển hóa

Mở bằng /mi upgrade và /mi trans (quyền hiện tại: myitem.admin). Trên máy chủ, chỉnh trong plugins/MyItem/config/upgrades/. Hãy sao lưu dữ liệu trước khi thay plugin, rồi khởi động lại máy chủ để tạo hai tệp menu mới. Sau khi chỉnh YAML, /mi reload đóng các menu đang mở và trả đồ trước khi nạp lại cấu hình.

- upgrade-menu.yml: item = trang bị, gem = đá, protection = bùa tùy chọn, button = thực hiện, result = nhận lại trang bị.
- transfer-menu.yml: first và second là hai trang bị hoán đổi cấp, button = thực hiện. Quy tắc chi phí, tỉ lệ, cấp tối thiểu nằm trong transfer.yml. Phí lớn hơn 0 cần Vault và nhà cung cấp Economy. Đặt phí 0 nếu muốn miễn phí.
- title dùng mã màu &. rows từ 1 đến 6. Slot = hàng × 9 + cột, tính từ 0. Không được trùng hoặc vượt phạm vi. Ví dụ rows: 5 có slot 0–44.
- filler.enabled: false để bỏ nền. Các ô không dùng vẫn bị khóa. Có thể tùy chỉnh material, name, lore, custom-model-data cho filler, button và mỗi nhóm decorations. Tên âm thanh theo Bukkit Sound, dùng chuỗi rỗng để tắt.
- Trong button.lore, dòng riêng '{status}' được thay bằng button.ready hoặc thông báo trạng thái. Hai menu dùng {chance} và {cost}. Cường hóa có {level}, {next}, {protection}; chuyển hóa có {first}, {second}, {min}.

Ví dụ thay phần bố cục của upgrade-menu.yml (giữ các phần còn lại):

```yaml
title: '&8Lò rèn'
rows: 5
slots: {item: 19, gem: 21, protection: 30, button: 23, result: 25}
decorations:
  corners:
    slots: [0, 8, 36, 44]
    material: GOLD_BLOCK
    name: '&6Lò rèn'
    custom-model-data: 123
```

## Kiểm thử trên Paper

- Thử đặt, lấy, shift-click, kéo thả, phím số và đóng khi đầy túi; chỉ vật phẩm thật được hoàn lại. Thử đổi title trùng một rương bình thường.
- Thử nâng khi thiếu đá, sai đá, cấp tối đa, thiếu tiền, có và không có bùa. Kiểm tra phí và vật phẩm sau mỗi lần thử ở tỉ lệ 0% và 100%.
- Thử đổi hai cấp khác nhau, kiểm tra lore, tên gốc, chỉ số, thời gian chờ 5 giây và trường hợp thất bại cả hai giảm cấp.
- Kiểm tra khi /mi reload đang mở cả hai GUI, sau đó mở lại và thử cấu hình có ô trùng.

## Cường hóa không cần Vault

Trong plugins/MyItem/config/upgrades/settings.yml, đặt dòng sau sát lề trái, cùng cấp với upgrade-costs:

~~~yaml
# 0: miễn tiền mọi cấp, vẫn cần đá cường hóa.
# 1: dùng giá từng cấp và hệ số phí của phẩm chất.
vault: 0
~~~

Dùng /mi validate, /mi reload rồi mở lại /mi upgrade. Phí xem trước là 0 dù bảng giá từng cấp vẫn có số tiền. Khi bật lại bằng vault: 1 hoặc không có khóa này, một cấp có giá 0 vẫn miễn phí. default-cost chỉ áp dụng cho cấp không có giá riêng. Phí chuyển cấp đặt riêng ở transfer.yml → settings.cost.
