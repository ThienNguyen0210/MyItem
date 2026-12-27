package org.ThienNguyen.core.config;

import org.ThienNguyen.core.compat.PaperNames;
import java.io.IOException;
import java.nio.file.*;
import java.util.*;
import org.ThienNguyen.Main;
import org.ThienNguyen.feature.stats.StatEditor;
import org.ThienNguyen.feature.template.Templates;
import org.ThienNguyen.feature.upgrade.MenuLayout;
import org.ThienNguyen.ui.PageMenu;
import org.bukkit.Material;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

/** Read the files on disk independently of the live configuration. */
public final class ConfigValidator {
    private final List<String> problems = new ArrayList<>();
    private String file;
    private int count;
    private Set<String> dropDatabaseIds = Set.of();
    public static void run(CommandSender sender, String[] args) {
        Main plugin = Main.getInstance();
        var audit = new ConfigValidator();
        try { audit.scan(plugin.getDataFolder().toPath()); }
        catch (IOException exception) { sender.sendMessage("§c" + exception.getMessage()); return; }
        if (!audit.dropDatabaseIds.isEmpty()) {
            var saved = new HashSet<>(plugin.getItemDatabase().getAllIds());
            for (String id : audit.dropDatabaseIds) if (!saved.contains(id)) sender.sendMessage("§eMobDrop: chưa có /mi save " + id);
        }
        sender.sendMessage("§6MyItem: " + audit.count + " YAML • " + audit.problems.size() + " lỗi");
        for (String issue : audit.problems) {
            sender.sendMessage("§c" + issue);
            if (sender instanceof org.bukkit.entity.Player) plugin.getLogger().warning(issue);
        }
    }
    public List<String> scan(Path root) throws IOException {
        count = 0;
        dropDatabaseIds = Set.of();
        problems.clear();
        Map<String, YamlConfiguration> files = new TreeMap<>();
        try (var paths = Files.walk(root)) {
            for (Path path : paths.filter(Files::isRegularFile).sorted().toList()) {
                file = root.relativize(path).toString().replace('\\', '/');
                if (!file.toLowerCase(Locale.ROOT).matches(".*[.]ya?ml")) continue;
                count++;
                try {
                    var yaml = new YamlConfiguration();
                    yaml.load(path.toFile());
                    files.put(file, yaml);
                } catch (Exception ex) { error("$", ex.getMessage()); }
            }
        }
        for (var key : PluginConfigs.Key.values()) {
            file = key.path;
            if (!Files.isRegularFile(root.resolve(file))) error("$", "missing file");
        }
        org.ThienNguyen.feature.element.engine.ElementCatalog catalog = null;
        try { catalog = new org.ThienNguyen.feature.element.engine.ElementCatalog(files); }
        catch (RuntimeException ex) { file = "elements"; error("$",ex.getMessage()); }
        for (var entry : files.entrySet()) {
            file = entry.getKey();
            var yaml = entry.getValue();
            try { validate(yaml, files, catalog); }
            catch (RuntimeException ex) { error("$", ex.getMessage()); }
        }
        var paths = List.of("elements/settings.yml", "elements/statuses.yml", "elements/buildup.yml", "elements/reactions.yml");
        if (files.keySet().containsAll(paths)) {
            try {
                new org.ThienNguyen.feature.element.engine.ElementRules(files.get(paths.get(0)),files.get(paths.get(1)),
                        files.get(paths.get(2)),files.get(paths.get(3)));
            } catch (IllegalArgumentException invalid) {
                String key = invalid.getMessage();
                String rootKey = key.split("[.]",2)[0];
                file = paths.stream().filter(path -> files.get(path).contains(rootKey)).findFirst().orElse("elements/settings.yml");
                error(key,"invalid value or unknown reference");
            }
        }
        return List.copyOf(problems);
    }
    private void error(String key, String message) {
        problems.add(file + " : " + key + " — " + String.valueOf(message).replace('\n', ' '));
    }
    private void number(ConfigurationSection cfg, String key, double min, double max) {
        Object value = cfg.get(key);
        if (!(value instanceof Number n) || !(n.doubleValue() >= min && n.doubleValue() <= max))
            error(key, "number [" + min + ", " + max + "]");
    }
    private void validateMasks(YamlConfiguration yaml,String id,Map<String,YamlConfiguration> all) {
        var cfg = all.get("config/items/roll.yml");
        var def = yaml.getConfigurationSection(id);
        if (cfg == null || def == null) return;
        try {
            var rules=new org.ThienNguyen.feature.roll.RollRules(cfg,all.get("lore/stats.yml"));
            if (rules.fromConfig(def).isEmpty() && def.getBoolean("roll-on-create"))
                error(id+".stats","roll-on-create cần giá trị ẩn, ví dụ damage: '??'");
        } catch (IllegalArgumentException invalid) { error(id+".stats",invalid.getMessage()); }
    }
    private void validate(YamlConfiguration yaml, Map<String, YamlConfiguration> all, org.ThienNguyen.feature.element.engine.ElementCatalog catalog) {
        boolean template = file.startsWith("templates/");
        boolean gui = file.startsWith("config/menus/") || file.endsWith("-menu.yml");
        for (String key : yaml.getKeys(true)) {
            if ((gui || template || file.startsWith("config/gems/") || file.startsWith("config/upgrades/") || file.startsWith("items/")) && key.endsWith(".material")) {
                Material mat = PaperNames.material(yaml.getString(key, "").toUpperCase(Locale.ROOT).replace("MINECRAFT:", ""));
                if (mat == null || mat == Material.AIR || (org.bukkit.Bukkit.getServer() != null && (mat.isAir() || !mat.isItem()))) error(key, "invalid material");
            }
            // Buttons, entries and decorations may use "lore" as the ID of an icon.
            boolean iconLore = key.endsWith(".lore") && !key.matches("(?:.*[.])?(?:buttons|entries|decorations)[.]lore");
            if (gui && iconLore && !yaml.isList(key)) error(key, "expected list");
            if (key.endsWith(".success-rate") || key.endsWith(".success") && file.startsWith("config/gems/")) number(yaml, key, 0, 100);
            if (key.endsWith(".custom-model-data") && !yaml.isInt(key)) error(key, "expected integer");
            if ((key.endsWith(".cost") || key.equals("cost") || key.endsWith(".reforge-cost")) && (file.startsWith("config/") || template)) number(yaml,key,0,Double.MAX_VALUE);
        }
        if (template || file.equals("config/gems/gems.yml") || file.equals("config/items/consumables.yml")) {
            for (String key : yaml.getKeys(true)) if (key.endsWith(".infusion")) {
                var infusion = yaml.getConfigurationSection(key);
                if (infusion == null) { error(key,"expected mapping"); continue; }
                var registry = all.get("config/combat/elements.yml");
                if (registry == null || !registry.isConfigurationSection(infusion.getString("element","").toUpperCase(Locale.ROOT)) || !infusion.isString("element"))
                    error(key+".element","unknown element");
                number(yaml,key+".conversion",0.00001,100);
                if (file.equals("config/items/consumables.yml")) number(yaml,key+".duration",1,Integer.MAX_VALUE);
            }
        }
        if (file.startsWith("items/")) for (String id : yaml.getKeys(false)) {
            validateMasks(yaml,id,all);
            if (!yaml.isString(id+".material")) error(id+".material","required");
            if (yaml.contains(id+".auto-lore") && !yaml.isBoolean(id+".auto-lore")) error(id+".auto-lore","true/false");
            if (yaml.contains(id+".lore-format") && !org.ThienNguyen.feature.lore.StorageCard.ID.equals(yaml.getString(id+".lore-format"))) {
                var formats = all.get("lore/format.yml");
                if (formats == null || !formats.isList(yaml.getString(id+".lore-format",""))) error(id+".lore-format","unknown layout");
            }
        }
        if (template) for (String id : yaml.getKeys(false)) {
            String base = id + ".";
            if ((yaml.contains(base + "tier") || yaml.contains(base + "tier-pool")) && all.containsKey("lore/tiers.yml")) {
                try {
                    new org.ThienNguyen.feature.tier.TierRules(all.get("lore/tiers.yml"))
                            .select(yaml.getConfigurationSection(id), new Random(0));
                } catch (IllegalArgumentException bad) { error(base + "tier",bad.getMessage()); }
            }
            if (yaml.contains(base + "roll-on-create") && !yaml.isBoolean(base + "roll-on-create"))
                error(base + "roll-on-create", "expected true/false");
            validateMasks(yaml,id,all);
            if (catalog != null && yaml.contains(base+"elements.profile") && !catalog.hasProfile(yaml.getString(base+"elements.profile")))
                error(base+"elements.profile","unknown profile");
            if (!yaml.isString(base + "material")) error(base + "material", "required");
            var sets = all.get("config/items/sets.yml");
            if (yaml.contains(base + "set") && (sets == null || !sets.isConfigurationSection(yaml.getString(base + "set")))) error(base + "set", "unknown set");
            for (String field : List.of("lore", "skills", "passives")) {
                if (yaml.contains(base + field) && !yaml.isList(base + field)) error(base + field, "expected list");
            }
            int index = 0;
            for (String skill : yaml.getStringList(base + "skills")) {
                String[] parts = skill.split(":", -1);
                if (parts.length != 5 || !org.ThienNguyen.feature.skill.SkillCommands.TRIGGERS.contains(parts[1])
                        || !parts[2].matches("[0-9]+") || !parts[3].matches("[1-9][0-9]*"))
                    error(base + "skills[" + index + "]", "name:trigger:cooldown:level:type");
                index++;
            }
            for (String side : List.of("attack", "defense")) {
                String prefix = base + "elements." + side;
                var levels = yaml.getConfigurationSection(prefix);
                var registry = all.get("config/combat/elements.yml");
                if (levels != null) for (String name : levels.getKeys(false)) {
                    if (!levels.isInt(name) || levels.getInt(name) < 1 || registry == null || !registry.isConfigurationSection(name))
                        error(prefix + "." + name, "unknown element or invalid level");
                }
            }
            var abilities = yaml.getConfigurationSection(base + "abilities");
            if (abilities != null) for (String ability : abilities.getKeys(false)) {
                String path = base + "abilities." + ability;
                if (yaml.contains(path + ".level")) number(yaml,path + ".level",1,Integer.MAX_VALUE);
                if (yaml.contains(path + ".chance")) number(yaml,path + ".chance",0,100);
            }
            for (String field : List.of("stats", "random-stats")) {
                var stats = yaml.getConfigurationSection(base + field);
                if (stats == null) { if (yaml.contains(base + field)) error(base + field, "expected mapping"); continue; }
                for (String stat : stats.getKeys(false)) {
                    String path = base + field + "." + stat;
                    if (!StatEditor.TYPES.contains(stat) || Set.of("class_require", "durability", "level_require").contains(stat)) error(path, "unknown numeric stat");
                    if (field.equals("stats")) {
                        if (!org.ThienNguyen.feature.roll.RollRules.mask(yaml.get(path))) number(yaml,path,-Double.MAX_VALUE,Double.MAX_VALUE);
                    }
                    else {
                        if (yaml.contains(base + "stats." + stat)) error(path, "also in stats");
                        try { Templates.roll(yaml.getConfigurationSection(path)); }
                        catch (IllegalArgumentException ex) { error(path, "invalid min/max/decimals"); }
                    }
                }
            }
        }
        switch (file) {
            case "config/menus/craft.yml" -> org.ThienNguyen.feature.journey.CraftMenu.validate(yaml);
            case "config/menus/compare.yml" -> org.ThienNguyen.feature.journey.CompareMenu.validate(yaml);
            case "config/menus/forge.yml" -> org.ThienNguyen.feature.journey.JourneyRules.validateMenu(yaml);
            case "config/items/journey.yml" -> {
                if (all.containsKey("lore/tiers.yml") && all.containsKey("config/items/sets.yml")) {
                    var tiers = new org.ThienNguyen.feature.tier.TierRules(all.get("lore/tiers.yml"));
                    new org.ThienNguyen.feature.journey.JourneyRules(yaml,tiers).references(all);
                }
            }
            case "config/combat/mob-drops.yml" -> {
                if (all.containsKey("lore/tiers.yml")) {
                    var tiers = new org.ThienNguyen.feature.tier.TierRules(all.get("lore/tiers.yml"));
                    var drops = new org.ThienNguyen.feature.loot.DropRules(yaml,tiers,all.get("config/items/journey.yml"));
                    dropDatabaseIds = drops.databaseIds();
                    drops.validateReferences(all);
                }
            }
            case "lore/tiers.yml" -> new org.ThienNguyen.feature.tier.TierRules(yaml);
            case "config/items/roll.yml" -> new org.ThienNguyen.feature.roll.RollRules(yaml, all.get("lore/stats.yml"));
            case "elements/gui.yml" -> {
                org.ThienNguyen.feature.element.engine.ElementMenus.layouts(yaml);
                number(yaml,"debug.range",1,64);
                number(yaml,"debug.trace-ticks",1,72000);
                number(yaml,"debug.interval",1,72000);
            }
            case "config/items/jewelry.yml" -> {
                int size = yaml.getInt("jewelry.gui.size",27);
                if (size<9 || size>54 || size%9!=0) error("jewelry.gui.size","9, 18, 27, 36, 45 hoặc 54");
                var used = new HashSet<Integer>();
                for (String group : List.of("jewelry.gui.display-slots","jewelry.slots")) {
                    var part = yaml.getConfigurationSection(group);
                    if (part == null) continue;
                    for (String id : part.getKeys(false)) {
                        var positions = new ArrayList<Integer>();
                        if (part.isList(id)) {
                            for (var row : part.getList(id)) positions.add(row instanceof Map<?,?> m && m.get("slot") instanceof Integer pos ? pos : -1);
                        } else positions.add(part.getInt(id+(group.equals("jewelry.slots")?".slot":""),-1));
                        for (int pos : positions) if (pos<0 || pos>=size || !used.add(pos)) error(group+"."+id,"trùng hoặc sai ô: "+pos);
                    }
                }
                var playerSlots = yaml.getConfigurationSection("jewelry.player-slots");
                if (playerSlots != null) for (String id : playerSlots.getKeys(false)) {
                    if (!id.matches("[0-9]|[12][0-9]|3[0-5]") || !playerSlots.isString(id+".type")) error("jewelry.player-slots."+id,"cần ô 0–35 và type");
                }
            }
            case "config/menus/roll.yml", "config/menus/reforge.yml" -> org.ThienNguyen.ui.ItemConfirmMenu.validate(yaml);
            case "lore/storage.yml" -> org.ThienNguyen.feature.lore.StorageCard.validate(yaml);
            case "config/menus/storage-icons.yml" -> {
                if (yaml.contains("defaults.use-first-item") && !yaml.isBoolean("defaults.use-first-item"))
                    error("defaults.use-first-item", "true/false");
                for (String group : List.of("types", "defaults")) {
                    if (yaml.contains(group) && !yaml.isConfigurationSection(group)) error(group,"expected section");
                }
                var types = yaml.getConfigurationSection("types");
                if (types != null) for (String type : types.getKeys(false)) {
                    String base = "types." + type;
                    if (!yaml.isConfigurationSection(base)) error(base,"expected section");
                    if (yaml.contains(base + ".items") && !yaml.isConfigurationSection(base + ".items"))
                        error(base + ".items","expected section");
                }
            }
            case "config/menus/pages.yml" -> {
                for (String id : List.of("stats", "effect", "ability", "element", "storage", "socket")) {
                    var page = yaml.getConfigurationSection(id);
                    if (page == null) error(id, "missing section");
                    else try { PageMenu.slots(page); } catch (IllegalArgumentException ex) { error(id + "." + ex.getMessage(), "invalid layout"); }
                }
            }
            case "config/menus/socket.yml", "config/menus/editor.yml" -> {
                number(yaml, "rows", 1, 6);
                Set<Integer> slots = new HashSet<>();
                if (file.endsWith("socket.yml")) { number(yaml,"held",0,yaml.getInt("rows") * 9 - 1); slots.add(yaml.getInt("held")); }
                var buttons = yaml.getConfigurationSection("buttons");
                if (buttons == null) error("buttons", "missing section");
                else for (String action : buttons.getKeys(false)) {
                    String key = "buttons." + action + ".slot";
                    number(yaml,key,0,yaml.getInt("rows") * 9 - 1);
                    if (!yaml.isInt(key) || !slots.add(yaml.getInt(key))) error(key, "invalid or duplicate slot");
                }
            }
            case "config/upgrades/upgrade-menu.yml", "config/upgrades/transfer-menu.yml" -> new MenuLayout(yaml, file.endsWith("transfer-menu.yml"));
            case "config/upgrades/settings.yml" -> {
                new org.ThienNguyen.feature.upgrade.UpgradeCosts(yaml);
                number(yaml, "max-level", 1, 100000);
                for (String key : yaml.getKeys(true)) {
                    if (key.startsWith("levels.")) number(yaml,key,0,100);
                    if (key.startsWith("upgrade-costs.levels.") || key.equals("upgrade-costs.default-cost")) number(yaml,key,0,Double.MAX_VALUE);
                    if (key.startsWith("upgrade-stats.")) number(yaml,key,-0.999999,Double.MAX_VALUE);
                }
                for (String key : List.of("pity.max-bonus", "pity.per-failure")) if (yaml.contains(key)) number(yaml,key,0,100);
                if (yaml.contains("pity.guarantee-after")) number(yaml,"pity.guarantee-after",0,1000000);
            }
            case "config/items/reforge.yml" -> number(yaml,"cost",0,Double.MAX_VALUE);
            case "config/upgrades/transfer.yml" -> {
                number(yaml,"settings.min-level-required",0,Integer.MAX_VALUE);
                number(yaml,"settings.success-rate",0,100);
                number(yaml,"settings.cost",0,Double.MAX_VALUE);
            }
            case "config/items/sets.yml" -> {
                for (String id : yaml.getKeys(false)) {
                    var bonus = yaml.getConfigurationSection(id + ".bonuses");
                    if (bonus == null) { error(id + ".bonuses", "missing"); continue; }
                    for (String level : bonus.getKeys(false)) {
                        String key = id + ".bonuses." + level;
                        if (!level.matches("[1-6]")) error(key, "expected 1-6");
                        var effects = yaml.getConfigurationSection(key + ".effects");
                        if (effects == null) error(key + ".effects", "expected mapping");
                        else for (String effect : effects.getKeys(false)) {
                            number(yaml, key + ".effects." + effect, 0, 255);
                            if (org.bukkit.Bukkit.getServer() != null && org.bukkit.potion.PotionEffectType.getByName(effect) == null)
                                error(key + ".effects." + effect, "unknown effect");
                        }
                    }
                }
            }
            case "config/world-effects.yml" -> WorldEffects.validate(yaml);
            case "config/items/evolution.yml" -> {
                for (String key : List.of("settings.enable-broadcast","settings.effects.enabled"))
                    if (yaml.contains(key) && !yaml.isBoolean(key)) error(key,"true/false");
            }
            case "config/display/particles.yml" -> {
                for (String key : List.of("enabled","critical-hit"))
                    if (yaml.contains(key) && !yaml.isBoolean(key)) error(key,"true/false");
            }
            case "config.yml" -> {
                String lang = yaml.getString("language", "vi.yml");
                if (!all.containsKey("languages/" + lang + (lang.endsWith(".yml") ? "" : ".yml"))) error("language", "missing translation");
            }
        }
    }
}
