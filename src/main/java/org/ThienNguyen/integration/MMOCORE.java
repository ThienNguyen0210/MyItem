package org.ThienNguyen.integration;

import net.Indyuce.mmocore.api.player.PlayerData;
import org.bukkit.Bukkit;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.ThienNguyen.feature.stats.ItemStatHelper;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import studio.magemonkey.fabled.Fabled;
import studio.magemonkey.fabled.api.player.PlayerClass;

public class MMOCORE {
    /**
     * Kiểm tra điều kiện sử dụng item (Level + Class)
     */
    public static boolean canUse(Player player, ItemStack item) {
        if (item == null || item.getType().isAir() || !item.hasItemMeta()) return true;
        return meetsRequirements(player, item.getItemMeta().getPersistentDataContainer());
    }
    public static boolean meetsRequirements(Player player, PersistentDataContainer data) {
        var levelKey = ItemStatHelper.key("level_require");
        var classKey = ItemStatHelper.key("class_require");
        if (!data.has(levelKey) && !data.has(classKey)) return true;
        boolean mmo = isPluginEnabled("MMOCore");
        if (!mmo && !isPluginEnabled("Fabled")) return true;
        var decimal = PersistentDataType.DOUBLE;
        int level = data.has(levelKey, decimal) ? data.getOrDefault(levelKey, decimal, 0.0).intValue()
                : data.getOrDefault(levelKey, PersistentDataType.INTEGER, 0);
        if (level > 0 && (mmo ? getPlayerLevelMMOCore(player) : getPlayerLevelFabled(player)) < level) return false;
        String required = data.get(classKey, PersistentDataType.STRING);
        if (required == null || required.isEmpty() || required.equalsIgnoreCase("None")) return true;
        String actual = mmo ? getPlayerClassIdMMOCore(player) : getPlayerClassIdFabled(player);
        return actual == null || actual.equalsIgnoreCase(required);
    }
    private static boolean isPluginEnabled(String name) {
        return Bukkit.getPluginManager().isPluginEnabled(name);
    }
    private static int getPlayerLevelFabled(Player player) {
        try {
            studio.magemonkey.fabled.api.player.PlayerData fabledData = Fabled.getData(player);
            if (fabledData != null && fabledData.getMainClass() != null) {
                return fabledData.getMainClass().getLevel();
            }
        } catch (NoClassDefFoundError | Exception ignored) {}
        return 0;
    }
    private static String getPlayerClassIdFabled(Player player) {
        try {
            studio.magemonkey.fabled.api.player.PlayerData fabledData = Fabled.getData(player);
            if (fabledData != null && fabledData.getMainClass() != null) {
                PlayerClass mainClass = fabledData.getMainClass();
                return mainClass.getData().getName();
            }
        } catch (NoClassDefFoundError | Exception ignored) {}
        return null;
    }
    private static int getPlayerLevelMMOCore(Player player) {
        try {
            PlayerData data = PlayerData.get(player);
            return data.getLevel();
        } catch (NoClassDefFoundError | Exception ignored) {}
        return 0;
    }
    private static String getPlayerClassIdMMOCore(Player player) {
        try {
            PlayerData data = PlayerData.get(player);
            if (data.getProfess() != null) {
                return data.getProfess().getId();
            }
        } catch (NoClassDefFoundError | Exception ignored) {}
        return null;
    }
}
