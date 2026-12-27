package org.ThienNguyen.feature.journey;

import java.util.*;
import org.ThienNguyen.Main;
import org.ThienNguyen.core.config.PluginConfigs.Key;
import org.ThienNguyen.feature.combat.CombatCacheListener;
import org.ThienNguyen.feature.element.ElementCore;
import org.ThienNguyen.feature.gem.GemLogic;
import org.ThienNguyen.feature.history.ItemHistory;
import org.ThienNguyen.feature.gem.GemCommands;
import org.ThienNguyen.feature.gem.GemType;
import org.ThienNguyen.feature.lore.TiersLore;
import org.ThienNguyen.feature.roll.RollLore;
import org.ThienNguyen.feature.roll.RollRules;
import org.ThienNguyen.feature.stats.ItemStatHelper;
import org.ThienNguyen.feature.template.Templates;
import org.ThienNguyen.integration.MMOCORE;
import org.ThienNguyen.ui.MenuView;
import org.bukkit.Material;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

public final class JourneyCommands {
    public static final List<String> VERBS = List.of("forge","compare","salvage","craft","ascend","hunt");
    private final Main plugin;
    public JourneyCommands(Main plugin) { this.plugin = plugin; }
    private static boolean allowed(Player p,String verb) {
        return p.hasPermission("myitem.admin") || p.hasPermission("myitem."+verb);
    }
    private static boolean empty(ItemStack item) { return item==null || item.getType().isAir(); }
    private static String text(PersistentDataContainer data,String key) {
        return data.getOrDefault(ItemStatHelper.key(key),PersistentDataType.STRING,"");
    }
    private static String label(ItemStack stack) {
        return stack.hasItemMeta() && stack.getItemMeta().hasDisplayName() ? stack.getItemMeta().getDisplayName() : stack.getType().name();
    }
    private static boolean hidden(ItemStack item) {
        if (!item.hasItemMeta()) return false;
        var meta = item.getItemMeta();
        return RollLore.hidden(meta);
    }
    private static boolean usable(Player p,ItemStack item) {
        return !empty(item) && item.hasItemMeta() && ItemStatHelper.isOwner(p,item.getItemMeta().getPersistentDataContainer()) && MMOCORE.canUse(p,item);
    }
    private static ItemStack held(Player p) {
        var held = p.getInventory().getItemInMainHand();
        if (empty(held) || held.getAmount()!=1 || !held.hasItemMeta()) throw new IllegalArgumentException("Cầm đúng một trang bị ở tay chính.");
        if (!usable(p,held)) throw new IllegalArgumentException("Bạn không đủ điều kiện dùng trang bị này.");
        if (hidden(held)) throw new IllegalArgumentException("Hãy giám định trước: /mi roll");
        return held.clone();
    }
    public static Map<EquipmentSlot,String> equipped(Player p,JourneyRules rules) {
        var result = new EnumMap<EquipmentSlot,String>(EquipmentSlot.class);
        rules.pieces.forEach((slot,id) -> {
            var item = p.getInventory().getItem(slot);
            if (!usable(p,item) || !RollLore.identified(item.getItemMeta())) return;
            var data = item.getItemMeta().getPersistentDataContainer();
            if (id.equals(text(data,"template_id")) && rules.set.equals(text(data,"item_set"))) {
                var tier = TiersLore.current(item);
                if (tier!=null) result.put(slot,tier.id());
            }
        });
        return result;
    }
    public static boolean qualifies(Player player,String hunt) {
        var rules = Main.getInstance().journey();
        if (player==null || !rules.enabled || !allowed(player,"hunt")) return false;
        var gate = rules.gates.get(hunt);
        return gate == null || rules.count(equipped(player,rules).values(),gate)>=gate.pieces();
    }
    private void guide(Player player,JourneyRules rules) {
        var worn = equipped(player,rules);
        player.sendMessage("§6Lò Rồng • Bộ " + rules.set + " §f" + worn.size()+"/"+rules.pieces.size());
        if (rules.complete(worn)) player.sendMessage("§a✓ Hoàn thiện bộ trang bị! Đối chiếu phẩm chất với mốc thưởng boss bên dưới.");
        rules.pieces.forEach((slot,ref) -> player.sendMessage((worn.containsKey(slot) ? "§a✔ " : "§7○ ")
                + ref + " • " + worn.getOrDefault(slot,"chưa trang bị")));
        var hunts = plugin.config(Key.JOURNEY).getConfigurationSection("hunts");
        if (hunts==null) return;
        if (hunts.getKeys(false).stream().noneMatch(id -> plugin.dropRules().journeyHunt("journey_"+id))) {
            player.sendMessage("§7Máy chủ chưa bật bảng thưởng săn quái.");
            return;
        }
        for (String key : hunts.getKeys(false)) {
            if (!plugin.dropRules().journeyHunt("journey_"+key)) continue;
            var c = hunts.getConfigurationSection(key);
            if (c==null || !c.getBoolean("enabled",true)) continue;
            var targets = new ArrayList<>(c.getStringList("vanilla"));
            targets.addAll(c.getStringList("mythic"));
            var gate = rules.gates.get(key);
            String status = "";
            if (gate!=null) {
                int count = rules.count(worn.values(),gate);
                status = (count>=gate.pieces()?" §a":" §c")+count+"/"+gate.pieces()+" món ≥ "+gate.tier();
            }
            int pity = c.getInt("guarantee-on");
            if (pity>0) {
                int missed = player.getPersistentDataContainer().getOrDefault(ItemStatHelper.key("loot_miss_journey_"+key),PersistentDataType.INTEGER,0);
                status += " §7• Bảo hiểm: "+missed+"/"+pity;
            }
            String reward = c.getString("guide","");
            player.sendMessage("§e"+String.join(", ",targets)+" §f"+c.getDouble("chance",100)+"%"+status
                    +(reward.isBlank()?"":" §8→ §b"+MenuView.color(reward)));
        }
        player.sendMessage("§7Cầm di vật → /mi roll → /mi compare → /mi forge");
    }
    public void run(CommandSender sender,String[] args) {
        if (!(sender instanceof Player p)) { sender.sendMessage("Lệnh này dành cho người chơi."); return; }
        String verb = args[0].toLowerCase(Locale.ROOT);
        if (args.length>2 || (args.length==2 && !verb.equals("compare") && !verb.equals("craft"))) {
            p.sendMessage("§e/mi "+verb+(verb.equals("compare")?" [offhand|1–9]":verb.equals("craft")?" [id]":"")); return;
        }
        execute(p,verb,args.length==2?args[1].toLowerCase(Locale.ROOT):null,false);
    }
    private void execute(Player p,String verb,String arg,boolean confirmed) {
        var rules = plugin.journey();
        if (!allowed(p,verb) || !rules.enabled) { p.sendMessage("§cKhông thể dùng chức năng này."); return; }
        try {
            switch (verb) {
                case "forge" -> forge(p);
                case "hunt" -> guide(p,rules);
                case "compare" -> compare(p,held(p),arg);
                case "craft" -> {
                    if (confirmed) transact(p,rules,verb,arg,true);
                    else new CraftMenu(plugin,p,rules,id -> execute(p,"craft",id,true)).open(arg);
                }
                case "salvage", "ascend" -> transact(p,rules,verb,null,confirmed);
                default -> throw new IllegalArgumentException("/mi forge");
            }
        } catch (IllegalArgumentException | IllegalStateException bad) { p.sendMessage("§c"+bad.getMessage()); }
    }
    private void forge(Player player) {
        var cfg = plugin.config(Key.FORGE_MENU);
        var menu = new MenuView(player,cfg,cfg.getString("title","Lò Rồng"),false);
        for (String verb : List.of("hunt","roll","compare","salvage","craft","upgrade","socket","reforge","ascend")) {
            String path = "buttons."+verb;
            if (!allowed(player,verb) || !cfg.isConfigurationSection(path)) continue;
            menu.bind(cfg.getInt(path+".slot",-1),MenuView.icon(cfg,path,Material.BOOK,verb),e -> {
                player.closeInventory();
                player.performCommand("myitem:myitem "+verb);
            });
        }
        menu.show();
    }
    private static String materialId(Player p,ItemStack item) {
        if (empty(item) || !item.hasItemMeta()) return "";
        var data = item.getItemMeta().getPersistentDataContainer();
        if (!ItemStatHelper.isOwner(p,data) || data.has(ItemStatHelper.key("is_placeholder"))
                || data.has(ItemStatHelper.key("item_sockets")) || data.has(ItemStatHelper.key("upgrade_level"))
                || data.has(ItemStatHelper.key("item_expiry_time"))) return "";
        return text(data,"template_id");
    }
    static Map<String,Integer> materialCounts(Player p) {
        Map<String,Integer> have = new HashMap<>();
        for (var stack : p.getInventory().getStorageContents()) {
            String id = materialId(p,stack);
            if (!id.isEmpty()) have.merge(id,stack.getAmount(),Integer::sum);
        }
        return have;
    }
    private static List<String> costLines(Player p,Map<String,Integer> cost) {
        var have=materialCounts(p);
        var lines = new ArrayList<String>();
        cost.forEach((key,need) -> {
            int amount=have.getOrDefault(key,0);
            lines.add((amount>=need?"§a":"§c")+key+" • "+amount+"/"+need);
        });
        return lines;
    }
    private ItemStack produce(String ref) {
        String[] parts=ref.split("/",2);
        String id=parts[1];
        ItemStack item=switch(parts[0]) {
            case "upgrade" -> org.ThienNguyen.feature.upgrade.Upgrade.createGemFromConfig(Integer.parseInt(id));
            case "drill" -> {
                String drill=GemType.resolveDrillPath(id);
                yield drill==null ? null : GemCommands.createGemItem(id,drill,plugin.getGemTypeConfig(),"DRILL");
            }
            case "gem" -> plugin.getGemConfig().isConfigurationSection(id)
                    ? GemCommands.createGemItem(id,id,plugin.getGemConfig(),"GEMSTONE") : null;
            default -> Templates.create(ref);
        };
        if (empty(item)) throw new IllegalArgumentException("Không tạo được "+ref);
        item.setAmount(1);
        return item;
    }
    private void transact(Player p,JourneyRules rules,String verb,String arg,boolean confirmed) {
        boolean crafting = verb.equals("craft"), salvage = verb.equals("salvage");
        var source = crafting ? null : held(p);
        var lines = new ArrayList<String>();
        JourneyRules.Recipe recipe = null;
        int quantity=1;
        if (crafting) {
            recipe = rules.recipes.get(arg);
            if (recipe==null) throw new IllegalArgumentException("Xem công thức: /mi craft");
        } else {
            var meta=source.getItemMeta();
            var data=meta.getPersistentDataContainer();
            String template=text(data,"template_id");
            if (!rules.eligible(template,text(data,"storage_origin")) || !RollLore.identified(meta))
                throw new IllegalArgumentException("Cần di vật đã giám định của hành trình. Xem /mi hunt.");
            var tier=TiersLore.current(source);
            String tierId=tier==null ? "" : tier.id();
            int level=data.getOrDefault(ItemStatHelper.key("upgrade_level"),PersistentDataType.INTEGER,0);
            lines.add(label(source)+" §7• +"+level+" • "+tierId);
            if (data.has(ItemStatHelper.key("item_expiry_time"))) throw new IllegalArgumentException("Không dùng trang bị có hạn cho giao dịch này.");
            if (salvage) {
                if (!GemLogic.gemsFrom(data).isEmpty()) throw new IllegalArgumentException("Tháo hết ngọc trước bằng /mi socket.");
                quantity=rules.yieldFor(tierId);
                lines.add("§cPhá hủy vĩnh viễn món trên tay, kể cả cấp và lỗ.");
                lines.add("§aNhận "+quantity+" × "+rules.scrap);
            } else {
                if (!rules.pieces.containsValue(template) || !rules.set.equals(text(data,"item_set")))
                    throw new IllegalArgumentException("Chỉ nâng được trang bị thuộc bộ hành trình.");
                recipe=rules.next(tierId);
                if (recipe==null) throw new IllegalArgumentException("Không còn bậc nâng phù hợp.");
                if (level<recipe.level()) throw new IllegalArgumentException("Cần cường hóa +"+recipe.level()+" trước: /mi upgrade");
                var destination = plugin.tierRules().require(recipe.output());
                if (level>destination.policy().limit()) throw new IllegalArgumentException("Cấp hiện tại vượt trần phẩm chất mới.");
                lines.add("§6Nâng lên "+recipe.output()+" • 100%");
                lines.add("§7Dòng thưởng mới: "+destination.count()+" • Trần +"+destination.policy().cap(plugin.getUpgradeConfig().getInt("max-level",15)));
                lines.add("§7Thay thưởng Tier. Giữ chỉ số gốc, ngọc và cấp.");
            }
        }
        if (!confirmed) {
            if (recipe!=null) lines.addAll(costLines(p,recipe.cost()));
            confirm(p,verb,arg,lines);
            return;
        }
        var inventory=p.getInventory();
        int hand=inventory.getHeldItemSlot();
        var stacks=inventory.getStorageContents();
        if (recipe!=null) {
            var ids=new String[stacks.length];
            int[] amounts=new int[stacks.length];
            for (int i=0;i<stacks.length;i++) {
                if (empty(stacks[i]) || (!crafting && i==hand)) continue;
                ids[i]=materialId(p,stacks[i]);
                amounts[i]=stacks[i].getAmount();
            }
            int[] left=InventoryPlan.debit(recipe.cost(),ids,amounts);
            for (int i=0;i<left.length;i++) if (left[i]!=amounts[i]) {
                if (left[i]==0) stacks[i]=null;
                else { stacks[i]=stacks[i].clone(); stacks[i].setAmount(left[i]); }
            }
        }
        int target=hand;
        ItemStack output;
        if (crafting) {
            target=-1;
            var jewelry = plugin.getJewelryConfig();
            boolean reserved = jewelry.getBoolean("jewelry.enabled",true) && jewelry.getBoolean("jewelry.enable-player-inventory",false);
            for (int i=0;i<stacks.length;i++) {
                if (reserved && jewelry.contains("jewelry.player-slots."+i)) continue;
                if (empty(stacks[i])) { target=i; break; }
            }
            if (target<0) throw new IllegalArgumentException("Cần một ô túi trống. Chưa trừ nguyên liệu.");
            output=produce(recipe.output());
            if (!JourneyRules.supply(recipe.output())) ItemHistory.add(p,output,"Chế tạo: "+arg);
        } else if (salvage) {
            output=Templates.create(rules.scrap);
            if (quantity>output.getMaxStackSize()) throw new IllegalArgumentException("Phần thưởng vượt giới hạn stack.");
            output.setAmount(quantity);
        } else {
            output=source;
            TiersLore.applyTier(output,recipe.output());
            ItemHistory.add(p,output,"Nâng phẩm chất: "+recipe.output());
        }
        stacks[target]=output;
        inventory.setStorageContents(stacks);
        CombatCacheListener.refreshCache(p);
        p.sendMessage("§aHoàn tất • "+quantity+" × "+label(output)+(crafting && hidden(output)?" §7• /mi roll":""));
    }
    private void confirm(Player p,String verb,String arg,List<String> details) {
        var cfg=plugin.config(Key.FORGE_MENU).getConfigurationSection("transaction");
        var item=p.getInventory().getItemInMainHand().clone();
        int slot=p.getInventory().getHeldItemSlot();
        var menu=new MenuView(p,cfg,cfg.getString("title","Xác nhận"),true);
        if (!empty(item)) menu.bind(cfg.getInt("held"),item.clone(),e -> {});
        for (String key : List.of("info","confirm","cancel")) {
            var icon=MenuView.icon(cfg,key,Material.PAPER,key);
            icon.editMeta(meta -> {
                var lines = new ArrayList<String>();
                for (String line : cfg.getStringList(key+".lore")) {
                    if (line.equals("{details}")) lines.addAll(details);
                    else lines.add(MenuView.color(line));
                }
                meta.setLore(lines);
            });
            menu.bind(cfg.getInt(key+".slot"),icon,event -> {
                if (key.equals("info")) return;
                p.closeInventory();
                if (key.equals("confirm") && p.isOnline() && p.getInventory().getHeldItemSlot()==slot
                        && p.getInventory().getItemInMainHand().equals(item) && cfg.getRoot()==plugin.config(Key.FORGE_MENU))
                    execute(p,verb,arg,true);
            });
        }
        menu.show();
    }
    private Map<String,Double> values(ItemStack item) {
        var data=item.getItemMeta().getPersistentDataContainer();
        Map<String,Double> values=new LinkedHashMap<>();
        var tierMods=TiersLore.modifiers(data);
        for (String id : org.ThienNguyen.feature.stats.StatEditor.TYPES) {
            String key=RollRules.dataKey(id);
            if (data.has(ItemStatHelper.key(key),PersistentDataType.DOUBLE)) values.put(key,ItemStatHelper.effective(data,key,tierMods));
            if (data.has(ItemStatHelper.key("pct_"+id),PersistentDataType.DOUBLE)) values.put("pct_"+id,ItemStatHelper.number(data,"pct_"+id));
        }
        for (String gem : GemLogic.gemsFrom(data))
            for (var stat : ItemStatHelper.gem(plugin.getGemConfig(),gem).stats) values.merge(stat.type(),stat.value(),Double::sum);
        ElementCore.getAllElements(item).forEach((id,val) -> values.put("ATK "+id,val.doubleValue()));
        ElementCore.getAllDefenses(item).forEach((id,val) -> values.put("DEF "+id,val.doubleValue()));
        return values;
    }
    private void compare(Player p,ItemStack candidate,String arg) {
        var inventory=p.getInventory();
        String mat=candidate.getType().name();
        ItemStack old;
        if (arg!=null && arg.matches("[1-9]")) old=inventory.getItem(Integer.parseInt(arg)-1);
        else if (arg!=null && !arg.equalsIgnoreCase("offhand")) throw new IllegalArgumentException("/mi compare [offhand|1–9]");
        else if (arg!=null) old=inventory.getItemInOffHand();
        else if (mat.endsWith("_HELMET")) old=inventory.getHelmet();
        else if (mat.endsWith("_CHESTPLATE")) old=inventory.getChestplate();
        else if (mat.endsWith("_LEGGINGS")) old=inventory.getLeggings();
        else if (mat.endsWith("_BOOTS")) old=inventory.getBoots();
        else old=inventory.getItemInOffHand();
        if (arg!=null && arg.matches("[1-9]") && Integer.parseInt(arg)-1==inventory.getHeldItemSlot()) throw new IllegalArgumentException("Hãy chọn ô khác tay đang cầm.");
        if (!empty(old) && hidden(old)) throw new IllegalArgumentException("Giám định món cũ trước khi so sánh.");
        var changes = empty(old) ? List.<CompareMenu.Change>of() : CompareMenu.differences(values(old),values(candidate));
        new CompareMenu(p,empty(old) ? null : old,candidate,arg,changes,selection ->
                run(p,selection==null ? new String[]{"compare"} : new String[]{"compare",selection})).open();
    }
}
