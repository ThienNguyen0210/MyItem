package org.ThienNguyen.feature.journey;

import java.nio.file.*;
import java.util.*;
import org.bukkit.configuration.file.YamlConfiguration;
import org.ThienNguyen.feature.tier.TierRules;
import org.ThienNguyen.feature.loot.DropRules;
import org.ThienNguyen.feature.roll.RollRules;

public final class JourneyChecks {
    static void check(boolean ok,String msg) { if (!ok) throw new AssertionError(msg); }
    static void reject(Runnable action) {
        try { action.run(); throw new AssertionError("accepted invalid action"); }
        catch (IllegalArgumentException expected) { }
    }
    public static void main(String[] args) throws Exception {
        var root=Path.of("src/main/resources");
        Map<String,YamlConfiguration> files=new TreeMap<>();
        try (var paths=Files.walk(root)) {
            for (Path path: paths.filter(f->f.toString().endsWith(".yml")).toList()) {
                var yaml=new YamlConfiguration(); yaml.load(path.toFile());
                files.put(root.relativize(path).toString().replace('\\','/'),yaml);
            }
        }
        var cfg=files.get("config/items/journey.yml");
        var tiers=new TierRules(files.get("lore/tiers.yml"));
        var rules=new JourneyRules(cfg,tiers);
        rules.references(files);
        JourneyRules.validateMenu(files.get("config/menus/forge.yml"));
        var craft=files.get("config/menus/craft.yml");
        CraftMenu.validate(craft);
        var ordered=CraftMenu.order(craft,rules.recipes.keySet());
        check(ordered.size()==8 && ordered.getFirst().equals("blade"),"recipe order");
        check(CraftMenu.order(craft,new LinkedHashSet<>(List.of("extra","blade"))).equals(List.of("blade","extra")),"new and retired recipes");
        var blade=rules.recipes.get("blade");
        int need=blade.cost().get("journey/scrap");
        var shortByOne=CraftMenu.details(craft,"blade",blade,Map.of("journey/scrap",need-1),Map.of());
        var enough=CraftMenu.details(craft,"blade",blade,blade.cost(),Map.of());
        check(shortByOne.ingredients().getFirst().contains("thiếu 1") && !shortByOne.fields().get("status").equals(enough.fields().get("status")),"ingredient counts");
        var styled=CraftMenu.style(craft,enough,"recipe","entries.blade","confirm.result");
        check(styled.getString("icon.material").equals("DIAMOND_SWORD") && styled.getStringList("icon.lore").containsAll(enough.ingredients()),"result inherits recipe icon and shows real cost");
        var custom=new YamlConfiguration();
        custom.loadFromString(craft.saveToString());
        custom.set("book.slots",List.of(10));
        CraftMenu.validate(custom);
        custom.set("book.slots",List.of(10,10));
        reject(() -> CraftMenu.validate(custom));
        custom.set("book.slots",List.of(10));
        for (int invalid : List.of(27,-1,custom.getInt("confirm.accept.slot"),0)) {
            custom.set("confirm.back.slot",invalid);
            reject(() -> CraftMenu.validate(custom));
        }
        var compare = files.get("config/menus/compare.yml");
        CompareMenu.validate(compare);
        var changes = CompareMenu.differences(Map.of("damage",15d,"armor",3d,"knockback_resistance",0.12,"magic_damage",0.1+0.2),
                Map.of("damage",15.125d,"health",10d,"knockback_resistance",0.09,"magic_damage",0.3));
        var diffs = new HashMap<String,String>();
        for (var row : changes) diffs.put(row.id(),row.state()+row.delta());
        check(diffs.equals(Map.of("damage","up+0.125","armor","down-3","health","up+10","knockback_resistance","down-3",
                "magic_damage","same0")),"compare additions, losses, resistance and rounding");
        check(CompareMenu.expand("{item}: {delta}",Map.of("item","$5 {delta}","delta","+10")).equals("$5 {delta}: +10"),"literal names");
        var quick = compare.getIntegerList("hotbar.slots");
        compare.set("hotbar.slots",List.of(0));
        reject(() -> CompareMenu.validate(compare));
        compare.set("hotbar.slots",quick);
        int oldSlot = compare.getInt("old.slot");
        for (int invalid : List.of(-1,54,quick.getFirst(),compare.getInt("new.slot"),compare.getIntegerList("stats.slots").getFirst())) {
            compare.set("old.slot",invalid);
            reject(() -> CompareMenu.validate(compare));
        }
        compare.set("old.slot",oldSlot);
        CompareMenu.validate(compare);
        var loot=files.get("config/combat/mob-drops.yml");
        loot.set("settings.enabled",true);
        var defaults=new DropRules(loot,tiers,cfg);
        for (var id : cfg.getConfigurationSection("hunts").getKeys(false))
            check(!defaults.journeyHunt("journey_"+id),"sample hunt must be inactive: "+id);
        cfg.set("hunts.lost_cache.enabled",true);
        cfg.set("hunts.dungeon_elite.enabled",true);
        var drops=new DropRules(files.get("config/combat/mob-drops.yml"),tiers,cfg);
        drops.validateReferences(files);
        check(drops.journeyHunt("journey_lost_cache") && !drops.journeyHunt("zombie_hunt"),"isolation");
        check(rules.pieces.size()==5 && rules.recipes.size()==8,"recipes and set");
        var roll=new RollRules(files.get("config/items/roll.yml"),files.get("lore/stats.yml"));
        var templates=files.get("templates/journey.yml");
        for (var ref : rules.pieces.values()) {
            var def=templates.getConfigurationSection(ref.split("/")[1]);
            check(!roll.fromConfig(def).isEmpty(),"unidentifiable "+ref);
            check(rules.eligible(ref,""),"salvage source");
        }
        check(!rules.eligible("journey/scrap","") && !rules.eligible("","SWORD/EMBER") && rules.eligible("","MYSTERY/RUSTED_EDGE"),"no arbitrary salvage");
        check(rules.next("common").output().equals("uncommon") && rules.next("legend")==null && rules.next("bad")==null,"tier boundaries");
        check(drops.journeyHunt("journey_dungeon_elite"),"optional dungeon");
        var worn = new java.util.EnumMap<org.bukkit.inventory.EquipmentSlot,String>(org.bukkit.inventory.EquipmentSlot.class);
        for (var slot : rules.pieces.keySet()) worn.put(slot,"epic");
        check(rules.complete(worn),"full set");
        worn.remove(org.bukkit.inventory.EquipmentSlot.HAND);
        check(!rules.complete(worn),"missing weapon");
        var wither=rules.gates.get("wither_trial");
        check(rules.count(List.of("rare","common","epic"),wither)==2,"minimum rarity");
        check(rules.count(List.of("rare","rare","mythic"),wither)==wither.pieces(),"wither unlock");
        var dragon=rules.gates.get("dragon_trial");
        check(rules.count(Collections.nCopies(5,"epic"),dragon)==dragon.pieces(),"dragon unlock");
        String[] ids={"journey/scrap","journey/core","journey/scrap",null};
        int[] qty={2,1,6,0};
        var paid=InventoryPlan.debit(rules.next("rare").cost(),ids,qty);
        check(Arrays.equals(paid,new int[]{0,0,2,0}),"consume split stacks");
        reject(() -> InventoryPlan.debit(rules.next("epic").cost(),ids,qty));
        check(Arrays.equals(qty,new int[]{2,1,6,0}),"failed payment changed items");
        cfg.set("ascend.rare.level",1000);
        reject(() -> new JourneyRules(cfg,tiers));
        cfg.set("ascend.rare.level",0);
        cfg.set("ascend.rare.ingredients.journey/scrap",-1);
        reject(() -> new JourneyRules(cfg,tiers));
        cfg.set("enabled",false);
        check(!new DropRules(files.get("config/combat/mob-drops.yml"),tiers,cfg).journeyHunt("journey_lost_cache"),"disabled hunt");
        System.out.println("Journey checks passed: craft GUI, ingredients, comparison and menu layout, loot, 5 identifiable pieces, 8 recipes, split stacks, tiers and boss rewards");
    }
}
