package org.ThienNguyen.feature.stats;

import java.math.BigDecimal;
import org.ThienNguyen.feature.tier.TierRules.Boost;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.random.RandomGenerator;
import java.util.regex.Pattern;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

/** Inclusive, fixed-point rolls. The normal stat holds the mean for non-combat readers. */
public record StatRange(long low, long high, int digits) {
    private static final int[] SCALE = {1, 10, 100, 1000, 10000};
    private static final Pattern INPUT = Pattern.compile("([0-9]{1,10}(?:\\.[0-9]{1,4})?)-([0-9]{1,10}(?:\\.[0-9]{1,4})?)");
    public static final Set<String> SUPPORTED = Set.of(
            "damage", "bow_damage", "true_damage", "magic_damage", "death_damage",
            "pve_damage", "pvp_damage", "all_damage", "critical_chance", "critical_damage",
            "penetration", "armor_pen", "accuracy", "lifesteal", "deep_wound",
            "armor", "magic_defense", "damage_reduction", "pve_defense", "pvp_defense",
            "all_defense", "block_rate", "dodge_rate", "thorns");

    public StatRange {
        if (digits < 0 || digits >= SCALE.length || low < 0 || high < low || high > 1_000_000_000_000_000L)
            throw new IllegalArgumentException("Invalid stat interval");
    }

    public static boolean validInput(String id, String text) {
        try {
            if (org.ThienNguyen.feature.roll.RollRules.mask(text))
                return org.ThienNguyen.feature.roll.RollRules.parse(id,text) != null;
            if (text.matches("[0-9.]+-.*")) return SUPPORTED.contains(id) && parse(text) != null;
            String number = text.endsWith("%") ? text.substring(0,text.length()-1) : text;
            return Double.isFinite(Double.parseDouble(number));
        } catch (IllegalArgumentException bad) { return false; }
    }

    public static StatRange parse(String text) {
        var m = INPUT.matcher(text);
        if (!m.matches()) throw new IllegalArgumentException("min-max");
        var min = new BigDecimal(m.group(1));
        var max = new BigDecimal(m.group(2));
        if (max.compareTo(BigDecimal.valueOf(1_000_000_000)) > 0) throw new IllegalArgumentException("max");
        int precision = Math.max(min.scale(), max.scale());
        return new StatRange(min.movePointRight(precision).longValueExact(),
                max.movePointRight(precision).longValueExact(), precision);
    }

    public double min() { return (double) low / SCALE[digits]; }
    public double max() { return (double) high / SCALE[digits]; }
    public double mean() { return (low + high) / (2.0 * SCALE[digits]); }
    public double sample(RandomGenerator rng) {
        return low == high ? min() : (double) rng.nextLong(low, high + 1) / SCALE[digits];
    }

    public String format(String pattern) {
        if (pattern == null || !pattern.contains("{min}") || !pattern.contains("{max}") || pattern.contains("\n"))
            pattern = "{min}->{max}";
        return pattern.replace("{min}", BigDecimal.valueOf(low, digits).stripTrailingZeros().toPlainString())
                .replace("{max}", BigDecimal.valueOf(high, digits).stripTrailingZeros().toPlainString());
    }

    public static void set(PersistentDataContainer data, String stat, StatRange range) {
        if (!SUPPORTED.contains(stat)) return;
        var key = ItemStatHelper.key("range_" + stat);
        if (range == null) {
            data.remove(key);
            return;
        }
        data.set(ItemStatHelper.key(stat), PersistentDataType.DOUBLE, range.mean());
        data.set(key, PersistentDataType.STRING, range.low + ":" + range.high + ":" + range.digits);
    }

    public static StatRange read(PersistentDataContainer data, String stat) {
        if (data == null || !SUPPORTED.contains(stat)) return null;
        var key = ItemStatHelper.key("range_" + stat);
        if (!data.has(key, PersistentDataType.STRING)) return null;
        var base = ItemStatHelper.key(stat);
        if (!data.has(base, PersistentDataType.DOUBLE)) return null;
        try {
            String[] fields = data.get(key, PersistentDataType.STRING).split(":", -1);
            if (fields.length != 3) return null;
            var range = new StatRange(Long.parseLong(fields[0]), Long.parseLong(fields[1]), Integer.parseInt(fields[2]));
            return data.get(base, PersistentDataType.DOUBLE) == range.mean() ? range : null;
        } catch (IllegalArgumentException badData) { return null; }
    }

    /** Match the upgrade's cent rounding, retaining the existing step where possible. */
    public StatRange resized(double min, double max) {
        int scale = Math.max(digits, min == Math.rint(min) && max == Math.rint(max) ? 0 : 2);
        return new StatRange(Math.round(min * SCALE[scale]), Math.round(max * SCALE[scale]), scale);
    }

    /** Only the randomized part follows percentage multipliers. Flat gems and buffs stay fixed. */
    public static final class Cache {
        private record Entry(StatRange range, Boost boost) {
            double offset(RandomGenerator rng) {
                return boost.total(range.sample(rng)) - boost.total(range.mean());
            }
        }
        private static final class Group {
            final List<Entry> items = new ArrayList<>();
            double multiplier = 1;
        }
        private final Map<String, Group> groups = new HashMap<>();

        public void copyTo(Cache other) {
            groups.forEach((stat, group) -> {
                for (var entry : group.items) other.add(stat,entry.range(),entry.boost());
                other.multiply(stat,group.multiplier);
            });
        }
        public void clear() { groups.clear(); }
        public void add(String stat, StatRange range) {
            add(stat,range,Boost.NONE);
        }
        public void add(String stat, StatRange range, Boost boost) {
            if (range != null && range.low != range.high)
                groups.computeIfAbsent(stat, k -> new Group()).items.add(new Entry(range,boost));
        }
        public void multiply(String stat, double factor) {
            Group group = groups.get(stat);
            if (group != null) group.multiplier *= factor;
        }
        public double roll(String stat, double total, RandomGenerator rng) {
            Group group = groups.get(stat);
            if (group == null) return total;
            double adjustment = 0;
            for (var entry : group.items) adjustment += entry.offset(rng);
            return total + adjustment * group.multiplier;
        }
    }
}
