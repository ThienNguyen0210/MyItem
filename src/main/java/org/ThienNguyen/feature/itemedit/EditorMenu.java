package org.ThienNguyen.feature.itemedit;

import org.ThienNguyen.Main;
import org.ThienNguyen.core.config.PluginConfigs.Key;
import org.ThienNguyen.ui.GUIListener;
import org.ThienNguyen.ui.MenuView;
import org.bukkit.Material;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public final class EditorMenu {
    public static void open(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) { sender.sendMessage("Players only"); return; }
        if (player.getInventory().getItemInMainHand().getType().isAir()) { player.sendMessage("§cCầm vật phẩm cần chỉnh."); return; }
        var cfg = Main.getInstance().config(Key.EDITOR);
        try {
            MenuView menu = new MenuView(player, cfg, cfg.getString("title", "MyItem"), true);
            var buttons = cfg.getConfigurationSection("buttons");
            if (buttons == null) throw new IllegalArgumentException("buttons");
            for (String id : buttons.getKeys(false)) {
                String path = "buttons." + id;
                menu.bind(cfg.getInt(path + ".slot", -1), MenuView.icon(cfg, path, Material.PAPER, id), event -> {
                    boolean remove = event.isRightClick();
                    player.closeInventory();
                    switch (id) {
                        case "stats", "element", "ability", "socket", "upgrade", "history" -> player.performCommand("myitem:myitem " + id);
                        case "effect" -> player.performCommand("myitem:myitem buff");
                        case "lore" -> ask(player, "myitem lore", "add <text> | set <line> <text> | remove <line> | insert <line> <text>");
                        case "name" -> ask(player, "myitem name", "Tên mới");
                        case "skill" -> ask(player, remove ? "myitem skill remove" : "myitem skill add", remove ? "Tên kỹ năng" : "<type> <name> <trigger> <cooldown> <level>");
                        case "set" -> ask(player, "myitem set", "ID bộ hoặc none");
                        case "passive" -> ask(player, remove ? "myitem passive unbind" : "myitem passive bind", "ID nội tại");
                    }
                });
            }
            menu.show();
        } catch (IllegalArgumentException ex) { player.sendMessage("§ceditor.yml: " + ex.getMessage()); }
    }
    private static void ask(Player player, String prefix, String hint) {
        player.sendMessage("§e" + hint + " §7(cancel để hủy)");
        GUIListener.requestChatInput(player, "cancel", message -> {
            if (!message.isBlank()) player.performCommand("myitem:" + prefix + " " + message);
        }, () -> player.sendMessage("§7Đã hủy."));
    }
}
