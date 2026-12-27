package org.ThienNguyen.feature.set;

import org.bukkit.inventory.EquipmentSlot;

import java.util.*;
import org.ThienNguyen.Main;
import org.ThienNguyen.core.config.PluginConfigs.Key;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

public final class ItemSets {
    private final Main plugin;
    public ItemSets(Main plugin) { this.plugin = plugin; }
    private static final EquipmentSlot[] SLOTS = { EquipmentSlot.FEET, EquipmentSlot.LEGS, EquipmentSlot.CHEST,
            EquipmentSlot.HEAD, EquipmentSlot.HAND, EquipmentSlot.OFF_HAND };
    private static NamespacedKey key() { return org.ThienNguyen.feature.stats.ItemStatHelper.key("item_set"); }

    public static void assign(ItemStack item, String set) {
        item.editMeta(meta -> {
            if (set.equalsIgnoreCase("none")) meta.getPersistentDataContainer().remove(key());
            else meta.getPersistentDataContainer().set(key(), PersistentDataType.STRING, set);
        });
    }

    public void start() {
        plugin.getServer().getScheduler().runTaskTimer(plugin, () -> {
            for (Player player : plugin.getServer().getOnlinePlayers()) refresh(player);
        }, 1L, 20L);
    }

    private void refresh(Player player) {
        if (player.isDead()) return;
        var inv = player.getInventory();
        Map<String, Integer> counts = null;
        for (var slot : SLOTS) {
            ItemStack stack = inv.getItem(slot);
            if (stack == null || !stack.hasItemMeta()) continue;
            var meta = stack.getItemMeta();
            var data = meta.getPersistentDataContainer();
            String id = data.get(key(), PersistentDataType.STRING);
            if (id == null) continue;
            var rules = plugin.journey();
            if (rules.enabled && rules.set.equals(id)) {
                String template = data.getOrDefault(org.ThienNguyen.feature.stats.ItemStatHelper.key("template_id"),PersistentDataType.STRING,"");
                if (rules.pieces.containsValue(template) && (!template.equals(rules.pieces.get(slot))
                        || !org.ThienNguyen.feature.roll.RollLore.identified(meta))) continue;
            }
            if (!org.ThienNguyen.feature.stats.ItemStatHelper.isOwner(player,data)
                    || !org.ThienNguyen.integration.MMOCORE.meetsRequirements(player,data)) continue;
            if (counts == null) counts = new HashMap<>();
            counts.merge(id, 1, Integer::sum);
        }
        if (counts == null) return;
        Map<PotionEffectType, Integer> bonuses = new HashMap<>();
        counts.forEach((id, count) -> {
            var levels = plugin.config(Key.SETS).getConfigurationSection(id + ".bonuses");
            if (levels == null) return;
            for (int i = 1; i <= count; i++) {
                var effects = levels.getConfigurationSection(i + ".effects");
                if (effects == null) continue;
                for (String name : effects.getKeys(false)) {
                    var type = PotionEffectType.getByName(name);
                    if (type != null) bonuses.merge(type, Math.clamp(effects.getInt(name), 0, 255), Math::max);
                }
            }
        });
        bonuses.forEach((type, level) -> {
            int effective = plugin.elements().buffLevel(player, level + 1);
            if (effective > 0) player.addPotionEffect(new PotionEffect(type, 50, effective - 1, true, false));
        });
    }
}
