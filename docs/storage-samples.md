# Kho mẫu MyItem • 160 vật phẩm

Dùng /mi browse để mở kho. Bấm trái nhận bản sao, bấm phải khi tay chính trống để sửa. Muốn lưu bản sửa thành món riêng, dùng /mi save SWORD TEN_MOI. Sau khi chỉnh tệp YAML, chạy /mi storage reload.

- Thử bộ Hỏa Long: lấy SWORD FIRE_DRAGON, CHESTPLATE EMBER_CHESTPLATE và BOOTS EMBER_BOOTS. Mặc áo, đi ủng và cầm kiếm. Mốc thưởng theo config/items/sets.yml.
- Thử giám định: /mi get MYSTERY ANCIENT_EDGE rồi /mi roll. Dòng ẩn được đặt trực tiếp trong stats, ví dụ damage: '??'. Cách hiển thị theo lore/stats.yml. Để thử trang sức, dùng /mi get RING RING_LOTUS rồi /rpginv.
- Ví dụ nguồn MobDrop: storage: MATERIAL/DRAGON_SCALE. Nguyên liệu có tên và mô tả riêng để bạn gắn vào phần thưởng; không có công thức chế tạo kèm theo.
- Mẫu dùng lore-format: storage_rpg, chỉnh khung ở lore/storage.yml và tiêu đề từng món ở card. Nếu không dùng lore-format, auto-lore: true thêm nguyên tố và chỉ số đã tính thưởng phẩm chất. Chỉ nhóm SWORD có sẵn phẩm chất thực và dòng thưởng định trước. Màu tên ở nhóm khác chỉ phân biệt mẫu. Các món thuộc bộ ember dùng item_set: ember.
- Cài lần đầu chỉ bổ sung tệp còn thiếu, đối chiếu tên không phân biệt chữ hoa thường. Nếu kho đã có sword.yml, hãy chép riêng các ID muốn dùng từ src/main/resources/items/SWORD.yml. Xóa mẫu đã cài sẽ không khiến chúng tự xuất hiện lại khi khởi động. Với kho tùy biến, đặt storage.install-samples: false trước khi khởi động nếu không cần gói mẫu.

## AXE • 8 món

| Tên | Lệnh lấy | Vật liệu |
|---|---|---|
| Rìu Tiều Phu | `/mi get AXE WOODCUTTER` | WOODEN_AXE |
| Bổ Sồi | `/mi get AXE SPLIT_OAK` | STONE_AXE |
| Rìu Đột Kích | `/mi get AXE RAIDER` | IRON_AXE |
| Sừng Đá Đen | `/mi get AXE BASALT_HORN` | IRON_AXE |
| Miệng Núi Lửa | `/mi get AXE VOLCANO` | DIAMOND_AXE |
| Sồi Sét Đánh | `/mi get AXE THUNDER_OAK` | DIAMOND_AXE |
| Phá Thành | `/mi get AXE SIEGE_AXE` | DIAMOND_AXE |
| Rìu Phán Quyết | `/mi get AXE EXECUTIONER` | NETHERITE_AXE |

## BOOTS • 8 món

| Tên | Lệnh lấy | Vật liệu |
|---|---|---|
| Ủng Trinh Sát | `/mi get BOOTS SCOUT_BOOTS` | LEATHER_BOOTS |
| Ủng Dân Binh | `/mi get BOOTS MILITIA_BOOTS` | CHAINMAIL_BOOTS |
| Ủng Thủy Triều | `/mi get BOOTS TIDE_BOOTS` | IRON_BOOTS |
| Ủng Tùng Xanh | `/mi get BOOTS PINE_BOOTS` | IRON_BOOTS |
| Ủng Băng Hà | `/mi get BOOTS GLACIER_BOOTS` | DIAMOND_BOOTS |
| Ủng Hỏa Long | `/mi get BOOTS EMBER_BOOTS` | DIAMOND_BOOTS |
| Ủng Chạng Vạng | `/mi get BOOTS DUSK_BOOTS` | NETHERITE_BOOTS |
| Ủng Thiên Tinh | `/mi get BOOTS CELESTIAL_BOOTS` | NETHERITE_BOOTS |

## BOW • 8 món

| Tên | Lệnh lấy | Vật liệu |
|---|---|---|
| Cung Gỗ Phỉ | `/mi get BOW HAZEL_BOW` | BOW |
| Cung Lần Dấu | `/mi get BOW TRAIL_HUNTER` | BOW |
| Cánh Hải Âu | `/mi get BOW GULL_WING` | BOW |
| Dấu Chân Tuyết | `/mi get BOW SNOW_TRACK` | BOW |
| Đom Đóm | `/mi get BOW FIRE_FLY` | BOW |
| Thiên Phong | `/mi get BOW WIND_STRING` | BOW |
| Thợ Săn Trăng | `/mi get BOW MOON_HUNTER` | BOW |
| Xuyên Tinh | `/mi get BOW STAR_PIERCER` | BOW |

## BRACELET • 8 món

| Tên | Lệnh lấy | Vật liệu |
|---|---|---|
| Vòng Tay Dây Đồng | `/mi get BRACELET BRACELET_COPPER` | STRING |
| Vòng Tay Chim Én | `/mi get BRACELET BRACELET_SWALLOW` | LEATHER |
| Vòng Tay Đá Lam | `/mi get BRACELET BRACELET_LAPIS` | BRICK |
| Vòng Tay Ngọc Lục | `/mi get BRACELET BRACELET_JADE` | NAUTILUS_SHELL |
| Vòng Tay Hồng Liên | `/mi get BRACELET BRACELET_LOTUS` | BLAZE_POWDER |
| Vòng Tay Biển Ngọc | `/mi get BRACELET BRACELET_OCEAN` | PRISMARINE_SHARD |
| Vòng Tay Đêm Sâu | `/mi get BRACELET BRACELET_NIGHT` | OBSIDIAN |
| Vòng Tay Sao Bắc | `/mi get BRACELET BRACELET_POLARIS` | NETHERITE_SCRAP |

## CHESTPLATE • 8 món

| Tên | Lệnh lấy | Vật liệu |
|---|---|---|
| Áo Giáp Trinh Sát | `/mi get CHESTPLATE SCOUT_CHESTPLATE` | LEATHER_CHESTPLATE |
| Áo Giáp Dân Binh | `/mi get CHESTPLATE MILITIA_CHESTPLATE` | CHAINMAIL_CHESTPLATE |
| Áo Giáp Thủy Triều | `/mi get CHESTPLATE TIDE_CHESTPLATE` | IRON_CHESTPLATE |
| Áo Giáp Tùng Xanh | `/mi get CHESTPLATE PINE_CHESTPLATE` | IRON_CHESTPLATE |
| Áo Giáp Băng Hà | `/mi get CHESTPLATE GLACIER_CHESTPLATE` | DIAMOND_CHESTPLATE |
| Áo Giáp Hỏa Long | `/mi get CHESTPLATE EMBER_CHESTPLATE` | DIAMOND_CHESTPLATE |
| Áo Giáp Chạng Vạng | `/mi get CHESTPLATE DUSK_CHESTPLATE` | NETHERITE_CHESTPLATE |
| Áo Giáp Thiên Tinh | `/mi get CHESTPLATE CELESTIAL_CHESTPLATE` | NETHERITE_CHESTPLATE |

## CROSSBOW • 8 món

| Tên | Lệnh lấy | Vật liệu |
|---|---|---|
| Nỏ Tháp Canh | `/mi get CROSSBOW WATCHTOWER` | CROSSBOW |
| Khóa Đồng | `/mi get CROSSBOW COPPER_LOCK` | CROSSBOW |
| Móc Bến Cảng | `/mi get CROSSBOW HARBOR_HOOK` | CROSSBOW |
| Loạt Gai | `/mi get CROSSBOW BRIAR_VOLLEY` | CROSSBOW |
| Chốt Băng | `/mi get CROSSBOW ICE_BOLT` | CROSSBOW |
| Nỏ Đồng Hồ | `/mi get CROSSBOW CLOCKWORK` | CROSSBOW |
| Pháo Mây | `/mi get CROSSBOW SKY_BATTERY` | CROSSBOW |
| Chân Trời Sắt | `/mi get CROSSBOW IRON_HORIZON` | CROSSBOW |

## DAGGER • 8 món

| Tên | Lệnh lấy | Vật liệu |
|---|---|---|
| Răng Đá Lửa | `/mi get DAGGER FLINT_TOOTH` | WOODEN_SWORD |
| Dao Bến Vắng | `/mi get DAGGER RIVER_SHIV` | STONE_SWORD |
| Ngòi Ong | `/mi get DAGGER WASP_STING` | IRON_SWORD |
| Mỏ Quạ | `/mi get DAGGER CROW_BEAK` | IRON_SWORD |
| Nanh Lưu Ly | `/mi get DAGGER GLASS_FANG` | DIAMOND_SWORD |
| Vũ Điệu Cát | `/mi get DAGGER DUST_WHIRL` | DIAMOND_SWORD |
| Nụ Hôn Rắn Lục | `/mi get DAGGER VIPER_KISS` | DIAMOND_SWORD |
| Dao Hoàng Hôn | `/mi get DAGGER TWILIGHT_PAIR` | NETHERITE_SWORD |

## HELMET • 8 món

| Tên | Lệnh lấy | Vật liệu |
|---|---|---|
| Mũ Trinh Sát | `/mi get HELMET SCOUT_HELMET` | LEATHER_HELMET |
| Mũ Dân Binh | `/mi get HELMET MILITIA_HELMET` | CHAINMAIL_HELMET |
| Mũ Thủy Triều | `/mi get HELMET TIDE_HELMET` | IRON_HELMET |
| Mũ Tùng Xanh | `/mi get HELMET PINE_HELMET` | IRON_HELMET |
| Mũ Băng Hà | `/mi get HELMET GLACIER_HELMET` | DIAMOND_HELMET |
| Mũ Hỏa Long | `/mi get HELMET EMBER_HELMET` | DIAMOND_HELMET |
| Mũ Chạng Vạng | `/mi get HELMET DUSK_HELMET` | NETHERITE_HELMET |
| Mũ Thiên Tinh | `/mi get HELMET CELESTIAL_HELMET` | NETHERITE_HELMET |

## LEGGINGS • 8 món

| Tên | Lệnh lấy | Vật liệu |
|---|---|---|
| Quần Giáp Trinh Sát | `/mi get LEGGINGS SCOUT_LEGGINGS` | LEATHER_LEGGINGS |
| Quần Giáp Dân Binh | `/mi get LEGGINGS MILITIA_LEGGINGS` | CHAINMAIL_LEGGINGS |
| Quần Giáp Thủy Triều | `/mi get LEGGINGS TIDE_LEGGINGS` | IRON_LEGGINGS |
| Quần Giáp Tùng Xanh | `/mi get LEGGINGS PINE_LEGGINGS` | IRON_LEGGINGS |
| Quần Giáp Băng Hà | `/mi get LEGGINGS GLACIER_LEGGINGS` | DIAMOND_LEGGINGS |
| Quần Giáp Hỏa Long | `/mi get LEGGINGS EMBER_LEGGINGS` | DIAMOND_LEGGINGS |
| Quần Giáp Chạng Vạng | `/mi get LEGGINGS DUSK_LEGGINGS` | NETHERITE_LEGGINGS |
| Quần Giáp Thiên Tinh | `/mi get LEGGINGS CELESTIAL_LEGGINGS` | NETHERITE_LEGGINGS |

## MACE • 8 món

| Tên | Lệnh lấy | Vật liệu |
|---|---|---|
| Vồ Đá | `/mi get MACE STONE_MALLET` | MACE |
| Búa Gõ Chuông | `/mi get MACE BELL_HAMMER` | MACE |
| Đe Đá Sâu | `/mi get MACE DEEP_ANVIL` | MACE |
| Gió Mùa | `/mi get MACE MONSOON` | MACE |
| Hố Thiên Thạch | `/mi get MACE CRATER` | MACE |
| Đứt Gãy | `/mi get MACE FAULT_LINE` | MACE |
| Chuông Cổ Tự | `/mi get MACE TEMPLE_GONG` | MACE |
| Sức Nặng Sơn Hà | `/mi get MACE WORLD_WEIGHT` | MACE |

## MATERIAL • 12 món

| Tên | Lệnh lấy | Vật liệu |
|---|---|---|
| Sợi Cỏ Dại | `/mi get MATERIAL WILD_FIBER` | STRING |
| Bụi Quặng Sắt | `/mi get MATERIAL IRON_DUST` | RAW_IRON |
| Mảnh Băng Cổ | `/mi get MATERIAL FROST_SHARD` | PRISMARINE_SHARD |
| Lá Linh Mộc | `/mi get MATERIAL SPIRIT_LEAF` | KELP |
| Ngọc San Hô | `/mi get MATERIAL CORAL_PEARL` | PRISMARINE_CRYSTALS |
| Lõi Sấm | `/mi get MATERIAL STORM_CORE` | BREEZE_ROD |
| Vảy Hỏa Long | `/mi get MATERIAL DRAGON_SCALE` | MAGMA_CREAM |
| Tơ Trăng | `/mi get MATERIAL MOON_SILK` | PHANTOM_MEMBRANE |
| Kính Hư Không | `/mi get MATERIAL VOID_GLASS` | ECHO_SHARD |
| Tim Người Đá | `/mi get MATERIAL GIANT_HEART` | HEAVY_CORE |
| Mảnh Mặt Trời | `/mi get MATERIAL SUN_FRAGMENT` | NETHER_STAR |
| Hạt Mầm Thế Giới | `/mi get MATERIAL WORLD_SEED` | DRAGON_BREATH |

## MYSTERY • 8 món

| Tên | Lệnh lấy | Vật liệu |
|---|---|---|
| Gươm Hoen Gỉ | `/mi get MYSTERY RUSTED_EDGE` | STONE_SWORD |
| Cung Niêm Phong | `/mi get MYSTERY SEALED_BOW` | BOW |
| Mặt Nạ Thất Lạc | `/mi get MYSTERY LOST_MASK` | IRON_HELMET |
| Rìu Rỗng | `/mi get MYSTERY HOLLOW_AXE` | IRON_AXE |
| Ủng Dệt Mây | `/mi get MYSTERY CLOUD_BOOTS` | DIAMOND_BOOTS |
| Kiếm Hầm Mộ | `/mi get MYSTERY CRYPT_BLADE` | DIAMOND_SWORD |
| Giáp Khắc Cổ Tự | `/mi get MYSTERY RUNED_PLATE` | NETHERITE_CHESTPLATE |
| Cổ Kiếm Vô Danh | `/mi get MYSTERY ANCIENT_EDGE` | NETHERITE_SWORD |

## NECKLACE • 8 món

| Tên | Lệnh lấy | Vật liệu |
|---|---|---|
| Dây Chuyền Dây Đồng | `/mi get NECKLACE NECKLACE_COPPER` | FLINT |
| Dây Chuyền Chim Én | `/mi get NECKLACE NECKLACE_SWALLOW` | FEATHER |
| Dây Chuyền Đá Lam | `/mi get NECKLACE NECKLACE_LAPIS` | LAPIS_LAZULI |
| Dây Chuyền Ngọc Lục | `/mi get NECKLACE NECKLACE_JADE` | EMERALD |
| Dây Chuyền Hồng Liên | `/mi get NECKLACE NECKLACE_LOTUS` | MAGMA_CREAM |
| Dây Chuyền Biển Ngọc | `/mi get NECKLACE NECKLACE_OCEAN` | HEART_OF_THE_SEA |
| Dây Chuyền Đêm Sâu | `/mi get NECKLACE NECKLACE_NIGHT` | ENDER_PEARL |
| Dây Chuyền Sao Bắc | `/mi get NECKLACE NECKLACE_POLARIS` | NETHER_STAR |

## RING • 8 món

| Tên | Lệnh lấy | Vật liệu |
|---|---|---|
| Nhẫn Dây Đồng | `/mi get RING RING_COPPER` | COPPER_INGOT |
| Nhẫn Chim Én | `/mi get RING RING_SWALLOW` | GOLD_NUGGET |
| Nhẫn Đá Lam | `/mi get RING RING_LAPIS` | IRON_NUGGET |
| Nhẫn Ngọc Lục | `/mi get RING RING_JADE` | AMETHYST_SHARD |
| Nhẫn Hồng Liên | `/mi get RING RING_LOTUS` | GOLD_INGOT |
| Nhẫn Biển Ngọc | `/mi get RING RING_OCEAN` | PRISMARINE_CRYSTALS |
| Nhẫn Đêm Sâu | `/mi get RING RING_NIGHT` | ECHO_SHARD |
| Nhẫn Sao Bắc | `/mi get RING RING_POLARIS` | DIAMOND |

## SHIELD • 8 món

| Tên | Lệnh lấy | Vật liệu |
|---|---|---|
| Khiên Gỗ Đoạn | `/mi get SHIELD LINDEN` | SHIELD |
| Tường Đồng | `/mi get SHIELD COPPER_WALL` | SHIELD |
| Mai Rùa | `/mi get SHIELD TURTLE_GUARD` | SHIELD |
| Khiên Bụi Gai | `/mi get SHIELD BRAMBLE` | SHIELD |
| Gương Băng | `/mi get SHIELD MIRROR_WARD` | SHIELD |
| Đĩa Mặt Trời | `/mi get SHIELD SUN_DISC` | SHIELD |
| Thành Hắc Diện | `/mi get SHIELD OBSIDIAN` | SHIELD |
| Khiên Thiên Môn | `/mi get SHIELD AEGIS` | SHIELD |

## STAFF • 8 món

| Tên | Lệnh lấy | Vật liệu |
|---|---|---|
| Gậy Học Việc | `/mi get STAFF ACOLYTE` | STICK |
| Đũa Than Hồng | `/mi get STAFF CINDER_WAND` | BLAZE_ROD |
| Trượng Gọi Triều | `/mi get STAFF TIDE_CALLER` | AMETHYST_SHARD |
| Nhánh Thạch Anh | `/mi get STAFF QUARTZ_BRANCH` | AMETHYST_SHARD |
| Trượng Bão Tuyết | `/mi get STAFF BLIZZARD` | BLAZE_ROD |
| Trượng Cuồng Phong | `/mi get STAFF TEMPEST` | BLAZE_ROD |
| Nhật Thực | `/mi get STAFF ECLIPSE` | END_ROD |
| Cổng Tinh Tú | `/mi get STAFF ASTRAL_GATE` | BREEZE_ROD |

## SWORD • 12 món

| Tên | Lệnh lấy | Vật liệu |
|---|---|---|
| Kiếm Tân Binh | `/mi get SWORD RECRUIT` | WOODEN_SWORD |
| Lưỡi Lau | `/mi get SWORD REED_EDGE` | STONE_SWORD |
| Nanh Băng | `/mi get SWORD FROST_FANG` | IRON_SWORD |
| Đao San Hô | `/mi get SWORD CORAL_SABER` | IRON_SWORD |
| Kiếm Gác Bình Minh | `/mi get SWORD SUN_WARDEN` | IRON_SWORD |
| Hỏa Long Kiếm | `/mi get SWORD FIRE_DRAGON` | DIAMOND_SWORD |
| Đoạn Lôi | `/mi get SWORD STORM_SPLITTER` | DIAMOND_SWORD |
| Lời Thề Đêm | `/mi get SWORD NIGHT_OATH` | DIAMOND_SWORD |
| Huyết Nguyệt | `/mi get SWORD BLOOD_MOON` | DIAMOND_SWORD |
| Sao Chổi Trắng | `/mi get SWORD WHITE_COMET` | DIAMOND_SWORD |
| Di Kiếm Thái Dương | `/mi get SWORD DAWN_RELIC` | NETHERITE_SWORD |
| Vương Kiếm Hư Không | `/mi get SWORD VOID_CROWN` | NETHERITE_SWORD |

## TOOL • 8 món

| Tên | Lệnh lấy | Vật liệu |
|---|---|---|
| Cuốc Thợ Đá | `/mi get TOOL QUARRY` | STONE_PICKAXE |
| Rìu Khai Hoang | `/mi get TOOL LUMBER` | IRON_AXE |
| Cuốc Ruộng Bậc Thang | `/mi get TOOL TERRACE` | IRON_HOE |
| Kéo Thợ Dệt | `/mi get TOOL SILK_SHEARS` | SHEARS |
| Cần Câu Bờ Lau | `/mi get TOOL RIVER_ROD` | FISHING_ROD |
| Xẻng Cồn Cát | `/mi get TOOL SAND_SCOOP` | DIAMOND_SHOVEL |
| Cuốc Chạm Ngọc | `/mi get TOOL SILK_MINER` | DIAMOND_PICKAXE |
| Cuốc Mạch Vàng | `/mi get TOOL FORTUNE_MINER` | NETHERITE_PICKAXE |

## TRIDENT • 8 món

| Tên | Lệnh lấy | Vật liệu |
|---|---|---|
| Đinh Ba Ngư Phủ | `/mi get TRIDENT FISHER_SPEAR` | TRIDENT |
| Gai Rạn Đá | `/mi get TRIDENT REEF_SPIKE` | TRIDENT |
| Móc Vực Sâu | `/mi get TRIDENT DEEP_HOOK` | TRIDENT |
| Hàn Lưu | `/mi get TRIDENT ICE_CURRENT` | TRIDENT |
| Chạc Gọi Sấm | `/mi get TRIDENT STORM_FORK` | TRIDENT |
| Vương Miện Muối | `/mi get TRIDENT SALT_CROWN` | TRIDENT |
| Dòng Xiết Đen | `/mi get TRIDENT ABYSS_CURRENT` | TRIDENT |
| Hải Vương Kích | `/mi get TRIDENT OCEAN_KING` | TRIDENT |
