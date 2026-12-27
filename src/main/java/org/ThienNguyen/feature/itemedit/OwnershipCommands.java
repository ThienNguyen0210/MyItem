package org.ThienNguyen.feature.itemedit;

import java.util.ArrayList;
import java.util.List;
import org.ThienNguyen.Main;
import org.ThienNguyen.command.FeatureCommands;
import org.ThienNguyen.feature.combat.CombatCacheListener;
import org.ThienNguyen.feature.lore.LoreGenerator;
import org.bukkit.NamespacedKey;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

public final class OwnershipCommands extends FeatureCommands {
    public OwnershipCommands(Main plugin) {
        super(plugin);
    }

    public void addOwner(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) return;
        if (args.length < 2) {
            player.sendMessage(PFX_ERR + "Usage: §f/mi owner-tag <player1,player2,...>");
            return;
        }
        ItemStack item = player.getInventory().getItemInMainHand();
        if (item == null || item.getType().isAir()) {
            player.sendMessage(PFX_ERR + "You must be holding an item in your main hand.");
            return;
        }
        String owners = args[1].toLowerCase().trim();
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return;
        NamespacedKey ownerKey = new NamespacedKey(plugin, "owner_tag");
        meta.getPersistentDataContainer().set(ownerKey, PersistentDataType.STRING, owners);
        item.setItemMeta(meta);
        LoreGenerator.rebuild(item);
        CombatCacheListener.refreshCache(player);
        player.sendMessage(PFX_OK + "Applied owner tag(s): §e" + owners);
    }

    public void removeOwner(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) return;
        if (args.length < 2) {
            player.sendMessage(PFX_ERR + "Usage: §f/mi del-tag <player>");
            return;
        }
        ItemStack item = player.getInventory().getItemInMainHand();
        if (item == null || item.getType().isAir()) {
            player.sendMessage(PFX_ERR + "You must be holding an item in your main hand.");
            return;
        }
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return;
        NamespacedKey ownerKey = new NamespacedKey(plugin, "owner_tag");
        String owners = meta.getPersistentDataContainer().get(ownerKey, PersistentDataType.STRING);
        if (owners == null || owners.isEmpty()) {
            player.sendMessage(PFX_WRN + "This item has no owner tag.");
            return;
        }
        String target = args[1].trim();
        List<String> remaining = new ArrayList<>();
        boolean found = false;
        for (String owner : owners.split(",")) {
            String trimmed = owner.trim();
            if (trimmed.isEmpty()) continue;
            if (trimmed.equalsIgnoreCase(target)) {
                found = true;
                continue;
            }
            remaining.add(trimmed);
        }
        if (!found) {
            player.sendMessage(PFX_WRN + "§e" + target + " §7is not on this item's owner tag.");
            return;
        }
        if (remaining.isEmpty()) {
            meta.getPersistentDataContainer().remove(ownerKey);
        } else {
            meta.getPersistentDataContainer().set(ownerKey, PersistentDataType.STRING, String.join(",", remaining));
        }
        item.setItemMeta(meta);
        LoreGenerator.rebuild(item);
        CombatCacheListener.refreshCache(player);
        player.sendMessage(PFX_OK + "Removed owner tag: §e" + target);
    }
}
