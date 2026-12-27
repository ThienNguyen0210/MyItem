package org.ThienNguyen.feature.loot;

import java.nio.file.Path;
import java.util.*;
import org.ThienNguyen.feature.tier.TierRules;
import org.bukkit.configuration.file.YamlConfiguration;

public final class DropChecks {
    private static void check(boolean ok,String label) { if (!ok) throw new AssertionError(label); }
    private static YamlConfiguration load(String path) throws Exception {
        var y = new YamlConfiguration();
        y.load(Path.of("src/main/resources",path).toFile());
        return y;
    }
    private static void invalid(Runnable action) {
        try { action.run(); throw new AssertionError("Invalid config accepted"); }
        catch (IllegalArgumentException expected) { /* rejected */ }
    }
    public static void main(String[] args) throws Exception {
        var tiers = new TierRules(load("lore/tiers.yml"));
        var cfg = load("config/combat/mob-drops.yml");
        var off = new DropRules(cfg,tiers);
        check(!off.enabled && !off.autoAll && !off.autoInventory && !off.mayMatch("ZOMBIE"),"vanilla loot untouched");
        check(!new DropRules(new YamlConfiguration(),tiers).enabled,"empty file is safe");
        cfg.set("settings.enabled",true);
        check(!new DropRules(cfg,tiers).mayMatch("ZOMBIE"),"sample tables need opt-in");
        cfg.set("tables.zombie_hunt.enabled",true);
        var base = new DropRules(cfg,tiers);
        check(base.lookup(true,"ZOMBIE").isEmpty() && base.lookup(false,"HUSK").isEmpty(),"disabled/isolation");
        check(base.mayMatch("ZOMBIE") && !base.mayMatch("CREEPER"),"skip unrelated deaths");
        var zombie = base.lookup(false,"ZOMBIE").getFirst();
        check(!zombie.eligible(false,0,20,"world",Set.of()),"player only");
        check(zombie.probability(20,3,0)==8 && zombie.probability(20,200,0)==100,"looting and clamp");
        var rng = new Random(2026);
        Set<Integer> amounts = new HashSet<>();
        for (int i=0;i<200;i++) amounts.add(zombie.rewards().getFirst().quantity(rng));
        check(amounts.equals(Set.of(1,2,3)),"inclusive quantities");
        for (String id : List.of("dragon_cache","undead_relic","mythic_bonus")) cfg.set("tables."+id+".enabled",true);
        check(new DropRules(cfg,tiers).lookup(true,"ALL").isEmpty(),"global mythic rewards disabled by default");
        cfg.set("settings.apply-global-mythic-drops",true);
        var rules = new DropRules(cfg,tiers);
        check(rules.mayMatch("ENDER_DRAGON"),"allow MythicMob even if base type has no vanilla table");
        var files = new HashMap<String,YamlConfiguration>();
        files.put("templates/mystery.yml",load("templates/mystery.yml"));
        invalid(() -> rules.validateReferences(files));
        var dungeon = new YamlConfiguration();
        dungeon.set("crystal.material","DIAMOND");
        files.put("items/dungeon.yml",dungeon);
        rules.validateReferences(files);
        var dragon = rules.lookup(true,"FireDragon").getFirst();
        check(dragon.probability(300,0,0)==19 && rules.lookup(true,"ALL").size()==1,"boss scaling + global");
        check(!dragon.eligible(true,40,300,"world",Set.of("raid_boss")),"world");
        check(!dragon.eligible(true,40,300,"world_the_end",Set.of()),"tag");
        check(dragon.eligible(true,40,300,"world_the_end",Set.of("raid_boss")),"eligible");
        var hunt = rules.lookup(false,"HUSK").getFirst();
        check(hunt == rules.lookup(false,"SKELETON").getFirst(),"shared table");
        check(hunt.probability(20,0,28)==3 && hunt.hit(20,0,29,rng),"guarantee");
        check(hunt.cooldown()==60 && !hunt.eligible(true,9,20,"world",Set.of()),"level and timer");
        int swords=0;
        for (int i=0;i<20000;i++) if (hunt.select(rng).getFirst().id().equals("mystery/blade")) swords++;
        check(swords>14500 && swords<15500,"weighted choice");
        cfg.set("tables.undead_relic.rolls",2);
        var both = new DropRules(cfg,tiers).lookup(false,"HUSK").getFirst().select(rng);
        check(both.size()==2 && !both.getFirst().equals(both.getLast()),"without replacement");
        cfg.set("tables.undead_relic.rolls",3);
        invalid(() -> new DropRules(cfg,tiers));
        var old = new YamlConfiguration();
        old.loadFromString("""
                Vanilla:
                  ZOMBIE:
                    - id: rotten_flesh_special
                      chance: 0
                      amount:
                        min: 1
                        max: 3
                MythicMobs:
                  ALL:
                    - id: essence
                      chance: 2
                  FireDragon:
                    - id: scale
                      chance: 10
                      health-scaling:
                        per-health: 50
                        bonus-chance: 1.5
                """);
        var legacy = new DropRules(old,tiers);
        check(legacy.lookup(true,"ALL").isEmpty() && !legacy.lookup(false,"ZOMBIE").getFirst().hit(20,0,0,rng),"zero chance, ALL opt-in");
        check(legacy.lookup(true,"FireDragon").getFirst().probability(300,0,0)==19,"legacy scaling");
        check(legacy.databaseIds().size()==3,"legacy sources");
        old.set("Vanilla.ZOMBIE", List.of(Map.of("id","bad","chance",101)));
        invalid(() -> new DropRules(old,tiers));
        old.set("Vanilla.ZOMBIE", List.of(Map.of("id","bad","chance",50,"amount",Map.of("min",4,"max",2))));
        invalid(() -> new DropRules(old,tiers));
        System.out.println("Drop checks passed: 20,000 selections, swords=" + swords + ", quantities, conditions, pity, scaling, groups, legacy, invalid data");
    }
}
