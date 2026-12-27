package org.ThienNguyen.feature.effect;

import java.util.List;
import java.util.Map;
import org.ThienNguyen.feature.stats.ItemStatHelper;
import org.bukkit.configuration.file.YamlConfiguration;

/** Standalone regression checks for repeated equipment reads and config swaps. */
public final class RefreshChecks {
    private static void check(boolean ok,String what) { if (!ok) throw new AssertionError(what); }
    public static void main(String[] args) {
        var cfg = new YamlConfiguration();
        cfg.set("jewelry.player-slots.12.type", "nhan");
        cfg.set("jewelry.slots.nhan", List.of(Map.of("slot",20),Map.of("slot",21)));
        cfg.set("ruby.apply.stats",List.of("damage: 3", "health: 2.5", "broken"));
        cfg.set("jewelry.slots.vong-tay.slot",12);
        var jewelry = ItemStatHelper.jewelryLayout(cfg);
        check(jewelry.accepts("nhan",12,true) && !jewelry.accepts("nhan",12,false),"inventory independent from GUI");
        check(jewelry.accepts("vong-tay",12,false) && !jewelry.accepts("vong-tay",12,true),"GUI independent from inventory");
        check(!jewelry.accepts(null,12,true),"untyped item");
        check(jewelry.matches("NHAN",12) && jewelry.matches("nhan",21) && !jewelry.matches("other",20),"jewelry slots");
        var gem = ItemStatHelper.gem(cfg,"ruby");
        check(gem.stats.size()==2 && gem.stats.getLast().value()==2.5,"gem data");
        String key = "SPEED:2;invalid:x;REGENERATION:3;";
        var effects = BuffData.parsedEffects(key);
        check(effects.equals(Map.of("SPEED",2,"REGENERATION",3)),"invalid effect isolation");
        try { effects.put("SPEED",100); throw new AssertionError("shared mutable effects"); }
        catch (UnsupportedOperationException expected) { /* immutable */ }
        for (int i=0;i<10000;i++) {
            check(gem==ItemStatHelper.gem(cfg,"ruby"),"gem cache miss");
            check(jewelry==ItemStatHelper.jewelryLayout(cfg),"layout cache miss");
            check(effects==BuffData.parsedEffects(key),"effects cache miss");
        }
        for (int i=0;i<300;i++) BuffData.parsedEffects("SPEED:"+i+";");
        var after = BuffData.parsedEffects(key);
        check(after!=effects && after.equals(effects),"eviction must preserve data");
        var reloaded = new YamlConfiguration();
        reloaded.set("ruby.apply.stats",List.of("health: 8"));
        check(ItemStatHelper.gem(reloaded,"ruby").stats.getFirst().value()==8,"changed gem");
        check(!ItemStatHelper.jewelryLayout(reloaded).matches("nhan",21),"removed slot");
        ItemStatHelper.invalidateAll();
        System.out.println("Refresh checks passed: 10000 repeated reads of gems, layouts and item effects; eviction and reload OK");
    }
}
