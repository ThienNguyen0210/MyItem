# Kho vật phẩm MyItem

[Xem 160 mẫu và lệnh lấy theo từng nhóm](storage-samples.md).

TYPE là tên tệp dưới items/, ID là khóa cấp đầu. SWORD EMBER tương ứng items/SWORD.yml → EMBER. Lệnh không phân biệt chữ hoa thường khi tìm mẫu. Dùng chữ cái ASCII, số, gạch dưới hoặc gạch ngang, tối đa 64 ký tự. Hai loại có thể dùng cùng ID.

## Luồng tạo và sửa

1. /mi create SWORD EMBER DIAMOND_SWORD tạo mẫu trong kho. Nếu đang cầm một món đã làm sẵn, dùng /mi save SWORD EMBER thay cho bước này. Tệp loại được tạo khi cần.
2. Để trống tay chính, dùng /mi edit SWORD EMBER để nhận bản sao và mở GUI. /mi edit không có đối số sửa món đang cầm.
3. Ví dụ: /mi name &6Hỏa Long, /mi stats damage 50-55, /mi tiers add epic. Sau đó /mi save SWORD EMBER confirm để lưu đè. Việc sửa bản sao không tự thay đổi các món đã phát.
4. /mi get SWORD EMBER lấy mẫu. /mi give SWORD EMBER Steve 2 cấp hai món cho người chơi online. Console phải ghi tên. Nếu bỏ số lượng sẽ dùng số lượng đã lưu, tối đa 36 stack mỗi lệnh. Phần dư rơi dưới chân người nhận.
5. /mi list liệt kê loại. /mi list SWORD xem ID. /mi browse [TYPE] mở GUI: trái nhận bản sao, phải sửa khi tay trống. /mi delete SWORD EMBER confirm xóa đúng mẫu đó.

## Biểu tượng trong /mi browse

Chỉnh config/menus/storage-icons.yml. Mỗi TYPE có thể đặt material, custom-model-data, name và lore riêng. {type} và {count} ở trang loại hiển thị tên nhóm và số mẫu. Ví dụ:

~~~yaml
types:
  SWORD:
    material: DIAMOND_SWORD
    name: '&6Kiếm &7({count})'
    items:
      FIRE_DRAGON:
        material: NETHERITE_SWORD
        lore:
          - '{lore}'
          - '&6Bộ Hỏa Long'
~~~

Loại mới chưa cấu hình lấy vật liệu của mẫu đầu tiên theo ID. Loại rỗng dùng defaults.material. Icon riêng của một ID không thay đổi vật phẩm khi nhận. Nếu đã cấu hình storage.entries trong pages.yml, các trường ở đó được áp dụng cuối cùng. Sau khi sửa menu, dùng /mi validate, /mi reload và mở lại /mi browse.

## Thẻ lore RPG

Toàn bộ 160 mẫu phát kèm dùng lore-format: storage_rpg. Cấu hình chung ở lore/storage.yml, gồm chiều rộng ước tính theo font Minecraft, cột số, khung trên, thứ tự các nhóm và chân thẻ. Mỗi món có card.accent, title, subtitle, seal, grade và truyện ngắn trong lore. Thay mẫu dòng chỉ số trong lore/stats.yml. Khi không có dữ liệu, nhóm tương ứng tự ẩn. Nhãn grade là phần trang trí khi không có Tier; nếu có Tier thì dùng tên phẩm chất thật.

Server đã có kho: sao lưu thư mục items/ rồi nhập các ID muốn dùng từ src/main/resources/items/ hoặc giải nén target/storage-rpg-samples.zip vào một thư mục tạm và đối chiếu từng loại. Nếu chưa tùy chỉnh 19 tệp mẫu cũ thì có thể thay chúng bằng bản mới. Không cần xóa .samples-v1. Dùng /mi validate, /mi reload, mở lại /mi browse và lấy bản mới bằng /mi get SWORD BLOOD_MOON. Vật phẩm phát từ trước không tự đổi sang bố cục mới.

## YAML và liên kết

Chỉnh tay xong dùng /mi storage reload hoặc /mi reload storage. Nếu tệp bị lỗi cú pháp, sửa lỗi trong console rồi nạp lại. Giữ nguyên native-data nếu có: đây là phần dữ liệu riêng của Paper không biểu diễn bởi các thuộc tính YAML. Khi đổi vật liệu, nên tạo mẫu mới bằng lệnh. Mẫu trong Storage là bản sao đã tạo, còn /mi template dùng mẫu sinh mới theo cấu hình.

Trong rewards của MobDrop, dùng storage: SWORD/EMBER. Với tiến hóa dùng /mi evo ZOMBIE 50 SWORD/EMBER. Nếu đổi ID hoặc xóa vật phẩm, kiểm tra lại các tham chiếu này.

## Quyền và chuyển kho

- myitem.storage: quản lý toàn kho, kể cả lưu, cấp và xóa. /mi edit TYPE ID cần thêm myitem.edit. Các thao tác editor vẫn cần quyền tương ứng.
- myitem.give: cấp đồ từ kho bằng /mi give. myitem.admin có quyền quản trị.
- /mi storage import SWORD old_id chép một ID từ items.db sang items/SWORD.yml, cần myitem.storage và myitem.load hoặc admin. Không xóa bản SQLite. Không ghi đè ID đã có. Sao lưu items/ và items.db trước khi chuyển.
- Cú pháp SQLite cũ /mi save ID, /mi load ID [player], /mi delete ID vẫn dùng quyền cũ. Xóa SQLite cần xác nhận riêng bằng /mi legacy delete ID confirm. Trong MobDrop, id: old_id vẫn chỉ SQLite. /mi storage load TYPE ID tương ứng /mi get TYPE ID.

## Các nhóm lệnh

- /mi name, /mi lore, /mi model, /mi material, /mi attribute, /mi flag, /mi unbreakable dùng quyền của lệnh gốc.
- /mi owner add|remove, /mi skill add|remove, /mi particle add|remove, /mi effect buff|debuff.
- /mi upgrade mở menu; /mi upgrade transfer, /mi upgrade gem ID player amount, /mi upgrade amulet player amount.
- Các lệnh độc lập và lệnh con cũ vẫn dùng được. Xem /mi help và dùng Tab để tra đối số.
