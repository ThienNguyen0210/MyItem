package org.ThienNguyen.core.config;

import java.util.Locale;
import org.ThienNguyen.Main;
import org.bukkit.configuration.ConfigurationSection;

/** Read the active config at execution time, including delayed passive children. */
public enum WorldEffects {
    BLOCKS, BLOCK_TRIGGERS, EXPLOSIONS, LIGHTNING, SUMMONS, DISPLAY_ENTITIES,
    PROJECTILES, PASSIVE_DROPS, COMMANDS, SCRIPTS, MYTHIC_SKILLS;

    private final String key = name().toLowerCase(Locale.ROOT).replace('_','-');

    public boolean enabled() {
        var plugin = Main.getInstance();
        return plugin != null && enabled(plugin.config(PluginConfigs.Key.WORLD_EFFECTS));
    }
    public boolean enabled(ConfigurationSection cfg) {
        return cfg != null && Boolean.TRUE.equals(cfg.get(key));
    }
    public static void validate(ConfigurationSection cfg) {
        for (String key : cfg.getKeys(false)) {
            if (!cfg.isBoolean(key) || java.util.Arrays.stream(values()).noneMatch(effect -> effect.key.equals(key)))
                throw new IllegalArgumentException("config/world-effects.yml: " + key + " — cần khóa hợp lệ và true/false");
        }
    }
    public static boolean weaponAllowed(String name,ConfigurationSection cfg) {
        return switch (name.toLowerCase(Locale.ROOT)) {
            case "lightningstrike" -> LIGHTNING.enabled(cfg);
            case "fireballexplosion" -> PROJECTILES.enabled(cfg) && EXPLOSIONS.enabled(cfg);
            case "voidcrystal" -> EXPLOSIONS.enabled(cfg);
            case "deathmark", "diabocthientinh", "omniswordrain", "soulrelease", "thousandswords" -> DISPLAY_ENTITIES.enabled(cfg);
            default -> true;
        };
    }
}
