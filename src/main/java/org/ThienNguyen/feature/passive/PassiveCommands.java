package org.ThienNguyen.feature.passive;

import java.util.ArrayList;
import java.util.List;
import org.ThienNguyen.Main;
import org.ThienNguyen.command.FeatureCommands;
import org.ThienNguyen.feature.combat.CombatCacheListener;
import org.ThienNguyen.feature.lore.LoreGenerator;
import org.ThienNguyen.feature.passive.editor.gui.PassiveListMenu;
import org.bukkit.NamespacedKey;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

public final class PassiveCommands extends FeatureCommands {
    public PassiveCommands(Main plugin) {
        super(plugin);
    }

    public void passive(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) return;
        if (args.length < 2) {
            new PassiveListMenu(player).open();
            return;
        }
        if (args[1].equalsIgnoreCase("help")) {
            player.sendMessage(PFX + "Usage:");
            player.sendMessage("  §f/mi passive §7— Open the passive editor GUI");
            player.sendMessage("  §f/mi passive bind <id> §7— Bind a passive to held item");
            player.sendMessage("  §f/mi passive unbind <id> §7— Unbind a passive from held item");
            return;
        }
        String action = args[1].toLowerCase();
        ItemStack item = player.getInventory().getItemInMainHand();
        if (item == null || item.getType().isAir()) {
            player.sendMessage(PFX_ERR + "You must be holding an item in your main hand.");
            return;
        }
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return;
        NamespacedKey passiveKey = new NamespacedKey(plugin, "passive_ids");
        String oldData = meta.getPersistentDataContainer().get(passiveKey, PersistentDataType.STRING);
        if (oldData == null) oldData = "";
        List<String> currentIds = new ArrayList<>();
        if (!oldData.isEmpty()) {
            for (String pid : oldData.split(",")) {
                if (!pid.trim().isEmpty()) currentIds.add(pid.trim());
            }
        }
        switch (action) {
            case "bind" -> {
                if (args.length < 3) {
                    player.sendMessage(PFX_ERR + "Usage: §f/mi passive bind <id>");
                    return;
                }
                String passiveId = args[2].trim();
                if (PassiveManager.getInstance().getAllDefs().stream().noneMatch(def -> def.getId().equals(passiveId))) {
                    player.sendMessage(PFX_ERR + "Unknown passive: " + passiveId);
                    return;
                }
                if (currentIds.contains(passiveId)) {
                    player.sendMessage(PFX_WRN + "Passive §f" + passiveId + " §7is already bound to this item.");
                    return;
                }
                currentIds.add(passiveId);
                meta.getPersistentDataContainer().set(passiveKey, PersistentDataType.STRING, String.join(",", currentIds));
                item.setItemMeta(meta);
                LoreGenerator.rebuild(item);
                PassiveManager.getInstance().invalidatePassiveCache(player.getUniqueId());
                CombatCacheListener.refreshCache(player);
                player.sendMessage(PFX_OK + "Passive §e" + passiveId + " §7bound to item.");
            }
            case "unbind" -> {
                if (args.length < 3) {
                    player.sendMessage(PFX_ERR + "Usage: §f/mi passive unbind <id>");
                    return;
                }
                String passiveId = args[2].trim();
                if (!currentIds.contains(passiveId)) {
                    player.sendMessage(PFX_ERR + "Passive §f" + passiveId + " §7is not on this item.");
                    return;
                }
                currentIds.remove(passiveId);
                if (currentIds.isEmpty()) {
                    meta.getPersistentDataContainer().remove(passiveKey);
                } else {
                    meta.getPersistentDataContainer().set(passiveKey, PersistentDataType.STRING, String.join(",", currentIds));
                }
                item.setItemMeta(meta);
                LoreGenerator.rebuild(item);
                PassiveManager.getInstance().invalidatePassiveCache(player.getUniqueId());
                CombatCacheListener.refreshCache(player);
                player.sendMessage(PFX_OK + "Passive §e" + passiveId + " §7unbound from item.");
            }
            default -> player.sendMessage(PFX_ERR + "Invalid action. Use §fbind §7or §funbind§7.");
        }
    }
}
