package org.ThienNguyen.feature.effect;

import java.util.HashMap;
import java.util.Map;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;

public class BuffData {
    private static NamespacedKey effectsKey() { return org.ThienNguyen.feature.stats.ItemStatHelper.key("item_effects_map"); }
    public static void setEffect(ItemStack item, String effectName, int level) {
        if (item == null || item.getItemMeta() == null) return;
        var meta = item.getItemMeta();
        var pdc = meta.getPersistentDataContainer();
        String currentData = pdc.getOrDefault(effectsKey(), PersistentDataType.STRING, "");
        Map<String, Integer> effects = deserialize(currentData);
        if (level <= 0) effects.remove(effectName.toUpperCase());
        else effects.put(effectName.toUpperCase(), level);
        pdc.set(effectsKey(), PersistentDataType.STRING, serialize(effects));
        item.setItemMeta(meta);
    }
    // A second item with identical serialized effects can reuse the same parsed immutable data.
    private static final Map<String,Map<String,Integer>> CACHE = new java.util.LinkedHashMap<>(64,0.75f,true) {
        @Override protected boolean removeEldestEntry(Map.Entry<String,Map<String,Integer>> eldest) {
            return size() > 256;
        }
    };
    static Map<String,Integer> readEffects(org.bukkit.persistence.PersistentDataContainer data) {
        String raw = data.get(effectsKey(), PersistentDataType.STRING);
        return parsedEffects(raw);
    }
    static Map<String,Integer> parsedEffects(String raw) {
        if (raw == null || raw.isEmpty()) return Map.of();
        if (raw.length() > 2048) return deserialize(raw);
        return CACHE.computeIfAbsent(raw, value -> java.util.Collections.unmodifiableMap(deserialize(value)));
    }
    public static Map<String, Integer> getEffects(ItemStack item) {
        if (item == null || !item.hasItemMeta()) return new HashMap<>();
        String data = item.getItemMeta().getPersistentDataContainer().get(effectsKey(), PersistentDataType.STRING);
        return deserialize(data != null ? data : "");
    }
    private static String serialize(Map<String, Integer> map) {
        StringBuilder sb = new StringBuilder();
        map.forEach((k, v) -> sb.append(k).append(":").append(v).append(";"));
        return sb.toString();
    }
    private static Map<String, Integer> deserialize(String data) {
        Map<String, Integer> map = new HashMap<>();
        if (data.isEmpty()) return map;
        for (String entry : data.split(";")) {
            String[] split = entry.split(":");
            if (split.length == 2) {
                try { map.put(split[0], Integer.parseInt(split[1])); }
                catch (NumberFormatException ignored) { /* ignore one malformed effect */ }
            }
        }
        return map;
    }
}
