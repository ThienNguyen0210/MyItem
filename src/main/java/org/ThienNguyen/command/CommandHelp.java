package org.ThienNguyen.command;

import java.util.ArrayList;
import java.util.List;
import org.bukkit.command.CommandSender;

final class CommandHelp {
    private static final int PAGE_SIZE = 5;
    private static final List<String> LINES = buildLines();

    private CommandHelp() {}

    private static List<String> buildLines() {
        List<String> helpLines = new ArrayList<>();
        String miPrefix = "§8[§4§l?§8]§3 /mi ";
        String rpgPrefix = "§8[§4§l?§8]§3 /rpginv ";
        // Thao tác thường dùng khi chơi
        helpLines.add(rpgPrefix + "§7- Mở kho đồ trang sức cá nhân");
        helpLines.add(miPrefix + "roll [all|số lượng|claim] §7- Kéo thả để giám định hoặc nhận đồ chờ");
        helpLines.add(miPrefix + "upgrade §7- Mở giao diện Cường Hóa");
        helpLines.add(miPrefix + "socket §7- Khoan, khảm hoặc tháo ngọc");
        helpLines.add(miPrefix + "forge §7- Lò Rồng và các bước phát triển đồ");

        // Tìm, so sánh và phát triển trang bị
        helpLines.add(miPrefix + "compare [offhand|1-9] §7- Mở bảng so sánh trang bị");
        helpLines.add(miPrefix + "hunt §7- Nguồn đồ, bảo hiểm và tiến độ bộ");
        helpLines.add(miPrefix + "craft [id] §7- Công thức chế tạo");
        helpLines.add(miPrefix + "salvage §7- Phân rã di vật lấy mảnh");
        helpLines.add(miPrefix + "reforge §7- Xem giá và xác nhận tẩy luyện");
        helpLines.add(miPrefix + "tiers info §7- Xem thưởng của vật phẩm");
        helpLines.add(miPrefix + "ascend §7- Nâng phẩm chất bằng nguyên liệu");
        helpLines.add(miPrefix + "upgrade transfer §7- Mở giao diện Chuyển Hóa Cấp Độ");
        helpLines.add("§b/elements [codex] §7- Hồ sơ và bách khoa nguyên tố");
        helpLines.add(miPrefix + "tiers list §7- Danh sách phẩm chất");
        helpLines.add(miPrefix + "history §7- Lịch sử vật phẩm");

        // Kho và chỉnh sửa vật phẩm thường dùng
        helpLines.add(miPrefix + "browse [TYPE] §7- Mở kho /mi list [TYPE]");
        helpLines.add(miPrefix + "get TYPE ID [amount] §7- Lấy đồ cho mình");
        helpLines.add(miPrefix + "give TYPE ID [player] [amount] §7- Cấp đồ từ kho");
        helpLines.add(miPrefix + "edit §7- Chỉnh món cầm tay");
        helpLines.add(miPrefix + "stats <loại> <số|min-max|?> [slot] §7- /mi stats damage ?? → 10–99");
        helpLines.add(miPrefix + "name <tên> §7- Đổi tên vật phẩm");
        helpLines.add(miPrefix + "lore <add|set|insert|remove|copy|paste> ... §7- Sửa lore");
        helpLines.add(miPrefix + "create TYPE ID [MATERIAL] §7- Tạo mẫu Storage");
        helpLines.add(miPrefix + "edit TYPE ID §7- Lấy bản sửa từ kho (tay trống)");
        helpLines.add(miPrefix + "save TYPE ID [confirm] §7- Lưu vào items/<TYPE>.yml");
        helpLines.add(miPrefix + "template <type> <id> [player] §7- Tạo vật phẩm");
        helpLines.add(miPrefix + "checkitem §7- Kiểm tra data vật phẩm");

        // Phẩm chất, nguyên tố và kỹ năng
        helpLines.add(miPrefix + "tiers add <tiers> §7- Gán phẩm chất, ví dụ: /mi tiers add legend");
        helpLines.add(miPrefix + "tiers random §7- Gán phẩm chất ngẫu nhiên");
        helpLines.add(miPrefix + "tiers refresh §7- Cập nhật hiển thị phẩm chất");
        helpLines.add(miPrefix + "tiers reroll §7- Bốc lại dòng thưởng");
        helpLines.add(miPrefix + "tiers none §7- Gỡ phẩm chất");
        helpLines.add(miPrefix + "element <attack|defense> <id> <lv> §7- Cường hóa nguyên tố");
        helpLines.add(miPrefix + "ability <tên> <lv> <%> §7- Gán nội tại");
        helpLines.add(miPrefix + "skill add <type> <tên> <trig> <cd> <lv>");
        helpLines.add(miPrefix + "skill remove <tên> §7- Gỡ kỹ năng khỏi item");
        helpLines.add(miPrefix + "effect buff <tên> <lv> §7- Gán hiệu ứng tốt");
        helpLines.add(miPrefix + "effect debuff <tên> <lv> §7- Gán hiệu ứng xấu");
        helpLines.add(miPrefix + "passive <bind/unbind> <id> §7- Thêm nội tại cho item");
        helpLines.add(miPrefix + "set <id|none> §7- Gắn bộ trang bị");
        helpLines.add(miPrefix + "enchant <enchant> <level> §7- Enchant item");

        // Tùy chỉnh và cấp vật phẩm chuyên biệt
        helpLines.add(miPrefix + "loreformat <id> §7- Áp dụng mẫu lore");
        helpLines.add(miPrefix + "material <loại> §7- Đổi vật liệu");
        helpLines.add(miPrefix + "model <id> §7- Đặt CustomModelData");
        helpLines.add(miPrefix + "unbreakable §7- Làm item không hỏng");
        helpLines.add(miPrefix + "attribute <add|remove> <attr> ... §7- Thuộc tính gốc");
        helpLines.add(miPrefix + "flag hide <flag> <true|false> §7- Ẩn flags vật phẩm");
        helpLines.add(miPrefix + "owner add <tên_người_chơi> §7- Gắn nhãn sở hữu item cho người chơi §c§lNEW");
        helpLines.add(miPrefix + "owner remove <player> §7- Xóa nhãn sở hữu khỏi item trên tay §c§lNEW");
        helpLines.add(miPrefix + "expire <time> §7- Thiết lập hạn sử dụng cho vật phẩm");
        helpLines.add(miPrefix + "upgrade gem <id> <player> <amount> §7- lấy đá cường hoá");
        helpLines.add(miPrefix + "upgrade amulet <player> <amount> §7- Lấy bùa hộ mệnh");
        helpLines.add(miPrefix + "consume give <id> <amount> <player> §7- Vật phẩm tiêu thụ");
        helpLines.add(rpgPrefix + "type <id> §7- Gán loại trang sức cầm tay");
        helpLines.add(rpgPrefix + "untype §7- Xóa loại trang sức khỏi item");
        helpLines.add(miPrefix + "particle add <id> §7- gắn các hạt particle cho item");
        helpLines.add(miPrefix + "particle remove §7- gỡ particle");
        helpLines.add(miPrefix + "tooltip <add|undo> [id] §7- Thêm tooltip cho item cầm tay (cần resourcepack)");
        helpLines.add(miPrefix + "dye-color <r> <g> <b> §7- Đổi mã màu RGB cho áo da §c§lNEW");
        helpLines.add(miPrefix + "ic <add|unadd> [id] §7- Thêm item đi theo combo chỉnh trong config/items/combos.yml");
        helpLines.add(miPrefix + "evo <entity> <amount> <TYPE/ID> §7- Tiến hoá cho item");
        helpLines.add(miPrefix + "shield <id> [self|target|player] §7- Cấp khiên");
        helpLines.add(miPrefix + "gemstone give <typegem> <id> <p> <amt> §7- Gem cũ");

        // Quản trị, đồng bộ và dữ liệu cũ
        helpLines.add(miPrefix + "validate §7- Kiểm tra YAML");
        helpLines.add(miPrefix + "reload §7- Nạp lại toàn bộ config");
        helpLines.add(miPrefix + "storage reload §7- Đọc lại items/");
        helpLines.add(miPrefix + "elementdebug [on|off|self|target|player] §7- Kiểm tra nguyên tố");
        helpLines.add(miPrefix + "sync check §7- kiểm tra mã station và version item ");
        helpLines.add(miPrefix + "sync addcode §7- thêm mã code cho item cầm tay và biến nó thành dạng có thể sửa mọi noi ");
        helpLines.add(miPrefix + "sync update §7- cập nhật chỉ số , lore các item có cùng mã station khác ");
        helpLines.add(miPrefix + "sync clear §7- xoá mã station item cầm tay  ");
        helpLines.add(miPrefix + "delete TYPE ID confirm §7- Xóa mẫu khỏi kho");
        helpLines.add(miPrefix + "storage import TYPE ID §7- Chép ID SQLite sang kho");
        helpLines.add(miPrefix + "legacy delete ID confirm §7- Xóa ID SQLite cũ");
        return List.copyOf(helpLines);
    }

    private static boolean visible(CommandSender sender,String line) {
        String usage = line.substring(line.indexOf('/')+1).split(" §7-",2)[0];
        String[] parts = usage.split(" ");
        if (parts[0].equals("rpginv")) return sender.hasPermission("myitem.rpginv") && (parts.length==1
                || sender.hasPermission("myitem.jewelry.edit") || sender.hasPermission("myitem.admin"));
        if (parts[0].equals("elements")) return sender.hasPermission("myitem.elements");
        String[] args = java.util.Arrays.copyOfRange(parts,1,parts.length);
        return MyItemRouter.permitted(sender,CommandSyntax.expand(args),false);
    }
    static int pages(CommandSender sender) {
        return Math.max(1, ((int) LINES.stream().filter(line -> visible(sender,line)).count()+PAGE_SIZE-1)/PAGE_SIZE);
    }
    static void send(CommandSender sender, int page) {
        var lines = LINES.stream().filter(line -> visible(sender,line)).toList();
        int maxPages = Math.max(1,(lines.size()+PAGE_SIZE-1)/PAGE_SIZE);
        if (page < 1 || page > maxPages) page = 1;
        sender.sendMessage("§3MyItem §7• Trang " + page + "/" + maxPages + " • /mi help <trang>");
        int start = (page - 1) * PAGE_SIZE;
        int end = Math.min(start + PAGE_SIZE, lines.size());
        for (int i = start; i < end; i++) {
            sender.sendMessage(lines.get(i));
        }
        sender.sendMessage("§7[§b◀§7]§8§m ----------------------------§7 [§b▶§7]");
    }
}
