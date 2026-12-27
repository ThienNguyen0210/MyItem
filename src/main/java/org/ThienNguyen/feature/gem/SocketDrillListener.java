package org.ThienNguyen.feature.gem;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import org.ThienNguyen.Main;
import org.ThienNguyen.feature.lore.LoreGenerator;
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

public class SocketDrillListener implements Listener {
    private final Random random = new Random();
    @EventHandler
    public void onDrillApply(InventoryClickEvent event) {
        if (event.isCancelled() || event.getInventory().getHolder() instanceof org.ThienNguyen.ui.MenuView
                || event.getInventory().getHolder() instanceof org.ThienNguyen.feature.roll.RollMenu
                || event.getInventory().getHolder() instanceof org.ThienNguyen.feature.upgrade.UpgradeMenu) return;
        if (event.getAction() != InventoryAction.SWAP_WITH_CURSOR) return;
        ItemStack drillItem = event.getCursor();
        ItemStack targetItem = event.getCurrentItem();
        if (drillItem == null || targetItem == null || targetItem.getType() == Material.AIR) return;
        ItemMeta drillMeta = drillItem.getItemMeta();
        if (drillMeta == null) return;
        NamespacedKey typeKey = new NamespacedKey(Main.getInstance(), "gem_item_type");
        String itemType = drillMeta.getPersistentDataContainer().get(typeKey, PersistentDataType.STRING);
        if (itemType == null || !itemType.equals("DRILL")) return;
        event.setCancelled(true);
        Player player = (Player) event.getWhoClicked();
        var before = targetItem.clone();
        apply(player, targetItem, drillItem);
        if (!before.equals(targetItem)) org.ThienNguyen.feature.history.ItemHistory.add(player, targetItem, "SocketDrillListener");
    }

    void apply(Player player, ItemStack targetItem, ItemStack drillItem) {
        ItemMeta drillMeta = drillItem.getItemMeta();
        if (targetItem.getAmount() >= 2) {
            player.sendMessage(Main.getInstance().getLangManager().getMessage("item.no-stack-allowed"));
            player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 1.0f, 0.8f);
            return;
        }
        NamespacedKey idKey = new NamespacedKey(Main.getInstance(), "gem_item_id");
        String drillId = drillMeta.getPersistentDataContainer().get(idKey, PersistentDataType.STRING);
        if (drillId == null) return;
        FileConfiguration typeConfig = Main.getInstance().getGemTypeConfig();
        String socketType = GemType.resolveSocketTypeForDrill(drillId);
        if (socketType == null) {
            if (Main.getInstance().isGemDebugEnabled()) {
                Main.getInstance().getLogger().warning(
                        "[GemDucLo] Mũi khoan '" + drillId + "' không có trong config/gems/socket-types.yml (thiếu <type>.drills." + drillId
                                + "). Hủy đục lỗ để tránh gán nhầm loại 'common'.");
            }
            player.sendMessage("§8[§bMyItem§8] §cThis drill is not configured! Please contact an Admin to check config/gems/socket-types.yml.");
            return;
        }
        String drillPath = socketType + ".drills." + drillId;
        if (!canAddMoreSocket(targetItem, socketType)) {
            player.sendMessage(Main.getInstance().getLangManager().getMessage(
                    "item.socket-limit", "{type}", socketType));
            return;
        }
        double cost = typeConfig.getDouble(drillPath + ".cost", 0);
        if (!org.ThienNguyen.feature.upgrade.Upgrade.charge(player, cost)) return;
        drillItem.setAmount(drillItem.getAmount() - 1);
        int successRate = typeConfig.getInt(drillPath + ".success", 100);
        if (random.nextInt(100) < successRate) {
            if (addSocketToItem(targetItem, socketType, drillPath)) {
                player.sendMessage(Main.getInstance().getLangManager().getMessage("item.drill-success"));
                player.playSound(player.getLocation(), Sound.BLOCK_ANVIL_USE, 1, 1);
            }
        } else {
            player.sendMessage(Main.getInstance().getLangManager().getMessage("item.drill-failed"));
            player.playSound(player.getLocation(), Sound.ENTITY_ITEM_BREAK, 1, 1);
        }
    }
    /**
     * Kiểm tra có thể đục thêm lỗ không.
     * - maxSocketsPerItem: giới hạn TỔNG số lỗ trên 1 item, áp dụng chung cho MỌI loại,
     *   đọc từ general.max-sockets trong config/gems/socket-types.yml (chỉnh 1 chỗ, áp dụng toàn bộ item).
     * - typeLimit: giới hạn số lượng lỗ của riêng loại đang đục (vẫn theo từng loại).
     */
    private boolean canAddMoreSocket(ItemStack item, String socketType) {
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return false;
        NamespacedKey socketKey = new NamespacedKey(Main.getInstance(), "item_sockets");
        String currentSockets = meta.getPersistentDataContainer().get(socketKey, PersistentDataType.STRING);
        String[] sockets = (currentSockets == null || currentSockets.isEmpty())
                ? new String[0]
                : currentSockets.split("\\|");
        FileConfiguration typeConfig = Main.getInstance().getGemTypeConfig();
        int maxSocketsPerItem = typeConfig.getInt("general.max-sockets", 4);
        if (sockets.length >= maxSocketsPerItem) {
            return false;
        }
        int typeLimit = typeConfig.getInt(socketType + ".limit", 2);
        int currentTypeCount = 0;
        FileConfiguration gemConfig = Main.getInstance().getGemConfig();
        for (String s : sockets) {
            if (s.equals("EMPTY_" + socketType)) {
                currentTypeCount++;
            }
            else if (gemConfig.contains(s)) {
                String gemType = gemConfig.getString(s + ".type", "");
                if (gemType.equalsIgnoreCase(socketType)) {
                    currentTypeCount++;
                }
            }
        }
        return currentTypeCount < typeLimit;
    }
    /**
     * Thêm lỗ ngọc vào item
     */
    private boolean addSocketToItem(ItemStack item, String socketType, String drillPath) {
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return false;
        FileConfiguration typeConfig = Main.getInstance().getGemTypeConfig();
        if (typeConfig.contains(drillPath + ".model-id")) {
            int newModelId = typeConfig.getInt(drillPath + ".model-id");
            meta.setCustomModelData(newModelId);
        }
        NamespacedKey socketKey = new NamespacedKey(Main.getInstance(), "item_sockets");
        String currentSockets = meta.getPersistentDataContainer().get(socketKey, PersistentDataType.STRING);
        if (currentSockets == null) currentSockets = "";
        String newSocket = "EMPTY_" + socketType;
        String updatedData = currentSockets.isEmpty() ? newSocket : currentSockets + "|" + newSocket;
        meta.getPersistentDataContainer().set(socketKey, PersistentDataType.STRING, updatedData);
        NamespacedKey formatKey = new NamespacedKey(Main.getInstance(), "lore_format_id");
        String formatId = meta.getPersistentDataContainer().get(formatKey, PersistentDataType.STRING);
        if (formatId != null && !formatId.isEmpty()) {
            item.setItemMeta(meta);
            LoreGenerator.rebuild(item);
        }
        else {
            List<String> lore = meta.hasLore() ? new ArrayList<>(meta.getLore()) : new ArrayList<>();
            String format = typeConfig.getString(socketType + ".format", "&7[ ○ ] Lỗ trống");
            lore.add(org.bukkit.ChatColor.translateAlternateColorCodes('&', format));
            meta.setLore(lore);
            item.setItemMeta(meta);
        }
        return true;
    }
    private boolean withdrawMoney(Player player, double amount) {
        if (amount <= 0) return true;
        if (Main.getInstance().getEconomy().getBalance(player) >= amount) {
            Main.getInstance().getEconomy().withdrawPlayer(player, amount);
            return true;
        }
        return false;
    }
}
