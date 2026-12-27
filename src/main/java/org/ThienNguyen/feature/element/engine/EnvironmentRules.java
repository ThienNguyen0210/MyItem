package org.ThienNguyen.feature.element.engine;

import java.util.*;
import org.bukkit.*;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.LivingEntity;

/** Only sample locations used by enabled rules. Cache environmental facts, not damage. */
final class EnvironmentRules {
    record Facts(String world,String dimension,String biome,boolean storm,boolean thunder,
                 boolean night,boolean sky,boolean water,int lava) {}
    record Effect(double damage,double buildup) {
        static final Effect NORMAL = new Effect(1,1);
        Effect times(Effect other) { return new Effect(damage*other.damage,buildup*other.buildup); }
    }
    record Conditions(String world,String dimension,Set<String> biomes,String weather,String time,
                      Boolean sky,Boolean water,int radius) {
        boolean matches(Facts f) {
            if (!world.isBlank() && !world.equalsIgnoreCase(f.world)) return false;
            if (!dimension.isBlank() && !dimension.equalsIgnoreCase(f.dimension)) return false;
            if (!biomes.isEmpty() && !biomes.contains(f.biome)) return false;
            if (sky != null && sky != f.sky || water != null && water != f.water) return false;
            if (radius > 0 && f.lava > radius) return false;
            if (!time.isEmpty() && time.equals("NIGHT") != f.night) return false;
            return switch (weather) {
                case "RAIN" -> f.storm;
                case "THUNDER" -> f.thunder;
                case "CLEAR" -> !f.storm;
                default -> true;
            };
        }
    }
    private record Rule(String id,boolean target,Conditions when,Map<String,Effect> effects) {}
    private record Sample(UUID world,int x,int y,int z,boolean water,int radius,long until,Facts facts) {}
    record Result(Map<String,Effect> effects,List<String> names) {
        static final Result NONE = new Result(Map.of(),List.of());
        Effect get(String id) { return effects.getOrDefault(id,Effect.NORMAL); }
    }
    private final List<Rule> rules = new ArrayList<>();
    private final LinkedHashMap<UUID,Sample> samples = new LinkedHashMap<>(128,0.75f,true);
    private final int ttl;
    private int sourceLava, targetLava;
    private boolean sky, biomes;

    EnvironmentRules(ConfigurationSection config,ElementRules elements) {
        ttl = (int)ElementCatalog.number(config,"cache-ticks",10,0,1200);
        if (config.contains("enabled") && !config.isBoolean("enabled")) throw new IllegalArgumentException("elements/environment.yml: enabled");
        if (!config.getBoolean("enabled",false)) return;
        var section = config.getConfigurationSection("rules");
        if (section == null) throw new IllegalArgumentException("elements/environment.yml: rules");
        for (String id : section.getKeys(false)) {
            if (!section.getBoolean(id+".enabled",true)) continue;
            String path = "elements/environment.yml: rules."+id;
            var c = section.getConfigurationSection(id+".conditions");
            var m = section.getConfigurationSection(id+".modifiers");
            String location = section.getString(id+".location","target");
            if (c == null || m == null || !Set.of("attacker","target").contains(location)) throw new IllegalArgumentException(path);
            String weather = c.getString("weather","").toUpperCase(Locale.ROOT);
            String time = c.getString("time","").toUpperCase(Locale.ROOT);
            if (!Set.of("","CLEAR","RAIN","THUNDER").contains(weather)) throw new IllegalArgumentException(path+".conditions.weather");
            if (!Set.of("","DAY","NIGHT").contains(time)) throw new IllegalArgumentException(path+".conditions.time");
            for (String key : c.getKeys(false)) {
                if (!Set.of("world","dimension","biomes","weather","time","near-lava","in-water","exposed-to-sky").contains(key))
                    throw new IllegalArgumentException(path+".conditions."+key);
            }
            if (c.contains("biomes") && !c.isList("biomes")) throw new IllegalArgumentException(path+".conditions.biomes");
            int radius = (int)ElementCatalog.number(c,"near-lava",0,0,3);
            if (location.equals("attacker")) sourceLava = Math.max(sourceLava,radius);
            else targetLava = Math.max(targetLava,radius);
            sky |= c.contains("exposed-to-sky");
            biomes |= c.contains("biomes");
            if (c.getKeys(false).isEmpty()) throw new IllegalArgumentException(path+".conditions");
            for (String flag : List.of("in-water","exposed-to-sky")) if (c.contains(flag) && !c.isBoolean(flag))
                throw new IllegalArgumentException(path+".conditions."+flag);
            var when = new Conditions(c.getString("world",""),c.getString("dimension",""),Set.copyOf(c.getStringList("biomes")),
                    weather,time,c.contains("exposed-to-sky")?c.getBoolean("exposed-to-sky"):null,
                    c.contains("in-water")?c.getBoolean("in-water"):null,radius);
            Map<String,Effect> mods = new HashMap<>();
            for (String key : m.getKeys(false)) {
                var effect = new Effect(ElementCatalog.number(m,key+".damage-multiplier",1,0,100),
                        ElementCatalog.number(m,key+".buildup-multiplier",1,0,100));
                mods.put(elements.canonical(key),effect);
            }
            rules.add(new Rule(id,location.equals("target"),when,mods));
        }
    }
    Result resolve(Facts source,Facts target) {
        Map<String,Effect> effects = null;
        List<String> names = null;
        for (Rule rule : rules) {
            if (!rule.when.matches(rule.target ? target : source)) continue;
            if (effects == null) { effects = new HashMap<>(); names = new ArrayList<>(); }
            names.add(rule.id);
            for (var entry : rule.effects.entrySet()) effects.merge(entry.getKey(),entry.getValue(),Effect::times);
        }
        return effects == null ? Result.NONE : new Result(effects,names);
    }
    Result forHit(LivingEntity source,LivingEntity target,long now) {
        if (rules.isEmpty()) return Result.NONE;
        return resolve(sample(source,now,sourceLava),sample(target,now,targetLava));
    }
    private Facts sample(LivingEntity entity,long now,int radius) {
        Location loc = entity.getLocation();
        World world = entity.getWorld();
        int x=loc.getBlockX(),y=loc.getBlockY(),z=loc.getBlockZ();
        boolean water = entity.isInWater();
        var cached = samples.get(entity.getUniqueId());
        if (cached != null && cached.until > now && cached.world.equals(world.getUID()) && cached.x==x && cached.y==y && cached.z==z && cached.water==water && cached.radius>=radius) return cached.facts;
        long time = world.getTime();
        var facts = new Facts(world.getName(),world.getEnvironment().name(),biomes ? ((org.bukkit.Keyed) world.getBiome(x,y,z)).getKey().getKey().toUpperCase(Locale.ROOT) : "",
                world.hasStorm(),world.isThundering(),time>=13000 && time<23000,
                sky && world.getHighestBlockYAt(x,z) <= y,water,nearestLava(world,x,y,z,radius));
        if (ttl>0) {
            samples.put(entity.getUniqueId(),new Sample(world.getUID(),x,y,z,water,radius,now+ttl,facts));
            if (samples.size()>2048) samples.pollFirstEntry();
        }
        return facts;
    }
    private int nearestLava(World w,int x,int y,int z,int lavaRadius) {
        int nearest = Integer.MAX_VALUE;
        if (lavaRadius == 0) return nearest;
        for (int dx=-lavaRadius;dx<=lavaRadius;dx++) for (int dz=-lavaRadius;dz<=lavaRadius;dz++) {
            if (!w.isChunkLoaded((x+dx)>>4,(z+dz)>>4)) continue;
            for (int dy=-lavaRadius;dy<=lavaRadius;dy++) {
                int distance = Math.max(Math.abs(dx),Math.max(Math.abs(dy),Math.abs(dz)));
                if (distance >= nearest || y+dy<w.getMinHeight() || y+dy>=w.getMaxHeight()) continue;
                if (w.getBlockAt(x+dx,y+dy,z+dz).getType()==Material.LAVA) nearest=distance;
            }
        }
        return nearest;
    }
    void forget(UUID id) { samples.remove(id); }
}
