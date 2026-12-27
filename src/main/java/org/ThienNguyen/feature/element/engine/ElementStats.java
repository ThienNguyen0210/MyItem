package org.ThienNguyen.feature.element.engine;

import java.util.*;
import org.ThienNguyen.feature.combat.PlayerCombatCache;
import org.ThienNguyen.feature.stats.ItemStatHelper;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

public final class ElementStats {
    public static final List<String> KEYS = List.of(
            "elemental_damage",
            "elemental_defense",
            "elemental_mastery",
            "elemental_penetration",
            "elemental_crit_chance",
            "elemental_crit_damage",
            "reaction_damage",
            "reaction_resistance",
            "buildup_power",
            "buildup_resistance",
            "status_duration",
            "status_resistance");

    private ElementStats() {}

    public static void collect(PlayerCombatCache.CombatStats stats, PersistentDataContainer pdc,
                               FileConfiguration slots, EquipmentSlot slot,
                               org.ThienNguyen.feature.tier.TierRules.Modifiers tierMods) {
        for (String id : KEYS) {
            for (int i=0; i<2; i++) {
                boolean percent = i==1;
                var key = ItemStatHelper.key(percent ? "pct_" + id : id);
                double value;
                if (pdc.has(key,PersistentDataType.DOUBLE)) value=pdc.get(key,PersistentDataType.DOUBLE);
                else if (pdc.has(key,PersistentDataType.INTEGER)) value=pdc.get(key,PersistentDataType.INTEGER);
                else continue;
                if (slot != null && !ItemStatHelper.allowed(pdc, slots, id, slot, percent)) continue;
                if (Double.isFinite(value)) stats.elementStats.merge(id, percent ? value : tierMods.total(id,value), Double::sum);
            }
        }
    }
}
