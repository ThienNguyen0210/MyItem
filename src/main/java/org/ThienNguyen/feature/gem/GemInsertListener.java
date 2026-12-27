package org.ThienNguyen.feature.gem;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import org.ThienNguyen.Main;
import org.ThienNguyen.feature.combat.CombatCacheListener;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

public class GemInsertListener implements Listener {
    private final Random random = new Random();
    @EventHandler
    public void onGemApply(InventoryClickEvent event) {
        if (event.isCancelled() || event.getInventory().getHolder() instanceof org.ThienNguyen.ui.MenuView
                || event.getInventory().getHolder() instanceof org.ThienNguyen.feature.roll.RollMenu
                || event.getInventory().getHolder() instanceof org.ThienNguyen.feature.upgrade.UpgradeMenu) return;
        if (event.getAction() != InventoryAction.SWAP_WITH_CURSOR) return;
        ItemStack gemItem = event.getCursor();
        ItemStack targetItem = event.getCurrentItem();
        if (gemItem == null || targetItem == null || targetItem.getType() == Material.AIR) return;
        ItemMeta gemMeta = gemItem.getItemMeta();
        if (gemMeta == null) return;
        NamespacedKey typeKey = new NamespacedKey(Main.getInstance(), "gem_item_type");
        String itemType = gemMeta.getPersistentDataContainer().get(typeKey, PersistentDataType.STRING);
        if (itemType == null || !itemType.equals("GEMSTONE")) return;
        event.setCancelled(true);
        Player player = (Player) event.getWhoClicked();
        var before = targetItem.clone();
        apply(player, targetItem, gemItem);
        if (!before.equals(targetItem)) org.ThienNguyen.feature.history.ItemHistory.add(player, targetItem, "GemInsertListener");
    }

    void apply(Player player, ItemStack targetItem, ItemStack gemItem) {
        ItemMeta gemMeta = gemItem.getItemMeta();
        var lang = Main.getInstance().getLangManager();
        if (targetItem.getAmount() >= 2) {
            player.sendMessage(lang.getMessage("item.no-stack-allowed"));
            player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 1.0f, 0.8f);
            return;
        }
        NamespacedKey idKey = new NamespacedKey(Main.getInstance(), "gem_item_id");
        String gemId = gemMeta.getPersistentDataContainer().get(idKey, PersistentDataType.STRING);
        FileConfiguration gemConfig = Main.getInstance().getGemConfig();
        if (gemId == null || !gemConfig.contains(gemId)) return;
        String gemRequiredType = gemConfig.getString(gemId + ".type", "common");
        int currentGems = getTotalGems(targetItem);
        int totalSockets = getTotalSocketCount(targetItem);
        if (currentGems >= totalSockets) {
            player.sendMessage(lang.getMessage("item.max-gem-limit"));
            return;
        }
        if (!hasEmptySocket(targetItem, gemRequiredType)) {
            player.sendMessage(lang.getMessage("item.no-empty-socket", "{type}", gemRequiredType));
            return;
        }
        gemItem.setAmount(gemItem.getAmount() - 1);
        int successRate = gemConfig.getInt(gemId + ".success", 100);
        if (random.nextInt(100) < successRate) {
            applyGemToItem(targetItem, gemId, gemRequiredType);
            if (gemConfig.isList(gemId + ".apply.element")) org.ThienNguyen.feature.lore.ElementLore.updateLore(targetItem);
            player.sendMessage(lang.getMessage("item.apply-success"));
            player.playSound(player.getLocation(), Sound.BLOCK_ENCHANTMENT_TABLE_USE, 1, 1);
            CombatCacheListener.refreshCache(player);
        } else {
            player.sendMessage(lang.getMessage("item.apply-failed"));
            player.playSound(player.getLocation(), Sound.BLOCK_GLASS_BREAK, 1, 1);
        }
    }
    private int getTotalSocketCount(ItemStack item) {
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return 0;
        NamespacedKey socketKey = new NamespacedKey(Main.getInstance(), "item_sockets");
        String data = meta.getPersistentDataContainer().get(socketKey, PersistentDataType.STRING);
        if (data == null || data.isEmpty()) return 0;
        return data.split("\\|").length;
    }
    private int getTotalGems(ItemStack item) {
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return 0;
        NamespacedKey socketKey = new NamespacedKey(Main.getInstance(), "item_sockets");
        String data = meta.getPersistentDataContainer().get(socketKey, PersistentDataType.STRING);
        if (data == null || data.isEmpty()) return 0;
        int count = 0;
        for (String s : data.split("\\|")) {
            if (!s.startsWith("EMPTY_") && !s.isEmpty()) count++;
        }
        return count;
    }
    private boolean hasEmptySocket(ItemStack item, String type) {
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return false;
        NamespacedKey socketKey = new NamespacedKey(Main.getInstance(), "item_sockets");
        String data = meta.getPersistentDataContainer().get(socketKey, PersistentDataType.STRING);
        return data != null && java.util.Arrays.asList(data.split("[|]")).contains("EMPTY_" + type);
    }
    private void applyGemToItem(ItemStack item, String gemId, String type) {
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return;
        FileConfiguration gemConfig = Main.getInstance().getGemConfig();
        FileConfiguration typeConfig = Main.getInstance().getGemTypeConfig();
        NamespacedKey socketKey = new NamespacedKey(Main.getInstance(), "item_sockets");
        String currentData = meta.getPersistentDataContainer().get(socketKey, PersistentDataType.STRING);
        if (currentData != null) {
            String[] slots = currentData.split("[|]");
            int index = java.util.Arrays.asList(slots).indexOf("EMPTY_" + type);
            if (index < 0) return;
            slots[index] = gemId;
            String newData = String.join("|", slots);
            SocketElements.update(meta,gemId,true);
            meta.getPersistentDataContainer().set(socketKey, PersistentDataType.STRING, newData);
        }
        List<String> lore = meta.hasLore() ? new ArrayList<>(meta.getLore()) : new ArrayList<>();
        String emptyFormat = typeConfig.getString(type + ".format", "Lỗ trống");
        String coloredEmpty = ChatColor.translateAlternateColorCodes('&', emptyFormat);
        String gemFormat = gemConfig.getString(gemId + ".format");
        if (gemFormat == null || gemFormat.isEmpty()) {
            gemFormat = "&f[ ● ] " + gemConfig.getString(gemId + ".display-name", gemId);
        }
        String coloredGem = ChatColor.translateAlternateColorCodes('&', gemFormat);
        boolean replaced = false;
        for (int i = 0; i < lore.size(); i++) {
            String originalLine = lore.get(i);
            if (originalLine.contains(coloredEmpty)) {
                String newLine = originalLine.replace(coloredEmpty, coloredGem);
                lore.set(i, newLine);
                replaced = true;
                break;
            }
        }
        if (!replaced) {
            String cleanEmptyKey = ChatColor.stripColor(coloredEmpty).trim();
            for (int i = 0; i < lore.size(); i++) {
                if (ChatColor.stripColor(lore.get(i)).contains(cleanEmptyKey)) {
                    lore.set(i, coloredGem);
                    replaced = true;
                    break;
                }
            }
        }
        if (!replaced) {
            lore.add(coloredGem);
        }
        meta.setLore(lore);
        item.setItemMeta(meta);
    }
}
