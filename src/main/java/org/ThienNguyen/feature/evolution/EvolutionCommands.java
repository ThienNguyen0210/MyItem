package org.ThienNguyen.feature.evolution;

import org.ThienNguyen.Main;
import org.ThienNguyen.command.FeatureCommands;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

public final class EvolutionCommands extends FeatureCommands {
    public EvolutionCommands(Main plugin) {
        super(plugin);
    }

    public void evolve(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) return;
        if (args.length < 4 || args.length > 5) {
            player.sendMessage(PFX + "Usage: §f/mi evo <target|ALL> <amount> <TYPE/ID|id SQLite>");
            player.sendMessage(PFX + "§7- §ftarget §7: Mob name (§eZOMBIE§7, §eSKELETON§7...) or MythicMobs ID.");
            player.sendMessage(PFX + "§7- §fALL §7: Any kill counts.");
            return;
        }
        ItemStack item = player.getInventory().getItemInMainHand();
        if (item == null || item.getType().isAir()) {
            player.sendMessage(PFX_ERR + "You must be holding an item in your main hand.");
            return;
        }
        String target = args[1];
        int required;
        try {
            required = Integer.parseInt(args[2]);
        } catch (NumberFormatException e) {
            player.sendMessage(PFX_ERR + "Amount must be a number.");
            return;
        }
        if (required < 1) {
            player.sendMessage(PFX_ERR + "Required kills must be positive.");
            return;
        }
        String nextId = args.length == 5 ? args[3]+"/"+args[4] : args[3];
        if (EvolutionManager.resolve(nextId) == null) {
            player.sendMessage(PFX_ERR + "ID '§f" + nextId + "§7' không tồn tại trong kho.");
            return;
        }
        org.bukkit.inventory.meta.ItemMeta meta = item.getItemMeta();
        org.bukkit.persistence.PersistentDataContainer pdc = meta.getPersistentDataContainer();
        pdc.set(EvolutionManager.TARGET_KEY, org.bukkit.persistence.PersistentDataType.STRING, target);
        pdc.set(EvolutionManager.CURRENT_KEY, org.bukkit.persistence.PersistentDataType.INTEGER, 0);
        pdc.set(EvolutionManager.REQUIRED_KEY, org.bukkit.persistence.PersistentDataType.INTEGER, required);
        pdc.set(EvolutionManager.NEXT_ID_KEY, org.bukkit.persistence.PersistentDataType.STRING, nextId);
        item.setItemMeta(meta);
        EvolutionManager.addProgress(player, item, "INITIALIZE_ONLY");
        player.sendMessage(PFX_OK + "Evolution configured for item.");
        player.sendMessage(PFX + "Target  : §e" + target);
        player.sendMessage(PFX + "Kills   : §e" + required);
        player.sendMessage(PFX + "Evolves → §b" + nextId);
    }
}
