package org.ThienNguyen.feature.roll;

import java.nio.file.Path;
import java.util.*;
import org.bukkit.configuration.file.YamlConfiguration;

/** Standalone checks: exercise the shared stat renderer and numeric masks without a running server. */
public final class RollChecks {
    private static void check(boolean ok,String label) { if (!ok) throw new AssertionError(label); }
    private static YamlConfiguration load(String file) throws Exception {
        var result=new YamlConfiguration();
        result.load(Path.of("src/main/resources",file).toFile());
        return result;
    }
    private static void rejected(String reason,Runnable action) {
        try { action.run(); throw new AssertionError("accepted: "+reason); }
        catch (IllegalArgumentException expected) { check(expected.getMessage().contains(reason),expected.toString()); }
    }
    public static void main(String[] args) throws Exception {
        var cfg=load("config/items/roll.yml");
        check(new RollRules(cfg).maxBatch()==64,"default full stack");
        var legacy=load("config/items/roll.yml");
        legacy.set("max-batch",36);
        check(BatchRoll.amount("all",64,new RollRules(legacy).maxBatch())==64,"legacy default migration");
        legacy.set("batch-limit",36);
        rejected("amount",()->BatchRoll.amount("all",64,new RollRules(legacy).maxBatch()));
        check(BatchRoll.amount("3",8,64)==3,"partial request");
        for (String bad : List.of("0","-1","9","a")) rejected("amount",()->BatchRoll.amount(bad,8,64));
        var original=new String[36];
        original[0]="other";
        var seq=new java.util.concurrent.atomic.AtomicInteger();
        var generated=BatchRoll.prepare(64,null,()->"item"+seq.incrementAndGet());
        var first=BatchRoll.plan(original,7,i->original[i]==null && i!=20,generated);
        check(original[7]==null && first.contents()[7].equals("item1") && first.contents()[20]==null,"source and reserved slots");
        check(first.pending().size()==30 && first.contents()[0].equals("other"),"overflow after 34 delivered");
        var full=BatchRoll.plan(first.contents(),-1,i->false,first.pending());
        check(full.pending().equals(first.pending()),"full bag claim retains results");
        var last=BatchRoll.plan(new String[36],-1,i->true,full.pending());
        var all=new HashSet<>(Arrays.asList(first.contents()));
        all.addAll(Arrays.asList(last.contents()));
        check(last.pending().isEmpty() && all.containsAll(generated) && seq.get()==64,"claim never rerolls");
        var partial=BatchRoll.prepare(3,"remainder",()->"same");
        check(partial.equals(List.of("remainder","same","same","same")),"partial remainder and duplicate outcomes");
        rejected("conflict",()->BatchRoll.prepare(64,null,()-> {
            if (seq.incrementAndGet()==70) throw new IllegalArgumentException("conflict");
            return "item";
        }));
        check(original[7]==null && original[0].equals("other"),"failure does not publish partial results");
        var templates=load("templates/mystery.yml");
        var stats=load("lore/stats.yml");
        var rules=new RollRules(cfg,stats);
        var rows=rules.fromConfig(templates.getConfigurationSection("blade"));
        check(rows.size()==3 && rows.getFirst().stat().equals("damage"),"template stat IDs");
        check(rules.preview(rows).stream().anyMatch(line->line.contains("10 → 99")),"preview includes both limits");
        var menu = load("config/menus/roll.yml");
        org.ThienNguyen.ui.ItemConfirmMenu.validate(menu);
        menu.set("cancel.slot",menu.getInt("confirm.slot"));
        rejected("slot",()->org.ThienNguyen.ui.ItemConfirmMenu.validate(menu));
        org.ThienNguyen.ui.ItemConfirmMenu.validate(load("config/menus/reforge.yml"));
        var rng=new Random(42);
        int lower=0, upper=9;
        for (int digits=1;digits<=9;digits++) {
            var spec=RollRules.parse("damage","?".repeat(digits));
            check(spec.min()==lower && spec.max()==upper,"wrong bounds for "+digits);
            int min=lower, max=upper;
            check(spec.sample(new Random(){@Override public int nextInt(int origin,int bound){return origin;}})==min,"min reachable");
            check(spec.sample(new Random(){@Override public int nextInt(int origin,int bound){return bound-1;}})==max,"max reachable");
            for(int i=0;i<1000;i++) {
                double value=spec.sample(rng);
                check(value>=lower && value<=upper && value==Math.floor(value),"sample outside bounds");
            }
            if(digits<9){ lower=upper+1;upper=10*lower-1; }
        }
        String key="damage";
        String shipped=org.ThienNguyen.feature.lore.StatsLore.getFormattedLoreFromConfig(stats,key,"??",null);
        check(shipped.contains("§x") && shipped.endsWith("+??"),"hex color and alignment");
        stats.set(key,"&fDamage: &e{value}");
        for (var mask : List.of("?","??","???")) {
            String line=org.ThienNguyen.feature.lore.StatsLore.getFormattedLoreFromConfig(stats,key,mask,null);
            check(line.equals("§fDamage: §e"+mask),"same stat format for hidden value");
        }
        check(RollLore.renderStat(stats,null,key,43).equals("§fDamage: §e43"),"reveal");
        check(RollLore.renderStat(stats,null,key,0).equals("§fDamage: §e0"),"zero is a valid roll");
        check(RollLore.renderStat(stats,null,"knockback_resistance",0.2).endsWith("+20%"),"scale once");
        check(RollLore.visible(RollLore.renderStat(stats,null,"effectresistance",4)).contains("Kháng Hiệu Ứng Xấu"),"alias");
        var fake=new YamlConfiguration();
        fake.set("lore",List.of("Damage: ??","?????"));
        check(rules.fromConfig(fake).isEmpty(),"lore alone cannot grant stats");
        fake.set("stats.damage","??");fake.set("random-stats.damage.min",1);
        rejected("Trùng",()->rules.fromConfig(fake));
        rejected("limit",()->rules.checkCount(9));
        for (String bad : List.of("","?2","??%","??????????")) rejected("không hợp lệ",()->RollRules.parse("damage",bad));
        rejected("hỗ trợ",()->RollRules.parse("class_require","?"));
        rejected("không hợp lệ",()->RollRules.parse("knockback_resistance","???"));
        check(org.ThienNguyen.feature.stats.StatRange.validInput("damage","??"),"GUI mask");
        System.out.println("Roll checks passed: 64 independent rolls, overflow, claim and rollback, 9000 digit-mask draws, exact endpoints, shared stats, zero, no lore parsing, conflicts and GUI");
    }
}
