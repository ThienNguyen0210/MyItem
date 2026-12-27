package org.ThienNguyen.feature.stats;

import org.ThienNguyen.Main;
import org.ThienNguyen.command.FeatureCommands;
import org.ThienNguyen.feature.combat.CombatCacheListener;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public final class StatsCommands extends FeatureCommands {
    private final StatEditor statsHandler = new StatEditor();

    public StatsCommands(Main plugin) {
        super(plugin);
    }

    public void stats(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) return;
        StatsMenu.setStatsHandler(statsHandler::handleCommand);
        if (args.length < 3) {
            StatsMenu.openGuiStats(player);
            return;
        }
        String slot = (args.length >= 4) ? args[3].toLowerCase() : "any";
        statsHandler.handleCommand(player, args, slot);
        CombatCacheListener.refreshCache(player);
    }
}
