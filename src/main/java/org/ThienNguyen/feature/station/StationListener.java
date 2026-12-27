package org.ThienNguyen.feature.station;

import com.google.common.reflect.TypeToken;
import com.google.gson.Gson;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.ThienNguyen.Main;
import org.ThienNguyen.feature.effect.BuffData;
import org.ThienNguyen.feature.element.ElementCore;
import org.ThienNguyen.feature.stats.StatEditor;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerItemHeldEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

public class StationListener implements Listener {
    private final Main plugin;
    private final NamespacedKey stationCodeKey;
    private final NamespacedKey abilityKey;
    private final NamespacedKey stationVersionKey;
    private final StatEditor statsHandler;
    private final StationDatabase stationDb;
    private final Gson gson = new Gson();
    private final Map<UUID, Long> playerCooldown = new HashMap<>();
    private static final long COOLDOWN_MS = 5000;
    public StationListener(Main plugin, StationDatabase stationDb) {
        this.plugin = plugin;
        this.stationDb = stationDb;
        this.stationCodeKey = new NamespacedKey(plugin, "item_station_code");
        this.abilityKey = new NamespacedKey(plugin, "item_abilities");
        this.stationVersionKey = new NamespacedKey(plugin, "station_version");
        this.statsHandler = new StatEditor();
    }
    @EventHandler
    public void onItemHeld(PlayerItemHeldEvent event) {
        Player player = event.getPlayer();
        UUID uuid = player.getUniqueId();
        long currentTime = System.currentTimeMillis();
        long lastCheck = playerCooldown.getOrDefault(uuid, 0L);
        if (currentTime - lastCheck < COOLDOWN_MS) return;
        playerCooldown.put(uuid, currentTime);
        checkAllItems(player);
    }
    private void checkAllItems(Player player) {
        for (ItemStack item : player.getInventory().getContents()) {
            checkAndSyncItem(player, item);
        }
        for (ItemStack item : player.getInventory().getArmorContents()) {
            checkAndSyncItem(player, item);
        }
        checkAndSyncItem(player, player.getInventory().getItemInOffHand());
    }
    private void checkAndSyncItem(Player player, ItemStack item) {
        if (item == null || !item.hasItemMeta()) return;
        ItemMeta meta = item.getItemMeta();
        String code = meta.getPersistentDataContainer().get(stationCodeKey, PersistentDataType.STRING);
        if (code == null) return;
        int itemVersion = meta.getPersistentDataContainer()
                .getOrDefault(stationVersionKey, PersistentDataType.INTEGER, 0);
        int masterVersion = stationDb.getMasterVersion(code);
        if (masterVersion <= 0 || masterVersion <= itemVersion) return;
        int playerSyncVersion = stationDb.getPlayerSyncVersion(player.getUniqueId(), code);
        if (playerSyncVersion >= masterVersion) return;
        StationFullData fullData = stationDb.getStationData(code);
        if (fullData == null) return;
        StationData data = gson.fromJson(fullData.getDataJson(), StationData.class);
        final ItemStack finalItem = item;
        final Player finalPlayer = player;
        final StationFullData finalFullData = fullData;
        final int finalMasterVersion = masterVersion;
        final String finalCode = code;
        Bukkit.getScheduler().runTask(plugin, () -> {
            rebuildItem(finalItem, data, finalFullData);
            ItemMeta updatedMeta = finalItem.getItemMeta();
            if (updatedMeta != null) {
                updatedMeta.getPersistentDataContainer().set(stationVersionKey, PersistentDataType.INTEGER, finalMasterVersion);
                finalItem.setItemMeta(updatedMeta);
            }
            stationDb.updatePlayerSync(finalPlayer.getUniqueId(), finalCode, finalMasterVersion);
        });
    }
    private void rebuildItem(ItemStack item, StationData data, StationFullData fullData) {
        if (item == null || !item.hasItemMeta()) return;
        ItemMeta meta = item.getItemMeta();
        List<String> masterLore = new ArrayList<>();
        if (fullData.getLoreJson() != null) {
            masterLore = gson.fromJson(fullData.getLoreJson(), List.class);
        }
        List<String> oldLore = meta.hasLore() ? new ArrayList<>(meta.getLore()) : new ArrayList<>();
        int replaceCount = masterLore.size();
        List<String> customLore = new ArrayList<>();
        if (oldLore.size() > replaceCount) {
            customLore = oldLore.subList(replaceCount, oldLore.size());
        }
        List<String> finalLore = new ArrayList<>(masterLore);
        finalLore.addAll(customLore);
        meta.setLore(finalLore);
        if (fullData.getPdcJson() != null && !fullData.getPdcJson().equals("{}")) {
            mergePDCFromJson(fullData.getPdcJson(), meta);
        }
        if (data.getRawAbilities() != null) {
            meta.getPersistentDataContainer().set(abilityKey, PersistentDataType.STRING, data.getRawAbilities());
        }
        if (data.getEffects() != null) {
            data.getEffects().forEach((name, level) -> BuffData.setEffect(item, name, level));
        }
        if (data.getElements() != null) {
            data.getElements().forEach((elemId, level) -> ElementCore.setElement(item, elemId, level));
        }
        if (fullData.getDisplayName() != null) {
            meta.setDisplayName(org.bukkit.ChatColor.translateAlternateColorCodes('&', fullData.getDisplayName()));
        }
        if (fullData.getCustomModelData() != null) {
            meta.setCustomModelData(fullData.getCustomModelData());
        }
        item.setItemMeta(meta);
    }
    private void mergePDCFromJson(String pdcJson, ItemMeta targetMeta) {
        if (pdcJson == null || pdcJson.isEmpty()) return;
        Type type = new TypeToken<Map<String, Object>>(){}.getType();
        Map<String, Object> map = gson.fromJson(pdcJson, type);
        PersistentDataContainer target = targetMeta.getPersistentDataContainer();
        for (Map.Entry<String, Object> entry : map.entrySet()) {
            String keyStr = entry.getKey();
            String[] parts = keyStr.split(":", 2);
            if (parts.length != 2) continue;
            NamespacedKey key = new NamespacedKey(parts[0], parts[1]);
            Object value = entry.getValue();
            if (value instanceof String) {
                target.set(key, PersistentDataType.STRING, (String) value);
            } else if (value instanceof Number num) {
                if (num instanceof Integer || num instanceof Long) {
                    target.set(key, PersistentDataType.INTEGER, num.intValue());
                } else {
                    target.set(key, PersistentDataType.DOUBLE, num.doubleValue());
                }
            }
        }
    }
}
