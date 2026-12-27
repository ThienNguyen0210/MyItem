package org.ThienNguyen.feature.expiration;

import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.ThienNguyen.Main;
import org.ThienNguyen.feature.combat.CombatCacheListener;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.scheduler.BukkitRunnable;

public class ExpirationTask extends BukkitRunnable {
    private static ExpirationTask instance;
    private final NamespacedKey expireKey;
    public ExpirationTask() {
        instance = this;
        this.expireKey = new NamespacedKey(Main.getInstance(), "item_expiry_time");
    }
    public static ExpirationTask getInstance() {
        return instance;
    }
    public NamespacedKey getExpireKey() {
        return this.expireKey;
    }
    @Override
    public void run() {
        long currentTime = System.currentTimeMillis();
        FileConfiguration config = Main.getInstance().getExpireConfig();
        var lang = Main.getInstance().getLangManager();
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (!player.isOnline()) continue;
            PlayerInventory inv = player.getInventory();
            boolean changed = false;
            for (int i = 0; i < inv.getSize(); i++) {
                ItemStack item = inv.getItem(i);
                if (item == null || item.getType() == Material.AIR || !item.hasItemMeta()) continue;
                var meta = item.getItemMeta();
                var pdc = meta.getPersistentDataContainer();
                if (pdc.has(expireKey, PersistentDataType.LONG)) {
                    Long expireTime = pdc.get(expireKey, PersistentDataType.LONG);
                    if (expireTime != null && currentTime >= expireTime) {
                        String itemName = meta.hasDisplayName() ? meta.getDisplayName() : item.getType().name();
                        inv.setItem(i, null);
                        changed = true;
                        player.sendMessage(lang.getMessage("expire.expired", "{item}", itemName));
                    }
                }
            }
            if (changed) {
                CombatCacheListener.refreshCache(player);
            }
        }
        int seconds = config.getInt("scan-interval-seconds", 1);
        if (seconds < 1) seconds = 1;
        long delayTicks = seconds * 20L;
        if (Main.getInstance().isEnabled()) {
            new ExpirationTask().runTaskLater(Main.getInstance(), delayTicks);
        }
    }
    public static long parseDuration(String[] args, int startIndex) {
        String input = String.join("", java.util.Arrays.copyOfRange(args, startIndex, args.length))
                .toLowerCase(java.util.Locale.ROOT);
        Matcher matcher = Pattern.compile("([0-9]+)(mo|d|h|m|s)").matcher(input);
        long total = 0;
        int end = 0;
        try {
            while (matcher.find()) {
                if (matcher.start() != end) return -1;
                long seconds = switch (matcher.group(2)) {
                    case "mo" -> 2592000L;
                    case "d" -> 86400L;
                    case "h" -> 3600L;
                    case "m" -> 60L;
                    default -> 1L;
                };
                total = Math.addExact(total, Math.multiplyExact(Long.parseLong(matcher.group(1)), seconds * 1000));
                end = matcher.end();
            }
        } catch (ArithmeticException | NumberFormatException invalid) {
            return -1;
        }
        return end == input.length() && total > 0 && total < Long.MAX_VALUE - System.currentTimeMillis() ? total : -1;
    }
}
