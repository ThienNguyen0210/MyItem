package org.ThienNguyen.feature.expiration;

import org.ThienNguyen.Main;
import org.ThienNguyen.command.FeatureCommands;
import org.ThienNguyen.feature.combat.CombatCacheListener;
import org.ThienNguyen.feature.lore.LoreGenerator;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;

public final class ExpirationCommands extends FeatureCommands {
    public ExpirationCommands(Main plugin) {
        super(plugin);
    }

    public void expire(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(PFX_ERR + "This command can only be used by players.");
            return;
        }
        FileConfiguration expConfig = plugin.getExpireConfig();
        if (args.length < 2) {
            player.sendMessage(PFX_ERR + "Usage: §f/myitem expire <time>");
            player.sendMessage(PFX + "Format: §fmo§7(month) §fd§7(day) §fh§7(hour) §fm§7(min) §fs§7(sec)");
            player.sendMessage(PFX + "Example: §f/myitem expire 1h 5m 2s §7or §f/myitem expire 2d");
            return;
        }
        ItemStack item = player.getInventory().getItemInMainHand();
        if (item == null || item.getType().isAir()) {
            player.sendMessage(expConfig.getString("messages.no-item",
                    PFX_ERR + "You must be holding an item in your main hand."));
            return;
        }
        long durationMs = ExpirationTask.parseDuration(args, 1);
        if (durationMs <= 0) {
            player.sendMessage(expConfig.getString("messages.invalid-format",
                    PFX_ERR + "Invalid time format."));
            return;
        }
        long finalExpiryTimestamp = System.currentTimeMillis() + durationMs;
        var meta = item.getItemMeta();
        if (meta != null) {
            meta.getPersistentDataContainer().set(
                    ExpirationTask.getInstance().getExpireKey(),
                    PersistentDataType.LONG,
                    finalExpiryTimestamp
            );
            item.setItemMeta(meta);
            LoreGenerator.rebuild(item);
            StringBuilder timeVisual = new StringBuilder();
            for (int i = 1; i < args.length; i++) timeVisual.append(args[i]).append(" ");
            String successMsg = expConfig.getString("messages.success-applied",
                    PFX_OK + "Expiry applied: {time}");
            player.sendMessage(successMsg.replace("{time}", timeVisual.toString().trim()));
            CombatCacheListener.refreshCache(player);
        }
    }
}
