package org.ThienNguyen.feature.ability;

import org.ThienNguyen.core.compat.PaperNames;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.ThienNguyen.feature.lore.AbilityLore;
import org.ThienNguyen.feature.stats.StatsMenu;
import org.ThienNguyen.ui.AbstractPaginatedGui;
import org.ThienNguyen.ui.GUIListener;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

/**
 * GUI liệt kê toàn bộ kỹ năng (ability) có thể gắn lên vật phẩm đang cầm ở tay chính.
 *
 * Đi theo đúng "khuôn mẫu" của {@link StatsMenu}: extends {@link AbstractPaginatedGui},
 * nên KHÔNG tự lo layout/phân trang — phần đó do lớp cha xử lý. Lớp này chỉ lo phần
 * nghiệp vụ: danh sách kỹ năng nào tồn tại, vẽ lore cho từng ô ra sao, và click vào
 * 1 kỹ năng thì làm gì.
 *
 * Lớp này KHÔNG tự implements Listener và KHÔNG cần registerEvents() riêng — mọi sự kiện
 * (click GUI, nhập giá trị qua chat) đều đi qua GUIListener dùng chung. Chỉ cần đảm bảo
 * trong onEnable() của plugin chính đã gọi:
 *   GUIListener.init(this);
 *
 * ĐIỀU KHIỂN:
 *   - Click (trái hoặc phải) vào 1 kỹ năng: mở khung chat để nhập CẤP ĐỘ và TỈ LỆ (%),
 *     theo định dạng "<cấp độ> <tỉ lệ>", VD "4 2" = cấp 4, 2% tỉ lệ. Gõ từ khoá huỷ để
 *     dừng thao tác mà không thay đổi gì.
 *   - Shift + Click vào 1 kỹ năng: gỡ bỏ kỹ năng đó khỏi vật phẩm đang cầm NGAY LẬP TỨC
 *     (không cần nhập chat) bằng cách đặt tỉ lệ về 0% (giữ nguyên cấp độ đang có, hoặc
 *     cấp 1 nếu kỹ năng chưa từng được đặt).
 *
 * Dữ liệu được đọc/ghi qua {@link AbilityData}, dưới dạng chuỗi "TÊN:CẤP:TỈ_LỆ" lưu trong
 * PersistentDataContainer của vật phẩm — không cần biết chi tiết cách lưu trữ đó ở đây.
 *
 * Cách dùng trong lệnh của bạn:
 *   if (args.length < 1) {
 *       AbilityMenu.openGuiAbility(player);
 *       return true;
 *   }
 */
public class AbilityMenu extends AbstractPaginatedGui<String> {

    private static final String CANCEL_KEYWORD = "cancel";

    private static final AbilityMenu INSTANCE = new AbilityMenu();

    private AbilityMenu() {
        super("ability");
    }

    /** Mở GUI ở đúng trang người chơi đang xem lần gần nhất. */
    public static void openGuiAbility(Player player) {
        INSTANCE.open(player);
    }

    // ================== DỮ LIỆU HIỂN THỊ CHO TỪNG KỸ NĂNG ==================

    private static final Map<String, AbilityInfo> ABILITY_INFO = new LinkedHashMap<>();
    static {
        // I. Sát Thương Trực Tiếp / Đòn Đánh Đơn
        ABILITY_INFO.put("LIGHTNING", new AbilityInfo(Material.TRIDENT, "Thiên Lôi Giáng Thế",
                "Gọi sét đánh vào mục tiêu và tích sát thương cộng thêm cho đòn đánh kế tiếp.",
                "5% + (Cấp − 1) × 3% sát thương gốc (lưu làm sát thương cộng thêm)"));
        ABILITY_INFO.put("FIRST_STRIKE", new AbilityInfo(Material.GOLDEN_SWORD, "Nhất Kích Phủ Đầu",
                "Gây một đòn đánh bất ngờ, đồng thời khiến mục tiêu choáng váng trong thời gian ngắn.",
                "40% + (Cấp − 1) × 20% sát thương gốc"));
        ABILITY_INFO.put("DARK_IMPACT", new AbilityInfo(Material.NETHERITE_SWORD, "Ám Kích Hắc Ảnh",
                "Gây một đòn hắc ám mạnh và xoay mục tiêu 180° nếu là người chơi.",
                "80% + (Cấp − 1) × 15% sát thương gốc"));
        ABILITY_INFO.put("BUBBLE_DEFLECTOR", new AbilityInfo(Material.SHIELD, "Lá Chắn Bong Bóng Phản Đòn",
                "Phản lại một phần sát thương lên kẻ tấn công.",
                "60% + (Cấp − 1) × 10% sát thương gốc"));
        ABILITY_INFO.put("TNT_STUCK", new AbilityInfo(Material.TNT, "Bom Gắn Đầu",
                "Gắn bom lên mục tiêu, sau 5 giây phát nổ và gây sát thương diện rộng.",
                "80% + (Cấp − 1) × 20% sát thương gốc"));
        ABILITY_INFO.put("EXPLODE", new AbilityInfo(Material.FIRE_CHARGE, "Vụ Nổ Hủy Diệt",
                "Gây một vụ nổ tại vị trí mục tiêu và đốt cháy các sinh vật xung quanh.",
                "60% + (Cấp − 1) × 25% sát thương gốc"));
        ABILITY_INFO.put("LILAC_BLOOM_BOMB", new AbilityInfo(Material.LILAC, "Bom Hoa Tử Đinh Hương",
                "Tạo vòng hoa quanh mục tiêu rồi phát nổ sau 2 giây.",
                "50% + (Cấp − 1) × 15% sát thương gốc"));
        ABILITY_INFO.put("STAR_FALL", new AbilityInfo(Material.NETHER_STAR, "Sao Băng Giáng Họa",
                "Đánh dấu vị trí mục tiêu rồi triệu hồi sao băng tấn công sau 1 giây.",
                "20% + (Cấp − 1) × 10% sát thương gốc"));

        // II. Sát Thương Diện Rộng (AOE)
        ABILITY_INFO.put("STAR_RITUAL", new AbilityInfo(Material.END_ROD, "Nghi Lễ Ngôi Sao",
                "Tạo ma trận ngôi sao dưới chân và gây sát thương lên kẻ địch xung quanh.",
                "60% + (Cấp − 1) × 7% sát thương gốc (1 lần)"));
        ABILITY_INFO.put("SUN_STRIKE_AOE", new AbilityInfo(Material.GLOWSTONE, "Địa Chấn Ánh Dương",
                "Gọi tia sáng đánh lần lượt các mục tiêu trong khu vực.",
                "10% + (Cấp − 1) × 4% sát thương gốc / mục tiêu"));
        ABILITY_INFO.put("FLAME_PULSE", new AbilityInfo(Material.BLAZE_POWDER, "Sóng Xung Kích Lửa",
                "Tạo vòng lửa lan rộng từ mục tiêu và thiêu đốt kẻ địch trong vùng.",
                "50% + Cấp × 10% sát thương gốc / mục tiêu"));
        ABILITY_INFO.put("FIRE_RAIN", new AbilityInfo(Material.MAGMA_CREAM, "Mưa Lửa Địa Ngục",
                "Tạo vùng lửa quanh mục tiêu và liên tục gây sát thương theo thời gian.",
                "4% + Cấp × 2% sát thương gốc / đợt (mỗi 0.5 giây)"));
        ABILITY_INFO.put("SHADOW_WAVE", new AbilityInfo(Material.WITHER_ROSE, "Sóng Bóng Tối Nuốt Chửng",
                "Phát ra sóng bóng tối, gây hiệu ứng Bóng Tối và Héo Mòn lên kẻ địch.",
                "5% sát thương gốc (1 lần)"));
        ABILITY_INFO.put("WIND_TORNADO", new AbilityInfo(Material.FEATHER, "Lốc Xoáy Cuồng Phong",
                "Triệu hồi lốc xoáy bay về phía trước, hất tung kẻ địch trên đường đi.",
                "10% + (Cấp − 1) × 5% sát thương gốc / mục tiêu"));
        ABILITY_INFO.put("FIRE_TRIPLE_SHOT", new AbilityInfo(Material.BLAZE_ROD, "Tam Hỏa Xạ",
                "Bắn liên tiếp 3 luồng lửa vào mục tiêu.",
                "10% + (Cấp − 1) × 5% sát thương gốc / phát (tối đa 3 phát)"));
        ABILITY_INFO.put("ELECTRIC_BLADE", new AbilityInfo(Material.LIGHTNING_ROD, "Lưỡi Đao Sấm Sét",
                "Phóng điện từ mục tiêu và lan sang tối đa 4 kẻ địch gần nhất.",
                "20% + (Cấp − 1) × 10% sát thương gốc / lần đánh (tối đa 5 mục tiêu)"));
        ABILITY_INFO.put("FAIRY_CHAIN", new AbilityInfo(PaperNames.requireMaterial("CHAIN"), "Xích Tiên Nữ",
                "Trói kẻ địch trong phạm vi gần. Nếu mục tiêu ở trong vùng đủ lâu, xích phát nổ.",
                "10% + (Cấp − 1) × 4% sát thương gốc"));
        ABILITY_INFO.put("LEAF_STORM", new AbilityInfo(Material.OAK_LEAVES, "Bão Lá Cuồng Phong",
                "Tạo bão lá xung quanh người dùng, gây sát thương liên tục trong 3 giây.",
                "10% + (Cấp − 1) × 5% sát thương gốc / đợt (tối đa 3 đợt)"));
        ABILITY_INFO.put("PLASMA_ORB", new AbilityInfo(Material.END_CRYSTAL, "Cầu Năng Lượng Plasma",
                "Triệu hồi cầu plasma bay về phía trước và gây sát thương lên sinh vật xung quanh.",
                "8% + (Cấp − 1) × 4% sát thương gốc / giây"));
        ABILITY_INFO.put("FIRE_ORB", new AbilityInfo(Material.FIRE_CHARGE, "Quả Cầu Hỏa Diệm",
                "Tạo cầu lửa thiêu đốt khu vực rồi phát nổ sau 5 giây.",
                "Giai đoạn đốt: 6% + (Cấp − 1) × 3% / giây. Giai đoạn nổ: 10% + (Cấp − 1) × 5%"));

        // III. Sát Thương Theo Thời Gian / Độc & Bệnh Dịch
        ABILITY_INFO.put("BLEED", new AbilityInfo(Material.REDSTONE, "Chảy Máu",
                "Gây hiệu ứng chảy máu khiến mục tiêu mất máu liên tục trong 3 giây.",
                "1% + Cấp × 0.5% sát thương gốc / giây (3 đợt)"));
        ABILITY_INFO.put("FIRE_VORTEX", new AbilityInfo(Material.CAMPFIRE, "Cuồng Phong Hỏa Diệm",
                "Tạo vòng xoáy lửa quanh mục tiêu và gây sát thương liên tục trong 3 giây.",
                "2% + Cấp × 1% sát thương gốc / giây"));
        ABILITY_INFO.put("DARK_FLAME", new AbilityInfo(Material.SOUL_CAMPFIRE, "Hắc Diệm Thiêu Đốt",
                "Ngọn lửa hắc ám thiêu đốt mục tiêu liên tục trong 5 giây.",
                "10% + (Cấp − 1) × 5% sát thương gốc / giây"));
        ABILITY_INFO.put("PLAGUE_SPREAD", new AbilityInfo(Material.ROTTEN_FLESH, "Ôn Dịch Lan Truyền",
                "Gây bệnh lên mục tiêu. Khi mục tiêu chết, bệnh lây sang sinh vật khác gần đó.",
                "5% + (Cấp − 1) × 5% sát thương gốc / giây (trong 5 giây)"));
        ABILITY_INFO.put("VENOM_SPREAD", new AbilityInfo(Material.SPIDER_EYE, "Vùng Độc Lan Tỏa",
                "Tạo vùng độc gây hiệu ứng Độc liên tục lên sinh vật bên trong.",
                "Không gây sát thương trực tiếp; gây hiệu ứng Độc liên tục"));
        ABILITY_INFO.put("POISON", new AbilityInfo(Material.FERMENTED_SPIDER_EYE, "Nọc Độc",
                "Gây hiệu ứng Độc lên mục tiêu trong thời gian dựa trên cấp kỹ năng.",
                "Theo hiệu ứng Poison của Minecraft"));
        ABILITY_INFO.put("WITHER", new AbilityInfo(Material.WITHER_SKELETON_SKULL, "Héo Mòn",
                "Gây hiệu ứng Héo Mòn lên mục tiêu trong thời gian dựa trên cấp kỹ năng.",
                "Theo hiệu ứng Wither của Minecraft"));

        // IV. Hiệu Ứng Bất Lợi / Khống Chế
        ABILITY_INFO.put("FREEZE", new AbilityInfo(Material.ICE, "Đóng Băng Toàn Thân",
                "Đóng băng mục tiêu tại chỗ, vô hiệu hóa khả năng di chuyển và AI.",
                "Không gây sát thương"));
        ABILITY_INFO.put("ROOTS", new AbilityInfo(Material.OAK_SAPLING, "Rễ Cây Trói Buộc",
                "Trói chân mục tiêu bằng hiệu ứng Chậm Chạp cực mạnh.",
                "Không gây sát thương"));
        ABILITY_INFO.put("DISARM", new AbilityInfo(Material.SHEARS, "Tước Vũ Khí",
                "Tước khả năng gây sát thương cận chiến của mục tiêu trong thời gian ngắn.",
                "Không gây sát thương"));
        ABILITY_INFO.put("CURSE", new AbilityInfo(Material.ENCHANTED_BOOK, "Lời Nguyền Suy Yếu",
                "Làm mục tiêu yếu đi và tích sát thương cộng thêm cho đòn đánh tiếp theo.",
                "5% + (Cấp − 1) × 3% sát thương gốc (lưu làm sát thương cộng thêm)"));
        ABILITY_INFO.put("AIR_SHOCK", new AbilityInfo(Material.FEATHER, "Chấn Động Không Khí",
                "Hất tung mục tiêu lên không trung và tích sát thương cộng thêm cho đòn đánh kế tiếp.",
                "5% + (Cấp − 1) × 3% sát thương gốc (lưu làm sát thương cộng thêm)"));
        ABILITY_INFO.put("BUBBLE", new AbilityInfo(Material.WATER_BUCKET, "Giam Cầm Bong Bóng",
                "Nhốt mục tiêu trong bong bóng, khiến chúng bay lên và lơ lửng trong thời gian ngắn.",
                "3% + Cấp × 2% sát thương gốc (lưu làm sát thương cộng thêm)"));
        ABILITY_INFO.put("BLACK_HOLE", new AbilityInfo(Material.ENDER_EYE, "Hố Đen Vũ Trụ",
                "Tạo hố đen hút các sinh vật xung quanh về tâm.",
                "Không gây sát thương"));
        ABILITY_INFO.put("SHADOW_DEVOUR", new AbilityInfo(Material.BLACK_DYE, "Bóng Tối Nuốt Chửng",
                "Tạo vùng bóng tối và liên tục gây hiệu ứng Darkness cho sinh vật bên trong.",
                "Không gây sát thương"));
        ABILITY_INFO.put("CONFUSE", new AbilityInfo(Material.PUFFERFISH, "Hoa Mắt Choáng Váng",
                "Gây hiệu ứng Buồn Nôn khiến mục tiêu mất phương hướng.",
                "Không gây sát thương"));
        ABILITY_INFO.put("BLIND", new AbilityInfo(Material.INK_SAC, "Mù Lòa",
                "Gây hiệu ứng Mù, hạn chế tầm nhìn của mục tiêu.",
                "Không gây sát thương"));
        ABILITY_INFO.put("SLOWNESS", new AbilityInfo(Material.SOUL_SAND, "Chậm Chạp",
                "Làm giảm tốc độ di chuyển của mục tiêu.",
                "Không gây sát thương"));
        ABILITY_INFO.put("WEAK", new AbilityInfo(Material.POTION, "Suy Yếu",
                "Làm giảm sức mạnh tấn công của mục tiêu.",
                "Không gây sát thương trực tiếp"));
        ABILITY_INFO.put("TIRED", new AbilityInfo(Material.IRON_PICKAXE, "Rã Rời Kiệt Sức",
                "Làm giảm tốc độ đào và thao tác của mục tiêu.",
                "Không gây sát thương"));
        ABILITY_INFO.put("HUNGER", new AbilityInfo(Material.ROTTEN_FLESH, "Đói Lả",
                "Gây hiệu ứng Đói lên người chơi mục tiêu.",
                "Không gây sát thương trực tiếp"));
        ABILITY_INFO.put("BADLUCK", new AbilityInfo(Material.COAL_BLOCK, "Vận Rủi",
                "Gây hiệu ứng Vận Rủi, làm giảm may mắn của mục tiêu.",
                "Không gây sát thương"));

        // V. Hỗ Trợ / Hồi Máu / Triệu Hồi
        ABILITY_INFO.put("ANGEL", new AbilityInfo(Material.ENCHANTED_GOLDEN_APPLE, "Thiên Thần Hộ Mệnh",
                "Hồi phục một phần máu tối đa của người sử dụng.",
                "Hồi phục: 5% + Cấp × 2% máu tối đa"));
        ABILITY_INFO.put("VAMPIRISM", new AbilityInfo(Material.GHAST_TEAR, "Hút Máu Ma Cà Rồng",
                "Chuyển một phần sát thương gây ra thành lượng máu hồi phục cho người dùng.",
                "Hồi phục: 20% + (Cấp − 1) × 10% sát thương vừa gây ra"));
        ABILITY_INFO.put("SPIRIT_WOLF", new AbilityInfo(Material.BONE, "Sói Tâm Linh",
                "Triệu hồi sói linh hồn truy đuổi mục tiêu và tấn công trong 5 giây.",
                "25% + (Cấp − 1) × 10% sát thương gốc / đòn cắn"));

        // VI. Đòn Tấn Công Tầm Xa Xuyên Thấu
        ABILITY_INFO.put("SONIC_WAVE", new AbilityInfo(Material.ECHO_SHARD, "Sóng Âm Thanh Xuyên Phá",
                "Phóng sóng âm xuyên thẳng về phía trước, gây sát thương cho các sinh vật trên đường đi.",
                "6% + Cấp × 3% sát thương gốc / mục tiêu"));
        // VII. Abilities Pack Mới (10 Kỹ Năng Bổ Sung)
        ABILITY_INFO.put("FROST_NOVA", new AbilityInfo(Material.PACKED_ICE, "Tuyết Sương Bộc Phát",
                "Tạo vòng tròn băng giá lan rộng, làm chậm và suy yếu mọi thứ bên trong.",
                "3.0 + (Cấp × 0.25) bán kính; Sát thương: baseDamage * (18% + 7% mỗi cấp)"));
        ABILITY_INFO.put("CHAIN_LIGHTNING", new AbilityInfo(Material.LIGHTNING_ROD, "Sấm Sét Liên Hoàn",
                "Sét đánh mục tiêu rồi liên tục phóng sang các kẻ địch lân cận với sát thương giảm dần.",
                "Tối đa min(6, 2 + cấp/2) lần nảy; Sát thương ban đầu: baseDamage * (28% + 8% mỗi cấp)"));
        ABILITY_INFO.put("VOID_PULL", new AbilityInfo(Material.ENDER_PEARL, "Hư Không Hút Cạn",
                "Mở giếng trọng lực kéo kẻ địch về tâm trong 1.5 giây và gây sát thương kết thúc.",
                "Bán kính 5.0 + (Cấp × 0.3); Sát thương tâm: baseDamage * (15% + 6% mỗi cấp)"));
        ABILITY_INFO.put("THORN_ARMOR", new AbilityInfo(Material.CACTUS, "Giáp Gai Phản Kích",
                "Buff hiệu ứng Kháng Chịu cho bản thân và định kỳ phản sát thương kẻ địch xung quanh.",
                "Bán kính 4.0 + (Cấp × 0.2); Sát thương pulse: baseDamage * (12% + 6% mỗi cấp) mỗi 20 tick"));
        ABILITY_INFO.put("METEOR_STRIKE", new AbilityInfo(Material.FIRE_CHARGE, "Thiên Thạch Giáng Lâm",
                "Đánh dấu vùng đất rồi triệu hồi thiên thạch rơi xuống, gây sát thương lớn và hất tung.",
                "Bán kính 3.0 + (Cấp × 0.2); Sát thương: baseDamage * (30% + 10% mỗi cấp)"));
        ABILITY_INFO.put("HEALING_AURA", new AbilityInfo(Material.EMERALD, "Hào Quang Hồi Phục",
                "Tạo vùng hồi máu xung quanh bản thân, liên tục hồi phục cho người chơi đứng bên trong.",
                "Bán kính 5.0 + (Cấp × 0.25); Hồi máu: baseDamage * (12% + 5% mỗi cấp) mỗi 20 tick"));
        ABILITY_INFO.put("SHADOW_STEP", new AbilityInfo(Material.BLACK_CONCRETE, "Bước Chân Bóng Tối",
                "Dịch chuyển tức thời ra sau lưng mục tiêu, đánh bất ngờ kèm hiệu ứng Mù và Suy Yếu.",
                "Sát thương: baseDamage * (25% + 8% mỗi cấp)"));
        ABILITY_INFO.put("POISON_CLOUD", new AbilityInfo(Material.DRAGON_BREATH, "Vân Vụ Độc Dược",
                "Thả đám mây độc tại vị trí mục tiêu, liên tục làm mới hiệu ứng độc với kẻ đứng trong.",
                "Bán kính 3.0 + (Cấp × 0.15); Sát thương DOT: baseDamage * (6% + 2% mỗi cấp) mỗi tick"));
        ABILITY_INFO.put("EARTHQUAKE_SLAM", new AbilityInfo(Material.DIAMOND_ORE, "Địa Chấn Sập Sàn",
                "Dậm chân tạo sóng xung quanh, gây sát thương, hất văng và làm chậm cực mạnh kẻ địch.",
                "Bán kính 4.0 + (Cấp × 0.3); Sát thương: baseDamage * (28% + 8% mỗi cấp)"));
        ABILITY_INFO.put("CELESTIAL_JUDGMENT", new AbilityInfo(Material.NETHER_STAR, "Phán Xét Thiên Thượng",
                "Triệu hồi trụ ánh sáng giáng xuống mục tiêu chính và gây sát thương lan diện rộng.",
                "Sát thương chính: baseDamage * (40% + 10% mỗi cấp); Sát thương lan: baseDamage * (15% + 6% mỗi cấp)"));
        // VII. Abilities Pack Mới 3 — 10 Kỹ Năng Bổ Sung
        ABILITY_INFO.put("VENOM_LANCE", new AbilityInfo(Material.BAMBOO, "Mâu Độc Xuyên Phá",
                "Phóng mũi mâu độc cắm thẳng vào mục tiêu, gây sát thương tức thời và ngấm độc liên tục trong 3 giây.",
                "Tức thời: 30% / DOT: 70% tổng sát thương; Sát thương: baseDamage * (24% + 8% mỗi cấp)"));
        ABILITY_INFO.put("EMBER_TRAIL", new AbilityInfo(Material.BLAZE_POWDER, "Vệt Lửa Tro Tàn",
                "Trải dài một vệt lửa trước mặt người dùng, thiêu đốt bất kỳ ai đứng trên đường đi qua 4 đợt quét.",
                "4 đợt quét qua 3 giây + Hiệu ứng cháy; Sát thương: baseDamage * (21% + 7% mỗi cấp)"));
        ABILITY_INFO.put("CORRUPTED_GROUND", new AbilityInfo(Material.WITHER_ROSE, "Vùng Đất Hắc Ám",
                "Tạo một vòng tròn hắc khí tại vị trí mục tiêu, liên tục bào mòn và làm suy yếu kẻ địch trong 4 giây.",
                "4 đợt tick mỗi giây kèm Suy Yếu; Sát thương: baseDamage * (25% + 8% mỗi cấp)"));
        ABILITY_INFO.put("STORM_CAGE", new AbilityInfo(Material.LIGHTNING_ROD, "Lồng Sấm Sét",
                "Triệu hồi 4 trụ sét xoay quanh một mục tiêu duy nhất, giật điện liên tục và trói chân tại chỗ.",
                "Chỉ định đơn mục tiêu, 4 xung nhịp qua 3 giây; Sát thương: baseDamage * (27% + 9% mỗi cấp)"));
        ABILITY_INFO.put("SPECTRAL_HOWL", new AbilityInfo(Material.GHAST_TEAR, "Tiếng Hét Hồn Ma",
                "Phát ra tiếng hú hình nón phía trước, làm mù, làm chậm, hất văng và gây sát thương kẻ địch.",
                "Sát thương: baseDamage * (26% + 9% mỗi cấp)"));
        ABILITY_INFO.put("RUNIC_BLAST", new AbilityInfo(Material.END_ROD, "Pháp Ấn Nổ Tung",
                "Tạo một vòng tròn rune xoay tròn trên không, tích tụ rồi phát nổ thành các mảnh sáng sắc lẹm.",
                "Bán kính 4.0 + (Cấp × 0.2); Sát thương: baseDamage * (27% + 9% mỗi cấp)"));
        ABILITY_INFO.put("STELLAR_COLLAPSE", new AbilityInfo(Material.NETHER_STAR, "Sụp Đổ Tinh Vân",
                "Tạo một tiểu hắc tinh hút các luồng sáng vào tâm rồi đại nổ một lần cực mạnh.",
                "Bán kính 5.0 + (Cấp × 0.2); Sát thương: baseDamage * (33% + 12% mỗi cấp)"));
        ABILITY_INFO.put("BONE_SPIRE", new AbilityInfo(Material.BONE, "Cọc Xương Gai Đôi",
                "Mọc lên một cột xương xoắn kép từ dưới đất, phóng mục tiêu lên cao và trói chân khi đáp xuống.",
                "Chiều cao: 3.5 + (Cấp × 0.1); Sát thương: baseDamage * (25% + 8% mỗi cấp)"));
        ABILITY_INFO.put("TIDAL_CRUSH", new AbilityInfo(Material.WATER_BUCKET, "Sóng Triều Cuốn Phũ",
                "Tạo cột nước cong cuộn trào về phía trước rồi giáng một đòn sấm sét nước với lực đẩy mạnh.",
                "Bán kính 3.5 + (Cấp × 0.15); Sát thương: baseDamage * (26% + 9% mỗi cấp)"));
        ABILITY_INFO.put("INFERNO_RING", new AbilityInfo(Material.MAGMA_CREAM, "Vòng Tròn Địa Ngục",
                "Tạo một vòng lửa bùng nổ lan rộng tốc độ cao trong chớp mắt rồi dập tắt ngay lập tức.",
                "Bán kính 5.0 + (Cấp × 0.15); Sát thương: baseDamage * (23% + 7% mỗi cấp)"));
        // VII. Abilities Pack Mới (10 Kỹ Năng Bổ Sung)
        ABILITY_INFO.put("FROST_LANCE", new AbilityInfo(Material.SNOWBALL, "Thương Băng Giá",
                "Mọc lên một cột băng đâm xuyên mục tiêu kèm theo 4 vòng sương giá nổ liên tiếp.",
                "Bán kính 2.2; Sát thương: baseDamage * (20% + 12% mỗi cấp) mỗi hit (4 hits)"));
        ABILITY_INFO.put("VOID_RIFT", new AbilityInfo(Material.ENDER_PEARL, "Khe Nứt Hư Không",
                "Tạo xoáy hắc ám hút hạt không gian rồi phát nổ hủy diệt 4 lần liên tiếp.",
                "Bán kính 2.0; Sát thương: baseDamage * (25% + 15% mỗi cấp) mỗi hit (4 hits)"));
        ABILITY_INFO.put("BLADE_DANCE", new AbilityInfo(Material.IRON_SWORD, "Vũ Khúc Kiếm Quang",
                "4 thanh kiếm vô hình quay quanh mục tiêu và liên tục chém vào thời điểm định sẵn.",
                "Bán kính 1.8; Sát thương: baseDamage * (20% + 14% mỗi cấp) mỗi hit (4 hits)"));
        ABILITY_INFO.put("INFERNO_PULSE", new AbilityInfo(Material.MAGMA_CREAM, "Xung Kích Địa Ngục",
                "Vòng lửa liên tục lan tỏa và bùng nổ dung nham quét qua khu vực xung quanh.",
                "Bán kính 2.4; Sát thương: baseDamage * (30% + 18% mỗi cấp) mỗi hit (3 hits)"));
        ABILITY_INFO.put("THUNDER_CASCADE", new AbilityInfo(Material.LIGHTNING_ROD, "Sấm Sét Trút Xuống",
                "Gọi 4 cột sét đánh xuống các điểm lân cận mục tiêu theo chuỗi liên hoàn chớp nhoáng.",
                "Bán kính 1.7; Sát thương: baseDamage * (22% + 16% mỗi cấp) mỗi hit (4 hits)"));
        ABILITY_INFO.put("CRIMSON_THORNS", new AbilityInfo(Material.SWEET_BERRIES, "Gai Máu Trồi Lên",
                "Mọc lên 3 vòng gai máu đỏ rực từ mặt đất nở rộng dần ra ngoài theo bán kính tăng dần.",
                "Bán kính 2.1; Sát thương: baseDamage * (28% + 20% mỗi cấp) mỗi hit (3 hits)"));
        ABILITY_INFO.put("SHADOW_STEP_SLASH", new AbilityInfo(Material.BLACK_WOOL, "Ảnh Bộ Trảm",
                "Ảnh ảo của người dùng liên tục lướt tới từ mọi hướng, vung kiếm chém 4 lần chớp nhoáng.",
                "Bán kính 1.9; Sát thương: baseDamage * (24% + 17% mỗi cấp) mỗi hit (4 hits)"));
        ABILITY_INFO.put("CELESTIAL_JUDGMENT", new AbilityInfo(Material.NETHER_STAR, "Phán Xét Tinh Tú",
                "Vòng sáng tinh tú bao quanh kết hợp 3 cột ánh sáng thiên đàng giáng thẳng xuống mục tiêu.",
                "Bán kính 1.8; Sát thương: baseDamage * (35% + 22% mỗi cấp) mỗi hit (3 hits)"));
        ABILITY_INFO.put("TOXIC_BLOOM", new AbilityInfo(Material.SPORE_BLOSSOM, "Đóa Hoa Độc Dược",
                "Đóa hoa độc nở rộ 4 đợt, tỏa ra các bào tử xanh đậm làm mục tiêu ngấm độc liên tục.",
                "Bán kính 2.0; Sát thương: baseDamage * (15% + 10% mỗi cấp) mỗi hit (4 hits)"));
        ABILITY_INFO.put("GALE_FANG", new AbilityInfo(Material.FEATHER, "Nanh Gió Cuồng Phong",
                "3 luồng nanh gió nén chặt xé gió lao thẳng qua mục tiêu từ các hướng khác nhau.",
                "Bán kính 1.6; Sát thương: baseDamage * (40% + 25% mỗi cấp) mỗi hit (3 hits)"));
        // VIII. Abilities Pack Mới 4 — 10 Kỹ Năng Bổ Sung
        ABILITY_INFO.put("GRAVITY_CRUSH", new AbilityInfo(Material.CRYING_OBSIDIAN, "Trọng Lực Nghiền Nát",
                "Một quả cầu trọng lực tối tăm hạ xuống ghim chặt mục tiêu tại chỗ, sau đó giáng xuống gây nổ diện rộng.",
                "Bán kính 3.8 + (Cấp × 0.15); Sát thương: baseDamage * (30% + 10% mỗi cấp)"));
        ABILITY_INFO.put("CHRONO_FRACTURE", new AbilityInfo(Material.CLOCK, "Rạn Nứt Thời Gian",
                "Bọc mục tiêu trong một bong bóng thời gian, kim đồng hồ quay nhanh dần rồi vỡ tung thành các vòng sóng.",
                "Bán kính 3.0 + (Cấp × 0.15); Sát thương: baseDamage * (24% + 8% mỗi cấp)"));
        ABILITY_INFO.put("OBSIDIAN_LANCE", new AbilityInfo(Material.OBSIDIAN, "Thương Hắc Diễm",
                "Một cọc đá hắc diễm 4 cạnh sắc lẹm trồi lên cực nhanh từ dưới chân mục tiêu, làm nứt mặt đất xung quanh.",
                "Chiều cao 4.0 + (Cấp × 0.1); Sát thương: baseDamage * (28% + 9% mỗi cấp)"));
        ABILITY_INFO.put("PLASMA_CASCADE", new AbilityInfo(Material.MAGENTA_DYE, "Mưa Cầu Plasma",
                "5 quả cầu plasma rơi xuống các điểm ngẫu nhiên quanh mục tiêu và lần lượt phát nổ nối tiếp nhau.",
                "Bán kính rải 4.0 + (Cấp × 0.15), nổ 1.8/quả, mỗi mục tiêu chỉ trúng 1 lần; Tổng sát thương: baseDamage * (31% + 11% mỗi cấp)"));
        ABILITY_INFO.put("WHIRLWIND_SLASH", new AbilityInfo(Material.DIAMOND_SWORD, "Trảm Cuồng Phong",
                "Người dùng xoay 2 vòng với vệt kiếm sáng quanh thân, chém trúng mọi kẻ địch trong tầm 1 lần.",
                "Bán kính 3.0 + (Cấp × 0.12), quanh bản thân; Sát thương: baseDamage * (25% + 8% mỗi cấp)"));
        ABILITY_INFO.put("RAZOR_GALE", new AbilityInfo(Material.IRON_AXE, "Nanh Gió Lưỡi Dao",
                "Phóng 3 lưỡi gió hình lưỡi liềm theo hình quạt hẹp về phía trước, xuyên qua mọi thứ trên đường bay.",
                "Tầm bay 10.0 + (Cấp × 0.2), mỗi lưỡi tính sát thương riêng (có thể trúng nhiều lưỡi); Sát thương: baseDamage * (23% + 7% mỗi cấp) / lưỡi"));
        ABILITY_INFO.put("HOLY_LANCE", new AbilityInfo(Material.BEACON, "Thương Thánh Quang",
                "Một ngọn thương ánh sáng thánh khổng lồ giáng xuống từ trên cao và nổ thành vòng tròn vàng kim.",
                "Bán kính 3.2 + (Cấp × 0.15); Sát thương: baseDamage * (34% + 13% mỗi cấp)"));
        ABILITY_INFO.put("SANDSTORM_VORTEX", new AbilityInfo(Material.SAND, "Bão Cát Xoáy",
                "Một cơn lốc cát hình thành quanh mục tiêu trong 3.5 giây, hút nhẹ vào tâm và gây Mù Lòa định kỳ.",
                "Bán kính 2.8 + (Cấp × 0.1), 7 đợt tick trong 3.5 giây; Tổng sát thương: baseDamage * (22% + 7% mỗi cấp)"));
        ABILITY_INFO.put("STATIC_OVERLOAD", new AbilityInfo(Material.REDSTONE_TORCH, "Quá Tải Tĩnh Điện",
                "Một trường điện bao trùm khu vực trong 3 giây, phóng tia chớp ngẫu nhiên và giật điện định kỳ.",
                "Bán kính 3.2 + (Cấp × 0.12), 6 đợt tick trong 3 giây; Tổng sát thương: baseDamage * (26% + 9% mỗi cấp)"));
        ABILITY_INFO.put("QUICKSAND_MAW", new AbilityInfo(Material.MUD, "Miệng Cát Lún",
                "Mặt đất quanh mục tiêu hoá thành cát lún trong 3 giây, kéo lún xuống và làm chậm liên tục.",
                "Bán kính 2.5 + (Cấp × 0.1), 6 đợt tick trong 3 giây; Tổng sát thương: baseDamage * (21% + 7% mỗi cấp)"));

        // Đơn mục tiêu
        particle("ECLIPSE_FANG", Material.PHANTOM_MEMBRANE, "Nanh Nhật Thực",
                "Hai lưỡi trăng tím khép lại. Sát thương tăng 50% khi địch còn tối đa 35% máu.", "28% + 7% × n");
        particle("COMET_LOOM", Material.NETHER_STAR, "Thiên Tinh Dệt Lưới",
                "Ba sao chổi đan vào nhau rồi lao xuống. Đứng càng xa, đòn đánh càng mạnh.", "22% + 6% × n + 2% mỗi khối (tối đa 12 khối)");
        particle("AMBER_HOURGLASS", Material.CLOCK, "Đồng Hồ Hổ Phách",
                "Đồng hồ cát xoay quanh địch. Thưởng khi mục tiêu gần như đứng yên theo chiều ngang.", "24% + 7% × n, thưởng 18% sát thương gốc");
        particle("SKY_HARPOON", Material.TRIDENT, "Lao Xuyên Không",
                "Mũi lao xanh xuyên lên từ mặt đất. Thưởng khi địch không chạm đất.", "27% + 6% × n, thưởng 22% sát thương gốc");
        particle("CINDER_MOTH", Material.BLAZE_POWDER, "Điệp Hỏa",
                "Bướm lửa vỗ cánh, gây thêm sát thương lên mục tiêu đang cháy.", "25% + 7% × n, thưởng 20% sát thương gốc");
        particle("PEARL_TIDE", Material.NAUTILUS_SHELL, "Triều Ngọc",
                "Sóng ngọc cuộn quanh địch và siết lại. Thưởng khi địch ở trong nước.", "29% + 6% × n, thưởng 25% sát thương gốc");
        particle("IVORY_CHECKMATE", Material.QUARTZ, "Chiếu Bí Bạch Ngà",
                "Khung cờ ngà thu hẹp. Địch càng nhiều giáp, đòn đánh càng mạnh.", "24% + 6% × n + 1,2% mỗi điểm giáp (tối đa 20 điểm)");
        particle("VIPER_KNOT", Material.SPIDER_EYE, "Kết Xà Độc",
                "Nút thắt lục quang siết địch. Thưởng khi mục tiêu đang trúng độc.", "26% + 7% × n, thưởng 25% sát thương gốc");
        particle("RUBY_PULSE", Material.REDSTONE, "Nhịp Tim Hồng Ngọc",
                "Trái tim đỏ đập hai nhịp. Bạn càng mất nhiều máu, đòn đánh càng mạnh.", "22% + 6% × n + tối đa 32% theo tỉ lệ máu đã mất");
        particle("NIGHT_DIAL", Material.COMPASS, "Dạ Thời Kế",
                "Kim đồng hồ tím quay trọn vòng. Thưởng vào ban đêm (13000–22999 tick).", "26% + 6% × n, thưởng 16% sát thương gốc");

        // Sát thương lan
        particle("SAKURA_FAN", Material.CHERRY_SAPLING, "Phiến Anh Đào",
                "Sáu cánh hoa bung nở. Lan 90% sát thương tới tối đa 6 quái trong 2 khối.", "25% + 5% × n");
        particle("THUNDER_COMPASS", Material.LIGHTNING_ROD, "La Bàn Lôi Quang",
                "Bốn tia sét vươn dài. Lan 45% sát thương tới tối đa 6 quái trong 4 khối.", "22% + 5% × n");
        particle("MAGMA_CROWN", Material.GOLDEN_HELMET, "Vương Miện Dung Nham",
                "Vương miện lửa giáng xuống. Lan 100% sát thương tới tối đa 6 quái trong 1,5 khối.", "31% + 6% × n");
        particle("ORBITAL_HARP", Material.NOTE_BLOCK, "Đàn Sao Quỹ Đạo",
                "Sáu dây đàn tím rung và tỏa ra. Lan 65% sát thương tới tối đa 6 quái trong 3 khối.", "26% + 5% × n");

        // Hỗ trợ người sử dụng
        particle("ZEPHYR_WINGS", Material.FEATHER, "Cánh Gió Tây",
                "Đôi cánh xanh ngọc mở sau lưng, tăng tốc chạy cho bạn.", "Tốc độ I: 40 + 5 × n tick");
        particle("JADE_CITADEL", Material.EMERALD, "Thành Ngọc Bích",
                "Sáu tấm khiên lục giác xoay quanh bạn, giảm sát thương nhận vào.", "Kháng sát thương I: 25 + 4 × n tick");
        particle("SPRING_CHALICE", Material.GOLDEN_APPLE, "Chén Suối Xuân",
                "Ánh xanh vàng xoắn thành chiếc chén, hồi máu dần cho bạn.", "Hồi phục I: 60 + 10 × n tick");
        particle("PHOENIX_MANTLE", Material.MAGMA_CREAM, "Áo Choàng Phượng Hoàng",
                "Năm lông đuôi phượng xòe ra sau lưng, dập lửa và bảo vệ bạn khỏi lửa.", "Kháng lửa I: 50 + 10 × n tick");
        particle("CLOUD_STAIR", Material.WHITE_WOOL, "Thang Mây",
                "Thang xoắn bằng mây giúp bạn nhảy cao và tiếp đất nhẹ.", "Nhảy cao I: 50 + 5 × n tick; rơi chậm I: 70 + 5 × n tick");
        particle("DEW_BELL", Material.BELL, "Chuông Sương Mai",
                "Chuông pha lê đung đưa, giải độc và giúp bạn thở dưới nước.", "Thở dưới nước I: 80 + 10 × n tick");
    }

    private static void particle(String id, Material icon, String name, String description, String formula) {
        ABILITY_INFO.put(id, new AbilityInfo(icon, name, description, formula + ". n = cấp − 1 (0–9)."));
    }

    // ================== IMPLEMENT KHUNG CỦA AbstractPaginatedGui ==================

    @Override
    protected List<String> loadEntries(Player player) {
        return new ArrayList<>(ABILITY_INFO.keySet());
    }


    @Override
    protected ItemStack renderEntry(Player player, String key) {
        ItemStack heldItem = player.getInventory().getItemInMainHand();
        boolean hasItem = heldItem != null && heldItem.getType() != Material.AIR;
        return buildAbilityItem(hasItem ? heldItem : null, key);
    }

    @Override
    protected void onEntryClick(Player player, String key, InventoryClickEvent event) {
        AbilityInfo info = ABILITY_INFO.get(key);
        ItemStack heldItem = player.getInventory().getItemInMainHand();
        if (heldItem == null || heldItem.getType() == Material.AIR) {
            player.sendMessage(ChatColor.RED + "Bạn cần cầm 1 vật phẩm ở tay chính trước khi chỉnh sửa kỹ năng!");
            return;
        }

        // Shift + Click: gỡ bỏ kỹ năng ngay lập tức (đặt tỉ lệ về 0%), không cần nhập chat.
        if (event.isShiftClick()) {
            String[] current = readAbilityEntry(heldItem, key);
            int level = 1;
            if (current != null) {
                try {
                    level = Integer.parseInt(current[0]);
                } catch (NumberFormatException ignored) {
                    level = 1;
                }
            }
            AbilityData.setAbility(heldItem, key, level, 0.0);
            AbilityLore.updateLore(heldItem);
            player.sendMessage(ChatColor.RED + "Đã gỡ bỏ kỹ năng " + ChatColor.AQUA + info.displayName
                    + ChatColor.RED + " khỏi vật phẩm đang cầm.");
            INSTANCE.open(player);
            return;
        }

        // Click thường: mở khung chat để nhập "<cấp độ> <tỉ lệ>".
        player.closeInventory();
        player.sendMessage(ChatColor.GREEN + "» Nhập " + ChatColor.WHITE + "cấp độ và tỉ lệ (%)"
                + ChatColor.GREEN + " cho " + ChatColor.AQUA + info.displayName
                + ChatColor.GREEN + " vào khung chat, theo định dạng:");
        player.sendMessage(ChatColor.YELLOW + "<cấp độ> <tỉ lệ>" + ChatColor.GRAY + "   (VD: "
                + ChatColor.WHITE + "4 20" + ChatColor.GRAY + " = cấp 4, 20% tỉ lệ)");
        player.sendMessage(ChatColor.GRAY + "Gõ " + ChatColor.RED + CANCEL_KEYWORD
                + ChatColor.GRAY + " để huỷ.");
        GUIListener.requestChatInput(player, CANCEL_KEYWORD,
                message -> handleAbilityInput(player, key, message),
                () -> {
                    player.sendMessage(ChatColor.RED + "Đã huỷ nhập kỹ năng.");
                    INSTANCE.open(player);
                });
    }

    // ================== PHẦN NGHIỆP VỤ ==================

    private static void handleAbilityInput(Player player, String key, String message) {
        ItemStack heldItem = player.getInventory().getItemInMainHand();
        if (heldItem == null || heldItem.getType() == Material.AIR) {
            player.sendMessage(ChatColor.RED + "Bạn không còn cầm vật phẩm nào, đã huỷ thao tác.");
            INSTANCE.open(player);
            return;
        }
        String[] parts = message.trim().split("\\s+");
        if (parts.length != 2) {
            player.sendMessage(ChatColor.RED + "Sai định dạng! Vui lòng nhập theo dạng "
                    + ChatColor.WHITE + "<cấp độ> <tỉ lệ>" + ChatColor.RED + " (VD: " + ChatColor.WHITE
                    + "4 2" + ChatColor.RED + ").");
            INSTANCE.open(player);
            return;
        }
        int level;
        double chance;
        try {
            level = Integer.parseInt(parts[0]);
            chance = Double.parseDouble(parts[1]);
        } catch (NumberFormatException ex) {
            player.sendMessage(ChatColor.RED + "Giá trị không hợp lệ! Tỉ lệ phải là số, cấp độ phải là số nguyên.");
            INSTANCE.open(player);
            return;
        }
        if (chance < 0 || chance > 100) {
            player.sendMessage(ChatColor.RED + "Tỉ lệ phải nằm trong khoảng 0 - 100.");
            INSTANCE.open(player);
            return;
        }
        if (level < 1) {
            player.sendMessage(ChatColor.RED + "Cấp độ phải từ 1 trở lên.");
            INSTANCE.open(player);
            return;
        }
        AbilityData.setAbility(heldItem, key, level, chance);
        AbilityLore.updateLore(heldItem);
        AbilityInfo info = ABILITY_INFO.get(key);
        String displayName = (info != null) ? info.displayName : key;
        player.sendMessage(ChatColor.GREEN + "Đã đặt " + ChatColor.AQUA + displayName
                + ChatColor.GREEN + " = " + ChatColor.WHITE + "Cấp " + level
                + ChatColor.GREEN + ", Tỉ lệ " + ChatColor.WHITE + trimNumber(chance) + "%"
                + ChatColor.GREEN + " cho vật phẩm đang cầm.");
        INSTANCE.open(player);
    }

    /**
     * Vẽ ItemStack đại diện cho 1 kỹ năng: tên, mô tả (lore), thông tin sát thương/hiệu ứng,
     * giá trị hiện tại đang gắn trên vật phẩm (nếu có), và hướng dẫn thao tác.
     */
    private static ItemStack buildAbilityItem(ItemStack heldItem, String key) {
        AbilityInfo info = ABILITY_INFO.get(key);
        ItemStack item = new ItemStack(info.icon);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(ChatColor.AQUA + "" + ChatColor.BOLD + info.displayName);
            List<String> lore = new ArrayList<>();

            for (String line : wrapText(info.lore, 40)) {
                lore.add(ChatColor.GRAY + line);
            }
            lore.add("");
            lore.add(ChatColor.GOLD + "Sát thương / Hiệu ứng:");
            for (String line : wrapText(info.damageInfo, 40)) {
                lore.add(ChatColor.YELLOW + line);
            }
            lore.add("");

            String[] current = readAbilityEntry(heldItem, key);
            if (current == null) {
                lore.add(ChatColor.DARK_GRAY + "➤ Hiện tại: Chưa kích hoạt");
            } else {
                double chanceVal = parseDoubleSafe(current[1]);
                if (chanceVal <= 0) {
                    lore.add(ChatColor.DARK_GRAY + "➤ Hiện tại: Đã tắt (0%)");
                } else {
                    lore.add(ChatColor.LIGHT_PURPLE + "➤ Hiện tại: " + ChatColor.WHITE
                            + "Cấp " + current[0] + ChatColor.GRAY + " - " + ChatColor.WHITE
                            + trimNumber(chanceVal) + "%");
                }
            }
            lore.add("");
            lore.add(ChatColor.GREEN + "✎ Click: nhập tỉ lệ % và cấp độ");
            lore.add(ChatColor.RED + "⇧ Shift+Click: Gỡ bỏ kỹ năng");

            meta.setLore(lore);
            item.setItemMeta(meta);
        }
        return item;
    }

    /**
     * Đọc entry "CẤP:TỈ_LỆ" hiện tại của 1 kỹ năng trên vật phẩm, dựa trên chuỗi
     * "TÊN:CẤP:TỈ_LỆ" mà AbilityData lưu trữ. Trả về null nếu vật phẩm null hoặc
     * chưa từng gắn kỹ năng này.
     */
    private static String[] readAbilityEntry(ItemStack item, String key) {
        if (item == null) return null;
        List<String> entries = AbilityData.getAbilityList(item);
        String prefix = key.toUpperCase() + ":";
        for (String entry : entries) {
            if (entry.startsWith(prefix)) {
                String[] parts = entry.split(":");
                if (parts.length >= 3) {
                    return new String[]{parts[1], parts[2]};
                }
            }
        }
        return null;
    }

    private static double parseDoubleSafe(String raw) {
        try {
            return Double.parseDouble(raw);
        } catch (NumberFormatException ex) {
            return 0.0;
        }
    }

    private static String trimNumber(double value) {
        if (!Double.isInfinite(value) && !Double.isNaN(value) && value == Math.rint(value)) {
            return String.valueOf((long) value);
        }
        return String.valueOf(value);
    }

    /**
     * Bẻ dòng chữ dài thành nhiều dòng lore ngắn hơn (theo từ, không cắt giữa chữ),
     * để lore hiển thị gọn gàng trong inventory thay vì tràn 1 dòng cực dài.
     */
    private static List<String> wrapText(String text, int maxLineLength) {
        List<String> lines = new ArrayList<>();
        if (text == null || text.isEmpty()) return lines;
        String[] words = text.split(" ");
        StringBuilder current = new StringBuilder();
        for (String word : words) {
            if (current.length() > 0 && current.length() + 1 + word.length() > maxLineLength) {
                lines.add(current.toString());
                current = new StringBuilder();
            }
            if (current.length() > 0) current.append(" ");
            current.append(word);
        }
        if (current.length() > 0) lines.add(current.toString());
        return lines;
    }

    /**
     * Thông tin hiển thị cho từng kỹ năng trong GUI.
     */
    private static class AbilityInfo {
        final Material icon;
        final String displayName;
        final String lore;
        final String damageInfo;

        AbilityInfo(Material icon, String displayName, String lore, String damageInfo) {
            this.icon = icon;
            this.displayName = displayName;
            this.lore = lore;
            this.damageInfo = damageInfo;
        }
    }
}
