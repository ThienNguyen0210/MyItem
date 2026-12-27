package org.ThienNguyen.feature.journey;

import java.util.*;
import java.util.function.Consumer;
import org.ThienNguyen.Main;
import org.ThienNguyen.core.config.PluginConfigs.Key;
import org.ThienNguyen.ui.MenuView;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.MemoryConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/** A recipe icon is presentation only. Only the transaction handler can create an output. */
public final class CraftMenu {
    private final Main plugin;
    private final Player player;
    private final JourneyRules rules;
    private final ConfigurationSection cfg;
    private final List<String> ids;
    private final List<Integer> slots;
    private final Consumer<String> commit;

    CraftMenu(Main plugin,Player player,JourneyRules rules,Consumer<String> commit) {
        this.plugin=plugin;
        this.player=player;
        this.rules=rules;
        this.commit=commit;
        cfg=plugin.config(Key.CRAFT_MENU);
        validate(cfg);
        ids=order(cfg,rules.recipes.keySet());
        slots=cfg.getIntegerList("book.slots");
    }

    static List<String> order(ConfigurationSection cfg,Set<String> recipes) {
        var ordered=new LinkedHashSet<String>();
        var entries=cfg.getConfigurationSection("entries");
        if (entries!=null) for (String id : entries.getKeys(false)) if (recipes.contains(id)) ordered.add(id);
        ordered.addAll(recipes);
        return List.copyOf(ordered);
    }
    public static void validate(ConfigurationSection cfg) {
        for (String screen : List.of("book","confirm")) {
            var section=cfg.getConfigurationSection(screen);
            if (section==null || !section.isInt("rows") || section.getInt("rows")<1 || section.getInt("rows")>6)
                throw bad(screen+".rows: 1–6");
            int size=section.getInt("rows")*9;
            Set<Integer> used=new HashSet<>();
            boolean book=screen.equals("book");
            if (book) checkList(section,"slots",used,size);
            for (String id : book ? List.of("previous","next","close") : List.of("result","accept","cancel","back"))
                check(section.get(id+".slot"),used,size,screen+"."+id+".slot");
            var decor=section.getConfigurationSection("decorations");
            if (decor!=null) for (String id : decor.getKeys(false)) checkList(decor,id+".slots",used,size);
        }
        for (String key : cfg.getKeys(true)) {
            if (key.endsWith(".lore") && !cfg.isList(key)) throw bad(key+": cần danh sách");
            if (key.endsWith(".custom-model-data") && !cfg.isInt(key)) throw bad(key+": cần số nguyên");
        }
    }
    private static IllegalArgumentException bad(String message) {
        return new IllegalArgumentException("config/menus/craft.yml: "+message);
    }
    private static void checkList(ConfigurationSection section,String path,Set<Integer> used,int size) {
        var raw=section.getList(path);
        String key=section.getCurrentPath()+"."+path;
        if (raw==null || raw.isEmpty()) throw bad(key+": cần danh sách ô");
        for (Object value : raw) check(value,used,size,key);
    }
    private static void check(Object raw,Set<Integer> used,int size,String path) {
        if (!(raw instanceof Integer n) || n<0 || n>=size || !used.add(n)) throw bad(path+": ô sai hoặc trùng "+raw);
    }

    record Details(Map<String,String> fields,List<String> ingredients) {}
    static Details details(ConfigurationSection cfg,String id,JourneyRules.Recipe recipe,
                           Map<String,Integer> inventory,Map<String,String> page) {
        var fields=new HashMap<>(page);
        fields.put("name",recipe.name());
        fields.put("id",id);
        fields.put("output",recipe.output());
        List<String> lines=new ArrayList<>();
        boolean ready=true;
        for (var entry : recipe.cost().entrySet()) {
            String key=entry.getKey();
            int have=inventory.getOrDefault(key,0), need=entry.getValue();
            ready &= have>=need;
            var row=new HashMap<>(fields);
            row.put("key",key);
            row.put("ingredient",cfg.getString("ingredients.names."+key,key));
            row.put("have",String.valueOf(have));
            row.put("need",String.valueOf(need));
            row.put("missing",String.valueOf(Math.max(0,need-have)));
            String format=cfg.getString(have>=need ? "ingredients.enough" : "ingredients.short","{ingredient}: {have}/{need}");
            lines.add(CompareMenu.expand(format,row));
        }
        fields.put("status",cfg.getString(ready ? "ingredients.ready" : "ingredients.missing", ""));
        return new Details(fields,lines);
    }
    static ConfigurationSection style(ConfigurationSection cfg,Details details,String... paths) {
        var display=new MemoryConfiguration();
        for (String path : paths) {
            for (String field : List.of("material","custom-model-data","name","lore")) {
                String key=path+"."+field;
                if (cfg.contains(key)) display.set("icon."+field,cfg.get(key));
            }
        }
        display.set("icon.name",CompareMenu.expand(display.getString("icon.name"," "),details.fields()));
        var lore=new ArrayList<String>();
        for (String line : display.getStringList("icon.lore")) {
            if (line.equals("{ingredients}")) lore.addAll(details.ingredients());
            else lore.add(CompareMenu.expand(line,details.fields()));
        }
        display.set("icon.lore",lore);
        return display;
    }
    private ItemStack icon(Details details,String... paths) {
        return MenuView.icon(style(cfg,details,paths),"icon",Material.WRITABLE_BOOK," ");
    }
    private MenuView screen(String path,Details details) {
        var section=cfg.getConfigurationSection(path);
        var view=new MenuView(player,section,CompareMenu.expand(section.getString("title","Chế tạo"),details.fields()),true);
        var decor=section.getConfigurationSection("decorations");
        if (decor!=null) for (String id : decor.getKeys(false)) {
            var icon=icon(details,path+".decorations."+id);
            for (int slot : decor.getIntegerList(id+".slots")) view.getInventory().setItem(slot,icon);
        }
        return view;
    }
    private boolean valid() {
        return player.isOnline() && cfg==plugin.config(Key.CRAFT_MENU) && rules==plugin.journey() && rules.enabled
                && (player.hasPermission("myitem.admin") || player.hasPermission("myitem.craft"));
    }
    private void bind(MenuView view,String path,ItemStack icon,Runnable action) {
        view.bind(cfg.getInt(path+".slot"),icon,event -> {
            if (valid()) action.run();
            else player.closeInventory();
        });
    }
    void open(String id) {
        if (id!=null && !rules.recipes.containsKey(id)) throw new IllegalArgumentException("Xem công thức: /mi craft");
        show(id==null ? 0 : ids.indexOf(id)/slots.size(),id);
    }
    private void show(int page,String selected) {
        if (!valid()) { player.closeInventory(); return; }
        var have=JourneyCommands.materialCounts(player);
        int pages=(ids.size()+slots.size()-1)/slots.size();
        long ready=rules.recipes.values().stream().filter(r -> r.cost().entrySet().stream()
                .allMatch(e -> have.getOrDefault(e.getKey(),0)>=e.getValue())).count();
        var fields=Map.of("page",String.valueOf(page+1),"pages",String.valueOf(pages),
                "count",String.valueOf(ids.size()),"ready",String.valueOf(ready));
        if (selected==null) {
            var info=new Details(fields,List.of());
            var view=screen("book",info);
            for (int i=0; i<slots.size() && page*slots.size()+i<ids.size(); i++) {
                String id=ids.get(page*slots.size()+i);
                var recipe=details(cfg,id,rules.recipes.get(id),have,fields);
                view.bind(slots.get(i),icon(recipe,"recipe","entries."+id),event -> show(page,id));
            }
            if (page>0) bind(view,"book.previous",icon(info,"book.previous"),() -> show(page-1,null));
            if (page+1<pages) bind(view,"book.next",icon(info,"book.next"),() -> show(page+1,null));
            bind(view,"book.close",icon(info,"book.close"),player::closeInventory);
            view.show();
            return;
        }
        var info=details(cfg,selected,rules.recipes.get(selected),have,fields);
        var view=screen("confirm",info);
        String path="entries."+selected;
        view.getInventory().setItem(cfg.getInt("confirm.result.slot"),icon(info,"recipe",path,"confirm.result",path+".result"));
        bind(view,"confirm.back",icon(info,"confirm.back"),() -> show(page,null));
        bind(view,"confirm.cancel",icon(info,"confirm.cancel"),player::closeInventory);
        bind(view,"confirm.accept",icon(info,"confirm.accept"),() -> {
            var inv=player.getInventory();
            var held=inv.getItemInMainHand().clone();
            int slot=inv.getHeldItemSlot();
            player.closeInventory();
            if (valid() && inv.getHeldItemSlot()==slot && held.equals(inv.getItemInMainHand())) commit.accept(selected);
        });
        view.show();
    }
}
