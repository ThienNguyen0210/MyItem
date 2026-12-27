package org.ThienNguyen.feature.element.engine;

import java.nio.file.*;
import java.util.*;
import java.util.jar.JarFile;
import org.ThienNguyen.core.config.WorldEffects;
import org.bukkit.configuration.file.YamlConfiguration;
import org.ThienNguyen.core.config.ConfigValidator;
import org.ThienNguyen.feature.passive.trigger.PassiveTrigger;
import org.ThienNguyen.ui.PageMenu;

/** Run with the test classpath; no live server or external plugins required. */
public final class RoadmapChecks {
    private static int checked;
    private static void check(boolean pass,String label) {
        if (!pass) throw new AssertionError(label);
        checked++;
    }
    private static void eq(double a,double b) { check(Math.abs(a-b)<1e-7,a+" != "+b); }
    public static void main(String[] args) throws Exception {
        var root=Path.of("src/main/resources");
        Map<String,YamlConfiguration> files=new TreeMap<>();
        try (var paths=Files.walk(root)) {
            for (var path : paths.filter(p->p.toString().endsWith(".yml")).toList()) {
                var y=new YamlConfiguration(); y.load(path.toFile());
                files.put(root.relativize(path).toString().replace('\\','/'),y);
            }
        }
        var switches=files.get("config/world-effects.yml");
        WorldEffects.validate(switches);
        check(switches.getKeys(false).size()==WorldEffects.values().length,"all switches documented");
        for (WorldEffects flag:WorldEffects.values()) check(!flag.enabled(switches) && !flag.enabled(null),"default off: "+flag);
        check(files.get("config/display/damage-numbers.yml").getBoolean("text-display.enabled"),"Text Display stays on");
        check(!files.get("config/display/particles.yml").getBoolean("enabled",true),"player aura off");
        check(WorldEffects.weaponAllowed("SongAm",switches) && !WorldEffects.weaponAllowed("VoidCrystal",switches),"weapon isolation");
        switches.set("explosions",true);
        check(!WorldEffects.weaponAllowed("FireballExplosion",switches),"also requires projectiles");
        switches.set("projectiles",true);
        check(WorldEffects.weaponAllowed("FireballExplosion",switches) && !WorldEffects.BLOCKS.enabled(switches),"independent opt-in");
        switches.set("blocks","true");
        check(!WorldEffects.BLOCKS.enabled(switches),"invalid type cannot enable");
        try { WorldEffects.validate(switches); throw new AssertionError("accepted invalid switch"); }
        catch (IllegalArgumentException expected) { check(expected.getMessage().contains("blocks"),"invalid key path"); }
        check(!new ElementCatalog(files).shields.enabled(),"basic: no shields");
        files.get("elements/settings.yml").set("enabled",true);
        files.get("elements/settings.yml").set("features.shields",true);
        var catalog=new ElementCatalog(files);
        var shields=catalog.shields;
        UUID entity=UUID.randomUUID();
        check(!shields.grant(entity,"missing",0),"unknown shield");
        check(shields.grant(entity,"fire_shield",0),"grant");
        var pool=shields.get(entity,0);
        eq(10000,pool.hp());
        eq(0,ElementShields.plan(pool,0,Map.of("FIRE",100.0)).spent());
        var first=ElementShields.plan(pool,100,Map.of("WATER",100.0,"ICE",100.0));
        eq(420,first.spent()); eq(0,first.through());
        eq(10000,shields.get(entity,0).hp());
        var next=ElementShields.debit(first,5); eq(9580,next.hp());
        var burst=ElementShields.plan(pool,0,Map.of("WATER",5000.0,"FIRE",1000.0));
        eq(10000,burst.spent());eq(0.2,burst.through());
        eq(1000,ElementShields.passage(burst,0,Map.of("WATER",5000.0,"FIRE",1000.0)).elemental());
        var broken=ElementShields.debit(burst,12);eq(112,broken.exposedUntil());check(!broken.active(12),"break");
        shields.grant(entity,"ice_guard",1);check(shields.get(entity,100).active(100),"duration");
        check(!shields.get(entity,101).active(101),"expiry");shields.forget(entity);check(shields.get(entity,102)==null,"cleanup");
        var rain=new EnvironmentRules.Facts("world","NORMAL","SNOWY_TAIGA",true,false,true,true,true,5);
        var hell=new EnvironmentRules.Facts("hell","NETHER","NETHER_WASTES",false,false,false,false,false,2);
        check(catalog.environment.resolve(hell,rain).names().isEmpty(),"weather effects disabled");
        files.get("elements/environment.yml").set("enabled",true);
        catalog=new ElementCatalog(files);
        var env=catalog.environment.resolve(hell,rain);
        eq(1.2,env.get("LIGHTNING").damage());eq(1.5,env.get("LIGHTNING").buildup());eq(1.35,env.get("ICE").buildup());
        eq(1.25*1.1*0.7*0.5,env.get("FIRE").damage());eq(1,env.get("HOLY").damage());
        eq(1.15,catalog.environment.resolve(rain,hell).get("DARK").damage());
        for (String key : List.of("overview","codex","reactions")) eq(36,PageMenu.slots(catalog.views.get(key)).size());
        var gui=files.get("elements/gui.yml");gui.set("codex.next.slot",45);
        try { ElementMenus.layouts(gui);throw new AssertionError("duplicate navigation slot"); }
        catch (IllegalArgumentException expected) { check(expected.getMessage().contains("codex"),"menu path"); }
        check(PassiveTrigger.valueOf(files.get("passives/examples/10_ice_guard.yml").getString("trigger"))==PassiveTrigger.ON_REACTION,"passive");
        var config=files.get("elements/environment.yml");config.set("rules.rain.conditions.weather","STORMM");
        try { new EnvironmentRules(config,catalog.rules); throw new AssertionError("weather"); }
        catch(IllegalArgumentException expected){check(expected.getMessage().contains("rain.conditions.weather"),"weather path");}
        var definition = new YamlConfiguration();
        definition.set("id","filter_test");
        definition.set("trigger","ON_REACTION");
        definition.set("condition.event-id","freeze");
        definition.set("actions",List.of(Map.of("type","ELEMENT_SHIELD","target","SELF","id","ice_guard")));
        var passive=org.ThienNguyen.feature.passive.PassiveDef.fromYaml(definition,"filter_test.yml");
        check(passive!=null && passive.matchesElementEvent("FREEZE") && !passive.matchesElementEvent("melt"),"passive filter");
        check(passive.getMechanics().size()==1,"passive mechanic registry");
        var errors=new ConfigValidator().scan(root);check(errors.isEmpty(),errors.toString());
        for (String file : PackagedArtifacts.jars()) try (var jar = new JarFile(file)) {
            check(jar.getEntry("org/ThienNguyen/API/ElementAPI.class")!=null,"api");
            check(jar.getEntry("org/ThienNguyen/API/ElementAPI$Snapshot.class")!=null,"snapshot");
            check(jar.getEntry("elements/environment.yml")!=null,"environment");
        }
        System.out.println("Roadmap + world defaults: "+checked+" checks OK: shields, overflow, environment, pages, config, API packaging");
    }
}
