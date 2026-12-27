package org.ThienNguyen.feature.loot;

import java.util.*;
import java.util.random.RandomGenerator;
import org.ThienNguyen.core.compat.PaperNames;
import org.ThienNguyen.feature.tier.TierRules;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.MemoryConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.EntityType;

/** All lookups, validation and YAML conversion run at load time, never on a kill. */
public final class DropRules {
    public enum Source { DATABASE, STORAGE, MATERIAL, TEMPLATE }
    public record Reward(Source source, String id, Material material, int min, int max,
                         double weight, List<String> tiers, String message) {
        int quantity(RandomGenerator rng) { return min == max ? min : rng.nextInt(min,max+1); }
    }
    public record Table(String id, double chance, double healthStep, double healthBonus,
                        double lootingBonus, int guarantee, int cooldown, boolean playerOnly,
                        int minLevel, double minHealth, Set<String> worlds, Set<String> tags,
                        String permission, int rolls, List<Reward> rewards) {
        boolean eligible(boolean player, int level, double health, String world, Set<String> mobTags) {
            return (!playerOnly || player) && level >= minLevel && health >= minHealth
                    && (worlds.isEmpty() || worlds.contains(world)) && mobTags.containsAll(tags);
        }
        double probability(double health, int looting, int misses) {
            if (guarantee > 0 && misses >= guarantee - 1) return 100;
            double bonus = healthStep > 0 && healthBonus > 0 ? Math.floor(health / healthStep) * healthBonus : 0;
            return Math.clamp(chance + bonus + looting * lootingBonus, 0.0, 100.0);
        }
        boolean hit(double health, int looting, int misses, RandomGenerator rng) {
            return rng.nextDouble(100.0) < probability(health,looting,misses);
        }
        List<Reward> select(RandomGenerator rng) {
            if (rolls == rewards.size()) return rewards;
            var remaining = new ArrayList<>(rewards);
            var result = new ArrayList<Reward>(rolls);
            for (int i=0;i<rolls;i++) {
                double total = 0;
                for (Reward r : remaining) total += r.weight;
                double point = rng.nextDouble(total);
                int index = 0;
                while (index < remaining.size()-1 && (point -= remaining.get(index).weight) >= 0) index++;
                result.add(remaining.remove(index));
            }
            return result;
        }
    }
    final boolean enabled, autoInventory, autoAll, sound, globalMythic;
    final int budget;
    final List<String> excluded;
    private final Map<String,List<Table>> vanilla = new HashMap<>(), mythic = new HashMap<>();
    private final List<Reward> sources = new ArrayList<>();
    private static final Set<String> REWARD_KEYS = Set.of("id","storage","material","template","amount","weight","tier-pool","message");
    private static final Set<String> TABLE_KEYS = Set.of("enabled","guide","vanilla","mythic","chance","health-scaling","looting-bonus",
            "guarantee-on","cooldown-seconds","require-player","min-level","min-health","worlds","tags","permission","rolls","rewards");
    private final boolean requirePlayer;

    private final Set<String> journeyHunts = new HashSet<>();
    public boolean journeyHunt(String id) { return journeyHunts.contains(id); }
    public DropRules(ConfigurationSection cfg, TierRules tiers) { this(cfg,tiers,null); }
    public DropRules(ConfigurationSection cfg, TierRules tiers, ConfigurationSection journey) {
        checkKeys(cfg,Set.of("settings","tables","Vanilla","MythicMobs"));
        if (cfg.contains("settings")) checkKeys(section(cfg,"settings"),Set.of("enabled","auto-inventory",
                "auto-all-drops","pickup-sound","require-player","max-items-per-kill","excluded-prefixes","apply-global-mythic-drops"));
        // Bare Vanilla/MythicMobs sections predate the switch; keep those servers working.
        enabled = bool(cfg,"settings.enabled",cfg.contains("Vanilla") || cfg.contains("MythicMobs"));
        autoInventory = bool(cfg,"settings.auto-inventory",false);
        autoAll = autoInventory && bool(cfg,"settings.auto-all-drops",false);
        sound = bool(cfg,"settings.pickup-sound",true);
        globalMythic = bool(cfg,"settings.apply-global-mythic-drops",false);
        requirePlayer = bool(cfg,"settings.require-player",false);
        budget = integer(cfg,"settings.max-items-per-kill",64,1,256);
        excluded = cfg.contains("settings.excluded-prefixes") ? strings(cfg,"settings.excluded-prefixes",true)
                : List.of("[💰 Tiền Vàng]","[🎁] Vật phẩm đặc biệt"," ");
        if (!enabled) return;
        for (String root : List.of("Vanilla","MythicMobs","tables")) {
            if (!cfg.contains(root)) continue;
            var group = section(cfg,root);
            for (String key : group.getKeys(false)) {
                if (root.equals("tables")) {
                    var c = section(group,key);
                    if (!bool(c,"enabled",true)) continue;
                    if (!key.matches("[a-z0-9_-]{1,48}")) throw bad(c,"ID: a-z, 0-9, _, -");
                    checkKeys(c,TABLE_KEYS);
                    var mobs = strings(c,"vanilla",false);
                    var custom = strings(c,"mythic",false);
                    if (mobs.isEmpty() && custom.isEmpty()) throw bad(c,"thiếu vanilla hoặc mythic");
                    Table table = parse(c,key,false,tiers);
                    register(vanilla,mobs,table,c);
                    register(mythic,custom,table,c);
                } else {
                    int i = 0;
                    for (var c : entries(group,key)) {
                        String id = root+"."+key+"."+(i++);
                        register(root.equals("Vanilla") ? vanilla : mythic,List.of(key),parse(c,id,true,tiers),c);
                    }
                }
            }
        }
        if (journey!=null && journey.getBoolean("enabled")) {
            var extra = section(journey,"hunts");
            for (String hunt : extra.getKeys(false)) {
                var c = section(extra,hunt);
                if (!bool(c,"enabled",true)) continue;
                if (!hunt.matches("[a-z0-9_-]{1,40}") || cfg.contains("tables.journey_"+hunt)) throw bad(c,"ID hành trình không hợp lệ hoặc trùng");
                checkKeys(c,TABLE_KEYS);
                var mobs = strings(c,"vanilla",false);
                var custom = strings(c,"mythic",false);
                if (mobs.isEmpty() && custom.isEmpty()) throw bad(c,"thiếu vanilla hoặc mythic");
                var table = parse(c,"journey_"+hunt,false,tiers);
                journeyHunts.add(table.id());
                register(vanilla,mobs,table,c);
                register(mythic,custom,table,c);
            }
        }
        for (var index : List.of(vanilla,mythic)) index.replaceAll((id,list) -> List.copyOf(list));
    }
    private void register(Map<String,List<Table>> index,List<String> ids,Table table,ConfigurationSection c) {
        if (ids.contains("ALL") && ids.size()>1) throw bad(c,"ALL phải đứng riêng");
        for (String id : ids) {
            if (index == vanilla && !id.equals("ALL")) {
                try { EntityType.class.getField(id); }
                catch (NoSuchFieldException ex) { throw bad(c,"loại quái không hợp lệ: "+id); }
                if (id.equals("PLAYER")) throw bad(c,"không hỗ trợ PLAYER");
            }
            index.computeIfAbsent(id,k -> new ArrayList<>()).add(table);
        }
    }
    // If there is no possible match, even the optional MythicMobs hook can be skipped.
    boolean mayMatch(String type) {
        return vanilla.containsKey(type) || vanilla.containsKey("ALL") || !mythic.isEmpty();
    }
    List<Table> lookup(boolean custom,String id) {
        if (custom && id.equals("ALL") && !globalMythic) return List.of();
        return (custom ? mythic : vanilla).getOrDefault(id,List.of());
    }
    public void validateReferences(Map<String,YamlConfiguration> files) {
        for (var r : sources) {
            if (r.source != Source.TEMPLATE && r.source != Source.STORAGE) continue;
            String[] pair = r.id.split("/",2);
            String file = (r.source == Source.TEMPLATE ? "templates/" : "items/")+pair[0]+".yml";
            var yaml = files.get(file);
            if (r.source == Source.STORAGE) {
                if (yaml == null) yaml = files.entrySet().stream().filter(e -> e.getKey().equalsIgnoreCase(file))
                        .map(Map.Entry::getValue).findFirst().orElse(null);
                if (yaml != null && yaml.getKeys(false).stream().anyMatch(pair[1]::equalsIgnoreCase)) continue;
            }
            if (yaml == null || !yaml.isConfigurationSection(pair[1])) throw new IllegalArgumentException("Không tìm thấy "+file+" → "+pair[1]);
        }
    }
    public Set<String> databaseIds() {
        var ids = new LinkedHashSet<String>();
        for (var r : sources) if (r.source == Source.DATABASE) ids.add(r.id);
        return ids;
    }
    private Table parse(ConfigurationSection c,String id,boolean legacy,TierRules tiers) {
        var rewards = new ArrayList<Reward>();
        if (legacy) rewards.add(reward(c,tiers));
        else for (var row : entries(c,"rewards")) {
            checkKeys(row,REWARD_KEYS);
            rewards.add(reward(row,tiers));
        }
        if (rewards.isEmpty() || rewards.size()>64) throw bad(c,"rewards: 1–64");
        sources.addAll(rewards);
        double step = 0, bonus = 0;
        if (c.contains("health-scaling")) {
            var health = section(c,"health-scaling");
            checkKeys(health,Set.of("per-health","bonus-chance"));
            step = number(health,"per-health",Double.NaN,0.0001,1e12);
            bonus = number(health,"bonus-chance",Double.NaN,0,100);
        }
        int guarantee = legacy ? 0 : integer(c,"guarantee-on",0,0,1000000);
        int cooldown = legacy ? 0 : integer(c,"cooldown-seconds",0,0,2592000);
        int level = integer(c,"min-level",0,0,Integer.MAX_VALUE);
        String permission = text(c,"permission","");
        boolean player = bool(c,"require-player",requirePlayer) || guarantee>0 || cooldown>0 || level>0 || !permission.isEmpty();
        return new Table(id,number(c,"chance",legacy ? Double.NaN : 100,0,100),step,bonus,
                number(c,"looting-bonus",0,0,100),guarantee,cooldown,player,level,
                number(c,"min-health",0,0,1e12),Set.copyOf(strings(c,"worlds",false)),Set.copyOf(strings(c,"tags",false)),
                permission,integer(c,"rolls",1,1,Math.min(16,rewards.size())),List.copyOf(rewards));
    }
    private static Reward reward(ConfigurationSection c,TierRules tiers) {
        var keys = List.of("id","storage","material","template").stream().filter(c::contains).toList();
        if (keys.size()!=1) throw bad(c,"chọn một: id, storage, material, template");
        String key = keys.getFirst();
        String id = text(c,key,"");
        Source source = switch (key) {
            case "id" -> Source.DATABASE;
            case "storage" -> Source.STORAGE;
            case "template" -> Source.TEMPLATE;
            default -> Source.MATERIAL;
        };
        if ((source==Source.TEMPLATE || source==Source.STORAGE) && !id.matches("[^/]+/[^/]+")) throw bad(c,"cần type/id");
        Material material = null;
        if (source == Source.MATERIAL) {
            material = PaperNames.material(id);
            if (material == null || material == Material.AIR || (org.bukkit.Bukkit.getServer()!=null && (!material.isItem() || material.isAir())))
                throw bad(c,"material: "+id);
        }
        int min=0,max=0;
        if (c.isConfigurationSection("amount")) {
            var amount = section(c,"amount");
            checkKeys(amount,Set.of("min","max"));
            min = integer(amount,"min",1,1,256);
            max = integer(amount,"max",min,min,256);
        } else if (c.contains("amount")) min = max = integer(c,"amount",1,1,256);
        var pool = strings(c,"tier-pool",false);
        if (pool.isEmpty() && c.contains("tier-pool")) throw bad(c,"tier-pool trống");
        if (!pool.isEmpty()) {
            boolean available = false;
            for (String tier : pool) if (tiers.require(tier).weight() > 0) available = true;
            if (!available) throw bad(c,"tier-pool: tất cả weight = 0");
        }
        return new Reward(source,id,material,min,max,number(c,"weight",1,0.000001,1e9),pool,text(c,"message",""));
    }
    private static List<ConfigurationSection> entries(ConfigurationSection parent,String key) {
        if (!parent.isList(key)) throw bad(parent,key+": cần danh sách");
        List<ConfigurationSection> result = new ArrayList<>();
        for (Object row : parent.getList(key)) {
            if (!(row instanceof Map<?,?> map)) throw bad(parent,key+": mỗi dòng phải là một mục");
            result.add(new MemoryConfiguration().createSection(parent.getCurrentPath()+"."+key+"["+result.size()+"]",map));
        }
        return result;
    }
    private static void checkKeys(ConfigurationSection c,Set<String> allowed) {
        for (String key : c.getKeys(false)) if (!allowed.contains(key)) throw bad(c,"khóa không hợp lệ: "+key);
    }
    private static ConfigurationSection section(ConfigurationSection c,String key) {
        var section = c.getConfigurationSection(key);
        if (section == null) throw bad(c,key+": cần nhóm khóa");
        return section;
    }
    private static List<String> strings(ConfigurationSection c,String key,boolean spaces) {
        if (!c.contains(key)) return List.of();
        if (!c.isList(key)) throw bad(c,key+": cần danh sách");
        Set<String> names = new LinkedHashSet<>();
        for (Object o : c.getList(key)) {
            if (!(o instanceof String s) || s.isEmpty() || (!spaces && s.isBlank()) || !names.add(s)) throw bad(c,key+": tên trống, trùng hoặc sai kiểu");
        }
        return List.copyOf(names);
    }
    private static boolean bool(ConfigurationSection c,String key,boolean fallback) {
        if (c.contains(key) && !c.isBoolean(key)) throw bad(c,key+": true/false");
        return c.getBoolean(key,fallback);
    }
    private static String text(ConfigurationSection c,String key,String fallback) {
        if (!c.contains(key)) return fallback;
        if (!c.isString(key) || c.getString(key).isBlank()) throw bad(c,key+": cần chuỗi");
        return c.getString(key);
    }
    private static int integer(ConfigurationSection c,String key,int fallback,int min,int max) {
        if (c.contains(key) && !c.isInt(key)) throw bad(c,key+": cần số nguyên");
        return (int)number(c,key,fallback,min,max);
    }
    private static double number(ConfigurationSection c,String key,double fallback,double min,double max) {
        double value = c.getDouble(key,fallback);
        if ((c.contains(key) && !(c.get(key) instanceof Number)) || !(value>=min && value<=max)) throw bad(c,key+": "+min+".."+max);
        return value;
    }
    private static IllegalArgumentException bad(ConfigurationSection c,String reason) {
        return new IllegalArgumentException("mob-drops.yml • "+c.getCurrentPath()+": "+reason);
    }
}
