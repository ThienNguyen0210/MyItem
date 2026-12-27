package org.ThienNguyen.feature.gem;

import java.util.*;
import org.ThienNguyen.Main;
import org.ThienNguyen.core.config.PluginConfigs.Key;
import org.ThienNguyen.feature.combat.CombatCacheListener;
import org.ThienNguyen.feature.history.ItemHistory;
import org.ThienNguyen.ui.MenuView;
import org.ThienNguyen.ui.PageMenu;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;

/** Shows copies only: the real equipment and tools stay in their inventory slots. */
public final class SocketMenu {
    private static String tag(ItemStack stack, String field) {
        if (stack == null || !stack.hasItemMeta()) return "";
        return stack.getItemMeta().getPersistentDataContainer().getOrDefault(
                new NamespacedKey(Main.getInstance(), field), PersistentDataType.STRING, "");
    }

    public static void open(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) { sender.sendMessage("Players only"); return; }
        var held = player.getInventory().getItemInMainHand();
        if (held.getType().isAir() || held.getAmount() != 1 || !tag(held, "gem_item_type").isEmpty()) {
            player.sendMessage("§cCầm đúng một trang bị cần thao tác."); return;
        }
        var cfg = Main.getInstance().config(Key.SOCKET);
        try {
            MenuView menu = new MenuView(player, cfg, cfg.getString("title", "Sockets"), true);
            menu.bind(cfg.getInt("held", 4), held.clone(), event -> {});
            var buttons = cfg.getConfigurationSection("buttons");
            if (buttons == null) throw new IllegalArgumentException("buttons");
            for (String kind : buttons.getKeys(false)) {
                String path = "buttons." + kind;
                menu.bind(cfg.getInt(path + ".slot", -1), MenuView.icon(cfg, path, Material.PAPER, kind),
                        event -> select(player, kind, 0));
            }
            menu.show();
        } catch (IllegalArgumentException invalid) { player.sendMessage("§csocket.yml: " + invalid.getMessage()); }
    }

    private record Tool(int slot, ItemStack copy) {}
    private static void select(Player player, String kind, int page) {
        var inventory = player.getInventory();
        List<Tool> tools = new ArrayList<>();
        for (int slot = 0; slot < inventory.getStorageContents().length; slot++) {
            ItemStack item = inventory.getItem(slot);
            if (slot != inventory.getHeldItemSlot() && kind.equals(tag(item, "gem_item_type"))) tools.add(new Tool(slot, item.clone()));
        }
        if (tools.isEmpty()) { player.sendMessage("§eKhông có vật phẩm phù hợp: " + kind); return; }
        PageMenu.open(player, "socket", kind, page, tools, tool -> {
            ItemStack display = tool.copy().clone();
            String id = tag(display, "gem_item_id");
            display.editMeta(meta -> {
                List<String> lore = meta.hasLore() ? new ArrayList<>(meta.getLore()) : new ArrayList<>();
                if (kind.equals("DRILL")) {
                    String path = GemType.resolveDrillPath(id);
                    if (path != null) lore.add("§6Phí: " + Main.getInstance().getGemTypeConfig().getDouble(path + ".cost") + "$");
                }
                lore.add("§eNhấn để sử dụng 1 vật phẩm");
                meta.setLore(lore);
            });
            return display;
        }, (tool, event) -> {
            if (!player.hasPermission("myitem.admin") && !player.hasPermission("myitem.socket")) return;
            ItemStack actual = inventory.getItem(tool.slot());
            if (actual == null || !actual.equals(tool.copy()) || inventory.getHeldItemSlot() == tool.slot()) {
                player.closeInventory(); player.sendMessage("§cDụng cụ đã thay đổi."); return;
            }
            player.closeInventory();
            ItemStack target = inventory.getItemInMainHand();
            ItemStack before = target.clone();
            switch (kind) {
                case "DRILL" -> new SocketDrillListener().apply(player, target, actual);
                case "GEMSTONE" -> new GemInsertListener().apply(player, target, actual);
                case "REMOVER" -> new GemRemovalListener().apply(player, target, actual);
                case "SOCKET_REMOVER" -> new SocketRemoval().apply(player, target, actual);
                default -> { return; }
            }
            if (actual.getAmount() <= 0) inventory.clear(tool.slot());
            if (!target.equals(before)) ItemHistory.add(player, target, kind + " " + tag(tool.copy(), "gem_item_id"));
            CombatCacheListener.refreshCache(player);
        }, next -> select(player, kind, next), () -> open(player, new String[0]));
    }
}
