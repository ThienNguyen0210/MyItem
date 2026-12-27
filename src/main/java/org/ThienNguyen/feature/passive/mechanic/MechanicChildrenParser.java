package org.ThienNguyen.feature.passive.mechanic;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.ThienNguyen.feature.passive.MechanicRegistry;
import org.ThienNguyen.feature.passive.PassiveMechanic;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.MemoryConfiguration;

public final class MechanicChildrenParser {
    private MechanicChildrenParser() {}
    public static List<PassiveMechanic> parse(ConfigurationSection cfg, String key) {
        List<PassiveMechanic> result = new ArrayList<>();
        if (cfg == null) return result;
        List<?> rawList = cfg.getMapList(key);
        for (Object obj : rawList) {
            if (obj instanceof Map<?, ?> map) {
                ConfigurationSection childSection = toSection(map);
                PassiveMechanic m = MechanicRegistry.create(childSection);
                if (m != null) result.add(m);
            }
        }
        return result;
    }
    private static ConfigurationSection toSection(Map<?, ?> map) {
        MemoryConfiguration memCfg = new MemoryConfiguration();
        for (Map.Entry<?, ?> entry : map.entrySet()) {
            memCfg.set(String.valueOf(entry.getKey()), entry.getValue());
        }
        return memCfg;
    }
}
