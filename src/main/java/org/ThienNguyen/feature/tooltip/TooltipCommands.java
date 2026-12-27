package org.ThienNguyen.feature.tooltip;

import org.ThienNguyen.Main;
import org.ThienNguyen.command.FeatureCommands;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public final class TooltipCommands extends FeatureCommands {
    public TooltipCommands(Main plugin) {
        super(plugin);
    }

    public void tooltip(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(PFX_ERR + "This command can only be used by players.");
            return;
        }
        if (args.length < 2) {
            player.sendMessage(PFX + "§8§m────────§r §eTooltip System §8§m────────");
            player.sendMessage(PFX + "§f/mi tooltip add <type> §7— Apply tooltip frame");
            player.sendMessage(PFX + "§f/mi tooltip undo §7— Restore original state");
            player.sendMessage(PFX + "§8§m─────────────────────────");
            return;
        }
        String subAction = args[1].toLowerCase();
        switch (subAction) {
            case "add" -> {
                if (args.length < 3) {
                    player.sendMessage(PFX_ERR + "Please specify a tooltip type (e.g. §fnormal§7, §fgodlike§7).");
                    return;
                }
                Tooltips.applyTooltip(player, args[2].toLowerCase());
            }
            case "undo" -> Tooltips.handleUndo(player);
            default -> player.sendMessage(PFX_ERR + "Invalid action. Use §fadd §7or §fundo§7.");
        }
    }
}
