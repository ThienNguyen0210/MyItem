package org.ThienNguyen.feature.consumable;

import org.ThienNguyen.Main;
import org.ThienNguyen.command.FeatureCommands;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

public final class ConsumableCommands extends FeatureCommands {
    public ConsumableCommands(Main plugin) {
        super(plugin);
    }

    public void consume(CommandSender sender, String[] args) {
        if (args.length < 5 || !args[1].equalsIgnoreCase("give")) {
            sender.sendMessage(PFX_ERR + "Usage: §f/myitem consume give <id> <amount> <player>");
            return;
        }
        if (args[1].equalsIgnoreCase("give")) {
            String consumeId = args[2];
            int amount;
            try {
                amount = Integer.parseInt(args[3]);
            } catch (NumberFormatException e) {
                sender.sendMessage(PFX_ERR + "Amount must be a number.");
                return;
            }
            if (!validAmount(sender, amount)) return;
            Player target = Bukkit.getPlayer(args[4]);
            if (target == null) {
                sender.sendMessage(PFX_ERR + "Player §f" + args[4] + " §7is not online.");
                return;
            }
            ItemStack consumeItem = ConsumeManager.getConsumeItem(consumeId, amount);
            if (consumeItem == null) {
                sender.sendMessage(PFX_ERR + "Item ID §f" + consumeId + " §7does not exist in §nconfig/items/consumables.yml§7.");
                return;
            }
            deliver(target, consumeItem);
            sender.sendMessage(PFX_OK + "Sent §f" + amount + "x " + consumeId + " §7to §e" + target.getName() + "§7.");
        }
    }
}
