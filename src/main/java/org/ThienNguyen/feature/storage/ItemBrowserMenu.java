package org.ThienNguyen.feature.storage;

import java.util.*;
import org.ThienNguyen.Main;
import org.ThienNguyen.core.compat.PaperNames;
import org.ThienNguyen.core.config.PluginConfigs.Key;
import org.ThienNguyen.ui.MenuView;
import org.bukkit.configuration.ConfigurationSection;
import org.ThienNguyen.ui.PageMenu;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

public final class ItemBrowserMenu {
    private final Main plugin;
    public ItemBrowserMenu(Main plugin) { this.plugin = plugin; }
    private static ConfigurationSection section(ConfigurationSection parent, String id) {
        if (parent == null) return null;
        var direct = parent.getConfigurationSection(id);
        if (direct != null) return direct;
        for (String name : parent.getKeys(false)) {
            if (name.equalsIgnoreCase(id)) return parent.getConfigurationSection(name);
        }
        return null;
    }

    private static String format(String value, String type, int count) {
        return MenuView.color(value.replace("{type}",type).replace("{count}",Integer.toString(count)));
    }

    private static Material material(String id, Material fallback) {
        Material resolved = PaperNames.material(id);
        return resolved == null || resolved.isAir() || !resolved.isItem() ? fallback : resolved;
    }

    private ItemStack categoryIcon(String type, ItemStorageManager storage) {
        var cfg = plugin.config(Key.STORAGE_ICONS);
        var custom = section(cfg.getConfigurationSection("types"),type);
        int count = storage.getIdsByType(type).size();
        Material fallback = material(cfg.getString("defaults.material"),Material.CHEST);
        if (cfg.getBoolean("defaults.use-first-item",true) && count > 0) {
            Material first = storage.firstMaterial(type);
            if (first != null) fallback = first;
        }
        var icon = new ItemStack(custom == null ? fallback : material(custom.getString("material"),fallback));
        String standard = cfg.getString("defaults.name","&6{type} &7({count})");
        var lore = custom != null && custom.isList("lore") ? custom.getStringList("lore") : cfg.getStringList("defaults.lore");
        icon.editMeta(meta -> {
            meta.setDisplayName(format(custom == null ? standard : custom.getString("name",standard),type,count));
            meta.setLore(lore.stream().map(line -> format(line,type,count)).toList());
            if (custom != null && custom.isInt("custom-model-data")) meta.setCustomModelData(custom.getInt("custom-model-data"));
            meta.addItemFlags(org.bukkit.inventory.ItemFlag.HIDE_ATTRIBUTES);
        });
        return icon;
    }

    public void openTypePage(Player player, int page) {
        var storage = plugin.getItemStorageManager();
        PageMenu.open(player, "storage", "items", page, storage.getTypeNames(),
                type -> categoryIcon(type,storage), (type, event) -> openItemPage(player, type, 0), next -> openTypePage(player, next), null);
    }
    public void openItemPage(Player player, String type, int page) {
        var storage = plugin.getItemStorageManager();
        var group = section(plugin.config(Key.STORAGE_ICONS).getConfigurationSection("types"),type);
        var overrides = group == null ? null : group.getConfigurationSection("items");
        PageMenu.open(player, "storage", type, page, storage.getIdsByType(type), id -> {
            var item = storage.getItem(type, id);
            if (item == null) return null;
            item.editMeta(m -> {
                List<String> lore = m.hasLore() ? new ArrayList<>(m.getLore()) : new ArrayList<>();
                lore.add("§7ID: " + id);
                lore.add("§eChuột trái: nhận bản sao");
                lore.add("§bChuột phải: chỉnh sửa (cần tay trống)");
                m.setLore(lore);
            });
            var entry = section(overrides,id);
            return entry == null ? item : MenuView.customize(overrides,entry.getName(),item);
        }, (id, event) -> {
            if (!player.hasPermission("myitem.admin") && !player.hasPermission("myitem.storage")) return;
            if (event.isRightClick()) {
                if (!player.hasPermission("myitem.admin") && !player.hasPermission("myitem.edit")) {
                    player.sendMessage("§cCần quyền myitem.edit.");
                    return;
                }
                player.closeInventory();
                player.performCommand("myitem:myitem edit " + type + " " + id);
                return;
            }
            if (!event.isLeftClick()) return;
            var item = storage.getItem(type, id);
            if (item != null) player.getInventory().addItem(item).values().forEach(left ->
                    player.getWorld().dropItemNaturally(player.getLocation(), left));
        }, next -> openItemPage(player, type, next), () -> openTypePage(player, 0));
    }
}
