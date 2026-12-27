package org.ThienNguyen.feature.element.engine;

import java.util.*;
import org.bukkit.Particle;
import org.bukkit.configuration.ConfigurationSection;
import org.ThienNguyen.Main;
import org.ThienNguyen.core.config.PluginConfigs.Key;

/** Parse once on enable/reload. Rules refer to data IDs, never Java element enums. */
public final class ElementRules {
    record Mode(double damage, double buildup, double duration, double reaction) {}
    record Status(String id, int duration, int interval, int immunity, int stacks, double damage,
                  boolean movingOnly, boolean root, boolean disarm, boolean silence, double slow,
                  double attackSlow, double armorBreak, double incoming, double healingReduction,
                  double buffReduction, double undeadBonus, Map<String, Double> vulnerable) {}
    record Affinity(String status, double chance, String full, double threshold, double hit,
                    double level, int delay, double decay) {}
    record Reaction(String id, String name, String aura, String trigger, boolean both, boolean consume,
                    int priority, int cooldown, double chance, double bonus, double physical, double drain,
                    String status, List<String> clear, String spread, double splash, double radius,
                    int targets, boolean chain, int zone, int interval, Particle particle) {
        String required(String element) {
            if (trigger.equals(element)) return aura;
            return both && aura.equals(element) ? trigger : null;
        }
    }
    final Map<String, Status> statuses = new LinkedHashMap<>();
    final Map<String, Affinity> affinities = new LinkedHashMap<>();
    final Map<String, String> aliases = new HashMap<>();
    final List<Reaction> reactions = new ArrayList<>();
    final Mode player, monster, boss;
    final Set<String> bosses;
    final boolean enabled, shieldsEnabled, reactionsEnabled, statusesEnabled, buildupEnabled, mobAttacks, visuals, splashEnabled;
    final int auraTicks, cooldown, zoneLimit, targetLimit;
    final ProgressDisplay progress;
    final boolean showBar, secondaryPlayers;
    final int width;
    final String barText, reactionText, bossTag;
    final double masteryBonus, half, defense, maxDefense, crit;

    public static ElementRules load(Main main) {
        return new ElementRules(main.config(Key.ELEMENT_ENGINE), main.config(Key.ELEMENT_STATUS),
                main.config(Key.ELEMENT_BUILDUP), main.config(Key.ELEMENT_REACTIONS));
    }

    public ElementRules(ConfigurationSection cfg, ConfigurationSection effects,
                        ConfigurationSection buildup, ConfigurationSection combos) {
        if (!cfg.isBoolean("enabled")) throw invalid(cfg,"enabled");
        enabled = cfg.getBoolean("enabled");
        shieldsEnabled = flag(cfg,"shields");
        reactionsEnabled = flag(cfg,"reactions");
        statusesEnabled = flag(cfg,"statuses");
        buildupEnabled = flag(cfg,"buildup");
        mobAttacks = flag(cfg,"mob-attacks");
        visuals = flag(cfg,"visuals");
        splashEnabled = flag(cfg,"splash");
        progress = new ProgressDisplay(cfg);
        showBar = progress.mode != ProgressDisplay.Mode.NONE;
        width = integer(cfg,"bar.width",10,1,40);
        barText = cfg.getString("bar.text","{element} {bar}");
        reactionText = cfg.getString("bar.reaction","{name} {element} {bar}");
        bossTag = cfg.getString("boss-tag","myitem_boss");
        secondaryPlayers = cfg.getBoolean("secondary-hit-players");
        auraTicks = integer(cfg,"aura-ticks",100,1,72000);
        cooldown = integer(cfg,"reaction-cooldown",10,0,72000);
        zoneLimit = integer(cfg,"max-zones",0,0,512);
        int targets = targetLimit = integer(cfg,"max-targets",8,1,64);
        masteryBonus = num(cfg,"mastery.bonus",2,0,100);
        half = num(cfg,"mastery.half-point",500,0.001,1e9);
        defense = num(cfg,"defense-per-level",2,0,100);
        maxDefense = num(cfg,"max-defense",90,0,100);
        crit = num(cfg,"base-crit-multiplier",1.5,1,100);
        player = mode(cfg,"player"); monster = mode(cfg,"monster"); boss = mode(cfg,"boss");
        bosses = Set.copyOf(cfg.getStringList("boss-types"));
        var map = cfg.getConfigurationSection("aliases");
        if (map != null) for (String name : map.getKeys(false)) {
            if (!map.isString(name) || map.getString(name).isBlank()) throw invalid(map,name);
            aliases.put(name.toUpperCase(Locale.ROOT), map.getString(name).toUpperCase(Locale.ROOT));
        }
        for (String alias : aliases.keySet()) {
            var visited = new HashSet<String>();
            String target = alias;
            while (aliases.containsKey(target)) {
                if (!visited.add(target)) throw invalid(cfg,"aliases."+alias);
                target = aliases.get(target);
            }
            aliases.put(alias,target);
        }
        for (String id : effects.getKeys(false)) {
            var c = child(effects,id);
            Map<String, Double> weaknesses = new HashMap<>();
            var weak = c.getConfigurationSection("vulnerable");
            if (weak != null) for (String k : weak.getKeys(false)) weaknesses.put(canonical(k),num(weak,k,0,-100,1000));
            statuses.put(id, new Status(id,integer(c,"duration",60,1,72000),integer(c,"interval",20,1,72000),
                    integer(c,"immunity",0,0,72000),integer(c,"max-stacks",1,1,100),num(c,"damage",0,0,1e6),
                    c.getBoolean("moving-only"),c.getBoolean("root"),c.getBoolean("disarm"),c.getBoolean("silence"),
                    ratio(c,"slow"),ratio(c,"attack-slow"),ratio(c,"armor-break"),ratio(c,"incoming"),
                    ratio(c,"healing-reduction"),ratio(c,"buff-reduction"),ratio(c,"undead-bonus"), Map.copyOf(weaknesses)));
        }
        var defaults = child(buildup,"defaults");
        var types = child(buildup,"elements");
        for (String id : types.getKeys(false)) {
            var c = child(types,id);
            if (!c.getBoolean("enabled",true)) continue;
            affinities.put(id,new Affinity(status(c,"status"),num(c,"chance",100,0,100),status(c,"full"),
                    num(c,"threshold",num(defaults,"threshold",100,0.001,1e8),0.001,1e8),
                    num(c,"per-hit",num(defaults,"per-hit",25,0,1e8),0,1e8),
                    num(c,"per-level",num(defaults,"per-level",0,0,1e8),0,1e8),
                    integer(c,"decay-delay",integer(defaults,"decay-delay",60,0,72000),0,72000),
                    num(c,"decay-per-second",num(defaults,"decay-per-second",10,0,1e8),0,1e8)));
        }
        if (!reactionsEnabled) return;
        for (String id : combos.getKeys(false)) {
            var c = child(combos,id);
            if (!c.getBoolean("enabled",true)) continue;
            String a = canonical(c.getString("aura", "")), b = canonical(c.getString("trigger", ""));
            if (!types.contains(a)) throw invalid(c,"aura");
            if (!types.contains(b)) throw invalid(c,"trigger");
            if (!affinities.containsKey(a) || !affinities.containsKey(b)) continue;
            if (c.contains("clear") && !c.isList("clear")) throw invalid(c,"clear");
            for (String clear : c.getStringList("clear")) if (!statuses.containsKey(clear)) throw invalid(c,"clear");
            Particle particle = null;
            if (c.isString("particle")) {
                try { particle = Particle.valueOf(c.getString("particle")); }
                catch (IllegalArgumentException ex) { throw invalid(c,"particle"); }
                if (org.bukkit.Bukkit.getServer() != null && particle.getDataType() != Void.class) throw invalid(c,"particle");
            }
            reactions.add(new Reaction(id,c.getString("name",id),a,b,c.getBoolean("bidirectional",true),
                    c.getBoolean("consume-aura",cfg.getBoolean("consume-aura",true)),c.getInt("priority"),
                    integer(c,"cooldown",0,0,72000),num(c,"chance",100,0,100),num(c,"bonus",0,0,100),
                    num(c,"physical",0,0,100),num(c,"lifesteal",0,0,10),status(c,"status"),c.getStringList("clear"),
                    status(c,"spread"),num(c,"splash",0,0,100),num(c,"radius",4,0.1,24),
                    Math.min(targets,integer(c,"targets",3,1,64)),c.getBoolean("chain"),
                    integer(c,"zone-ticks",0,0,1200),integer(c,"interval",20,5,1200),particle));
        }
        reactions.sort(Comparator.comparingInt(Reaction::priority).reversed());
    }

    /** The caller supplies the canonical element, including aliases and infused damage. */
    double undeadBonus(String element) {
        if (!statusesEnabled) return 0;
        Affinity affinity = affinities.get(element);
        if (affinity == null || affinity.status() == null) return 0;
        Status status = statuses.get(affinity.status());
        return status == null ? 0 : status.undeadBonus();
    }

    String canonical(String id) { String key = id.toUpperCase(Locale.ROOT); return aliases.getOrDefault(key,key); }
    double mastery(double points) {
        double effective = Math.max(0,points);
        return 1 + masteryBonus * effective / (effective + half);
    }
    private String status(ConfigurationSection c,String key) {
        if (!c.contains(key)) return null;
        String id = c.getString(key);
        if (!statuses.containsKey(id)) throw invalid(c,key);
        return id;
    }
    private static boolean flag(ConfigurationSection cfg,String name) {
        String key = "features."+name;
        if (cfg.contains(key) && !cfg.isBoolean(key)) throw invalid(cfg,key);
        return cfg.getBoolean(key,false);
    }
    private static Mode mode(ConfigurationSection c, String name) {
        String p = "modes." + name + ".";
        return new Mode(num(c,p+"damage",1,0,100),num(c,p+"buildup",1,0,100),
                num(c,p+"duration",1,0,100),num(c,p+"reaction",1,0,100));
    }
    private static ConfigurationSection child(ConfigurationSection parent,String key) {
        var result = parent.getConfigurationSection(key);
        if (result == null) throw invalid(parent,key);
        return result;
    }
    private static double ratio(ConfigurationSection cfg,String key) { return num(cfg,key,0,0,1); }
    private static int integer(ConfigurationSection cfg,String key,int fallback,int min,int max) {
        if (cfg.contains(key) && !cfg.isInt(key)) throw invalid(cfg,key);
        return (int) num(cfg,key,fallback,min,max);
    }
    private static double num(ConfigurationSection cfg,String key,double fallback,double min,double max) {
        if (!cfg.contains(key)) return fallback;
        if (!(cfg.get(key) instanceof Number value) || !(value.doubleValue() >= min && value.doubleValue() <= max))
            throw invalid(cfg,key);
        return value.doubleValue();
    }
    private static IllegalArgumentException invalid(ConfigurationSection cfg,String path) {
        return new IllegalArgumentException((cfg.getCurrentPath() == null || cfg.getCurrentPath().isEmpty() ? "" : cfg.getCurrentPath()+".")+path);
    }
}
