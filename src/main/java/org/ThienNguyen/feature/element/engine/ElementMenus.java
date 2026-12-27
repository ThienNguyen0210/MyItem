package org.ThienNguyen.feature.element.engine;

import org.ThienNguyen.core.compat.PaperNames;
import java.util.*;
import org.ThienNguyen.Main;
import org.ThienNguyen.feature.combat.PlayerCombatCache;
import org.ThienNguyen.core.config.PluginConfigs.Key;
import org.ThienNguyen.ui.MenuView;
import org.ThienNguyen.ui.PageMenu;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/** Read-only views, populated from the same catalog as combat. */
public final class ElementMenus {
    private final Main plugin;
    private final ElementCatalog catalog;
    private final Player viewer;
    private final Map<String,ConfigurationSection> views;
    ElementMenus(Main plugin,Player viewer) {
        this.plugin=plugin;
        this.viewer=viewer;
        catalog=plugin.elements().catalog();
        views=catalog==null?Map.of():catalog.views;
    }
    public static Map<String,ConfigurationSection> layouts(ConfigurationSection source) {
        Map<String,ConfigurationSection> result=new HashMap<>();
        for (String key : List.of("overview","codex","reactions")) {
            var cfg=new YamlConfiguration();
            for (String section : List.of("layout",key)) {
                var data=source.getConfigurationSection(section);
                if (data==null) throw new IllegalArgumentException(section);
                for (String field:data.getKeys(true)) if (!data.isConfigurationSection(field)) cfg.set(field,data.get(field));
            }
            try { PageMenu.slots(cfg); }
            catch (IllegalArgumentException invalid) { throw new IllegalArgumentException(key+"."+invalid.getMessage()); }
            result.put(key,cfg);
        }
        return result;
    }
    private static String number(double value) {
        return java.math.BigDecimal.valueOf(Math.round(value*100.0)/100.0).stripTrailingZeros().toPlainString();
    }
    private static List<String> lines(ConfigurationSection cfg,String path,Map<String,String> fields) {
        List<String> out=new ArrayList<>();
        for (String line : cfg.getStringList(path)) {
            for (var field:fields.entrySet()) line=line.replace("{"+field.getKey()+"}",field.getValue());
            out.add(MenuView.color(line));
        }
        return out;
    }
    private ItemStack summary(String id) {
        ItemStack stack=MenuView.icon(views.get("overview"),id,Material.BOOK,id);
        List<String> lore=new ArrayList<>();
        var snapshot=plugin.elements().snapshot(viewer);
        if (id.equals("stats")) {
            for (String stat:ElementStats.KEYS) {
                String name=plugin.config(Key.ELEMENT_STATS).getString(stat+".name",stat);
                lore.add("§7"+name+": §b"+number(PlayerCombatCache.getEffectiveByStatName(viewer.getUniqueId(),stat)));
            }
        } else if (id.equals("resonance")) {
            for (var tier:catalog.resonances) {
                lore.add((snapshot.activeTiers().contains(tier.id())?"§a✔ ":"§8○ ")+tier.id());
                tier.requirements().forEach((element,amount)->lore.add("§7  "+element+": "+number(snapshot.resonancePoints().getOrDefault(element,0.0))+"/"+number(amount)));
            }
        } else if (id.equals("state")) {
            lore.add("§7Aura: §b"+snapshot.auras());
            lore.add("§7Trạng thái (tick): §b"+snapshot.statuses());
            lore.add("§7Tích lũy: §b"+snapshot.buildup());
            lore.add("§7Khiên: §b"+snapshot.shield()+" "+number(snapshot.shieldHp()));
        }
        if (!lore.isEmpty()) stack.editMeta(meta -> meta.setLore(lore));
        return stack;
    }
    private ItemStack element(String id,boolean codex) {
        var type=catalog.types.get(id);
        if (type==null) return summary(id);
        String canonical=catalog.rules.canonical(id);
        var stats=PlayerCombatCache.getStats(viewer.getUniqueId());
        var affinity=catalog.rules.affinities.get(canonical);
        var cfg=views.get(codex?"codex":"overview");
        var elements=plugin.getElementConfig();
        ItemStack stack=MenuView.icon(elements,id+".icon",Material.NETHER_STAR,elements.getString(id+".display-name",id));
        var fields=new HashMap<String,String>();
        fields.put("id",id);
        fields.put("attack",String.valueOf(stats.weaponElementLevels.getOrDefault(id,0)));
        fields.put("defense",String.valueOf(stats.elementDefenses.getOrDefault(id,0)));
        fields.put("points",number(stats.gear.points.getOrDefault(canonical,0.0)));
        fields.put("bonus",number(stats.gear.damage.getOrDefault(canonical,0.0)));
        int defenseLevels = stats.elementDefenses.entrySet().stream()
                .filter(entry -> catalog.rules.canonical(entry.getKey()).equals(canonical))
                .mapToInt(Map.Entry::getValue).sum();
        fields.put("resistance",number(stats.gear.defense.resistance.getOrDefault(canonical,0.0)
                +defenseLevels*type.defense()));
        fields.put("base",number(type.base())); fields.put("per",number(type.per()));
        fields.put("status",affinity==null?"-":Objects.toString(affinity.status(),"-"));
        fields.put("full",affinity==null?"-":Objects.toString(affinity.full(),"-"));
        fields.put("threshold",affinity==null || affinity.full()==null?"-":number(affinity.threshold()));
        stack.editMeta(meta->meta.setLore(lines(cfg,"element-lore",fields)));
        return stack;
    }
    void open(boolean codex,int page) {
        if (catalog==null) { viewer.sendMessage("§cMyItem: /mi validate"); return; }
        var cfg=views.get(codex?"codex":"overview");
        var entries=new ArrayList<String>();
        if (!codex) entries.addAll(List.of("codex","stats","resonance","state"));
        entries.addAll(new TreeSet<>(catalog.ids));
        PageMenu.readOnly(viewer,cfg,"",page,entries,id->element(id,codex),id->{
            if (id.equals("codex")) open(true,0);
            else if (catalog.ids.contains(id)) reactions(id,0,()->open(codex,page));
            else open(codex,page);
        },next->open(codex,next),codex?()->open(false,0):null);
    }
    private void reactions(String element,int page,Runnable back) {
        var cfg=views.get("reactions");
        String name=catalog.rules.canonical(element);
        var list=catalog.rules.reactions.stream().filter(r->r.trigger().equals(name)||r.aura().equals(name)).toList();
        if (list.isEmpty()) { viewer.sendMessage(MenuView.color(cfg.getString("empty","-"))); return; }
        PageMenu.readOnly(viewer,cfg,element,page,list,r->{
            var fields=new HashMap<String,String>();
            fields.put("aura",r.aura()); fields.put("trigger",r.trigger()); fields.put("arrow",r.both()?"⇄":"→");
            fields.put("chance",number(r.chance())); fields.put("cooldown",String.valueOf(Math.max(catalog.rules.cooldown,r.cooldown())));
            fields.put("bonus",number(100*r.bonus())); fields.put("physical",number(100*r.physical()));
            fields.put("status",Objects.toString(r.status(),"-")); fields.put("clear",r.clear().toString());
            fields.put("spread",Objects.toString(r.spread(),"-")); fields.put("splash",number(100*r.splash()));
            fields.put("radius",number(r.radius())); fields.put("targets",String.valueOf(r.targets()));
            fields.put("zone",String.valueOf(r.zone())); fields.put("drain",number(r.drain()*100));
            Material mat=PaperNames.matchMaterial(cfg.getString("material","ENCHANTED_BOOK"));
            var stack=new ItemStack(mat!=null && mat.isItem() && !mat.isAir()?mat:Material.BOOK);
            stack.editMeta(meta->{meta.setDisplayName(MenuView.color(r.name()));meta.setLore(lines(cfg,"lore",fields));});
            return MenuView.customize(cfg,"entries."+r.id(),stack);
        },r->back.run(),next->reactions(element,next,back),back);
    }
}
