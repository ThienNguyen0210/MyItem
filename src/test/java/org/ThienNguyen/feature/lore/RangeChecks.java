package org.ThienNguyen.feature.lore;

import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import org.ThienNguyen.feature.combat.PlayerCombatCache;
import org.ThienNguyen.feature.stats.StatEditor;
import org.ThienNguyen.feature.stats.StatRange;
import org.bukkit.configuration.file.YamlConfiguration;

/** Exercise the actual combat cache and shipped display settings without a Paper world. */
public final class RangeChecks {
    private static void check(boolean ok, String why) {
        if (!ok) throw new AssertionError(why);
    }
    private static void close(double actual, double expected) {
        check(Math.abs(actual - expected) < 1e-9, actual + " != " + expected);
    }
    public static void main(String[] args) throws Exception {
        var config = new YamlConfiguration();
        config.load(Path.of("src/main/resources/config.yml").toFile());
        var lore = new YamlConfiguration();
        lore.load(Path.of("src/main/resources/lore/stats.yml").toFile());
        for (String id : StatRange.SUPPORTED) {
            check(StatEditor.TYPES.contains(id) && PlayerCombatCache.isKnownStat(id) && lore.isString(id), id);
        }
        check(StatRange.validInput("damage","50-55") && StatRange.validInput("armor","0.25-1.05"),"GUI interval");
        check(!StatRange.validInput("health","50-55") && !StatRange.validInput("damage","NaN")
                && !StatRange.validInput("damage","51-50") && !StatRange.validInput("damage","1-2%"),"reject bad GUI input");
        check(StatRange.validInput("health","10%") && StatRange.validInput("damage","-5"),"flat and percent");
        var spaced = StatsLore.formatStat(lore,"damage","??",null,24);
        check(spaced.contains("     ") && spaced.endsWith("+??"),"card uses aligned stats and hidden values");
        var damage = StatRange.parse("50-55");
        var value = damage.format(config.getString("stat-ranges.format"));
        var boost = new org.ThienNguyen.feature.tier.TierRules.Boost(0.1,4);
        var fmt = new YamlConfiguration();
        fmt.set("damage","Sát thương: +{value} +{tiers}");
        check(StatsLore.formatStat(fmt,"damage",100,null,0,boost).equals("Sát thương: +100 +14"),"inline delta");
        check(StatsLore.formatStat(fmt,"damage","??",null,0,boost).equals("Sát thương: +??"),"hidden");
        fmt.set("damage","+{value:0}% &6(+{tiers}%)");
        check(StatsLore.formatStat(fmt,"damage",100,null,0).equals("+100%"),"clean optional suffix");
        check(StatsLore.formatStat(fmt,"damage",100,null,0,boost).equals("+100% §6(+14%)"),"percent suffix");
        fmt.set("damage","+{value:0}");
        check(StatsLore.formatStat(fmt,"damage",100,null,0,boost).equals("+114"),"legacy format merges");
        var line = StatsLore.render(config.getString("stat-ranges.damage-line"),"damage",damage.mean(),null,0,boost,damage,null);
        check(line.equals("§fSát thương: §e50->55 §6+9->9.5"),"split range");
        check(StatsLore.render("{value}","damage",damage.mean(),null,0,boost,damage,"{min} ~ {max}").equals("59 ~ 64.5"),"merge both endpoints");
        check(damage.format("{min} ~ {max}").equals("50 ~ 55"), "custom separator");
        check(damage.format("{min}").equals("50->55"), "invalid format fallback");
        check(StatsLore.matchesStatLine("§fSát thương: §e50->55", "§e+22", null, "Sát thương: 50->55"), "range to scalar");
        check(StatsLore.matchesStatLine("§f+20", line, "§f+52.5", null), "scalar to range");
        check(!StatsLore.matchesStatLine("Sát thương: ??", line, null, null), "preserve identification marker");
        for (String bad : List.of("55-50", "50-", "-1-5", "1-2%", "1-2-3", "0-1.00001", "1-NaN", "0-1000000001")) {
            try { StatRange.parse(bad); throw new AssertionError("Accepted " + bad); }
            catch (IllegalArgumentException ok) { /* expected */ }
        }
        var rng = new Random(2206);
        close(StatRange.parse("0-0").sample(rng), 0);
        close(StatRange.parse("7-7").sample(rng), 7);
        close(damage.mean(), 52.5);
        var observed = new HashSet<Double>();
        var decimals = StatRange.parse("0.9999-1");
        for (int i = 0; i < 100; i++) observed.add(decimals.sample(rng));
        check(observed.equals(Set.of(0.9999, 1.0)), "decimal endpoints");
        check(damage.resized(55,60.5).format(null).equals("55->60.5"), "upgrade both ends");
        var id = UUID.randomUUID();
        var combat = PlayerCombatCache.getStats(id);
        combat.ranges.add("damage", damage);
        combat.totalBonusDmg = damage.mean();
        observed.clear();
        for (int i = 0; i < 10000; i++) observed.add(PlayerCombatCache.forHit(id, "damage", combat.totalBonusDmg));
        check(observed.equals(Set.of(50d,51d,52d,53d,54d,55d)), "exact inclusive integer outcomes");
        close(PlayerCombatCache.getEffectiveByStatName(id, "damage"), 52.5);
        var second = StatRange.parse("2-4");
        combat.ranges.add("damage", second);
        PlayerCombatCache.addToField(combat,"damage",second.mean() + 10);
        PlayerCombatCache.multiplyField(combat,"damage",20);
        PlayerCombatCache.addToField(combat,"damage",5);
        PlayerCombatCache.multiplyField(combat,"damage",50);
        var first = new Random(1234);
        var reference = new Random(1234);
        for (int i = 0; i < 10000; i++) {
            double a = reference.nextLong(50,56), b = reference.nextLong(2,5);
            close(combat.ranges.roll("damage",combat.totalBonusDmg,first), ((a + b + 10) * 1.2 + 5) * 1.5);
        }
        close(PlayerCombatCache.forHit(id,"armor",13), 13);
        combat.totalBowDamage = 30;
        combat.weaponElementLevels.put("ICE",3);
        var arrow = PlayerCombatCache.snapshot(combat);
        double before = combat.totalBonusDmg;
        combat.clear();
        combat.totalBowDamage = 2000;
        combat.ranges.add("damage",StatRange.parse("700-900"));
        close(PlayerCombatCache.attackValue(id,arrow,"bow_damage",arrow.totalBowDamage),30);
        check(arrow.weaponElementLevels.get("ICE")==3,"weapon swap retained arrow elements");
        var one = new Random(11);
        var two = new Random(11);
        for(int i=0;i<100;i++) {
            double expected = ((two.nextLong(50,56) + two.nextLong(2,5) + 10)*1.2+5)*1.5;
            close(arrow.ranges.roll("damage",before,one),expected);
        }
        combat.clear();
        close(PlayerCombatCache.forHit(id,"damage",11), 11);
        PlayerCombatCache.invalidate(id);
        System.out.println("Range checks passed: " + StatRange.SUPPORTED.size() + " stats; 20,000 hits, percentages, stacking, decimals, cache reset and lore");
    }
}
