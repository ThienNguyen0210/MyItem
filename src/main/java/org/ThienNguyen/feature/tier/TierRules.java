package org.ThienNguyen.feature.tier;

import java.util.*;
import java.util.random.RandomGenerator;
import org.ThienNguyen.feature.roll.RollRules;
import org.ThienNguyen.feature.element.engine.ElementStats;
import org.ThienNguyen.feature.stats.StatRange;
import org.bukkit.configuration.ConfigurationSection;

/** A tier owns only its modifiers. Base item stats and identification never get rewritten. */
public final class TierRules {
    private static final Set<String> RESERVED = Set.of("list", "info", "none", "random", "reroll", "refresh");
    private record Affix(String id, double weight, StatRange range) {}
    public record Policy(int limit, double chance, double cost, double reforge) {
        public static final Policy DEFAULT = new Policy(Integer.MAX_VALUE, 0, 1, 1);
        public int cap(int global) { return Math.min(limit, global); }
        public double price(double base) { return base * cost; }
    }
    public record Tier(String id, String name, double weight, double amplifyPercent, Map<String, Double> bonuses,
                       List<String> pool, int count, Policy policy) {}
    private final Map<String,Tier> tiers = new LinkedHashMap<>();
    private final Map<String,Affix> affixes = new LinkedHashMap<>();
    private final Map<String,String> labels = new HashMap<>();


    public TierRules(ConfigurationSection config) {
        var attributes = config.getConfigurationSection("affixes");
        if (config.contains("affixes") && attributes == null) throw error("affixes", "expected section");
        if (attributes != null) for (String id : attributes.getKeys(false)) {
            var a = attributes.getConfigurationSection(id);
            String path = "affixes." + id;
            if (a == null || !supported(id)) throw error(path,"unknown combat stat");
            double weight = number(a,"weight",1,0.000001,1e6);
            if (!a.isString("range")) throw error(path,"range: 'min-max'");
            StatRange range;
            try { range = StatRange.parse(a.getString("range")); }
            catch (IllegalArgumentException e) { throw error(path, "invalid range"); }
            affixes.put(id,new Affix(id,weight,range));
            labels.put(id,a.getString("name",id));
        }
        var section = config.getConfigurationSection("tiers");
        if (section == null || section.getKeys(false).isEmpty()) throw error("tiers","missing");
        for (String id : section.getKeys(false)) {
            var t = section.getConfigurationSection(id);
            if (t == null || !id.matches("[a-z0-9_-]+") || RESERVED.contains(id)) throw error("tiers."+id,"invalid ID");
            String name = t.getString("display-name", "");
            if (name.isBlank() || name.contains("\n")) throw error(t.getCurrentPath(),"display-name");
            Map<String,Double> bonuses = new LinkedHashMap<>();
            var fixed = t.getConfigurationSection("bonuses");
            if (t.contains("bonuses") && fixed == null) throw error(t.getCurrentPath(),"bonuses");
            if (fixed != null) for (String stat : fixed.getKeys(false)) {
                if (!supported(stat)) throw error(fixed.getCurrentPath(),stat);
                bonuses.put(stat,number(fixed,stat,0,0,1e9));
            }
            if (t.contains("pool") && (!t.isList("pool") || t.getStringList("pool").size() != t.getList("pool").size())) throw error(t.getCurrentPath(),"pool");
            List<String> pool = t.getStringList("pool");
            if (new HashSet<>(pool).size() != pool.size() || !affixes.keySet().containsAll(pool)
                    || !Collections.disjoint(bonuses.keySet(),pool)) throw error(t.getCurrentPath(),"duplicate, unknown or fixed stat in pool");
            int count = integer(t,"affix-count",0,Math.min(pool.size(),16));
            if (t.contains("upgrade") && !t.isConfigurationSection("upgrade")) throw error(t.getCurrentPath(),"upgrade");
            var policy = new Policy(integer(t,"upgrade.max-level",Integer.MAX_VALUE,100000),
                    number(t,"upgrade.chance-bonus",0,-100,100), number(t,"upgrade.cost-multiplier",1,0,1000),
                    number(t,"reforge-multiplier",1,0,1000));
            tiers.put(id,new Tier(id,name,number(t,"weight",1,0,1e6),
                    number(t,"amplify-percent",0,0,10000),Collections.unmodifiableMap(bonuses),
                    List.copyOf(pool),count,policy));
        }
    }

    private static final Set<String> EXTRA = Set.of("health","max_mana","mana_regen","health_regen",
            "exp_bonus","attack_speed","movement_speed","crit_damage_reduction","effect_resistance","cooldown_reduction");
    public static boolean supported(String stat) {
        return StatRange.SUPPORTED.contains(stat) || ElementStats.KEYS.contains(stat) || EXTRA.contains(stat);
    }

    /** A modifier belongs to exactly one item, before gems and global percentage effects. */
    public record Boost(double rate, double flat) {
        public static final Boost NONE = new Boost(0,0);
        public double added(double base) { return base > 0 ? base * rate + flat : 0; }
        public double total(double base) { return base + added(base); }
        public String interval(StatRange range, String pattern, boolean bonusOnly) {
            if (pattern == null || !pattern.contains("{min}") || !pattern.contains("{max}") || pattern.contains("\n"))
                pattern = "{min}->{max}";
            double low = bonusOnly ? added(range.min()) : total(range.min());
            double high = bonusOnly ? added(range.max()) : total(range.max());
            if (bonusOnly && low == high) return numberText(low);
            return pattern.replace("{min}",numberText(low)).replace("{max}",numberText(high));
        }
        public static String numberText(double value) {
            return java.math.BigDecimal.valueOf(value).setScale(6,java.math.RoundingMode.HALF_UP).stripTrailingZeros().toPlainString();
        }
    }
    public record Modifiers(Tier tier, Map<String,Double> rolls) {
        public static final Modifiers NONE = new Modifiers(null,Map.of());
        public Boost forStat(String key) {
            if (tier == null) return Boost.NONE;
            String id = RollRules.statId(key);
            if (!supported(id)) return Boost.NONE;
            double flat = tier.bonuses().getOrDefault(id,0d) + rolls.getOrDefault(id,0d);
            return flat == 0 && tier.amplifyPercent() == 0 ? Boost.NONE : new Boost(tier.amplifyPercent()/100,flat);
        }
        public double total(String key,double base) { return base == 0 ? 0 : forStat(key).total(base); }
    }

    private static IllegalArgumentException error(String path, String message) {
        return new IllegalArgumentException("lore/tiers.yml • " + path + ": " + message);
    }
    private static int integer(ConfigurationSection c, String key, int fallback, int max) {
        if (!c.contains(key)) return fallback;
        if (!c.isInt(key) || c.getInt(key)<0 || c.getInt(key)>max) throw error(c.getCurrentPath()+"."+key,"0.."+max);
        return c.getInt(key);
    }
    private static double number(ConfigurationSection c, String key, double fallback, double min, double max) {
        if (!c.contains(key)) return fallback;
        double v = c.getDouble(key);
        if (!(c.get(key) instanceof Number) || !(v>=min && v<=max)) throw error(c.getCurrentPath()+"."+key, min+".."+max);
        return v;
    }
    public Set<String> ids() { return Collections.unmodifiableSet(tiers.keySet()); }
    public Tier find(String id) { return tiers.get(id); }
    public Tier require(String id) {
        Tier tier = find(id);
        if (tier == null) throw error("tiers", "ID không tồn tại: " + id);
        return tier;
    }
    public Tier select(ConfigurationSection def, RandomGenerator rng) {
        if (def == null) throw error("template", "missing section");
        if (def.contains("tier") && def.contains("tier-pool")) throw error(def.getCurrentPath(),"tier hoặc tier-pool");
        if (def.contains("tier")) return require(def.getString("tier"));
        if (!def.contains("tier-pool")) return null;
        var ids = def.getStringList("tier-pool");
        if (ids.isEmpty() || ids.size() != new HashSet<>(ids).size()) throw error(def.getCurrentPath(),"tier-pool");
        return choose(ids,rng);
    }
    public Tier choose(Collection<String> ids, RandomGenerator rng) {
        return require(pick(ids,id -> require(id).weight(),rng));
    }
    private static String pick(Collection<String> ids, java.util.function.ToDoubleFunction<String> weight, RandomGenerator rng) {
        double sum = 0;
        for (String id : ids) sum += weight.applyAsDouble(id);
        if (sum <= 0) throw error("weight", "không có lựa chọn hợp lệ");
        double draw = rng.nextDouble(sum);
        String last = null;
        for (String id : ids) {
            double w = weight.applyAsDouble(id);
            if (w <= 0) continue;
            last = id;
            if ((draw -= w) < 0) return id;
        }
        return last;
    }
    public Map<String,Double> draw(Tier tier, RandomGenerator rng) {
        return draw(tier,rng,id -> true);
    }
    public Map<String,Double> draw(Tier tier, RandomGenerator rng, java.util.function.Predicate<String> present) {
        var remaining = new ArrayList<>(tier.pool());
        remaining.removeIf(id -> !present.test(id));
        var result = new LinkedHashMap<String,Double>();
        for (int i=0; i<tier.count() && !remaining.isEmpty(); i++) {
            String stat = pick(remaining,id -> affixes.get(id).weight(),rng);
            remaining.remove(stat);
            result.put(stat, affixes.get(stat).range().sample(rng));
        }
        return result;
    }
    // Keep previously awarded values when an admin edits weights or min/max. Never sample on read.
    public static String encode(Map<String,Double> rolls) {
        var text = new StringJoiner(";");
        rolls.forEach((id,value) -> text.add(id+"="+value));
        return text.toString();
    }
    public Map<String,Double> decode(Tier tier, String text) {
        var result = new LinkedHashMap<String,Double>();
        if (text == null || text.isEmpty() || text.length()>2048) return result;
        for (String pair : text.split(";")) {
            int split = pair.indexOf('=');
            if (split<1 || result.size()>=tier.count()) break;
            String stat = pair.substring(0,split);
            if (!tier.pool().contains(stat)) continue;
            try {
                double value = Double.parseDouble(pair.substring(split+1));
                if (value >= 0 && value <= 1e9) result.putIfAbsent(stat,value);
            } catch (NumberFormatException ignored) { /* ignore malformed item data */ }
        }
        return result;
    }
    public List<String> lines(Tier tier) { return List.of(tier.name()); }
    public String label(String stat) { return labels.getOrDefault(stat,stat); }
}
