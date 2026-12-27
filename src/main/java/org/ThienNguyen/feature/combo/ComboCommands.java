package org.ThienNguyen.feature.combo;

import org.ThienNguyen.Main;
import org.ThienNguyen.command.FeatureCommands;
import org.bukkit.NamespacedKey;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

public final class ComboCommands extends FeatureCommands {
    private final NamespacedKey comboKey;

    public ComboCommands(Main plugin) {
        super(plugin);
        comboKey = new NamespacedKey(plugin, "combo_id");
    }

    public void combo(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) return;
        if (args.length >= 2) {
            String subAction = args[1].toLowerCase();
            ItemStack item = player.getInventory().getItemInMainHand();
            if (item == null || item.getType().isAir()) {
                player.sendMessage(PFX_ERR + "You must be holding an item in your main hand.");
                return;
            }
            ItemMeta meta = item.getItemMeta();
            if (meta == null) return;
            switch (subAction) {
                case "add" -> {
                    if (args.length < 3) {
                        player.sendMessage(PFX_ERR + "Usage: §f/mi ic add <id>");
                        return;
                    }
                    String id = args[2];
                    meta.getPersistentDataContainer().set(comboKey, PersistentDataType.STRING, id);
                    item.setItemMeta(meta);
                    player.sendMessage(PFX_OK + "Combo ID §e" + id + " §7bound to item.");
                }
                case "unadd" -> {
                    if (meta.getPersistentDataContainer().has(comboKey, PersistentDataType.STRING)) {
                        meta.getPersistentDataContainer().remove(comboKey);
                        item.setItemMeta(meta);
                        player.sendMessage(PFX_OK + "Combo ID removed from item.");
                    } else {
                        player.sendMessage(PFX_WRN + "This item has no Combo ID attached.");
                    }
                }
                default -> player.sendMessage(PFX_ERR + "Usage: §f/mi ic <add|unadd> [id]");
            }
        } else {
            player.sendMessage(PFX_ERR + "Usage: §f/mi ic <add|unadd> [id]");
        }
    }
}
