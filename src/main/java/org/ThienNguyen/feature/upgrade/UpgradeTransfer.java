package org.ThienNguyen.feature.upgrade;

import org.ThienNguyen.feature.history.ItemHistory;
import java.util.concurrent.ThreadLocalRandom;
import org.ThienNguyen.Main;
import org.ThienNguyen.feature.lore.StatsLore;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.metadata.FixedMetadataValue;

final class UpgradeTransfer {
    private static final String COOLDOWN = "myitem_transfer_until";
    private final Upgrade upgrade;
    final double successRate;
    final int minLevel;
    final double cost;

    UpgradeTransfer(Upgrade upgrade) {
        this.upgrade = upgrade;
        var cfg = Main.getInstance().getChuyenHoaConfig();
        successRate = cfg.getDouble("settings.success-rate", 70.0);
        minLevel = cfg.getInt("settings.min-level-required", 1);
        cost = cfg.getDouble("settings.cost", 0.0);
        if (!(successRate >= 0 && successRate <= 100) || minLevel < 0 || !Double.isFinite(cost) || cost < 0)
            throw new IllegalArgumentException("transfer.yml: settings");
    }

    Upgrade.Result execute(Player player, ItemStack first, ItemStack second) {
        Main plugin = Main.getInstance();
        var lang = plugin.getLangManager();
        long now = System.currentTimeMillis();
        for (var value : player.getMetadata(COOLDOWN)) {
            long left = value.asLong() - now;
            if (value.getOwningPlugin() == plugin && left > 0) {
                player.sendMessage(lang.getMessage("item.cooldown", "{time}", String.valueOf((left + 999) / 1000)));
                return Upgrade.Result.REJECTED;
            }
        }
        if (first == null || second == null || first.getType().isAir() || second.getType().isAir()) {
            player.sendMessage(lang.getMessage("item.need-two-items"));
            return Upgrade.Result.REJECTED;
        }
        int a = upgrade.getItemLevel(first), b = upgrade.getItemLevel(second);
        if (a < minLevel || b < minLevel) {
            player.sendMessage(lang.getMessage("item.min-level", "{level}", String.valueOf(minLevel)));
            return Upgrade.Result.REJECTED;
        }
        if (b > upgrade.limit(first) || a > upgrade.limit(second)) {
            player.sendMessage("§cCấp chuyển vượt giới hạn cường hóa của vật phẩm nhận.");
            return Upgrade.Result.REJECTED;
        }
        if (!Upgrade.charge(player, cost)) return Upgrade.Result.REJECTED;
        player.setMetadata(COOLDOWN, new FixedMetadataValue(plugin, now + 5000));
        boolean success = ThreadLocalRandom.current().nextDouble(100) < successRate;
        changeLevel(first, a, success ? b : Math.max(0, a - 1));
        changeLevel(second, b, success ? a : Math.max(0, b - 1));
        String action = success ? "Transfer" : "Transfer failed";
        ItemHistory.add(player, first, action + " +" + a + " → +" + upgrade.getItemLevel(first));
        ItemHistory.add(player, second, action + " +" + b + " → +" + upgrade.getItemLevel(second));
        player.sendMessage(lang.getMessage(success ? "item.success" : "item.failed"));
        return success ? Upgrade.Result.SUCCESS : Upgrade.Result.FAILURE;
    }

    private void changeLevel(ItemStack item, int from, int to) {
        for (int i = 0; i < Math.abs(to - from); i++) upgrade.applyStats(item, to > from);
        upgrade.updateItemName(item, to);
        StatsLore.updateLore(item);
    }
}
