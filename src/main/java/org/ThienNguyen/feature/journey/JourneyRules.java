package org.ThienNguyen.feature.journey;

import java.util.*;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.inventory.EquipmentSlot;
import org.ThienNguyen.feature.tier.TierRules;

/** Recipes consume named templates, never display names or bare vanilla materials. */
public final class JourneyRules {
    public record Recipe(String name,String output,int level,Map<String,Integer> cost) {}
    public record Gate(int pieces,String tier) {}
    public final Map<String,Recipe> recipes = new LinkedHashMap<>(), upgrades = new LinkedHashMap<>();
    public final Map<String,Gate> gates = new LinkedHashMap<>();
    public final Map<EquipmentSlot,String> pieces = new EnumMap<>(EquipmentSlot.class);
    public static boolean supply(String ref) {
        return ref.startsWith("upgrade/") || ref.startsWith("drill/") || ref.startsWith("gem/");
    }
    public final Set<String> materials = new LinkedHashSet<>();
    public final List<String> order;
    public final boolean enabled;
    public final String set, scrap;
    private final List<String> storage;
    private final int base, increment;

    public JourneyRules(ConfigurationSection c,TierRules tiers) {
        if (!c.isBoolean("enabled")) throw bad("enabled");
        enabled = c.getBoolean("enabled");
        order = List.copyOf(c.getStringList("order"));
        set = c.getString("set", "");
        scrap = c.getString("salvage.material", "");
        storage = c.getStringList("salvage.storage-types");
        base = c.getInt("salvage.base",2);
        increment = c.getInt("salvage.per-tier",1);
        if (!enabled) return;
        if (!c.isInt("salvage.base") || !c.isInt("salvage.per-tier")) throw bad("salvage.base / per-tier");
        if (set.isBlank() || base<1 || increment<0 || order.size()<2 || order.size()>32 || new HashSet<>(order).size()!=order.size()
                || (long) base+(long)increment*(order.size()-1)>64) throw bad("order / salvage");
        materials.add(ref(scrap));
        for (String id : order) tiers.require(id);
        var slots = section(c,"pieces");
        for (String key : slots.getKeys(false)) {
            EquipmentSlot slot = switch(key) {
                case "mainhand" -> EquipmentSlot.HAND;
                case "offhand" -> EquipmentSlot.OFF_HAND;
                case "head" -> EquipmentSlot.HEAD;
                case "chest" -> EquipmentSlot.CHEST;
                case "legs" -> EquipmentSlot.LEGS;
                case "feet" -> EquipmentSlot.FEET;
                default -> throw bad(key);
            };
            String id = ref(slots.getString(key,""));
            if (pieces.containsValue(id)) throw bad("trùng mảnh: "+id);
            pieces.put(slot,id);
        }
        if (pieces.isEmpty()) throw bad("pieces");
        var book = section(c,"recipes");
        for (String id : book.getKeys(false)) {
            if (!id.matches("[a-z0-9_-]{1,48}")) throw bad("recipes."+id);
            var row = section(book,id);
            String out = ref(row.getString("output",""));
            if (!pieces.containsValue(out) && !supply(out)) throw bad("recipes."+id+".output");
            recipes.put(id,new Recipe(row.getString("name",id),out,0,cost(row)));
        }
        if (recipes.isEmpty() || recipes.size()>45) throw bad("recipes: 1–45");
        for (String id : order.subList(1,order.size())) {
            var step = section(c,"ascend."+id);
            if (!step.isInt("level") || step.getInt("level")<0) throw bad("ascend."+id+".level");
            if (step.getInt("level")>tiers.require(order.get(order.indexOf(id)-1)).policy().limit())
                throw bad("ascend."+id+".level vượt trần bậc trước");
            upgrades.put(id,new Recipe(id,id,step.getInt("level"),cost(step)));
        }
        for (var recipe : recipes.values()) {
            if (pieces.containsValue(recipe.output) && recipe.cost.size()==1 && recipe.cost.getOrDefault(scrap,Integer.MAX_VALUE)<=base)
                throw bad("Giá chế tạo phải lớn hơn số mảnh phân rã cơ bản: "+recipe.name);
        }
        if (!Collections.disjoint(materials,pieces.values())) throw bad("nguyên liệu không được trùng trang bị");
        var requirements = c.getConfigurationSection("requirements");
        if (requirements != null) for (String hunt : requirements.getKeys(false)) {
            var rule = section(requirements,hunt);
            int n = rule.getInt("pieces",-1);
            String id = rule.getString("tier","");
            if (!c.isConfigurationSection("hunts."+hunt) || !order.contains(id) || n<1 || n>pieces.size()) throw bad("requirements."+hunt);
            gates.put(hunt,new Gate(n,id));
        }
    }
    public static void validateMenu(ConfigurationSection c) {
        int size = c.getInt("rows")*9;
        if (size<9 || size>54) throw bad("forge.rows");
        var used = new HashSet<Integer>();
        var buttons = section(c,"buttons");
        for (String id : buttons.getKeys(false)) {
            int slot=buttons.getInt(id+".slot",-1);
            if (slot<0 || slot>=size || !used.add(slot)) throw bad("forge.buttons."+id);
        }
        var cfg=section(c,"transaction");
        org.ThienNguyen.ui.ItemConfirmMenu.validate(cfg);
        if (!cfg.getStringList("info.lore").contains("{details}")) throw bad("transaction.info.lore: {details}");
    }
    private static IllegalArgumentException bad(String key) { return new IllegalArgumentException("journey.yml: "+key); }
    private static ConfigurationSection section(ConfigurationSection c,String key) {
        var out = c.getConfigurationSection(key);
        if (out==null) throw bad(key);
        return out;
    }
    private static String ref(String id) {
        if (!id.matches("[A-Za-z0-9_-]+/[A-Za-z0-9_-]+")) throw bad("template: "+id);
        return id;
    }
    private Map<String,Integer> cost(ConfigurationSection row) {
        var input = section(row,"ingredients");
        Map<String,Integer> result = new LinkedHashMap<>();
        for (String id : input.getKeys(false)) {
            int amount = input.getInt(id);
            if (!input.isInt(id) || amount<1 || amount>2304) throw bad("ingredients."+id);
            materials.add(ref(id));
            result.put(id,amount);
        }
        if (result.isEmpty()) throw bad("ingredients");
        return Collections.unmodifiableMap(result);
    }
    public boolean eligible(String template,String origin) {
        int slash = origin.indexOf('/');
        return enabled && (pieces.containsValue(template) || (slash>0 && storage.stream().anyMatch(origin.substring(0,slash)::equalsIgnoreCase)));
    }
    public int yieldFor(String tier) { return base+Math.max(0,order.indexOf(tier))*increment; }
    public Recipe next(String tier) {
        int i = order.indexOf(tier);
        return i<0 || i+1==order.size() ? null : upgrades.get(order.get(i+1));
    }
    public boolean complete(Map<EquipmentSlot,String> equipped) {
        return enabled && equipped.keySet().containsAll(pieces.keySet()) && !pieces.isEmpty();
    }
    public int count(Collection<String> equipped,Gate gate) {
        int required = order.indexOf(gate.tier());
        int count = 0;
        for (String id : equipped) if (order.indexOf(id)>=required) count++;
        return count;
    }
    public void references(Map<String,? extends ConfigurationSection> files) {
        if (!enabled) return;
        if (!files.containsKey("config/items/sets.yml") || !section(files.get("config/items/sets.yml"),set).contains("bonuses")) throw bad("set");
        for (var recipe : recipes.values()) {
            if (!supply(recipe.output)) continue;
            String[] pair=recipe.output.split("/");
            String file=switch(pair[0]) {
                case "upgrade" -> "config/upgrades/gems.yml";
                case "gem" -> "config/gems/gems.yml";
                default -> "config/gems/socket-types.yml";
            };
            var cfg = files.get(file);
            if (cfg == null) throw bad(file);
            boolean valid = pair[0].equals("drill") ? cfg.getKeys(false).stream().anyMatch(id -> cfg.isConfigurationSection(id+".drills."+pair[1]))
                    : cfg.isConfigurationSection(pair[1]);
            if (!valid) throw bad(recipe.output);
        }
        var refs = new HashSet<>(materials);
        refs.addAll(pieces.values());
        for (String id : refs) {
            var pair = id.split("/");
            var file = files.get("templates/"+pair[0]+".yml");
            if (file==null || !file.isConfigurationSection(pair[1])) throw bad("thiếu mẫu "+id);
            if (pieces.containsValue(id)) {
                if (!set.equals(file.getString(pair[1]+".set"))) throw bad(id+".set");
                if (!order.getFirst().equals(file.getString(pair[1]+".tier"))) throw bad(id+".tier: cần "+order.getFirst());
            }
        }
    }
}
