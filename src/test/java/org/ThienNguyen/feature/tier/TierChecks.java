package org.ThienNguyen.feature.tier;

import java.nio.file.Path;
import java.util.*;
import org.ThienNguyen.feature.combat.PlayerCombatCache;
import org.ThienNguyen.feature.stats.StatRange;
import org.ThienNguyen.feature.upgrade.UpgradeCosts;
import org.bukkit.configuration.file.YamlConfiguration;

public final class TierChecks {
    private static void check(boolean ok, String msg) { if (!ok) throw new AssertionError(msg); }
    private static YamlConfiguration load(String file) throws Exception {
        var yaml = new YamlConfiguration();
        yaml.load(Path.of("src/main/resources",file).toFile());
        return yaml;
    }
    private static void invalid(Runnable action) {
        try { action.run(); throw new AssertionError("invalid input accepted"); }
        catch (IllegalArgumentException expected) { /* expected */ }
    }
    public static void main(String[] args) throws Exception {
        var config = load("lore/tiers.yml");
        var templates = load("templates/rarity.yml");
        var rules = new TierRules(config);
        var rng = new Random(250);
        var epic = rules.require("epic");
        check(rules.select(templates.getConfigurationSection("relic"),rng) == epic,"fixed template");
        Map<String,Integer> frequency = new HashMap<>();
        for (int i=0;i<10000;i++) {
            var tier = rules.select(templates.getConfigurationSection("blade"),rng);
            frequency.merge(tier.id(),1,Integer::sum);
            var rolls = rules.draw(tier,rng);
            check(rolls.size() == tier.count() && tier.pool().containsAll(rolls.keySet()),"distinct allowed affixes");
            rolls.forEach((id,value) -> {
                var range = StatRange.parse(config.getString("affixes."+id+".range"));
                check(value >= range.min() && value <= range.max(),"affix range");
            });
            var decoded = rules.decode(tier,TierRules.encode(rolls));
            check(rolls.equals(decoded) && rules.lines(tier).equals(List.of(tier.name())),"persistence");
        }
        check(frequency.keySet().equals(Set.of("rare","epic","mythic","legend")),"restricted template");
        check(frequency.get("rare") > 5500 && frequency.get("legend") < 650,"relative weights");
        var combat = new PlayerCombatCache.CombatStats();
        var sample = rules.decode(epic,"damage=3000;lifesteal=1.5;critical_chance=2.1");
        var mods = new TierRules.Modifiers(epic,sample);
        check(rules.draw(epic,rng,"lifesteal"::equals).keySet().equals(Set.of("lifesteal")),"only roll matching stats");
        check(mods.total("damage",100)==114 && mods.total("damage",200)==224,"amplification follows current base");
        check(mods.total("critical_chance",10)==13.1 && mods.total("lifesteal",0)==0,"affix only on present stat");
        check(mods.total("health",100)==110 && mods.total("elemental_mastery",20)==22,"attribute and element scaling");
        for (var key : List.of("level_require","pct_damage","durability","knockback_resistance"))
            check(mods.total(key,20)==20,"no scaling: "+key);
        check(mods.total("damage",-5)==-5 && mods.total("damage",0)==0,"absent/negative");
        var range = StatRange.parse("50-55");
        var boost = mods.forStat("damage");
        combat.totalBonusDmg = boost.total(range.mean()) + 3 + 7;
        combat.ranges.add("damage",range,boost);
        combat.ranges.add("damage",StatRange.parse("2-4"));
        PlayerCombatCache.multiplyField(combat,"damage",20);
        var shot = PlayerCombatCache.snapshot(combat);
        combat.clear();
        var a = new Random(9);
        var b = new Random(9);
        for (int i=0;i<1000;i++) {
            double hit = shot.ranges.roll("damage",shot.totalBonusDmg,a);
            double expected = (b.nextLong(50,56)*1.1+4+b.nextLong(2,5)+7)*1.2;
            check(Math.abs(hit-expected)<1e-8,"per-item tier before percent, other range and gem untouched");
        }
        check(TierRules.Modifiers.NONE.total("damage",100)==100,"remove tier");
        var policy = epic.policy();
        var prices = load("config/upgrades/settings.yml");
        check(new UpgradeCosts(prices).forLevel(1)==100, "shipped first level price");
        prices.set("vault",0);
        var free = new UpgradeCosts(prices);
        for (int level : List.of(1,5,15,16))
            check(policy.price(free.forLevel(level))==0,"free upgrade including tier and default price");
        prices.set("vault",null);
        var legacyPrices = new UpgradeCosts(prices);
        check(legacyPrices.forLevel(1)==100 && legacyPrices.forLevel(16)==500,"legacy price table");
        prices.set("vault",1);
        prices.set("upgrade-costs.levels.1",0);
        var mixed = new UpgradeCosts(prices);
        check(mixed.forLevel(1)==0 && mixed.forLevel(2)==200,"free single level");
        prices.set("upgrade-costs.default-cost",0);
        var zeroDefault = new UpgradeCosts(prices);
        check(zeroDefault.forLevel(16)==0 && zeroDefault.forLevel(2)==200,"explicit costs override default");
        for (Object bad : List.of(-1,2,0.5,"off")) {
            prices.set("vault",bad);
            invalid(() -> new UpgradeCosts(prices));
        }
        check(policy.cap(15)==11 && policy.cap(8)==8 && policy.chance()==2 && Math.abs(policy.price(500)-550)<1e-8 && policy.reforge()==1.15,"economy");
        var renderer = new org.ThienNguyen.feature.lore.LoreRenderer(
                (token, arg, line) -> rules.lines(epic), token -> "");
        check(renderer.render(List.of("&f &f &f {tier}")).size() == 1, "only the rank name in {tier}");
        var legacy = new YamlConfiguration();
        legacy.set("tiers.old.display-name","Old");
        var classic = new TierRules(legacy).require("old");
        check(classic.bonuses().isEmpty() && classic.amplifyPercent()==0 && classic.count()==0 && classic.policy().equals(TierRules.Policy.DEFAULT),"legacy");
        templates.set("blade.tier","rare");
        invalid(() -> rules.select(templates.getConfigurationSection("blade"),rng));
        invalid(() -> rules.require("unknown"));
        for (Object bad : List.of(-1,10001,"50%")) {
            config.set("tiers.epic.amplify-percent",bad);
            invalid(() -> new TierRules(config));
        }
        config.set("tiers.epic.amplify-percent",10);
        config.set("tiers.epic.affix-count",99);
        invalid(() -> new TierRules(config));
        config.set("tiers.epic.affix-count",2);
        config.set("tiers.epic.upgrade.cost-multiplier",-1);
        invalid(() -> new TierRules(config));
        System.out.println("Tier checks passed: 10000 weighted templates, affixes, persistence, inline amplification, independent ranges, policies and legacy config: " + frequency);
    }
}
