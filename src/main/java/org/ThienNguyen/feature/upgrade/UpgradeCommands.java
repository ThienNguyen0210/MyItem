package org.ThienNguyen.feature.upgrade;

import org.ThienNguyen.Main;
import org.ThienNguyen.command.FeatureCommands;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

public final class UpgradeCommands extends FeatureCommands {
    public UpgradeCommands(Main plugin) {
        super(plugin);
    }

    public void upgrade(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(PFX_ERR + "This command can only be used by players.");
            return;
        }
        UpgradeMenu.open(player, false);
    }

    public void giveGem(CommandSender sender, String[] args) {
        if (args.length < 4) {
            sender.sendMessage(PFX_ERR + "Usage: §f/myitem givegem <id> <player> <amount>");
            return;
        }
        try {
            int id = Integer.parseInt(args[1]);
            Player targetPlayer = Bukkit.getPlayer(args[2]);
            int amount = Integer.parseInt(args[3]);
            if (targetPlayer == null || !targetPlayer.isOnline()) {
                sender.sendMessage(PFX_ERR + "Player §e" + args[2] + " §7is not online.");
                return;
            }
            ItemStack gem = Upgrade.createGemFromConfig(id);
            if (gem == null) {
                sender.sendMessage(PFX_ERR + "Gem ID §e" + id + " §7not found in §nconfig/upgrades/gems.yml§7.");
                return;
            }
            if (!validAmount(sender, amount)) return;
            gem.setAmount(amount);
            deliver(targetPlayer, gem);
            String gemName = gem.getItemMeta().hasDisplayName()
                    ? gem.getItemMeta().getDisplayName()
                    : gem.getType().name();
            targetPlayer.sendMessage(plugin.getLangManager().getMessage("upgrade.gem-received", "{gem}", gemName));
            sender.sendMessage(PFX_OK + "Sent §e" + amount + "x " + gemName + " §7to §f" + targetPlayer.getName() + "§7.");
        } catch (NumberFormatException e) {
            sender.sendMessage(PFX_ERR + "Invalid ID or amount.");
        }
    }

    public void giveAmulet(CommandSender sender, String[] args) {
        if (args.length < 3) {
            sender.sendMessage(PFX_ERR + "Usage: §f/myitem giveamulet <player> <amount>");
            return;
        }
        Player target = org.bukkit.Bukkit.getPlayer(args[1]);
        if (target == null) {
            sender.sendMessage(PFX_ERR + "Player not found: §f" + args[1]);
            return;
        }
        try {
            int amount = Integer.parseInt(args[2]);
            if (!validAmount(sender, amount)) return;
            ItemStack amulet = Upgrade.createProtectionScroll();
            if (amulet == null) {
                sender.sendMessage(PFX_ERR + "Protection scroll config not found in §nconfig/upgrades/protection.yml§7.");
                return;
            }
            amulet.setAmount(amount);
            deliver(target, amulet);
            sender.sendMessage(plugin.getLangManager().getMessage("upgrade.amulet-sent",
                    "{amount}", String.valueOf(amount),
                    "{player}", target.getName()));
            target.sendMessage(plugin.getLangManager().getMessage("upgrade.amulet-received",
                    "{amount}", String.valueOf(amount)));
        } catch (NumberFormatException e) {
            sender.sendMessage(PFX_ERR + "Amount §f" + args[2] + " §7must be an integer.");
        }
    }

    public void transfer(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(PFX_ERR + "This command can only be used by players.");
            return;
        }
        UpgradeMenu.open(player, true);
    }
}
