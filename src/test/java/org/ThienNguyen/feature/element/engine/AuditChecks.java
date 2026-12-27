package org.ThienNguyen.feature.element.engine;

import java.nio.file.*;
import java.util.*;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.ThienNguyen.API.ElementAPI;
import org.ThienNguyen.feature.gem.SocketElements;

/** Boundary checks for optional modules, non-player sources and old items. */
public final class AuditChecks {
    static int count;
    static void check(boolean ok,String label) { if(!ok) throw new AssertionError(label); count++; }
    static void eq(double expected,double value) { check(Math.abs(expected-value)<1e-8,expected+" vs "+value); }
    static YamlConfiguration load(String name) throws Exception {
        var cfg=new YamlConfiguration();cfg.load(Path.of("src/main/resources/elements/"+name+".yml").toFile());return cfg;
    }
    static ElementRules rules(YamlConfiguration settings) throws Exception {
        return new ElementRules(settings,load("statuses"),load("buildup"),load("reactions"));
    }
    public static void main(String[] args) throws Exception {
        var settings=load("settings");
        var base=rules(settings);
        check(!base.mobAttacks && !base.visuals && !base.splashEnabled && base.zoneLimit==0,"world-impacting element defaults");
        settings.set("enabled",true);
        settings.set("features.statuses",true);
        settings.set("features.shields",true);
        settings.set("features.mob-attacks",true);
        var rules=rules(settings);
        var profiles=new ElementProfiles();
        var data=load("profiles/fire-dragon");
        profiles.add(data,rules);
        check(!profiles.hasAttacks(),"defense profile does not grant attacks");
        check(profiles.attack("BLAZE", "FIRE_DRAGON",Set.of()).isEmpty(),"ordinary hit");
        data.set("id","test");data.set("match.entities",List.of("BLAZE"));data.set("attack-elements.FIRE",7);
        profiles.add(data,rules);
        eq(7,profiles.attack("BLAZE",null,Set.of()).get("FIRE"));
        eq(7,profiles.attack("ZOMBIE","FIRE_DRAGON",Set.of()).get("FIRE"));
        eq(7,profiles.attack("ZOMBIE",null,Set.of("fire_dragon")).get("FIRE"));
        check(profiles.attack("COW",null,Set.of()).isEmpty(),"unmatched entity");
        for (Class<?> type:List.of(Player.class,LivingEntity.class)) {
            check(ElementAPI.class.getMethod("applyStatus",type,LivingEntity.class,String.class)!=null,"status API");
            check(ElementAPI.class.getMethod("addBuildup",type,LivingEntity.class,String.class,double.class)!=null,"meter API");
            check(ElementAPI.class.getMethod("infuse",type,String.class,String.class,double.class,int.class,int.class,boolean.class)!=null,"infusion API");
        }
        var state=new ElementState();UUID owner=UUID.randomUUID();
        var bleeding=rules.statuses.get("BLEEDING");
        state.apply(bleeding,0,80,owner,0,0);state.apply(bleeding,12,80,owner,8,0);
        eq(0,state.statuses.get("BLEEDING").x);eq(bleeding.interval(),state.statuses.get("BLEEDING").next);
        eq(0,state.accumulate("ICE",rules.affinities.get("ICE"),Double.NaN,0));check(state.meters.isEmpty(),"invalid meter");
        var shield=new ElementShields();var spec=load("shields/fire-shield");
        shield.add(spec,rules);shield.grant(owner,"fire_shield",0);
        var pool=shield.get(owner,0);
        var plan=ElementShields.plan(pool,0,Map.of("WATER",8000.0));
        eq(0.5,plan.through());eq(7200,ElementShields.passage(plan,0,Map.of("WATER",14400.0)).elemental());
        spec.set("id","cycle");spec.set("duration",20);spec.set("respawn",10);shield.add(spec,rules);shield.grant(owner,"cycle",0);
        check(!shield.get(owner,25).active(25),"expired");check(shield.get(owner,35).active(35),"returned");
        check(!shield.get(owner,85).active(85),"idle interval");check(shield.get(owner,95).active(95),"idle respawn");
        check(SocketElements.active("a|a|ab",List.of("a","ab")).equals(List.of("a","ab")),"duplicate tracking");
        check(SocketElements.active("a",List.of("ab")).isEmpty(),"no prefix match");
        check(SocketElements.active("",List.of("a")).isEmpty(),"do not double count legacy");
        check(SocketElements.active("ruby",List.of()).isEmpty(),"removed");
        settings.set("features.reactions",false);settings.set("features.mob-attacks",false);
        settings.set("features.statuses",false);settings.set("features.shields",false);
        var disabled=rules(settings);var mob=new ElementProfiles();mob.add(data,disabled);
        check(disabled.reactions.isEmpty()&&!disabled.statusesEnabled&&!disabled.shieldsEnabled&&!mob.hasAttacks(),"disabled features");
        settings.set("features",null);settings.set("aliases.STORM","LOI");
        check(rules(settings).canonical("storm").equals("LIGHTNING"),"chained aliases");
        settings.set("aliases.LIGHTNING","STORM");
        try{rules(settings);throw new AssertionError("cycle accepted");}catch(IllegalArgumentException expected){check(expected.getMessage().contains("aliases"),"cycle path");}
        System.out.println("Audit: "+count+" boundary checks passed");
    }
}
