package org.ThienNguyen.command;

import org.ThienNguyen.Main;
import org.bukkit.entity.Player;
import org.bukkit.command.CommandSender;

public abstract class FeatureCommands {
    protected static final String PFX     = "§8[§bMyItem§8] §7";   // normal info
    protected static final String PFX_OK  = "§8[§bMyItem§8] §a✔ §7"; // success
    protected static final String PFX_ERR = "§8[§bMyItem§8] §c✖ §7"; // error
    protected static final String PFX_WRN = "§8[§bMyItem§8] §e⚠ §7"; // warning

    protected final Main plugin;

    protected FeatureCommands(Main plugin) {
        this.plugin = plugin;
    }

    protected final boolean validAmount(CommandSender sender, int amount) {
        if (amount > 0 && amount <= 2304) return true;
        sender.sendMessage(PFX_ERR + "Amount: 1-2304.");
        return false;
    }

    protected final void deliver(Player player, org.bukkit.inventory.ItemStack item) {
        var remaining = player.getInventory().addItem(item.clone());
        if (remaining.isEmpty()) return;
        remaining.values().forEach(left -> player.getWorld().dropItemNaturally(player.getLocation(), left));
        player.sendMessage(PFX_WRN + "Inventory full. Remaining items dropped at your feet.");
    }
}
