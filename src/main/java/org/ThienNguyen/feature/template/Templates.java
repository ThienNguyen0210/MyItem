package org.ThienNguyen.feature.template;

import org.ThienNguyen.core.compat.PaperNames;
import java.io.File;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;
import org.ThienNguyen.Main;
import org.ThienNguyen.core.config.PluginConfigs.Key;
import org.ThienNguyen.feature.ability.AbilityData;
import org.ThienNguyen.feature.lore.*;
import org.ThienNguyen.feature.set.ItemSets;
import org.ThienNguyen.feature.stats.StatEditor;
import org.bukkit.*;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;

public final class Templates {
    private static final Map<String, ConfigurationSection> definitions = new TreeMap<>();
    private Templates() {}
    private static NamespacedKey key(String id) { return new NamespacedKey(Main.getInstance(), id); }
    public static void reload(Main plugin) {
        try { prepareReload(plugin).run(); }
        catch (IllegalArgumentException invalid) { plugin.getLogger().severe(invalid.getMessage()); }
    }
    public static Runnable prepareReload(Main plugin) {
        Map<String, ConfigurationSection> staged = new TreeMap<>();
        File[] files = new File(plugin.getDataFolder(), "templates").listFiles((d, name) -> name.endsWith(".yml"));
        if (files == null) throw new IllegalArgumentException("Không đọc được templates/");
        for (File file : files) {
            var yaml = new YamlConfiguration();
            try { yaml.load(file); }
            catch (Exception failure) { throw new IllegalArgumentException(file.getName()+": "+failure.getMessage(),failure); }
            String type = file.getName().substring(0, file.getName().length() - 4);
            for (String id : yaml.getKeys(false)) {
                var def = yaml.getConfigurationSection(id);
                if (def != null) staged.put(type + "/" + id, def);
            }
        }
        return () -> { definitions.clear(); definitions.putAll(staged); };
    }
    public static Set<String> names() { return Collections.unmodifiableSet(definitions.keySet()); }
    static ConfigurationSection definition(ItemStack item) {
        if (!item.hasItemMeta()) return null;
        String name = item.getItemMeta().getPersistentDataContainer().getOrDefault(key("template_id"), PersistentDataType.STRING, "");
        return definitions.get(name);
    }
    public static double roll(ConfigurationSection range) {
        if (range == null || !(range.get("min") instanceof Number) || !(range.get("max") instanceof Number))
            throw new IllegalArgumentException("min/max");
        double min = range.getDouble("min"), max = range.getDouble("max");
        int decimals = range.getInt("decimals", 0);
        if (decimals < 0 || decimals > 4 || !Double.isFinite(min) || !Double.isFinite(max) || min > max
                || Math.abs(min) > 1e9 || Math.abs(max) > 1e9) throw new IllegalArgumentException(range.getCurrentPath());
        double scale = Math.pow(10, decimals);
        long low = (long)Math.ceil(Math.nextDown(min * scale));
        long high = (long)Math.floor(Math.nextUp(max * scale));
        if (low > high) throw new IllegalArgumentException(range.getCurrentPath());
        return ThreadLocalRandom.current().nextLong(low, high + 1) / scale;
    }
    private static String color(String text) { return ChatColor.translateAlternateColorCodes('&', text); }
    private static void stat(String name) {
        if (!StatEditor.TYPES.contains(name) || name.equals("class_require") || name.equals("durability") || name.equals("level_require"))
            throw new IllegalArgumentException("Unsupported numeric stat: " + name);
    }
    public static ItemStack create(String name) {
        var def = definitions.get(name);
        if (def == null) throw new IllegalArgumentException("Unknown template: " + name);
        Material type = PaperNames.matchMaterial(def.getString("material", ""));
        if (type == null || !type.isItem() || type.isAir()) throw new IllegalArgumentException(name + ".material");
        var item = new ItemStack(type);
        item.editMeta(meta -> {
            var pdc = meta.getPersistentDataContainer();
            pdc.set(key("template_id"), PersistentDataType.STRING, name);
            if (def.isString("name")) meta.setDisplayName(color(def.getString("name")));
            if (def.isList("lore")) meta.setLore(def.getStringList("lore").stream().map(Templates::color).toList());
            if (def.isInt("model-id")) meta.setCustomModelData(def.getInt("model-id"));
            meta.setUnbreakable(def.getBoolean("unbreakable"));
            if (def.isString("jewelry-type")) pdc.set(key("jewelry_type"), PersistentDataType.STRING, def.getString("jewelry-type"));
            if (def.isList("skills")) pdc.set(key("item_skills"), PersistentDataType.STRING, String.join(",", def.getStringList("skills")));
            if (def.isList("passives")) pdc.set(key("passive_ids"), PersistentDataType.STRING, String.join(",", def.getStringList("passives")));
            var enchants = def.getConfigurationSection("enchants");
            if (enchants != null) for (String id : enchants.getKeys(false)) {
                var ench = Enchantment.getByKey(NamespacedKey.minecraft(id));
                if (ench == null) throw new IllegalArgumentException("enchants." + id);
                meta.addEnchant(ench, enchants.getInt(id), true);
            }
        });
        if (def.isString("set")) ItemSets.assign(item, def.getString("set"));
        org.ThienNguyen.feature.element.engine.ElementGear.write(item,def);
        for (String side : List.of("attack", "defense")) {
            var elements = def.getConfigurationSection("elements." + side);
            if (elements == null) continue;
            for (String id : elements.getKeys(false)) {
                int level = elements.getInt(id);
                if (level <= 0 || !Main.getInstance().getElementConfig().isConfigurationSection(id))
                    throw new IllegalArgumentException("elements." + side + "." + id);
                if (side.equals("attack")) org.ThienNguyen.feature.element.ElementCore.setElementLevel(item,id,level);
                else org.ThienNguyen.feature.element.ElementCore.setDefenseLevel(item,id,level);
            }
        }
        var hidden = Main.getInstance().rollRules().fromConfig(def);
        if (!hidden.isEmpty()) item.editMeta(meta -> {
            for (var row : hidden) org.ThienNguyen.feature.roll.RollLore.put(meta.getPersistentDataContainer(),row);
        });
        var stats = def.getConfigurationSection("stats");
        var editor = new StatEditor();
        if (stats != null) for (String id : stats.getKeys(false)) {
            stat(id);
            if (org.ThienNguyen.feature.roll.RollRules.mask(stats.get(id))) continue;
            if (!(stats.get(id) instanceof Number) || !Double.isFinite(stats.getDouble(id))) throw new IllegalArgumentException("stats." + id);
            editor.updatePDCNumeric(item, id, stats.getDouble(id), "any");
        }
        var abilities = def.getConfigurationSection("abilities");
        if (abilities != null) for (String id : abilities.getKeys(false)) {
            AbilityData.setAbility(item, id, abilities.getInt(id + ".level", 1), abilities.getDouble(id + ".chance", 100));
        }
        reroll(item, def, true);
        if (def.isConfigurationSection("elements")) ElementLore.updateLore(item);
        if (abilities != null) AbilityLore.updateLore(item);
        if (def.isList("skills")) SkillLore.updateLore(item);
        if (def.getBoolean("roll-on-create",false) && Main.getInstance().rollRules().enabled())
            org.ThienNguyen.feature.roll.Identification.identify(item,Main.getInstance().rollRules());
        var tier = Main.getInstance().tierRules().select(def, ThreadLocalRandom.current());
        if (tier != null) TiersLore.applyTier(item,tier.id());
        return item;
    }

    static void reroll(ItemStack item, ConfigurationSection def, boolean initial) {
        var ranges = def.getConfigurationSection("random-stats");
        if ((ranges == null || ranges.getKeys(false).isEmpty()) && !initial) throw new IllegalArgumentException("No random-stats");
        if (ranges != null) for (String id : ranges.getKeys(false)) {
            stat(id);
            if (def.contains("stats." + id)) throw new IllegalArgumentException("Duplicate stat: " + id);
            double value = roll(ranges.getConfigurationSection(id));
            if (initial) {
                String template = item.getItemMeta().getPersistentDataContainer().get(key("template_id"),PersistentDataType.STRING);
                var rules = Main.getInstance().journey();
                String slot = "any";
                if (rules.enabled) for (var piece : rules.pieces.entrySet()) if (piece.getValue().equals(template)) {
                    slot = piece.getKey()==org.bukkit.inventory.EquipmentSlot.HAND ? "mainhand" : piece.getKey().name().toLowerCase(Locale.ROOT).replace("_","");
                    break;
                }
                new StatEditor().updatePDCNumeric(item,id,value,slot);
            }
            item.editMeta(meta -> {
                var data = meta.getPersistentDataContainer();
                var format = PersistentDataType.DOUBLE;
                var saved = key("rolled_" + id);
                if (!data.has(key(id), format)) throw new IllegalArgumentException("Not a flat stat: " + id);
                if (!initial) {
                    if (org.ThienNguyen.feature.stats.StatRange.read(data,id) != null)
                        throw new IllegalArgumentException("Fixed combat interval: " + id);
                    if (!data.has(saved, format)) throw new IllegalArgumentException("No previous roll for " + id);
                    double factor = Main.getInstance().getUpgradeConfig().getDouble("upgrade-stats." + id, 0);
                    int level = data.getOrDefault(key("upgrade_level"), PersistentDataType.INTEGER, 0);
                    double current = data.get(key(id), format);
                    double delta = (value - data.get(saved, format)) * Math.pow(1 + factor, level);
                    if (!Double.isFinite(delta)) throw new IllegalArgumentException("Invalid multiplier");
                    data.set(key(id), format, Math.round((current + delta) * 10000.0) / 10000.0);
                }
                data.set(saved, format, value);
            });
        }
        StatsLore.updateLore(item);
    }
}
