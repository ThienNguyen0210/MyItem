package org.ThienNguyen.feature.element;

import org.ThienNguyen.Main;
import org.ThienNguyen.command.FeatureCommands;
import org.ThienNguyen.feature.combat.CombatCacheListener;
import org.ThienNguyen.feature.lore.ElementLore;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

public final class ElementCommands extends FeatureCommands {
    public ElementCommands(Main plugin) {
        super(plugin);
    }

    public void element(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) return;
        if (args.length < 4) {
            ElementMenu.openGuiElement(player);
            return;
        }
        ItemStack item = player.getInventory().getItemInMainHand();
        if (item == null || item.getType().isAir()) {
            player.sendMessage(PFX_ERR + "You must be holding an item in your main hand.");
            return;
        }
        String type = args[1].toLowerCase(java.util.Locale.ROOT);
        String elementId = args[2].toUpperCase(java.util.Locale.ROOT);
        if (!plugin.getElementConfig().contains(elementId)) {
            player.sendMessage(PFX_ERR + "Element §f" + elementId + " §7does not exist.");
            return;
        }
        try {
            int level = Integer.parseInt(args[3]);
            if (level <= 0) { player.sendMessage(PFX_ERR + "Cấp cộng phải lớn hơn 0. Dùng /mi element để đặt lại hoặc xóa."); return; }
            if (type.equals("attack")) {
                if ((long)ElementCore.baseElements(item).getOrDefault(elementId,0)+level > plugin.getElementConfig().getInt(elementId+".max-level",Integer.MAX_VALUE)) {
                    player.sendMessage(PFX_ERR + "Vượt cấp tối đa."); return;
                }
                ElementCore.addElement(item, elementId, level);
                player.sendMessage(PFX_OK + "Added §6Attack §7element §e" + elementId + " §7Lv.§e" + level);
            } else if (type.equals("defense")) {
                ElementCore.addDefenseElement(item, elementId, level);
                player.sendMessage(PFX_OK + "Added §bDefense §7element §e" + elementId + " §7Lv.§e" + level);
            } else {
                player.sendMessage(PFX_ERR + "Invalid type. Use §fattack §7or §fdefense§7.");
                return;
            }
            ElementLore.updateLore(item);
            CombatCacheListener.refreshCache(player);
        } catch (NumberFormatException e) {
            player.sendMessage(PFX_ERR + "Level must be an integer.");
        }
    }
}
