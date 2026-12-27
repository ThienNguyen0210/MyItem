package org.ThienNguyen.feature.element;

import org.ThienNguyen.core.compat.PaperNames;
import java.util.HashMap;
import java.util.Map;
import org.ThienNguyen.Main;
import org.bukkit.*;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Entity;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

public class ElementCore {
    private static final String ATK_PREFIX = "elem_";
    private static final String DEF_PREFIX = "elem_def_";
    private static final NamespacedKey ELEMENT_KEY = new NamespacedKey(Main.getInstance(), "item_element");
    private static final NamespacedKey LEVEL_KEY = new NamespacedKey(Main.getInstance(), "item_element_level");
    /**
     * HÀM QUAN TRỌNG: Lấy level an toàn tránh lỗi ép kiểu Double/Integer từ PersistentData
     */
    public static int getSafeInt(PersistentDataContainer pdc, NamespacedKey key) {
        if (pdc.has(key, PersistentDataType.INTEGER)) {
            return pdc.getOrDefault(key, PersistentDataType.INTEGER, 0);
        }
        if (pdc.has(key, PersistentDataType.DOUBLE)) {
            Double val = pdc.get(key, PersistentDataType.DOUBLE);
            return val != null ? val.intValue() : 0;
        }
        return 0;
    }
    /**
     * Lấy toàn bộ nguyên tố TẤN CÔNG (Sửa lỗi cannot find symbol getAllElements)
     */
    public static Map<String, Integer> getAllElements(ItemStack item) {
        if (item == null || !item.hasItemMeta()) return new HashMap<>();
        var pdc = item.getItemMeta().getPersistentDataContainer();
        return attacks(pdc, pdc.getKeys(), null);
    }
    public static Map<String,Integer> attacks(PersistentDataContainer pdc, java.util.Set<NamespacedKey> keys,
                                              java.util.List<String> sockets) {
        Map<String,Integer> values = baseElements(pdc, keys);
        var key = org.ThienNguyen.feature.stats.ItemStatHelper.key("socket_element_sources");
        if (!pdc.has(key,PersistentDataType.STRING)) return values;
        String tracked = pdc.get(key,PersistentDataType.STRING);
        if (sockets == null) sockets = org.ThienNguyen.feature.gem.GemLogic.gemsFrom(pdc);
        var config = Main.getInstance().getGemConfig();
        for (String gem : org.ThienNguyen.feature.gem.SocketElements.active(tracked,sockets)) {
            for (var entry : org.ThienNguyen.feature.stats.ItemStatHelper.gem(config,gem).elements) {
                int level = (int)entry.value();
                if (level > 0 && Double.isFinite(entry.value())) values.merge(entry.id(),level,ElementCore::sumLevels);
            }
        }
        return values;
    }
    public static Map<String, Integer> baseElements(ItemStack item) {
        if (item == null || !item.hasItemMeta()) return new HashMap<>();
        return baseElements(item.getItemMeta().getPersistentDataContainer());
    }
    private static Map<String,Integer> baseElements(PersistentDataContainer pdc) {
        return baseElements(pdc, pdc.getKeys());
    }
    private static Map<String,Integer> baseElements(PersistentDataContainer pdc, java.util.Set<NamespacedKey> keys) {
        Map<String,Integer> elements = new HashMap<>();
        for (NamespacedKey key : keys) {
            if (!key.getNamespace().equals(ELEMENT_KEY.getNamespace())) continue;
            String k = key.getKey();
            if (k.startsWith(ATK_PREFIX) && !k.startsWith(DEF_PREFIX)) {
                String elementId = k.substring(ATK_PREFIX.length()).toUpperCase(java.util.Locale.ROOT);
                int level = getSafeInt(pdc, key);
                if (level > 0) elements.put(elementId, level);
            }
        }
        String oldId = pdc.get(ELEMENT_KEY, PersistentDataType.STRING);
        int oldLv = getSafeInt(pdc, LEVEL_KEY);
        if (oldId != null && oldLv > 0) {
            elements.merge(oldId.toUpperCase(java.util.Locale.ROOT), oldLv, Integer::max);
        }
        return elements;
    }
    /**
     * Lấy toàn bộ chỉ số PHÒNG THỦ nguyên tố
     */
    public static Map<String, Integer> getAllDefenses(ItemStack item) {
        if (item == null || !item.hasItemMeta()) return new HashMap<>();
        var pdc = item.getItemMeta().getPersistentDataContainer();
        return defenses(pdc, pdc.getKeys());
    }
    public static Map<String,Integer> defenses(PersistentDataContainer pdc, java.util.Set<NamespacedKey> keys) {
        Map<String, Integer> defenses = new HashMap<>();
        for (NamespacedKey key : keys) {
            if (!key.getNamespace().equals(ELEMENT_KEY.getNamespace())) continue;
            String k = key.getKey();
            if (k.startsWith(DEF_PREFIX)) {
                String elementId = k.substring(DEF_PREFIX.length()).toUpperCase(java.util.Locale.ROOT);
                int level = getSafeInt(pdc, key);
                if (level > 0) defenses.put(elementId, level);
            }
        }
        return defenses;
    }
    /**
     * Thêm/Cập nhật nguyên tố TẤN CÔNG
     */
    public static int sumLevels(int current,int delta) {
        return Math.clamp((long)current+delta,0,Integer.MAX_VALUE);
    }
    public static void addElement(ItemStack item, String elementId, int level) {
        if (item == null || item.getType().isAir()) return;
        int current = baseElements(item).getOrDefault(elementId.toUpperCase(java.util.Locale.ROOT),0);
        setElementLevel(item,elementId,sumLevels(current,level));
    }
    /**
     * Thêm/Cập nhật nguyên tố PHÒNG THỦ
     */
    public static void addDefenseElement(ItemStack item, String elementId, int level) {
        if (item == null || item.getType().isAir()) return;
        int current = getAllDefenses(item).getOrDefault(elementId.toUpperCase(java.util.Locale.ROOT),0);
        setDefenseLevel(item,elementId,sumLevels(current,level));
    }
    /**
     * Hiệu ứng Particle khi gây sát thương nguyên tố
     */
    public static void playEffect(Entity target, String elementId) {
        FileConfiguration config = Main.getInstance().getElementConfig();
        if (config == null || !config.contains(elementId)) return;
        String typeStr = config.getString(elementId + ".particle", "CRIT");
        int density = config.getInt(elementId + ".density", 5);
        Location loc = target.getLocation().add(0, 1, 0);
        try {
            Particle particle = Particle.valueOf(typeStr.toUpperCase(java.util.Locale.ROOT));
            World world = loc.getWorld();
            if (world == null) return;
            if (config.isString(elementId + ".sound")) {
                world.playSound(loc, PaperNames.sound(config.getString(elementId+".sound")),
                        (float)config.getDouble(elementId+".volume",1), (float)config.getDouble(elementId+".pitch",1));
            }
            for (int i = 0; i < density; i++) {
                double offsetX = (Math.random() - 0.5) * 0.6;
                double offsetY = (Math.random() - 0.5) * 0.6;
                double offsetZ = (Math.random() - 0.5) * 0.6;
                Location spawnLoc = loc.clone().add(offsetX, offsetY, offsetZ);
                if (particle == Particle.DUST) {
                    String colorStr = config.getString(elementId + ".color", "255,0,0");
                    String[] rgb = colorStr.split(",");
                    int r = Integer.parseInt(rgb[0].trim());
                    int g = Integer.parseInt(rgb[1].trim());
                    int b = Integer.parseInt(rgb[2].trim());
                    Particle.DustOptions dust = new Particle.DustOptions(Color.fromRGB(r, g, b), 1.0F);
                    world.spawnParticle(Particle.DUST, spawnLoc, 1, dust);
                } else if (particle == Particle.BLOCK || particle == Particle.BLOCK || particle == Particle.BLOCK_MARKER) {
                    String matStr = config.getString(elementId + ".material", "STONE");
                    Material mat = PaperNames.matchMaterial(matStr);
                    if (mat == null) mat = Material.STONE;
                    world.spawnParticle(particle, spawnLoc, 1, mat.createBlockData());
                } else {
                    world.spawnParticle(particle, spawnLoc, 1, 0, 0, 0, 0.05);
                }
            }
        } catch (Exception ignored) {}
    }
    public static void setElement(ItemStack item, String elementId, int level) {
        if (item == null || item.getType().isAir()) return;
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return;
        meta.getPersistentDataContainer().set(ELEMENT_KEY, PersistentDataType.STRING, elementId.toUpperCase(java.util.Locale.ROOT));
        meta.getPersistentDataContainer().set(LEVEL_KEY, PersistentDataType.INTEGER, level);
        item.setItemMeta(meta);
    }
    public static String getElement(ItemStack item) {
        if (item == null || !item.hasItemMeta()) return null;
        return item.getItemMeta().getPersistentDataContainer().get(ELEMENT_KEY, PersistentDataType.STRING);
    }
    public static int getLevel(ItemStack item) {
        if (item == null || !item.hasItemMeta()) return 0;
        return getSafeInt(item.getItemMeta().getPersistentDataContainer(), LEVEL_KEY);
    }
    public static Map<String, Integer> getItemDefenses(ItemStack item) {
        return getAllDefenses(item);
    }

    /**
     * Đặt (ghi đè) cấp độ TẤN CÔNG tuyệt đối cho 1 nguyên tố — dùng cho GUI chỉnh sửa.
     * Khác với {@link #addElement}, hàm này KHÔNG cộng dồn mà thay thế trực tiếp.
     * level <= 0 sẽ xoá hẳn chỉ số tấn công của nguyên tố đó khỏi PDC.
     */
    public static void setElementLevel(ItemStack item, String elementId, int level) {
        if (item == null || item.getType().isAir()) return;
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return;
        PersistentDataContainer pdc = meta.getPersistentDataContainer();
        NamespacedKey key = new NamespacedKey(Main.getInstance(), ATK_PREFIX + elementId.toLowerCase(java.util.Locale.ROOT));
        if (level <= 0) {
            pdc.remove(key);
        } else {
            pdc.set(key, PersistentDataType.INTEGER, level);
        }
        // Dọn dữ liệu nguyên tố kiểu cũ (single-element ELEMENT_KEY/LEVEL_KEY) nếu trùng ID,
        // tránh việc getAllElements() lấy max() giữa giá trị cũ và giá trị vừa đặt.
        String oldId = pdc.get(ELEMENT_KEY, PersistentDataType.STRING);
        if (oldId != null && oldId.equalsIgnoreCase(elementId)) {
            pdc.remove(ELEMENT_KEY);
            pdc.remove(LEVEL_KEY);
        }
        item.setItemMeta(meta);
    }

    /**
     * Đặt (ghi đè) cấp độ PHÒNG THỦ tuyệt đối cho 1 nguyên tố — dùng cho GUI chỉnh sửa.
     * Khác với {@link #addDefenseElement}, hàm này KHÔNG cộng dồn mà thay thế trực tiếp.
     * level <= 0 sẽ xoá hẳn chỉ số phòng thủ của nguyên tố đó khỏi PDC.
     */
    public static void setDefenseLevel(ItemStack item, String elementId, int level) {
        if (item == null || item.getType().isAir()) return;
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return;
        NamespacedKey key = new NamespacedKey(Main.getInstance(), DEF_PREFIX + elementId.toLowerCase(java.util.Locale.ROOT));
        if (level <= 0) {
            meta.getPersistentDataContainer().remove(key);
        } else {
            meta.getPersistentDataContainer().set(key, PersistentDataType.INTEGER, level);
        }
        item.setItemMeta(meta);
    }

    /**
     * Xoá hoàn toàn 1 nguyên tố (cả tấn công lẫn phòng thủ, kể cả dữ liệu kiểu cũ nếu trùng ID)
     * khỏi vật phẩm — dùng cho thao tác Shift+Click trong GUI.
     */
    public static void removeElement(ItemStack item, String elementId) {
        if (item == null || item.getType().isAir()) return;
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return;
        PersistentDataContainer pdc = meta.getPersistentDataContainer();
        pdc.remove(new NamespacedKey(Main.getInstance(), ATK_PREFIX + elementId.toLowerCase(java.util.Locale.ROOT)));
        pdc.remove(new NamespacedKey(Main.getInstance(), DEF_PREFIX + elementId.toLowerCase(java.util.Locale.ROOT)));
        String oldId = pdc.get(ELEMENT_KEY, PersistentDataType.STRING);
        if (oldId != null && oldId.equalsIgnoreCase(elementId)) {
            pdc.remove(ELEMENT_KEY);
            pdc.remove(LEVEL_KEY);
        }
        item.setItemMeta(meta);
    }
}
