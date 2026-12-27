package org.ThienNguyen.feature.upgrade;

import org.bukkit.configuration.ConfigurationSection;

final class Pity {
    static double chance(double base, int count, ConfigurationSection config) {
        int guarantee = config.getInt("pity.guarantee-after", 10);
        if (guarantee > 0 && count >= guarantee) return 100;
        double perFail = Math.max(0, config.getDouble("pity.per-failure", 3));
        double cap = Math.max(0, config.getDouble("pity.max-bonus", 30));
        return Math.clamp(base + Math.min(cap, count * perFail), 0.0, 100.0);
    }
}
