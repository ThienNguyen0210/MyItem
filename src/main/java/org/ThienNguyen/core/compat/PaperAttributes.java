package org.ThienNguyen.core.compat;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import org.bukkit.Keyed;
import org.bukkit.Registry;
import org.bukkit.attribute.Attribute;

/** Resolve prefixed 1.21 names and modern identifiers once, after the registry is ready. */
public final class PaperAttributes {
    private PaperAttributes() {}
    private static final Map<String, Attribute> VALUES = index();
    public static final Attribute MAX_HEALTH = required("max_health");
    public static final Attribute ATTACK_DAMAGE = required("attack_damage");
    public static final Attribute ATTACK_SPEED = required("attack_speed");
    public static final Attribute MOVEMENT_SPEED = required("movement_speed");
    public static final Attribute ARMOR = required("armor");
    public static final Attribute FOLLOW_RANGE = required("follow_range");
    public static final Attribute KNOCKBACK_RESISTANCE = required("knockback_resistance");

    private static Map<String, Attribute> index() {
        Map<String, Attribute> map = new HashMap<>();
        for (Attribute attribute : Registry.ATTRIBUTE) {
            String key = keyOf(attribute).replace('.', '_');
            map.put(key, attribute);
            map.putIfAbsent(normalize(key), attribute);
        }
        return Map.copyOf(map);
    }

    public static Attribute find(String input) {
        if (input == null || input.isBlank()) return null;
        String name = input.trim().toLowerCase(Locale.ROOT);
        if (name.startsWith("minecraft:")) name = name.substring(10);
        String key = name.replace('.', '_');
        Attribute direct = VALUES.get(key);
        return direct != null ? direct : VALUES.get(normalize(key));
    }

    // Attribute changed from an enum to an interface. Keyed is stable on both APIs.
    private static String keyOf(Keyed attribute) { return attribute.getKey().getKey(); }

    private static String normalize(String key) {
        for (String prefix : new String[]{"generic_", "player_", "zombie_", "horse_"}) {
            if (key.startsWith(prefix)) return key.substring(prefix.length());
        }
        return key;
    }

    public static String storageName(Attribute attr) {
        return keyOf(attr).replace('.', '_').toUpperCase(Locale.ROOT);
    }

    private static Attribute required(String key) {
        Attribute result = find(key);
        if (result == null) throw new IllegalStateException("Missing Paper attribute: " + key);
        return result;
    }
}
