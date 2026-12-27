package org.ThienNguyen.core.compat;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;

/** Aliases used by both YAML loading and runtime lookups. */
public final class PaperNames {
    private PaperNames() {}

    public static Material material(String name) {
        if (name == null || name.isBlank()) return null;
        String id = name.trim().toUpperCase(Locale.ROOT);
        if (id.startsWith("MINECRAFT:")) id = id.substring(10);
        if (id.equals("CHAIN") || id.equals("IRON_CHAIN")) {
            Material modern = Material.getMaterial("IRON_CHAIN");
            return modern != null ? modern : Material.getMaterial("CHAIN");
        }
        return Material.getMaterial(id);
    }

    public static Material matchMaterial(String name) {
        Material direct = material(name);
        return direct != null || name == null ? direct : Material.matchMaterial(name);
    }

    public static Material requireMaterial(String name) {
        Material material = material(name);
        if (material == null) throw new IllegalArgumentException("Unknown material: " + name);
        return material;
    }

    // Sound is an enum on early 1.21 and an interface on newer Paper builds.
    // Read static constants by name; never link the plugin to enum methods.
    private static final class Sounds {
        static final List<String> NAMES = Arrays.stream(Sound.class.getFields())
                .filter(field -> Modifier.isStatic(field.getModifiers()) && field.getType() == Sound.class)
                .map(Field::getName).sorted().toList();
        static final Map<String,Sound> RESOLVED = new ConcurrentHashMap<>();
    }

    public static List<String> soundNames() { return Sounds.NAMES; }

    private static String soundId(String name) {
        if (name == null) throw new IllegalArgumentException("Missing sound");
        String id = name.trim().toUpperCase(Locale.ROOT);
        if (id.equals("ENTITY_WOLF_HOWL") && Collections.binarySearch(Sounds.NAMES,id) < 0) return "ENTITY_WOLF_AMBIENT";
        return id;
    }

    public static Sound sound(String name) {
        return Sounds.RESOLVED.computeIfAbsent(soundId(name), id -> {
            try {
                Field field = Sound.class.getField(id);
                if (field.getType() == Sound.class && Modifier.isStatic(field.getModifiers())) return (Sound) field.get(null);
            } catch (ReflectiveOperationException failure) {
                throw new IllegalArgumentException("Unknown sound: " + id, failure);
            }
            throw new IllegalArgumentException("Unknown sound: " + id);
        });
    }

    public static void validateSound(String name) {
        if (Bukkit.getServer() != null) sound(name);
        else if (Collections.binarySearch(Sounds.NAMES,soundId(name)) < 0)
            throw new IllegalArgumentException("Unknown sound: " + name);
    }
}
