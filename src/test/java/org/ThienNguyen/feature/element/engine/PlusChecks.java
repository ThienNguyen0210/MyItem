package org.ThienNguyen.feature.element.engine;
import java.util.*;
import java.nio.file.*;
import java.util.jar.JarFile;
import java.util.concurrent.atomic.AtomicInteger;
import org.bukkit.configuration.file.YamlConfiguration;
import org.ThienNguyen.core.config.ConfigValidator;
import org.ThienNguyen.feature.combat.PlayerCombatCache;
public class PlusChecks {
    static int checks;
    static void ok(boolean pass,String name){ if(!pass) throw new AssertionError(name);checks++; }
    static void eq(double a,double b){ok(Math.abs(a-b)<0.000001,a+" != "+b);}
    public static void main(String[] args)throws Exception {
        Path root=Path.of("src/main/resources");Map<String,YamlConfiguration> files=new TreeMap<>();
        for(Path f:Files.walk(root).filter(p->p.toString().endsWith(".yml")).toList()){
            var cfg=new YamlConfiguration();cfg.load(f.toFile());files.put(root.relativize(f).toString().replace('\\','/'),cfg);
        }
        var defaults = new ElementCatalog(files);
        ok(!defaults.rules.enabled && defaults.cap==0 && !defaults.resonanceEnabled && defaults.resonances.isEmpty(),"basic: no conversion or resonance");
        var fireType=defaults.types.get("FIRE");
        eq(4.5,ElementMath.basic(fireType.base()+10*fireType.per(),0,0,5,fireType.defense(),fireType.cap()));
        files.get("elements/settings.yml").set("enabled",true);
        files.get("elements/infusions.yml").set("enabled",true);
        files.get("elements/infusions.yml").set("resonance.enabled",true);
        ok(defaults.hasProfile("fire_ward") && !defaults.hasProfile("zombie") && !defaults.hasProfile("fire_dragon"),"gear profile only");
        for (var entry : files.entrySet()) if (entry.getKey().startsWith("elements/profiles/") && entry.getValue().contains("match")) {
            ok(!entry.getValue().getBoolean("enabled",true),"sample mob profile disabled");
            entry.getValue().set("enabled",true);
        }
        var c = new ElementCatalog(files); var math=c.math;
        eq(35,c.types.get("DRAGON_SOUL").formula().evaluate(null,null,0,0,5,10,3,0));
        ok(c.rules.affinities.containsKey("DRAGON_SOUL"),"custom affinity");
        var fire=c.profiles.match("BLAZE",null,Set.of(),null);ok(fire.blocks("FIRE"),"immune");
        eq(200,ElementMath.damage(100,0,fire.resistance.get("WATER"),0,90));
        var myth=c.profiles.match("ZOMBIE","FIRE_DRAGON",Set.of(),null);ok(myth.blocks("FIRE")&&myth.statuses.contains("BURNING")&&myth.reactions.contains("overload"),"mythic");eq(300,myth.thresholds.get("ICE"));
        var gear=new ElementGear();gear.defense.merge(c.profiles.byId.get("fire_ward").defense());eq(25,c.profiles.match("PLAYER",null,Set.of(),gear).resistance.get("FIRE"));
        var stats=new PlayerCombatCache.CombatStats();stats.gear.points.put("FIRE",55.0);for(var t:c.resonances)t.grant(stats);
        eq(3,stats.gear.tiers.size());eq(5,stats.gear.damage.get("FIRE"));eq(10,stats.gear.defense.resistance.get("FIRE"));eq(1,stats.gear.procs.size());
        stats.gear.points.put("FIRE",100.0);for(var t:c.resonances)t.grant(stats);eq(2,stats.gear.procs.size());ok(stats.gear.passives.contains("fire_deity"),"passive");
        var one=new Infusion("FIRE",40,1,true,0);var two=new Infusion("WATER",80,2,true,0);
        var split=Infusion.split(1000,List.of(one),100);eq(600,split.remaining());eq(400,split.damage().get("FIRE"));
        var combo=Infusion.split(1000,List.of(one,two),100);eq(0,combo.remaining());eq(800,combo.damage().get("WATER"));eq(200,combo.damage().get("FIRE"));
        var lock=Infusion.split(1000,List.of(one,new Infusion("ICE",60,3,false,20)),100);eq(400,lock.remaining());eq(1,lock.damage().size());
        for(var mode:ProgressDisplay.Mode.values()){var cfg=new YamlConfiguration();cfg.set("bar.mode",mode.name().toLowerCase());ok(new ProgressDisplay(cfg).mode==mode,mode.name());}
        ok(new ProgressDisplay(new YamlConfiguration()).mode==ProgressDisplay.Mode.SENDMESS,"legacy default");
        eq(120,math.damage.evaluate(null,null,0,-1,100,20,10));eq(20,math.resistance.evaluate(null,null,0,-1,35,15));eq(-25,math.resistance.evaluate(null,null,0,-1,-25,15));eq(0,math.resistance.evaluate(null,null,0,-1,12,50));
        eq(1.7,math.critical.evaluate(null,null,0,-1,1.5,20));eq(2,math.mastery.evaluate(null,null,0,-1,500,2,500));eq(150,math.reaction.evaluate(null,null,0,-1,100,2,50,50));eq(18.75,math.buildup.evaluate(null,null,0,-1,25,0,1,50,50));eq(0.75,math.duration.evaluate(null,null,0,-1,50,50));
        var cache=math.cache;eq(1234.5,cache.parse("§a1,234.50%"));eq(0,cache.parse("%unknown%"));eq(0,cache.parse("2+3"));eq(0,cache.parse("NaN"));eq(-25,cache.parse("-25"));
        UUID id=UUID.randomUUID();var calls=new AtomicInteger();for(int i=0;i<10000;i++)eq(123,cache.cached(id,"%v%",1,()->{calls.incrementAndGet();return "123";}));eq(1,calls.get());
        eq(456,cache.cached(id,"%v%",21,()->"456"));cache.forget(id);eq(12,cache.cached(id,"%v%",21,()->"12"));
        var cfg=new YamlConfiguration();cfg.set("cache.fallback",5);cfg.set("cache.max-entries",2);var numeric=new NumericPlaceholders(cfg);
        var formula=new ElementFormulas.Formula("max(0, raw + %player_level% * 2 - %target:player_health%)","test",numeric,"raw");eq(105,formula.evaluate(null,null,0,-1,100));
        var zero=new ElementFormulas.Formula("raw / 0","test",numeric,"raw");eq(7,zero.evaluate(null,null,0,7,3));
        for(int k=0;k<3;k++)numeric.cached(id,"k"+k,0,()->"1");eq(9,numeric.cached(id,"k0",0,()->"9"));
        var custom=new YamlConfiguration();custom.set("formulas.damage","max(0, raw + level * 0.5)");
        var mixed=new ElementFormulas(custom);ok(mixed.damage.enabled(),"custom formula");eq(13,mixed.damage.evaluate(null,null,0,-1,10,0,6));
        ok(!math.damage.enabled(),"default fast path");
        custom.set("formulas.damage","raw + INVALID");try{new ElementFormulas(custom);throw new AssertionError("invalid expression accepted");}catch(IllegalArgumentException expected){ok(expected.getMessage().contains("formulas.damage"),"invalid path");}
        var audit=new ConfigValidator().scan(root);ok(audit.isEmpty(),audit.toString());
        for(String file:PackagedArtifacts.jars())try(var jar=new JarFile(file)){
            for(String p:files.keySet())ok(jar.getEntry(p)!=null,p);
            ok(jar.getEntry("org/ThienNguyen/feature/element/engine/ElementCatalog.class")!=null,"class");
        }
        System.out.println("PASS: "+checks+" checks; "+files.size()+" YAML; "+calls.get()+" render for 10000 same-key lookups; modes/profiles/resonances/infusion/math/packaging OK");
    }
}
