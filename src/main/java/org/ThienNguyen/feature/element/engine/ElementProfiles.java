package org.ThienNguyen.feature.element.engine;

import java.util.*;
import org.ThienNguyen.integration.MythicMobHook;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;

final class ElementProfiles {
    static final class Defense {
        final Map<String,Double> resistance = new HashMap<>(), thresholds = new HashMap<>();
        final Set<String> immune = new HashSet<>(), statuses = new HashSet<>(), reactions = new HashSet<>();
        void merge(Defense other) {
            other.resistance.forEach((k,v) -> resistance.merge(k,v,Double::sum));
            thresholds.putAll(other.thresholds);
            immune.addAll(other.immune);
            statuses.addAll(other.statuses);
            reactions.addAll(other.reactions);
        }
        void resist(String id,double amount) {
            if (amount >= 100) immune.add(id);
            resistance.merge(id,amount,Double::sum);
        }
        boolean blocks(String key) { return immune.contains(key) || resistance.getOrDefault(key,0.0) >= 100; }
    }
    record Profile(String id, int priority, List<String> entities, List<String> mythic, List<String> tags, Defense defense) {
        boolean matches(String entity,String mob,Set<String> labels) {
            return entities.contains(entity) || (mob != null && mythic.contains(mob)) || !Collections.disjoint(tags,labels);
        }
    }
    final Map<String,Profile> byId = new LinkedHashMap<>();
    private final List<Profile> ordered = new ArrayList<>();
    private final Defense noProfile = new Defense();
    private boolean usesMythic, attacks, attackMythic, usesTags, attackTags;
    private final Map<String,Map<String,Integer>> attackLevels = new HashMap<>();

    // Opt-in only. Ordinary mobs must not cause player cache entries or equipment scans.
    boolean hasAttacks() { return attacks; }
    Map<String,Integer> attack(String type,String mythic,Set<String> tags) {
        for (Profile profile : ordered) {
            var levels = attackLevels.get(profile.id);
            if (levels != null && profile.matches(type,mythic,tags)) return levels;
        }
        return Map.of();
    }
    Map<String,Integer> attack(LivingEntity source) {
        if (!attacks) return Map.of();
        return attack(source.getType().name(),attackMythic ? MythicMobHook.getMythicName(source) : null,attackTags ? source.getScoreboardTags() : Set.of());
    }
    void add(ConfigurationSection config,ElementRules rules) {
        String id = config.getString("id", "");
        if (id.isBlank() || byId.containsKey(id)) throw new IllegalArgumentException("id: " + id);
        Defense defense = new Defense();
        for (String field : List.of("resistance","damage-taken","buildup-threshold")) {
            var section = config.getConfigurationSection(field);
            if (section == null) continue;
            for (String name : section.getKeys(false)) {
                String key = rules.canonical(name.toUpperCase(Locale.ROOT));
                double value = section.getDouble(name,Double.NaN);
                if (!Double.isFinite(value)) throw new IllegalArgumentException(field+"."+name);
                if (field.equals("buildup-threshold")) {
                    if (value <= 0) throw new IllegalArgumentException(field+"."+name);
                    defense.thresholds.put(key,value);
                } else defense.resist(key,field.equals("resistance") ? value : -value);
            }
        }
        for (String name : config.getStringList("immune-elements")) defense.immune.add(rules.canonical(name.toUpperCase(Locale.ROOT)));
        for (String status : config.getStringList("immune-statuses")) defense.statuses.add(status.toUpperCase(Locale.ROOT));
        for (String reaction : config.getStringList("immune-reactions")) defense.reactions.add(reaction.toLowerCase(Locale.ROOT));
        var profile = new Profile(id,config.getInt("priority"),config.getStringList("match.entities"),
                config.getStringList("match.mythicmobs"),config.getStringList("match.tags"),defense);
        if (rules.mobAttacks && config.contains("attack-elements")) {
            var attack = config.getConfigurationSection("attack-elements");
            if (attack == null) throw new IllegalArgumentException("attack-elements");
            Map<String,Integer> levels = new TreeMap<>();
            for (String element : attack.getKeys(false)) {
                if (!attack.isInt(element) || attack.getInt(element) <= 0) throw new IllegalArgumentException("attack-elements."+element);
                levels.put(element.toUpperCase(Locale.ROOT),attack.getInt(element));
            }
            if (!levels.isEmpty()) {
                attacks = true;
                attackMythic |= !profile.mythic.isEmpty();
                attackTags |= !profile.tags.isEmpty();
                attackLevels.put(id,Map.copyOf(levels));
            }
        }
        byId.put(id,profile);
        ordered.add(profile);
        ordered.sort(Comparator.comparingInt(Profile::priority).reversed());
        usesMythic |= !profile.mythic.isEmpty();
        usesTags |= !profile.tags.isEmpty();
    }
    Defense match(String type,String mob,Set<String> tags,ElementGear gear) {
        for (Profile profile : ordered) if (profile.matches(type,mob,tags)) {
            if (gear == null) return profile.defense;
            Defense result = new Defense();
            result.merge(profile.defense);
            result.merge(gear.defense);
            return result;
        }
        return gear == null ? noProfile : gear.defense;
    }
    Defense match(LivingEntity entity,ElementGear gear) {
        String id = usesMythic && !(entity instanceof Player) ? MythicMobHook.getMythicName(entity) : null;
        return match(entity.getType().name(),id,usesTags ? entity.getScoreboardTags() : Set.of(),gear);
    }
}
