package org.ThienNguyen.feature.element.engine;

import org.ThienNguyen.core.compat.PaperNames;
import java.io.IOException;
import java.nio.file.*;
import java.util.*;
import org.ThienNguyen.Main;
import org.ThienNguyen.core.config.PluginConfigs.Key;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

/** Merge file-based types before the GUI, lore, templates and combat rules see the registry. */
public final class ElementCatalog {
    final ElementShields shields = new ElementShields();
    final EnvironmentRules environment;
    final Map<String,ConfigurationSection> views;
    private static final String SHIELDS = "elements/shields/";
    private static final String TYPES = "elements/types/";
    private static final String PROFILES = "elements/profiles/";
    private static final String RESONANCES = "elements/resonances/";
    record Type(double base, double per, int maxLevel, double defense, double cap, boolean crit,
                double chance, double multiplier, ElementFormulas.Formula formula) {}
    final Map<String,Type> types = new HashMap<>();
    final Map<String,ElementFormulas.Formula> formulas = new HashMap<>();
    final ElementFormulas math;
    final ElementProfiles profiles = new ElementProfiles();
    final List<Resonance> resonances = new ArrayList<>();
    final Map<String,Infusion> skills = new HashMap<>();
    final Map<String,Integer> durations = new HashMap<>();
    final Set<String> ids;
    final double cap, attackWeight, defenseWeight;
    final boolean resonanceEnabled;
    final ElementRules rules;

    static ElementCatalog load(Main plugin) {
        Map<String,YamlConfiguration> files = new TreeMap<>();
        try {
            Path root = plugin.getDataFolder().toPath();
            for (String folder : List.of(TYPES,PROFILES,RESONANCES,SHIELDS)) {
                Path dir = root.resolve(folder);
                Files.createDirectories(dir);
                try (var paths = Files.list(dir)) {
                    for (Path file : paths.filter(Files::isRegularFile).filter(p -> yaml(p.toString())).toList()) {
                        var cfg = new YamlConfiguration();
                        cfg.load(file.toFile());
                        files.put(folder + file.getFileName(),cfg);
                    }
                }
            }
        } catch (IOException | org.bukkit.configuration.InvalidConfigurationException ex) {
            throw new IllegalArgumentException(ex.getMessage(),ex);
        }
        for (Key key : List.of(Key.ELEMENT,Key.ELEMENT_LORE,Key.TEXT_DISPLAY,Key.ELEMENT_BUILDUP,
                Key.ELEMENT_GUI,Key.ENVIRONMENT,Key.ELEMENT_FORMULAS,Key.ELEMENT_ENGINE,Key.ELEMENT_STATUS,Key.ELEMENT_REACTIONS,Key.INFUSIONS)) {
            files.put(key.resourcePath(),(YamlConfiguration)plugin.config(key));
        }
        // Validate and merge into copies first. A malformed file must not partially register types.
        for (Key key : List.of(Key.ELEMENT, Key.ELEMENT_LORE, Key.TEXT_DISPLAY, Key.ELEMENT_BUILDUP)) {
            var copy = new YamlConfiguration();
            try { copy.loadFromString(files.get(key.resourcePath()).saveToString()); }
            catch (org.bukkit.configuration.InvalidConfigurationException invalid) { throw new IllegalArgumentException(key.resourcePath(),invalid); }
            files.put(key.resourcePath(),copy);
        }
        ElementCatalog result = new ElementCatalog(files);
        for (Key key : List.of(Key.ELEMENT, Key.ELEMENT_LORE, Key.TEXT_DISPLAY, Key.ELEMENT_BUILDUP)) {
            var output = plugin.config(key);
            var input = files.get(key.resourcePath());
            for (String old : new HashSet<>(output.getKeys(false))) output.set(old,null);
            for (String name : input.getKeys(false)) output.set(name,input.get(name));
        }
        return result;
    }
    private static boolean yaml(String path) { return path.endsWith(".yml") || path.endsWith(".yaml"); }
    private static YamlConfiguration required(Map<String,YamlConfiguration> files,Key key) {
        var data = files.get(key.resourcePath());
        if (data == null) throw new IllegalArgumentException(key.resourcePath());
        return data;
    }
    public ElementCatalog(Map<String,YamlConfiguration> files) {
        math = new ElementFormulas(required(files,Key.ELEMENT_FORMULAS));
        var registry = required(files,Key.ELEMENT);
        var buildup = required(files,Key.ELEMENT_BUILDUP);
        var lore = required(files,Key.ELEMENT_LORE);
        var display = required(files,Key.TEXT_DISPLAY);
        var infusion = required(files,Key.INFUSIONS);
        var custom = new HashSet<String>();
        for (var entry : files.entrySet()) {
            String path = entry.getKey();
            if (!path.startsWith(TYPES) || !yaml(path)) continue;
            var cfg = entry.getValue();
            try {
                String id = cfg.getString("id", "").toUpperCase(Locale.ROOT);
                if (!id.matches("[A-Z0-9_-]+") || id.startsWith("DEF_") || !custom.add(id)) throw new IllegalArgumentException("id: "+id);
                if (!cfg.getBoolean("enabled",true)) { registry.set(id,null); continue; }
                addType(id,cfg,registry,buildup,lore,display);
            } catch (RuntimeException invalid) { throw new IllegalArgumentException(path+": "+invalid.getMessage(),invalid); }
        }
        ids = Set.copyOf(registry.getKeys(false));
        for (String key : ids) {
            if (!key.matches("[A-Z0-9_-]+") || key.startsWith("DEF_")) throw new IllegalArgumentException("config/combat/elements.yml: " + key);
        }
        rules = new ElementRules(required(files,Key.ELEMENT_ENGINE),required(files,Key.ELEMENT_STATUS),
                buildup,required(files,Key.ELEMENT_REACTIONS));
        environment = new EnvironmentRules(required(files,Key.ENVIRONMENT),rules);
        views = ElementMenus.layouts(required(files,Key.ELEMENT_GUI));
        for (var entry : files.entrySet()) {
            if (!rules.shieldsEnabled || !entry.getKey().startsWith(SHIELDS) || !yaml(entry.getKey())) continue;
            try { shields.add(entry.getValue(), rules); }
            catch (IllegalArgumentException ex) { throw new IllegalArgumentException(entry.getKey()+": "+ex.getMessage(),ex); }
        }
        for (String id : ids) {
            var type = registry.getConfigurationSection(id);
            if (type == null) throw new IllegalArgumentException("config/combat/elements.yml: "+id);
            types.put(id,new Type(number(type,"base-damage",2,0,1e9),number(type,"damage-per",5,0,1e9),
                    (int)number(type,"max-level",Integer.MAX_VALUE,1,Integer.MAX_VALUE),number(type,"resistance-per-level",rules.defense,0,100),
                    number(type,"max-resistance",rules.maxDefense,0,100),type.getBoolean("critical.enabled",true),
                    number(type,"critical.chance",0,0,100),number(type,"critical.multiplier",rules.crit,1,100),formulas.get(id)));
        }
        cap = rules.enabled && infusion.getBoolean("enabled",false) ? number(infusion,"max-conversion",100,0,100) : 0;
        resonanceEnabled = rules.enabled && infusion.getBoolean("resonance.enabled",false);
        attackWeight = number(infusion,"resonance.attack-weight",1,0,10000);
        defenseWeight = number(infusion,"resonance.defense-weight",1,0,10000);
        var skillList = infusion.getConfigurationSection("skills");
        if (rules.enabled && cap > 0 && skillList != null) for (String id : skillList.getKeys(false)) {
            var setting = skillList.getConfigurationSection(id);
            if (setting == null) throw new IllegalArgumentException("elements/infusions.yml: skills."+id);
            var buff = Infusion.read(setting);
            if (!ids.contains(buff.element()) || buff.duration() < 1) throw new IllegalArgumentException("elements/infusions.yml: skills."+id);
            skills.put(id.toUpperCase(Locale.ROOT),buff);
        }
        var seen = new HashSet<String>();
        for (var entry : files.entrySet()) {
            String path = entry.getKey();
            if ((!path.startsWith(PROFILES) && !path.startsWith(RESONANCES)) || !yaml(path)) continue;
            var cfg = entry.getValue();
            if (cfg.contains("enabled") && !cfg.isBoolean("enabled")) throw new IllegalArgumentException(path+": enabled");
            if (!cfg.getBoolean("enabled",true)) continue;
            try {
                if (!resonanceEnabled && path.startsWith(RESONANCES)) continue;
                if (path.startsWith(PROFILES)) {
                    for (String group : List.of("resistance","damage-taken","buildup-threshold")) {
                        var block = cfg.getConfigurationSection(group);
                        if (block == null && cfg.contains(group)) throw new IllegalArgumentException(group);
                    }
                    var attacks = cfg.getConfigurationSection("attack-elements");
                    if (rules.mobAttacks && attacks != null) for (String id : attacks.getKeys(false)) {
                        if (!ids.contains(id.toUpperCase(Locale.ROOT))) throw new IllegalArgumentException("attack-elements." + id);
                    }
                    profiles.add(cfg,rules);
                }
                else {
                    String id = cfg.getString("id","");
                    if (id.isBlank() || !seen.add(id)) throw new IllegalArgumentException("id: "+id);
                    var tiers = cfg.getConfigurationSection("tiers");
                    if (tiers == null) resonances.add(Resonance.parse(id,cfg,rules));
                    else for (String tier : tiers.getKeys(false)) {
                        var part = tiers.getConfigurationSection(tier);
                        if (part == null) throw new IllegalArgumentException("tiers."+tier);
                        if (part.getBoolean("enabled",true)) resonances.add(Resonance.parse(id+"/"+tier,part,rules));
                    }
                }
            } catch (RuntimeException invalid) { throw new IllegalArgumentException(path+": "+invalid.getMessage(),invalid); }
        }
    }
    public boolean hasProfile(String id) { return profiles.byId.containsKey(id); }
    static double number(ConfigurationSection cfg,String key,double fallback,double min,double max) {
        if (!cfg.contains(key)) return fallback;
        if (!(cfg.get(key) instanceof Number value) || !(value.doubleValue() >= min && value.doubleValue() <= max))
            throw new IllegalArgumentException(key);
        return value.doubleValue();
    }
    private void addType(String id,ConfigurationSection c,ConfigurationSection registry,ConfigurationSection buildup,
                         ConfigurationSection lore,ConfigurationSection display) {
        String p = id+".";
        String name = c.getString("name",id), symbol = c.getString("symbol","");
        String color = c.getString("visual.color",c.getString("color","#FFFFFF"));
        if (color.matches("#[0-9a-fA-F]{6}")) {
            int rgb = Integer.parseInt(color.substring(1),16);
            color = (rgb>>16)+","+((rgb>>8)&255)+","+(rgb&255);
        }
        String icon = c.getString("icon.material","NETHER_STAR").toUpperCase(Locale.ROOT);
        Material material = PaperNames.material(icon);
        if (material == null || material == Material.AIR || (org.bukkit.Bukkit.getServer()!=null && !material.isItem()))
            throw new IllegalArgumentException("icon.material");
        registry.set(p+"icon.material",icon);
        if (c.isInt("icon.custom-model-data")) registry.set(p+"icon.custom-model-data",c.getInt("icon.custom-model-data"));
        registry.set(p+"display-name",(symbol+" "+name).trim());
        registry.set(p+"color",color);
        registry.set(p+"base-damage",number(c,"attack.base-damage",1,0,1e9));
        registry.set(p+"damage-per",number(c,"attack.damage-per-level",0.4,0,1e9));
        registry.set(p+"max-level",(int)number(c,"attack.max-level",100,1,1000000));
        registry.set(p+"critical.enabled",c.getBoolean("attack.critical.enabled",true));
        registry.set(p+"critical.chance",number(c,"attack.critical.chance",0,0,100));
        if (c.contains("attack.critical.multiplier")) registry.set(p+"critical.multiplier",number(c,"attack.critical.multiplier",1.5,1,100));
        if (c.contains("defense.resistance-per-level")) registry.set(p+"resistance-per-level",number(c,"defense.resistance-per-level",2,0,100));
        if (c.contains("defense.max-resistance")) registry.set(p+"max-resistance",number(c,"defense.max-resistance",90,0,100));
        String particle = c.getString("visual.particle","CRIT");
        try { org.bukkit.Particle.valueOf(particle); }
        catch (IllegalArgumentException invalid) { throw new IllegalArgumentException("visual.particle"); }
        if (c.contains("visual.sound")) try { PaperNames.validateSound(c.getString("visual.sound","")); }
        catch (IllegalArgumentException invalid) { throw new IllegalArgumentException("visual.sound"); }
        registry.set(p+"particle",particle);
        registry.set(p+"density",(int)number(c,"visual.amount",3,0,100));
        for (String option : List.of("material","sound","pitch","volume")) if (c.contains("visual."+option)) registry.set(p+option,c.get("visual."+option));
        if (c.isString("attack.formula")) {
            formulas.put(id,new ElementFormulas.Formula(c.getString("attack.formula"),"attack.formula",math.cache,
                    "base_damage","level","damage_per_level","bonus_damage"));
        }
        String label = (symbol+" "+name).trim();
        for (String side : List.of("attack","defense")) {
            String format = c.getString("lore."+side,(side.equals("attack") ? "" : "&7DEF ")+label+" +{value}");
            lore.set(side+"."+id,format.replace("{level}","{value}").replace("{damage}","{value}").replace("{resistance}","{value}"));
        }
        String format = c.getString("damage-display.format",label+" {value}").replace("{damage}","{value}");
        display.set("text-display.format."+id,format);
        display.set("text-display.format."+id+"_CRIT",c.getString("damage-display.critical-format",format).replace("{damage}","{value}"));
        String root = "elements."+id;
        if (!buildup.contains(root)) buildup.createSection(root);
        if (c.isString("status.id")) {
            buildup.set(root+".status",c.getString("status.id").toUpperCase(Locale.ROOT));
            buildup.set(root+".chance",number(c,"status.chance",100,0,100));
            if (c.contains("status.duration")) durations.put(id,(int)number(c,"status.duration",1,1,72000));
        }
        var progress = c.getConfigurationSection("buildup");
        if (progress != null) for (String key : progress.getKeys(false)) {
            if (!key.equals("enabled")) buildup.set(root+"."+key,progress.get(key));
        }
        if (!c.getBoolean("buildup.enabled",true)) buildup.set(root+".full",null);
    }
}
