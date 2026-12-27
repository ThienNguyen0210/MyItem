package org.ThienNguyen.feature.upgrade;

import java.util.HashMap;
import java.util.Map;
import org.bukkit.configuration.ConfigurationSection;

/** Shared price table for the upgrade menu and the actual transaction. */
public final class UpgradeCosts {
    private final Map<Integer, Double> levels = new HashMap<>();
    private final double fallback;

    public UpgradeCosts(ConfigurationSection config) {
        Object mode = config.get("vault");
        if (mode instanceof Number n && n.doubleValue() == 0) {
            fallback = 0;
            return;
        }
        // Existing servers without a switch keep their configured fees.
        if (mode != null && (!(mode instanceof Number n) || n.doubleValue() != 1))
            throw new IllegalArgumentException("config/upgrades/settings.yml: vault phải là số 0 hoặc 1");
        fallback = config.getDouble("upgrade-costs.default-cost",500.0);
        var costs = config.getConfigurationSection("upgrade-costs.levels");
        if (costs != null) for (String key : costs.getKeys(false)) {
            try {
                levels.put(Integer.parseInt(key),costs.getDouble(key));
            } catch (NumberFormatException ignored) { /* Only numeric levels have a price. */ }
        }
    }

    public double forLevel(int nextLevel) {
        return levels.getOrDefault(nextLevel,fallback);
    }
}
