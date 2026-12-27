package org.ThienNguyen.feature.element.engine;

import java.util.*;
import org.bukkit.configuration.ConfigurationSection;

/** A conversion is allocated from the original physical pool, never from the remainder. */
public record Infusion(String element, double conversion, int priority, boolean stackable, int duration) {
    public Infusion {
        element = element.toUpperCase(Locale.ROOT);
        if (!element.matches("[A-Z0-9_-]+") || !(conversion > 0 && conversion <= 100) || duration < 0)
            throw new IllegalArgumentException("infusion: element / conversion (0,100] / duration");
    }
    public static Infusion read(ConfigurationSection section) {
        return new Infusion(section.getString("element", ""), section.getDouble("conversion"),
                section.getInt("priority",0), section.getBoolean("stackable",false), section.getInt("duration",0));
    }
    public String encode() { return element + ":" + conversion + ":" + priority + ":" + stackable; }
    static Infusion decode(String raw) {
        String[] parts = raw.split(":");
        if (parts.length != 4) throw new IllegalArgumentException("infusion");
        return new Infusion(parts[0],Double.parseDouble(parts[1]),Integer.parseInt(parts[2]),Boolean.parseBoolean(parts[3]),0);
    }
    record Split(double remaining, Map<String,Double> damage) {}
    static Split split(double physical, List<Infusion> sources, double cap) {
        if (physical <= 0 || sources.isEmpty() || cap <= 0) return new Split(physical,Map.of());
        List<Infusion> sorted = new ArrayList<>(sources);
        sorted.sort(Comparator.comparingInt(Infusion::priority).reversed());
        Map<String,Double> result = new LinkedHashMap<>();
        double available = Math.min(100,cap), remaining = physical;
        for (Infusion source : sorted) {
            if (!result.isEmpty() && !source.stackable) continue;
            double percent = Math.min(source.conversion,available);
            double value = Math.min(remaining,physical * (percent / 100));
            result.merge(source.element,value,Double::sum);
            remaining -= value;
            available -= percent;
            if (available <= 0 || !source.stackable) break;
        }
        return new Split(remaining,result);
    }
}
