package org.ThienNguyen.feature.element.engine;

import java.util.*;
import org.bukkit.Particle;
import org.bukkit.configuration.ConfigurationSection;
import org.ThienNguyen.feature.combat.PlayerCombatCache;
import static org.ThienNguyen.feature.element.engine.ElementCatalog.number;

record Resonance(String id,Map<String,Double> requirements, Map<String,Double> damage,
                 Map<String,Double> defense,Map<String,Double> stats,List<String> passives,ElementRules.Reaction proc) {
    private static Map<String,Double> values(ConfigurationSection config,String field,ElementRules rules) {
        var result = new HashMap<String,Double>();
        var section = config.getConfigurationSection(field);
        if (section == null) return result;
        for (String key : section.getKeys(false)) {
            String name = field.equals("bonuses.stats") ? key : rules.canonical(key.toUpperCase(Locale.ROOT));
            if (field.equals("bonuses.stats") && !PlayerCombatCache.isKnownStat(name)) throw new IllegalArgumentException(field+"."+key);
            result.put(name,number(section,key,0,field.equals("requirements")?0.001:-1e6,1e6));
        }
        return result;
    }
    static Resonance parse(String id, ConfigurationSection c, ElementRules rules) {
        var required = values(c,"requirements",rules);
        if (required.isEmpty()) throw new IllegalArgumentException(id+".requirements");
        var onHit = c.getConfigurationSection("bonuses.on-hit");
        ElementRules.Reaction proc = null;
        if (onHit != null) {
            String spread = onHit.getString("spread");
            if (spread != null && !rules.statuses.containsKey(spread)) throw new IllegalArgumentException(id+".bonuses.on-hit.spread");
            Particle particle = onHit.isString("particle") ? Particle.valueOf(onHit.getString("particle")) : null;
            if (particle != null && org.bukkit.Bukkit.getServer() != null && particle.getDataType()!=Void.class)
                throw new IllegalArgumentException(id+".bonuses.on-hit.particle");
            proc = new ElementRules.Reaction(id,id,"",rules.canonical(onHit.getString("element","")),false,false,0,
                    (int)number(onHit,"cooldown",20,0,72000),number(onHit,"chance",100,0,100),0,0,0,null,List.of(),
                    spread,number(onHit,"splash",0,0,100),number(onHit,"radius",3,0.1,24),
                    Math.min(rules.targetLimit,(int)number(onHit,"targets",3,1,64)),false,0,20,particle);
        }
        return new Resonance(id,required,values(c,"bonuses.damage",rules),values(c,"bonuses.resistance",rules),
                values(c,"bonuses.stats",rules),c.getStringList("bonuses.passives"),proc);
    }
    void grant(PlayerCombatCache.CombatStats owner) {
        var gear = owner.gear;
        for (var entry : requirements.entrySet()) if (gear.points.getOrDefault(entry.getKey(),0.0)<entry.getValue()) return;
        if (!gear.tiers.add(id)) return;
        damage.forEach((key,value) -> gear.damage.merge(key,value,Double::sum));
        defense.forEach(gear.defense::resist);
        stats.forEach((key,value) -> PlayerCombatCache.addToField(owner,key,value));
        gear.passives.addAll(passives);
        if (proc != null) gear.procs.add(proc);
    }
}
