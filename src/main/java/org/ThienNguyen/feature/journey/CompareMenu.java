package org.ThienNguyen.feature.journey;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;
import java.util.function.Consumer;
import java.util.regex.Pattern;
import org.ThienNguyen.Main;
import org.ThienNguyen.core.config.PluginConfigs.Key;
import org.ThienNguyen.feature.lore.StatsLore;
import org.ThienNguyen.feature.roll.RollRules;
import org.ThienNguyen.ui.MenuView;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/** Read-only comparison. A new selection goes back through the command's eligibility checks. */
public final class CompareMenu {
    private static final List<String> CONTROLS = List.of("old","new","summary","buttons.previous",
            "buttons.next","buttons.auto","buttons.offhand","buttons.filter","buttons.close");
    private static final Pattern TOKEN = Pattern.compile("\\{([a-z]+)\\}");
    private final ConfigurationSection cfg;
    private final Player player;
    private final ItemStack old, candidate;
    private final String source;
    private final List<Change> changes;
    private final Consumer<String> select;

    public static void validate(ConfigurationSection cfg) {
        int rows = cfg.getInt("rows");
        if (!cfg.isInt("rows") || rows < 1 || rows > 6) throw new IllegalArgumentException("compare.yml: rows 1–6");
        Set<Integer> used = new HashSet<>();
        for (String path : CONTROLS) checkSlot(cfg.get(path+".slot"),rows,used,path);
        for (String path : List.of("stats.slots","hotbar.slots")) {
            var slots = cfg.getList(path);
            if (slots == null || (path.startsWith("stats") ? slots.isEmpty() : !slots.isEmpty() && slots.size()!=9))
                throw new IllegalArgumentException("compare.yml: " + path + " cần danh sách ô hợp lệ");
            for (Object slot : slots) checkSlot(slot,rows,used,path);
        }
        if (cfg.contains("stats.changes-only") && !cfg.isBoolean("stats.changes-only"))
            throw new IllegalArgumentException("compare.yml: stats.changes-only phải là true/false");
    }
    private static void checkSlot(Object raw,int rows,Set<Integer> used,String path) {
        if (!(raw instanceof Integer slot) || slot < 0 || slot >= rows*9 || !used.add(slot))
            throw new IllegalArgumentException("compare.yml: " + path + " trùng hoặc sai ô: " + raw);
    }
    record Change(String id,BigDecimal before,BigDecimal after) {
        String state() { return after.compareTo(before)>0 ? "up" : after.compareTo(before)<0 ? "down" : "same"; }
        String delta() { return (after.compareTo(before)>0 ? "+" : "") + number(after.subtract(before)); }
    }
    private static String number(BigDecimal n) { return n.stripTrailingZeros().toPlainString(); }
    private static BigDecimal value(Map<String,Double> values,String id) {
        BigDecimal n = BigDecimal.valueOf(values.getOrDefault(id,0d));
        if (id.equals("knockback_resistance")) n = n.movePointRight(2);
        return n.setScale(4,RoundingMode.HALF_UP);
    }
    static List<Change> differences(Map<String,Double> before,Map<String,Double> after) {
        Set<String> ids = new LinkedHashSet<>(before.keySet());
        ids.addAll(after.keySet());
        return ids.stream().map(id -> new Change(id,value(before,id),value(after,id))).toList();
    }
    static String expand(String template,Map<String,String> fields) {
        return TOKEN.matcher(template).replaceAll(m -> java.util.regex.Matcher.quoteReplacement(
                fields.getOrDefault(m.group(1),m.group())));
    }
    CompareMenu(Player player,ItemStack old,ItemStack candidate,String arg,List<Change> changes,Consumer<String> select) {
        this.cfg = Main.getInstance().config(Key.COMPARE_MENU);
        validate(cfg);
        this.player = player;
        this.old = old == null ? null : old.clone();
        this.candidate = candidate;
        this.changes = changes;
        this.select = select;
        source = arg==null ? cfg.getString("text.auto","Tự động") : arg.equalsIgnoreCase("offhand")
                ? cfg.getString("text.offhand","Tay phụ") : cfg.getString("text.hotbar","Ô {slot}").replace("{slot}",arg);
    }
    private static String label(ItemStack item) {
        return item.hasItemMeta() && item.getItemMeta().hasDisplayName() ? item.getItemMeta().getDisplayName() : item.getType().name();
    }
    private ItemStack icon(String path,ItemStack original,Material fallback,Map<String,String> values) {
        ItemStack icon = original==null ? MenuView.icon(cfg,path,fallback," ") : MenuView.customize(cfg,path,original);
        var fields = new HashMap<>(values);
        if (original!=null) fields.put("item",label(original));
        icon.editMeta(meta -> {
            if (cfg.isString(path+".name")) meta.setDisplayName(expand(MenuView.color(cfg.getString(path+".name")),fields));
            if (!cfg.isList(path+".lore")) return;
            List<String> lore = new ArrayList<>();
            for (String line : cfg.getStringList(path+".lore")) {
                if (line.equals("{lore}")) {
                    if (original!=null && original.hasItemMeta() && original.getItemMeta().hasLore()) lore.addAll(original.getItemMeta().getLore());
                } else if (!line.equals("{notice}") || !fields.getOrDefault("notice","").isEmpty()) {
                    lore.add(expand(MenuView.color(line),fields));
                }
            }
            meta.setLore(lore);
        });
        return icon;
    }
    private String text(String key,String fallback) { return MenuView.color(cfg.getString("text."+key,fallback)); }
    private void button(MenuView view,String id,Material fallback,Map<String,String> fields,Runnable action) {
        String path = "buttons."+id;
        view.bind(cfg.getInt(path+".slot"),icon(path,null,fallback,fields),event -> action.run());
    }
    void open() { show(0,cfg.getBoolean("stats.changes-only")); }
    private void show(int page,boolean changedOnly) {
        var slots = cfg.getIntegerList("stats.slots");
        var visible = changedOnly ? changes.stream().filter(c -> !c.state().equals("same")).toList() : changes;
        int pages = Math.max(1,(visible.size()+slots.size()-1)/slots.size());
        var fields = new HashMap<String,String>();
        fields.put("page",String.valueOf(page+1));
        fields.put("pages",String.valueOf(pages));
        fields.put("source",MenuView.color(source));
        fields.put("old",old==null ? "—" : label(old));
        fields.put("new",label(candidate));
        fields.put("filter",changedOnly ? text("changes","Chỉ thay đổi") : text("all","Tất cả"));
        fields.put("notice",old==null ? text("missing","Chọn món cũ") : changes.isEmpty() ? text("empty","Không có chỉ số")
                : visible.isEmpty() ? text("equal","Không có thay đổi") : "");
        for (String state : List.of("up","down","same"))
            fields.put(state,String.valueOf(changes.stream().filter(c -> c.state().equals(state)).count()));
        var view = new MenuView(player,cfg,expand(cfg.getString("title","So sánh"),fields),true);
        var inv = view.getInventory();
        inv.setItem(cfg.getInt("old.slot"),icon(old==null ? "missing" : "old",old,Material.ITEM_FRAME,fields));
        inv.setItem(cfg.getInt("new.slot"),icon("new",candidate,Material.PAPER,fields));
        inv.setItem(cfg.getInt("summary.slot"),icon("summary",null,Material.BOOK,fields));
        var formats = Main.getInstance().getStatsConfig();
        for (int i=0; i<slots.size() && page*slots.size()+i<visible.size(); i++) {
            Change c = visible.get(page*slots.size()+i);
            var row = new HashMap<>(fields);
            String key = RollRules.loreKey(c.id());
            String label = MenuView.color(cfg.getString("stats.labels."+key,key));
            String after = number(c.after());
            row.put("stat",formats.isString(key) ? StatsLore.getFormattedLoreFromConfig(formats,key,after,null) : label+": "+after);
            row.put("id",key);
            row.put("label",label);
            row.put("before",number(c.before()));
            row.put("after",after);
            row.put("delta",c.delta());
            inv.setItem(slots.get(i),icon("stats."+c.state(),null,Material.PAPER,row));
        }
        if (page>0) button(view,"previous",Material.ARROW,fields,() -> show(page-1,changedOnly));
        if (page+1<pages) button(view,"next",Material.ARROW,fields,() -> show(page+1,changedOnly));
        button(view,"filter",Material.HOPPER,fields,() -> show(0,!changedOnly));
        button(view,"close",Material.BARRIER,fields,player::closeInventory);
        button(view,"auto",Material.IRON_CHESTPLATE,fields,() -> select.accept(null));
        button(view,"offhand",Material.SHIELD,fields,() -> select.accept("offhand"));
        var quick = cfg.getIntegerList("hotbar.slots");
        for (int i=0;i<quick.size();i++) {
            ItemStack item = player.getInventory().getItem(i);
            if (i==player.getInventory().getHeldItemSlot() || item==null || item.getType().isAir()) continue;
            String position = String.valueOf(i+1);
            fields.put("slot",position);
            view.bind(quick.get(i),icon("hotbar",item,Material.PAPER,fields),event -> select.accept(position));
        }
        view.show();
    }
}
