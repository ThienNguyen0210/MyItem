package org.ThienNguyen.feature.upgrade;

import org.ThienNguyen.core.compat.PaperNames;
import java.util.*;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

/** Immutable slot mapping for one open menu. No routing by title or material. */
public final class MenuLayout {
    final int size;
    final String title;
    final ConfigurationSection button;
    final List<String> inputs;
    private final Map<String, Integer> slots = new LinkedHashMap<>();
    private final Map<Integer, ConfigurationSection> decorations = new HashMap<>();
    private final ConfigurationSection filler;
    private final Sound success, failure;

    public MenuLayout(ConfigurationSection cfg, boolean transfer) {
        int rows = cfg.getInt("rows");
        require(rows >= 1 && rows <= 6 && cfg.isInt("rows"), "rows: 1-6");
        size = rows * 9;
        title = color(cfg.getString("title", ""));
        require(!title.isBlank(), "title");
        inputs = transfer ? List.of("first", "second") : List.of("item", "gem", "protection");
        for (String key : inputs) addSlot(cfg, key);
        if (!transfer) addSlot(cfg, "result");
        addSlot(cfg, "button");
        button = cfg.getConfigurationSection("button");
        require(button != null, "button");
        filler = cfg.getBoolean("filler.enabled", true) ? cfg.getConfigurationSection("filler") : null;
        ConfigurationSection extras = cfg.getConfigurationSection("decorations");
        if (extras != null) {
            for (String id : extras.getKeys(false)) {
                ConfigurationSection part = extras.getConfigurationSection(id);
                require(part != null && !part.getIntegerList("slots").isEmpty(), "decorations." + id);
                for (int slot : part.getIntegerList("slots")) {
                    require(slot >= 0 && slot < size && !slots.containsValue(slot)
                            && decorations.putIfAbsent(slot, part) == null, "decorations." + id + ": " + slot);
                }
            }
        }
        success = sound(cfg, "success");
        failure = sound(cfg, "failure");
    }

    private static void require(boolean condition, String path) {
        if (!condition) throw new IllegalArgumentException("Invalid or duplicate setting: " + path);
    }

    private void addSlot(ConfigurationSection cfg, String name) {
        String path = "slots." + name;
        int slot = cfg.getInt(path, -1);
        require(cfg.isInt(path) && slot >= 0 && slot < size && !slots.containsValue(slot), path);
        slots.put(name, slot);
    }

    private static Sound sound(ConfigurationSection cfg, String key) {
        String name = cfg.getString("sounds." + key, "");
        if (name.isBlank()) return null;
        if (org.bukkit.Bukkit.getServer() == null) {
            PaperNames.validateSound(name);
            return null;
        }
        return PaperNames.sound(name);
    }

    Sound sound(boolean ok) { return ok ? success : failure; }
    int slot(String key) { return slots.get(key); }

    String input(int raw) {
        for (String name : inputs) if (slot(name) == raw) return name;
        return null;
    }

    void decorate(Inventory inv) {
        ItemStack background = filler == null ? null : icon(filler, Map.of(), List.of());
        for (int i = 0; i < size; i++) {
            if (slots.containsValue(i)) continue;
            ConfigurationSection part = decorations.get(i);
            inv.setItem(i, part == null ? background : icon(part, Map.of(), List.of()));
        }
    }

    static ItemStack icon(ConfigurationSection cfg, Map<String, String> values, List<String> status) {
        Material type = PaperNames.matchMaterial(cfg.getString("material", ""));
        require(type != null && type.isItem() && !type.isAir(), cfg.getCurrentPath() + ".material");
        ItemStack stack = new ItemStack(type);
        stack.editMeta(meta -> {
            meta.setDisplayName(format(cfg.getString("name", " "), values));
            if (cfg.isInt("custom-model-data")) meta.setCustomModelData(cfg.getInt("custom-model-data"));
            List<String> lore = new ArrayList<>();
            for (String line : cfg.getStringList("lore")) {
                for (String text : line.equals("{status}") ? status : List.of(line)) {
                    String result = format(text, values);
                    if (!result.isEmpty() || text.isEmpty()) lore.add(result);
                }
            }
            meta.setLore(lore);
        });
        return stack;
    }

    private static String format(String text, Map<String, String> values) {
        for (var entry : values.entrySet()) text = text.replace("{" + entry.getKey() + "}", entry.getValue());
        return color(text);
    }

    private static String color(String text) { return ChatColor.translateAlternateColorCodes('&', text); }
}
