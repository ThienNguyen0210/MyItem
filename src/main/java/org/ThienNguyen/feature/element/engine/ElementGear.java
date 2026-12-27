package org.ThienNguyen.feature.element.engine;

import java.util.*;
import org.ThienNguyen.Main;
import org.ThienNguyen.feature.stats.ItemStatHelper;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

/** Collected once per equipment refresh, including jewelry and socketed gems. */
public final class ElementGear {
    final Map<String,Double> points = new TreeMap<>(), damage = new HashMap<>();
    final Set<String> profiles = new LinkedHashSet<>(), passives = new LinkedHashSet<>(), tiers = new LinkedHashSet<>();
    final List<Infusion> infusions = new ArrayList<>();
    final List<ElementRules.Reaction> procs = new ArrayList<>();
    final ElementProfiles.Defense defense = new ElementProfiles.Defense();
    public Set<String> activeTiers() { return Collections.unmodifiableSet(tiers); }
    public Set<String> passives() { return Collections.unmodifiableSet(passives); }
    public String summary() { return points + " • " + tiers; }

    public static void write(ItemStack item, ConfigurationSection def) {
        var points = def.getConfigurationSection("elements.points");
        var infusion = def.getConfigurationSection("infusion");
        String profile = def.getString("elements.profile");
        if (points == null && infusion == null && profile == null) return;
        item.editMeta(meta -> {
            var data = meta.getPersistentDataContainer();
            if (points != null) for (String key : points.getKeys(false)) {
                data.set(ItemStatHelper.key("resonance_" + key.toLowerCase(Locale.ROOT)),PersistentDataType.DOUBLE,points.getDouble(key));
            }
            if (infusion != null) data.set(ItemStatHelper.key("element_infusion"),PersistentDataType.STRING,Infusion.read(infusion).encode());
            if (profile != null) data.set(ItemStatHelper.key("element_profile"),PersistentDataType.STRING,profile);
        });
    }
    public void add(PersistentDataContainer data) {
        String id = data.get(ItemStatHelper.key("element_profile"),PersistentDataType.STRING);
        if (id != null) profiles.add(id);
        String raw = data.get(ItemStatHelper.key("element_infusion"),PersistentDataType.STRING);
        if (raw != null) try { infusions.add(Infusion.decode(raw)); }
        catch (IllegalArgumentException ex) { Main.getInstance().getLogger().warning("Invalid element_infusion on equipment"); }
        for (var key : data.getKeys()) {
            String name = key.getKey();
            if (!key.getNamespace().equals(ItemStatHelper.key("element_profile").getNamespace())) continue;
            if (!name.startsWith("resonance_") || !data.has(key,PersistentDataType.DOUBLE)) continue;
            String element = name.substring("resonance_".length()).toUpperCase(Locale.ROOT);
            points.merge(element,data.get(key,PersistentDataType.DOUBLE),Double::sum);
        }
    }
    public void gem(ConfigurationSection gem) {
        if (gem == null) return;
        var infusion = gem.getConfigurationSection("apply.infusion");
        if (infusion != null) try { infusions.add(Infusion.read(infusion)); }
        catch (IllegalArgumentException ex) { Main.getInstance().getLogger().warning(infusion.getCurrentPath()+": "+ex.getMessage()); }
        var bonus = gem.getConfigurationSection("apply.points");
        if (bonus != null) for (String id : bonus.getKeys(false)) points.merge(id,bonus.getDouble(id),Double::sum);
    }
}
