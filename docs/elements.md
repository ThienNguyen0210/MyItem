# MyItem — nguyên tố

## Mặc định: chỉ tăng và giảm sát thương

Trong elements/settings.yml, enabled: false giữ tấn công và phòng thủ nguyên tố. Mỗi hệ cộng base-damage + cấp × damage-per, nhân hệ số elemental_damage rồi trừ kháng của đúng hệ và elemental_defense. Trần kháng mặc định 90%. Ví dụ /mi element attack FIRE 10 thêm 5 sát thương Lửa. Người đang mặc đồ /mi element defense FIRE 5 giảm phần đó xuống 4,5. Giáp Băng không giảm Lửa. Không nhân vào phần vật lý. Text Display vẫn dùng config/display/damage-numbers.yml.

Máy chủ cũ: đặt enabled: false ở đầu elements/settings.yml, chạy /mi validate và /mi reload. Các cấu hình hiện có không bị ghi đè. Muốn dùng phần mở rộng, đặt enabled: true và bật từng mục bên dưới. Các ví dụ nâng cao trong tài liệu giả định đã bật các công tắc liên quan.

## Tính năng nâng cao

**Mặc định của bản mẫu:** Tắt hiệu ứng môi trường, các hồ sơ tự áp lên quái, đòn nguyên tố của quái, hiệu ứng hạt/âm thanh nguyên tố, sát thương lan và vùng kéo dài. Có thể bật riêng enabled trong elements/environment.yml và từng hồ sơ ở elements/profiles/, features.mob-attacks, features.visuals, features.splash và max-zones trong elements/settings.yml. Để tự cấp khiên cho boss, bỏ chú thích ở match trong elements/shields/fire-shield.yml. Text Display độc lập.

Đòn đánh thường của người chơi, gồm cả đạn do người chơi bắn, dùng cấp nguyên tố trong cache trang bị. Dữ liệu cũ vẫn dùng elem_* và elem_def_*. Tạo mẫu bằng /mi template elemental tide, frost hoặc ward. Đổi vũ khí Thủy → Băng và đánh cùng mục tiêu trong 5 giây để thử Đông kết. Cũng có thể dùng hai người chơi. Đòn bị né, chặn hoặc hủy không gắn aura. Một vũ khí nhiều hệ không tự phản ứng trong cùng đòn đầu.

## Bản vá logic nguyên tố — 27/12/2026

### Máy chủ chỉ dùng một phần tính năng

Trong elements/settings.yml, các khóa sau là tùy chọn. Khóa features thiếu mặc định tắt. Ví dụ máy chủ chỉ muốn sát thương, kháng và phản ứng, không muốn hiệu ứng trạng thái, tích lũy, khiên hoặc hạt:

~~~yaml
enabled: true
features:
  shields: false
  reactions: true
  statuses: false
  buildup: false
  mob-attacks: false
  visuals: false
bar:
  mode: none
~~~

- statuses: false đồng thời tắt thanh tích lũy vì không còn hiệu ứng khi đầy. reactions: false tắt aura/phản ứng, vẫn có thể dùng trạng thái trực tiếp. visuals điều khiển particle/âm thanh của nguyên tố và particle phản ứng; số sát thương vẫn chỉnh riêng ở config/display/damage-numbers.yml. Tiến độ mặc định tắt. Để hiện thanh, đặt bar.enabled: true và chọn bar.mode: actionbar hoặc bossbar.
- Tắt môi trường trong elements/environment.yml, tắt truyền hệ hoặc cộng hưởng ở elements/infusions.yml. enabled: false ở elements/settings.yml chỉ tính sát thương và phòng thủ cơ bản. Không cần player mở menu mới kích hoạt. Khi không có nguồn nguyên tố, đòn thường bỏ qua xử lý môi trường, phản ứng và công thức nguyên tố.

### Mob chủ động tấn công

Profile chỉ cấu hình kháng không tự cấp nguyên tố tấn công. Để thử mob đánh người chơi hoặc mob khác, tạo elements/profiles/frost-archer.yml:

~~~yaml
id: frost_archer
priority: 50
match:
  tags: [frost_archer]
  mythicmobs: [FROST_ARCHER]
attack-elements: {ICE: 10}
resistance: {ICE: 30}
~~~

Dùng tag hoặc ID MythicMobs, cũng có thể dùng match.entities: [SKELETON] để áp dụng cho toàn bộ Skeleton. Profile tấn công ưu tiên cao nhất có attack-elements được chọn cho đòn trực tiếp và đạn có shooter là LivingEntity, không tự áp dụng cho mọi script/skill. Truyền nguyên tố tạm có thể áp dụng cho mob qua API và Passive. Các API applyStatus, addBuildup, infuse nhận thêm nguồn LivingEntity, giữ overload Player cũ. Không tạo PlayerCombatCache cho mob. PlaceholderAPI của phía không phải người chơi dùng fallback. Trigger do người chơi sở hữu, GUI và thông báo vẫn cần người chơi. Độc, thiêu đốt và vùng cần nguồn còn sống, cùng thế giới. Mặc định secondary-hit-players: false vẫn chặn lan tới người chơi.

### Tương thích và kiểm tra

- Ngọc khảm mới không cộng cứng cấp vào chỉ số gốc. Nguồn mới có khóa socket_element_sources; tháo ngọc thì mất phần cộng. Đồ cũ không có dấu nguồn vẫn giữ cấp đã ghi, vì không thể phân biệt chính xác cấp gốc và cấp từ ngọc. Kiểm tra thủ công bằng /mi element nếu cần. Menu sửa cấp gốc, lore và combat dùng tổng.
- Hỏa Long: miễn Hỏa, yếu Thủy 80%. Phần Thủy trước kháng 80 đánh vào khiên còn 100 HP với hệ số 2,5: 40 xuyên qua rồi chịu điểm yếu, thành 72 trước các lớp giảm khác. Không nhân điểm yếu của thân thể vào HP khiên. Hệ miễn hoàn toàn không kích hoạt phản ứng. Tag khiên tự động mới thêm có thể cần tối đa 10 tick để nhận sau lần tra cứu trượt.
- Thử /mi reload với một file có ID trạng thái sai, kiểm tra báo lỗi và bộ quy tắc trước vẫn hoạt động. Chạy /mi validate, sửa file rồi reload. Kiểm tra thêm phản đòn, đòn 100% chuyển hệ đánh trúng miễn nhiễm, lắp/tháo hai ngọc trùng ID, mob đánh mob, đạn và đòn hủy bởi plugin vùng.

## Khiên, môi trường, bách khoa và API

### Thử nhanh

1. Thay JAR khi máy chủ đã tắt, khởi động Paper, chạy /mi validate. Khi sửa YAML, chạy /mi validate trước /mi reload. Các tính năng nguyên tố nâng cao được tích hợp trong MyItem 5.0.
2. /elements hoặc /mi elements mở bảng cá nhân: chỉ số, cấp tấn công/phòng thủ, điểm và mốc cộng hưởng, trạng thái, khiên. /elements codex hoặc /mi codex mở bách khoa. Nhấn một hệ để xem các cặp phản ứng cùng thông số. Tất cả là menu chỉ đọc, quyền myitem.elements mặc định bật. Mở lại để cập nhật số liệu.
3. /mi shield ice_guard self hoặc /mi shield fire_shield target để cấp khiên cho bản thân hay thực thể đang ngắm. Có thể thay đối tượng bằng tên người chơi online. Quyền myitem.shield mặc định OP. Khiên mới thay khiên cũ.
4. /mi elementdebug [self|target|tên] xem aura, trạng thái, tích lũy, điểm, mốc và khiên. /mi elementdebug on ghi các đòn của chính bạn trong chat, off để dừng sớm. Quyền myitem.elementdebug mặc định OP. Mặc định 600 tick, cách 10 tick mỗi dòng. Chỉnh debug.range, debug.trace-ticks, debug.interval ở elements/gui.yml.

### Quy tắc

- elements/gui.yml: layout chung, tiêu đề, slot, icon, lời mô tả, điều hướng của overview, codex và reactions. Có thể đặt content-slots cho từng trang; /mi validate kiểm tra vị trí và trùng ô.
- elements/shields/*.yml: capacity là HP khiên. match.tags, match.entities, match.mythicmobs chọn thực thể theo điều kiện HOẶC; priority cao nhất được áp dụng lần đầu khi bị đánh. Bỏ match nếu chỉ cấp bằng lệnh, API hoặc Passive. Mẫu fire_shield tự áp dụng cho tag myitem_fire_shield và hai ID FIRE_DRAGON, ANCIENT_FIRE_DRAGON. ice_guard chỉ cấp thủ công. Khi đã vỡ, respawn: 0 không tự hồi. duration: 0 không tự hết hạn. Đơn vị tick. Dữ liệu khiên là tạm thời, dọn khi chết, thoát, dỡ chunk hay reload.
- Mỗi phần vật lý/nguyên tố nhân hệ số multipliers để tính lượng hao khiên. Hệ số 0 chặn phần đó và không hao khiên. Ví dụ còn 100 HP, trúng 80 Thủy với hệ số 2.5: hao 100, 40 Thủy còn lại đi qua. Đòn hủy không trừ HP khiên. Sát thương chuẩn, kết liễu và sát thương phụ của engine không đi qua bước chặn đòn chính này. on-break.incoming: 0.25 làm đòn tiếp theo trong thời gian suy yếu gây thêm 25%. Giao diện tiến độ khiên theo bar.mode của elements/settings.yml, mặc định sendmess.
- elements/environment.yml: quy tắc theo vị trí attacker hoặc target. Điều kiện trong một quy tắc kết hợp VÀ. Các quy tắc khớp cùng lúc nhân hệ số damage-multiplier và buildup-multiplier. Hỗ trợ world, dimension, weather (RAIN/THUNDER/CLEAR), exposed-to-sky, time (DAY/NIGHT), biomes, in-water và near-lava (bán kính khối 1–3). Mưa theo trạng thái thời tiết world. Mặc định cache 10 tick theo thực thể/vị trí, tối đa 2.048 bản ghi, không quét chunk chưa tải để tìm dung nham.

### Passive

condition.event-id không phân biệt hoa thường, bỏ trống để nhận mọi ID. Trong Passive Editor, chọn trigger và nhập bộ lọc trong Điều kiện → ID sự kiện nguyên tố. ID dùng theo nhóm:

- ON_ELEMENT_HIT, ON_ELEMENT_DAMAGED, ON_ELEMENT_CRIT, ON_BUILDUP_FULL: ID hệ, ví dụ ICE.
- ON_REACTION, ON_REACTION_RECEIVED: ID phản ứng, ví dụ freeze.
- ON_STATUS_APPLY, ON_STATUS_EXPIRE: ID trạng thái. EXPIRE là hết thời gian tự nhiên.
- ON_ELEMENT_SHIELD_BREAK: ID khiên, người đánh là chủ sự kiện. ON_RESONANCE_ACTIVATE: ID mốc vừa đạt, ví dụ fire/ward.

Action mới: APPLY_ELEMENT, ELEMENT_STATUS, ADD_BUILDUP (thêm amount), ELEMENT_SHIELD. Dùng id và target SELF hoặc VICTIM. Ví dụ bên dưới: lưu vào passives/ice_guard.yml, /mi reload, cầm vật phẩm và /mi passive bind ice_guard.

~~~yaml
id: ice_guard
trigger: ON_REACTION
condition:
  event-id: freeze
chance: 100
cooldown: 30
actions:
  - type: ELEMENT_SHIELD
    target: SELF
    id: ice_guard
~~~

### API Java

Khai báo depend: [MyItem] cho plugin tích hợp. Gọi trên luồng server sau khi MyItem bật. Snapshot chỉ đọc; aura và thời gian trạng thái tính theo tick. Các phương thức trả false khi không thể áp dụng.

~~~java
import org.ThienNguyen.API.ElementAPI;
// Trong hàm xử lý có sẵn Player player và LivingEntity target:
var state = ElementAPI.snapshot(target);
ElementAPI.grantShield(player, "ice_guard");
ElementAPI.applyAura(target, "WATER");
ElementAPI.applyStatus(player, target, "CHILLED");
ElementAPI.addBuildup(player, target, "ICE", 25);
ElementAPI.infuse(player, "quest", "FIRE", 40, 100, 10, false);
~~~

Dùng ElementAPI.elements() và ElementAPI.shields() để lấy danh sách ID. API cấp aura hoặc điểm trực tiếp, không giả lập đòn đánh. Dùng server thử để kiểm tra plugin hủy damage, MythicMobs, hiệu ứng khi phá khiên và điều hướng menu.

## Cập nhật: cấu hình nâng cao và PlaceholderAPI

Sau khi nâng cấp, dùng /mi validate trước /mi reload. Tệp có sẵn không bị ghi đè. Các ví dụ mới trong types, profiles, resonances, templates/dragon.yml và passives/fire_deity.yml được cài một lần (dấu mốc elements/.samples-v2). Có thể xóa mẫu không dùng. ID nguyên tố viết hoa, không dùng tiền tố DEF_. Không tạo nhiều tệp cùng ID. Không cần sửa Java để thêm dữ liệu mới.

### Công thức

Trong elements/formulas.yml, sửa khóa bên dưới formulas. Giá trị là biểu thức exp4j. Các biến có sẵn:

| Khóa | Biến | Kết quả |
| --- | --- | --- |
| damage | raw, bonus_damage, level | Sát thương của hệ trước kháng. raw đã gồm phần chuyển đổi. |
| resistance | resistance, penetration | % kháng sau xuyên, số âm là yếu. |
| critical | base_crit, crit_damage | Hệ số nhân chí mạng, tối thiểu 1. |
| mastery | mastery, mastery_bonus, half_point | Hệ số tinh thông. |
| reaction | damage, mastery_factor, reaction_damage, reaction_resistance | Sức mạnh phản ứng trước hệ số PvP/PvE/boss. |
| buildup | per_hit, per_level, level, buildup_power, buildup_resistance | Điểm tích lũy trước hệ số mục tiêu. |
| duration | status_duration, status_resistance | Hệ số thời gian trạng thái. |
| armor, magic-defense | damage và armor hoặc mDef | Sát thương sau giáp/kháng phép. Để trống giữ công thức cũ ở config/combat/formulas.yml. |

Trong elements/types/<id>.yml, attack.formula nhận base_damage, level, damage_per_level, bonus_damage. Nếu công thức riêng đã dùng bonus_damage, engine không nhân lại phần thưởng đó. Hỗ trợ min, max, abs, sqrt và các phép toán exp4j. Ví dụ thay hai khóa trong file chung:

~~~yaml
formulas:
  damage: 'raw * (1 + (bonus_damage + min(50, %player_level% * 0.2)) / 100)'
  armor: 'damage * 100 / (100 + max(0, armor + %target:player_level%))'
~~~

%player_level% hoặc %attacker:player_level% dùng người tấn công. %target:player_level% dùng mục tiêu là người chơi. Cần cài PlaceholderAPI và expansion tương ứng. Chỉ chấp nhận kết quả số: bỏ mã màu và ký tự % cuối (15% thành 15), không thực thi chuỗi như 2+3. Giá trị trống, chưa phân giải, sai định dạng, mục tiêu không phải player hoặc thiếu plugin dùng cache.fallback. Dùng dấu chấm cho số thập phân trong biểu thức; cache.decimal-separator chỉ áp dụng cho chuỗi trả về từ placeholder. Khi phép tính lỗi hoặc không hữu hạn, dùng giá trị dự phòng cho bước đó. Tối đa 16 placeholder khác nhau/biểu thức, dài tối đa 1024 ký tự.

Công thức biên dịch khi nạp cấu hình; biểu thức passive lưu theo mẫu (cache.passive-expressions: 256). Cache số theo UUID + placeholder, dùng chung giữa các công thức. Mặc định ttl-ticks: 20, max-entries: 4096. Giá trị có thể cũ tối đa một chu kỳ. Với máu/năng lượng thay đổi nhanh có thể đặt 1–5 tick, 0 tắt cache số. Không dùng cache cho sát thương cuối, kết quả chí mạng hay xác suất. PlaceholderAPI chạy đồng bộ; hạn chế expansion tốn thời gian. Dọn cache khi người chơi rời máy chủ hoặc reload thành công.

### Hiển thị tiến độ và phản ứng

Sửa bar.mode trong elements/settings.yml: sendmess (chat mặc định kể cả khi file cũ thiếu mode), bossbar, actionbar hoặc none. bar.enabled: false tắt mọi kênh này. Chỉ tự gỡ BossBar do MyItem tạo. duration tính theo tick. Đổi nội dung bằng bar.text và bar.reaction; hỗ trợ {element}, {bar}, {value}, {max}, {status}, {name}.

~~~yaml
bar:
  enabled: true
  mode: sendmess
  bossbar: {duration: 50, color: BLUE, style: SOLID}
  width: 10
  text: '&b{element} {bar} &f{value}/{max} {status}'
  reaction: '&6{name} &f{element} {status}'
~~~

### Khắc chế, miễn nhiễm

Mỗi elements/profiles/*.yml có id. match.entities, match.tags và match.mythicmobs là các điều kiện HOẶC. Chọn profile khớp có priority cao nhất, cùng ưu tiên xét thứ tự tệp. Không có match thì chỉ dùng cho trang bị qua elements.profile. Với damage-taken, +25 là nhận thêm 25%; với resistance, +25 là giảm 25%. Không khai cả hai cho cùng hệ. resistance: 100, damage-taken: -100 hoặc immune-elements chặn phần nguyên tố, không chặn sát thương vật lý. immune-statuses, immune-reactions, buildup-threshold cho phép miễn trạng thái, bỏ phản ứng và đổi ngưỡng theo hệ. Xem profiles/fire-dragon.yml, profiles/fire-ward.yml.

### Cộng hưởng và truyền nguyên tố

- elements/resonances/*.yml hỗ trợ requirements + bonuses trực tiếp hoặc chia tiers. Điểm tính từ cấp tấn công/phòng thủ của đồ và trang sức theo trọng số trong elements/infusions.yml, cộng điểm riêng elements.points trên template hoặc apply.points của ngọc. Không cộng lặp cùng mốc. bonuses.damage, resistance, stats, passives và on-hit cấu hình theo mốc. Mẫu Hỏa: 10, 25, 50, 75, 100; storm_lord cần cùng lúc WATER, LIGHTNING, WIND.
- Lệnh thử: /mi template dragon blade, /mi template dragon ward, /mi template dragon ring. Kiếm chuyển 40% vật lý sang FIRE: 1.000 thành 600 vật lý + 400 Hỏa trước kháng, bonus và chí mạng nguyên tố. Sát thương nguyên tố gốc trên kiếm vẫn tính riêng. Miễn nhiễm Hỏa không hoàn lại phần vật lý đã chuyển.
- Khóa infusion trên template vũ khí/trang sức, apply.infusion trên ngọc, infusion trên vật phẩm tiêu thụ và skills.<tên> trong elements/infusions.yml dùng cùng dạng bên dưới. Buff từ kỹ năng và vật phẩm tiêu thụ cần duration dương theo tick. Nguồn ưu tiên cao nhất được xét trước. Nếu nguồn đầu không stackable thì chỉ lấy nguồn đó; nếu cho cộng dồn chỉ ghép các nguồn stackable tới max-conversion. Hiệu ứng tạm cùng nguồn được làm mới.

~~~yaml
infusion: {element: FIRE, conversion: 40, priority: 10, duration: 100, stackable: false}
~~~

Passive: dùng action ELEMENT_INFUSION, target SELF hoặc VICTIM là người chơi, cùng các trường như trên (xem passives/fire_deity.yml). Buff của skill áp dụng sau khi kích hoạt thành công cho đòn đánh thường kế tiếp trong thời gian còn hiệu lực.

### Thêm hệ mới

Sao chép elements/types/dragon_soul.yml và đổi id, tên, symbol, icon, damage, cấp tối đa, công thức, kháng, trạng thái, buildup, hiệu ứng, lore và định dạng damage-display. Dùng /mi element attack DRAGON_SOUL 10 hoặc menu /mi element. Loại mới được ghép vào cấu hình trong RAM để dùng được với lệnh, menu, template, lore, phản ứng và hiển thị sát thương. Đơn vị duration là tick. Xóa tệp để bỏ ghi đè một hệ cũ.

## Cấu hình cơ bản

- config/combat/elements.yml: ID nguyên tố, sát thương cơ bản, sát thương mỗi cấp và particle của đòn đánh. Dùng ID viết hoa. Lệnh /mi element attack ICE 25 và /mi element defense ICE 10 cộng cấp vào món đang cầm.
- elements/settings.yml: công tắc, thời gian aura, thời gian chờ, bí danh, hệ số máu/giáp nguyên tố, thông báo tiến độ, giới hạn vùng và mục tiêu. Thời gian dùng tick (20 tick ≈ 1 giây). Khi enabled: false, vẫn dùng sát thương nguyên tố cơ bản theo cấp cũ. Các hệ chưa khai báo trong buildup vẫn gây sát thương cơ bản.
- elements/buildup.yml: status áp dụng khi đánh, chance tính theo %, full kích hoạt khi đủ ngưỡng. Chỉ hệ có full mới tích điểm. Có thể đặt threshold, per-hit, per-level, decay-delay, decay-per-second riêng cho từng hệ. ICE mặc định 25/100 mỗi đòn, ngừng 3 giây rồi giảm 10/giây. Mục tiêu thường bị đóng băng 40 tick, miễn nhiễm thêm 100 tick; đang miễn nhiễm không tích lại hiệu ứng đó. PvP và boss có hệ số riêng theo mục tiêu; gắn tag myitem_boss cho boss tùy chỉnh.
- elements/statuses.yml: kết hợp duration, immunity, max-stacks, damage, interval, moving-only, root, silence, disarm, slow, attack-slow, incoming, vulnerable, armor-break, healing-reduction, buff-reduction, undead-bonus. Các hệ số giảm dùng 0–1, vulnerable dùng điểm %. Trạng thái cùng ID làm mới và cộng đến max-stacks, trừ khi có immunity. Băng/trói khóa di chuyển ngang và nhảy, vẫn cho phép rơi. Câm lặng chặn lần kích hoạt Skill và Ability của MyItem. Lời nguyền giảm cấp các buff được MyItem cấp lại từ trang bị/ngọc/bộ. Quang tăng sát thương lên undead. Chảy máu kiểm tra thay đổi vị trí ngang giữa các lần gây sát thương.
- elements/reactions.yml: mỗi khóa là một phản ứng. aura là hệ đã có, trigger là hệ kích hoạt. Mặc định hai chiều, một phản ứng/đòn, ưu tiên priority cao rồi thứ tự YAML. Đổi bidirectional, consume-aura, enabled, cooldown, chance theo từng cặp. bonus cộng sát thương nguyên tố, physical thêm sát thương vật lý trước giảm giáp, lifesteal hút máu; status gắn trạng thái, clear xóa trạng thái, spread lan trạng thái. splash, targets, radius, chain, zone-ticks và interval điều khiển lan truyền/vùng. particle nên dùng loại không yêu cầu dữ liệu kèm theo. Không thay đổi block. Sát thương phụ không kích hoạt tiếp vòng tính nguyên tố. Mặc định gây lan cho quái, không lan tới người chơi.
- elements/stats.yml: tên trong GUI Stats và dòng lore mặc định. Đặt cùng ID trong lore/stats.yml để ghi đè. templates/elemental.yml minh họa khai báo elements.attack và elements.defense. Dùng /mi validate rồi /mi reload. Reload xóa trạng thái, aura, tiến độ và vùng tạm. Không cần quyền mới ngoài quyền của lệnh đang dùng.

## Chỉ số và công thức

/mi stats elemental_mastery 250 mainhand: cộng 250 điểm tinh thông cho món cầm tay. Ngoài tinh thông, các stat là điểm phần trăm. Dạng 10 hoặc 10% đều cộng 10 điểm; nếu gắn cả hai thì cộng dồn. Có thể dùng trong template, ngọc, combo và StatBoostAPI.

- elemental_damage tăng sát thương cơ bản. elemental_defense cộng với cấp phòng thủ đúng hệ × defense-per-level. Trừ elemental_penetration rồi giới hạn 0–max-defense. elemental_crit_chance là tỉ lệ chí mạng độc lập; elemental_crit_damage cộng vào hệ số cơ bản 1,5.
- elemental_mastery: 1 + bonus × M / (M + half-point), M không âm. Mặc định 250 → ×1,667; 500 → ×2. Chỉ nhân phần thưởng sát thương/hút máu của phản ứng, không nhân sát thương gốc hoặc thời gian đóng băng. reaction_damage và reaction_resistance tăng/giảm phần thưởng này.
- buildup_power và buildup_resistance điều chỉnh điểm tích mỗi đòn. status_duration và status_resistance điều chỉnh thời gian trạng thái, không đổi thời gian miễn nhiễm. Mỗi cặp dùng (1 + tăng/100) × (1 − kháng/100).

## Thử trên Paper

1. Dùng kiếm frost đánh quái nhiều máu 4 lần, kiểm tra thanh tiến độ, đóng băng, hồi miễn nhiễm, rời trận và giảm điểm. Thử cả mục tiêu người chơi và boss.
2. Đánh lần lượt FIRE rồi WATER; so sánh M=0 và M=500 với cùng cấp. Đổi chiều, thử một đòn gồm cả hai hệ, kiểm tra block/dodge và hết hạn aura.
3. Kiểm tra sét lan, vùng độc, dung nham, giảm hồi máu, chặn kích hoạt kỹ năng và khôi phục tốc đánh sau khi hết trạng thái, chết, thoát, dỡ chunk và reload.
