package org.ThienNguyen.feature.history;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import org.ThienNguyen.Main;
import org.bukkit.NamespacedKey;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;

/** A bounded log travels with the item, including after trading or restarting. */
public final class ItemHistory {
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private ItemHistory() {}
    private static NamespacedKey key() { return new NamespacedKey(Main.getInstance(), "item_history"); }

    public static void add(Player player, ItemStack item, String action) {
        if (item == null || item.getType().isAir()) return;
        int limit = Math.clamp(Main.getInstance().getConfig().getInt("history-limit", 20), 0, 100);
        if (limit == 0) return;
        item.editMeta(meta -> {
            var data = meta.getPersistentDataContainer();
            String log = data.getOrDefault(key(), PersistentDataType.STRING, "");
            String entry = TIME.format(LocalDateTime.now()) + " | " + player.getName() + " | " + action;
            var lines = new ArrayList<>(log.lines().toList());
            lines.add(entry.replace('\n', ' '));
            data.set(key(), PersistentDataType.STRING,
                    String.join("\n", lines.subList(Math.max(0, lines.size() - limit), lines.size())));
        });
    }

    public static void changed(Player player, ItemStack before, String action) {
        ItemStack after = player.getInventory().getItemInMainHand();
        if (before.equals(after)) return;
        var previous = after.clone();
        add(player, after, action);
        org.ThienNguyen.ui.MenuView.syncHistory(player, previous);
    }

    public static void show(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) { sender.sendMessage("Players only."); return; }
        ItemStack item = player.getInventory().getItemInMainHand();
        String log = !item.hasItemMeta() ? "" : item.getItemMeta().getPersistentDataContainer()
                .getOrDefault(key(), PersistentDataType.STRING, "");
        if (log.isBlank()) { player.sendMessage("§7Chưa có lịch sử trên vật phẩm này."); return; }
        player.sendMessage("§6MyItem • Lịch sử vật phẩm");
        log.lines().forEach(line -> player.sendMessage("§7" + line));
    }
}
