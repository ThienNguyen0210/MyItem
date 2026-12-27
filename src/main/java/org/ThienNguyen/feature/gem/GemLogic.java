package org.ThienNguyen.feature.gem;

import java.util.ArrayList;
import java.util.List;
import org.ThienNguyen.Main;
import org.bukkit.NamespacedKey;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;

public class GemLogic {
    public static double getTotalStat(ItemStack item, String statName) {
        double total = 0;
        FileConfiguration config = Main.getInstance().getGemConfig();
        for (String gemId : getGemsOnItem(item)) {
            List<String> stats = config.getStringList(gemId + ".apply.stats");
            for (String line : stats) {
                String[] parts = line.split(":");
                if (parts.length == 2 && parts[0].trim().equalsIgnoreCase(statName)) {
                    total += Double.parseDouble(parts[1].trim());
                }
            }
        }
        return total;
    }
    public static List<String> getAbilities(ItemStack item) {
        List<String> abilities = new ArrayList<>();
        FileConfiguration config = Main.getInstance().getGemConfig();
        for (String gemId : getGemsOnItem(item)) {
            List<String> gemAbils = config.getStringList(gemId + ".apply.ability");
            for (String line : gemAbils) {
                String[] parts = line.split(":");
                if (parts.length == 2) {
                    String name = parts[0].trim().toUpperCase();
                    String[] val = parts[1].trim().split(" ");
                    if (val.length == 2) {
                        abilities.add(name + ":" + val[0] + ":" + val[1]);
                    }
                }
            }
        }
        return abilities;
    }
    public static List<String> getBuffs(ItemStack item) {
        List<String> buffs = new ArrayList<>();
        FileConfiguration config = Main.getInstance().getGemConfig();
        for (String gemId : getGemsOnItem(item)) {
            buffs.addAll(config.getStringList(gemId + ".apply.BUFF"));
        }
        return buffs;
    }
    public static List<String> getGemsOnItem(ItemStack item) {
        if (item == null || !item.hasItemMeta()) return new ArrayList<>();
        return new ArrayList<>(gemsFrom(item.getItemMeta().getPersistentDataContainer()));
    }
    public static List<String> gemsFrom(org.bukkit.persistence.PersistentDataContainer pdc) {
        String data = pdc.get(org.ThienNguyen.feature.stats.ItemStatHelper.key("item_sockets"), PersistentDataType.STRING);
        if (data == null || data.isEmpty()) return List.of();
        List<String> gems = new ArrayList<>();
        for (String s : data.split("\\|")) {
            if (!s.startsWith("EMPTY_")) gems.add(s);
        }
        return gems;
    }
}
