package org.ThienNguyen.feature.effect;

import java.util.Map;
import org.ThienNguyen.integration.MMOCORE;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

public class EffectUpdater {
    private static final EquipmentSlot[] SLOTS = { EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS,
            EquipmentSlot.FEET, EquipmentSlot.HAND, EquipmentSlot.OFF_HAND };
    public void updatePlayerEffects(Player player) {
        if (player == null || !player.isOnline()) return;
        var inventory = player.getInventory();
        for (var slot : SLOTS) {
            ItemStack item = inventory.getItem(slot);
            if (item == null || item.getType().isAir() || !item.hasItemMeta()) continue;
            var data = item.getItemMeta().getPersistentDataContainer();
            var effects = BuffData.readEffects(data);
            if (effects.isEmpty() || !MMOCORE.meetsRequirements(player, data)) continue;
            for (Map.Entry<String, Integer> entry : effects.entrySet()) {
                PotionEffectType type = PotionEffectType.getByName(entry.getKey());
                if (type != null) {
                    int level = entry.getValue();
                    if (level <= 0) continue;
                    int effective = org.ThienNguyen.Main.getInstance().elements().buffLevel(player, level);
                    if (effective > 0) player.addPotionEffect(new PotionEffect(type, 80, effective - 1, true, false, true));
                }
            }
        }
    }
}
