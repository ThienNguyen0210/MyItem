package org.ThienNguyen.feature.enchant;

import org.ThienNguyen.Main;
import org.ThienNguyen.command.FeatureCommands;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

public final class EnchantCommands extends FeatureCommands {
    public EnchantCommands(Main plugin) {
        super(plugin);
    }

    public void enchant(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) return;
        if (args.length < 3) {
            player.sendMessage(PFX_ERR + "Usage: §f/mi enchant <name> <level>");
            return;
        }
        ItemStack item = player.getInventory().getItemInMainHand();
        if (item.getType().isAir()) {
            player.sendMessage(PFX_ERR + "Hold an item first.");
            return;
        }
        org.bukkit.NamespacedKey key = org.bukkit.NamespacedKey.fromString(args[1].toLowerCase(java.util.Locale.ROOT));
        org.bukkit.enchantments.Enchantment enchant = key == null ? null : org.bukkit.enchantments.Enchantment.getByKey(key);
        if (enchant == null) {
            player.sendMessage(PFX_ERR + "Enchantment not found: §f" + args[1]);
            return;
        }
        try {
            int level = Integer.parseInt(args[2]);
            if (level < 0 || level > 255) {
                player.sendMessage(PFX_ERR + "Enchantment level: 0-255.");
                return;
            }
            if (level == 0) item.removeEnchantment(enchant);
            else item.addUnsafeEnchantment(enchant, level);
            VanillaEnchantments.updateEnchantLore(item);
            player.sendMessage(PFX_OK + "Applied §e" + args[1] + " §7Lv.§f" + level + " §7to item.");
        } catch (NumberFormatException e) {
            player.sendMessage(PFX_ERR + "Level must be a number.");
        }
    }
}
