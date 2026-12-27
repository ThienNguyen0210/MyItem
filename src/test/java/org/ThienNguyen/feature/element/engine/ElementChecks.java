package org.ThienNguyen.feature.element.engine;
import java.nio.file.*;
import java.util.*;
import java.util.jar.*;
import org.bukkit.configuration.file.YamlConfiguration;
import org.ThienNguyen.core.config.ConfigValidator;
import org.ThienNguyen.feature.stats.StatEditor;
import org.ThienNguyen.feature.combat.PlayerCombatCache;
public class ElementChecks {
    static int count;
    static void check(boolean ok,String message){ if(!ok)throw new AssertionError(message); count++; }
    static void eq(double a,double b){check(Math.abs(a-b)<1e-8,a+" != "+b);}
    static Path root=Path.of("src/main/resources");
    static YamlConfiguration load(String path)throws Exception{var cfg=new YamlConfiguration();cfg.load(root.resolve("elements/"+path+".yml").toFile());return cfg;}
    public static void main(String[] args)throws Exception {
        var cfg=load("settings");var statuses=load("statuses");var buildup=load("buildup");var reactions=load("reactions");
        var basic=new ElementRules(cfg,statuses,buildup,reactions);
        check(!basic.enabled && !basic.showBar && !basic.shieldsEnabled && !basic.visuals && !basic.statusesEnabled
                && !basic.buildupEnabled && basic.reactions.isEmpty(),"damage-only defaults");
        eq(0,basic.undeadBonus("HOLY"));
        eq(5,ElementMath.basic(5,0,0,0,basic.defense,basic.maxDefense));
        eq(4.5,ElementMath.basic(5,0,0,5,basic.defense,basic.maxDefense));
        eq(4.8,ElementMath.basic(5,20,10,5,basic.defense,basic.maxDefense));
        eq(0.5,ElementMath.basic(5,0,0,999,basic.defense,basic.maxDefense));
        eq(0,ElementMath.basic(0,100,0,0,basic.defense,basic.maxDefense));
        cfg.set("enabled",true);
        cfg.set("features.statuses",true);
        cfg.set("features.buildup",true);
        cfg.set("features.reactions",true);
        var rules=new ElementRules(cfg,statuses,buildup,reactions);
        eq(0.40,rules.undeadBonus("HOLY"));
        eq(0,rules.undeadBonus("FIRE"));
        eq(0,rules.undeadBonus("NO_AFFINITY"));
        var noStatuses=load("settings");
        noStatuses.set("features.statuses",false);
        eq(0,new ElementRules(noStatuses,statuses,buildup,reactions).undeadBonus("HOLY"));
        var customStatuses=load("statuses");
        customStatuses.set("BURNING.undead-bonus",0.25);
        eq(0.25,new ElementRules(cfg,customStatuses,buildup,reactions).undeadBonus("FIRE"));
        check(rules.reactions.size()==11,"reaction count");check(rules.statuses.size()==15,"statuses");
        for(var reaction:rules.reactions){
            var state=new ElementState();check(!state.ready(reaction,reaction.trigger(),0),"first hit");
            state.auras.put(reaction.aura(),100L);check(state.ready(reaction,reaction.trigger(),1),reaction.id());
            state.consume(reaction,reaction.trigger(),1,10);check(!state.ready(reaction,reaction.trigger(),11),"consume");
            state.auras.put(reaction.trigger(),100L);check(!state.ready(reaction,reaction.aura(),2),"cooldown");
            check(state.ready(reaction,reaction.aura(),11),"reverse");check(!state.ready(reaction,reaction.aura(),100),"expiry");
        }
        var state=new ElementState();var ice=rules.affinities.get("ICE");
        for(int i=1;i<=4;i++)eq(25*i,state.accumulate("ICE",ice,ice.hit(),i*10));
        check(state.meters.isEmpty(),"reset on full");
        var freeze=rules.statuses.get(ice.full());var id=UUID.randomUUID();
        check(state.apply(freeze,40,freeze.duration(),id,0,0),"apply");
        check(!state.apply(freeze,120,40,id,0,0),"immunity");eq(0,state.accumulate("ICE",ice,25,179));
        eq(25,state.accumulate("ICE",ice,25,180));eq(25,state.meters.get("ICE").remaining(ice,240));eq(15,state.meters.get("ICE").remaining(ice,260));
        state.expire(320,rules);check(state.meters.isEmpty(),"decay");
        eq(1,rules.mastery(0));eq(2,rules.mastery(500));eq(5.0/3,rules.mastery(250));eq(560,ElementMath.damage(500,40,30,10,90));eq(0.75,ElementMath.resisted(50,50));
        var stats = new PlayerCombatCache.CombatStats();
        for(String name:ElementStats.KEYS){check(StatEditor.TYPES.contains(name),name);check(PlayerCombatCache.addToField(stats,name,10),name);check(PlayerCombatCache.multiplyField(stats,name,25),name);eq(12.5,stats.elementStats.get(name));}
        stats.clear();check(stats.elementStats.isEmpty(),"stat reset");
        reactions.set("freeze.status","invalid");try{new ElementRules(cfg,statuses,buildup,reactions);throw new AssertionError("unknown status");}catch(IllegalArgumentException ok){check(ok.getMessage().equals("freeze.status"),ok.getMessage());}
        var errors = new ConfigValidator().scan(root);check(errors.isEmpty(),errors.toString());
        var files=Files.walk(root).filter(f->f.toString().endsWith(".yml")).toList();
        for(String name:PackagedArtifacts.jars())try(var jar=new JarFile(name)){
            for(var path:files)check(jar.getEntry(root.relativize(path).toString().replace('\\','/'))!=null,"missing "+path);
            check(jar.getEntry("org/ThienNguyen/feature/element/engine/ElementEngine.class")!=null,"missing engine");
        }
        System.out.println("Element checks passed: "+count+"; YAML: "+files.size()+"; reactions: "+rules.reactions.size()+"; statuses: "+rules.statuses.size());
    }
}
