package org.ThienNguyen.feature.roll;

import java.util.*;
import java.util.concurrent.ThreadLocalRandom;
import org.ThienNguyen.Main;
import org.ThienNguyen.feature.combat.CombatCacheListener;
import org.ThienNguyen.feature.history.ItemHistory;
import org.ThienNguyen.feature.lore.StatsLore;
import org.ThienNguyen.feature.stats.ItemStatHelper;
import org.ThienNguyen.feature.stats.StatEditor;
import org.bukkit.ChatColor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.*;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;

public final class Identification implements Listener {
    private static final Set<PlayerInteractEvent> handled = Collections.newSetFromMap(new WeakHashMap<>());
    public static boolean handled(PlayerInteractEvent event) { return handled.contains(event); }
    private final Main plugin;
    public Identification(Main plugin) { this.plugin=plugin; }

    public void command(CommandSender sender,String[] args) {
        if (!(sender instanceof Player player)) { sender.sendMessage("/mi roll: players only"); return; }
        if (args.length>2) { player.sendMessage("/mi roll [all|số lượng|claim]"); return; }
        if (player.getOpenInventory().getTopInventory().getHolder() instanceof RollMenu) {
            player.sendMessage("§eHãy đóng giao diện giám định hiện tại trước."); return;
        }
        String requested=args.length==2 ? args[1] : "all";
        if (requested.equalsIgnoreCase("claim")) { RollDelivery.claim(player); return; }
        var cfg=plugin.rollRules();
        if (!cfg.enabled || !cfg.command) { message(player,"disabled"); return; }
        if (RollDelivery.waiting(player)) return;
        try {
            BatchRoll.amount(requested,cfg.maxBatch,cfg.maxBatch);
            RollMenu.open(player,requested);
        } catch (IllegalArgumentException invalid) { message(player,invalid.getMessage()); }
    }

    @EventHandler(priority=EventPriority.LOWEST)
    public void interact(PlayerInteractEvent event) {
        var cfg=plugin.rollRules();
        if (!cfg.enabled || !cfg.interact || event.getHand()!=EquipmentSlot.HAND || event.getAction()!=Action.RIGHT_CLICK_AIR) return;
        Player player=event.getPlayer();
        if (!player.isSneaking() || !event.hasItem() || !(player.hasPermission("myitem.roll") || player.hasPermission("myitem.admin"))) return;
        var inv=player.getInventory();
        var held=inv.getItemInMainHand();
        if (!held.hasItemMeta() || !RollLore.hidden(held.getItemMeta()) || RollLore.identified(held.getItemMeta())) return;
        handled.add(event);
        event.setCancelled(true);
        if (player.getOpenInventory().getTopInventory().getHolder() instanceof RollMenu || RollDelivery.waiting(player)) return;
        int hand=inv.getHeldItemSlot();
        if (RollDelivery.reserved(hand)) return;
        try {
            var expected=held.clone();
            var items=generate(player,expected,"all",cfg);
            if (inv.getHeldItemSlot()!=hand || !expected.equals(inv.getItemInMainHand())) { message(player,"changed"); return; }
            RollDelivery.commit(player,items,hand,true);
            success(player,expected.getAmount());
        } catch (IllegalArgumentException invalid) { message(player,invalid.getMessage()); }
    }

    static void message(Player player,String code) { message(player,code,1); }
    static void message(Player player,String code,int count) {
        var rules=Main.getInstance().rollRules();
        String msg=rules.message(code).replace("{count}",String.valueOf(count)).replace("{max}",String.valueOf(rules.maxBatch));
        player.sendMessage(ChatColor.translateAlternateColorCodes('&',msg));
    }
    static void success(Player player,int count) {
        CombatCacheListener.refreshCache(player);
        message(player,count==1 ? "success" : "success-batch",count);
        RollDelivery.waiting(player);
    }
    static List<RollRules.Hidden> check(Player player,ItemStack item,RollRules cfg) {
        if (item==null || item.getType().isAir() || !item.hasItemMeta()) throw new IllegalArgumentException("missing");
        if (!ItemStatHelper.isOwner(player,item.getItemMeta().getPersistentDataContainer())) throw new IllegalArgumentException("owner");
        return inspect(item,cfg);
    }
    static List<ItemStack> generate(Player player,ItemStack input,String requested,RollRules cfg) {
        int count=BatchRoll.amount(requested,input.getAmount(),cfg.maxBatch);
        var rows=check(player,input,cfg);
        ItemStack remainder=null;
        if (count<input.getAmount()) {
            remainder=input.clone();
            remainder.setAmount(input.getAmount()-count);
        }
        return BatchRoll.prepare(count,remainder,() -> {
            var copy=input.clone();
            copy.setAmount(1);
            var results=resolve(copy,rows);
            StringJoiner description=new StringJoiner(", ");
            for (var result:results) description.add(result.stat()+"="+result.value());
            ItemHistory.add(player,copy,"Roll: "+description);
            return copy;
        });
    }

    public record Result(String stat,double value) {}
    private static List<RollRules.Hidden> inspect(ItemStack item,RollRules rules) {
        if (!rules.enabled) throw new IllegalArgumentException("disabled");
        var meta=item.getItemMeta();
        if (meta==null) throw new IllegalArgumentException("missing");
        if (RollLore.identified(meta)) throw new IllegalArgumentException("already");
        var data=meta.getPersistentDataContainer();
        if (rules.templatesOnly && !data.has(ItemStatHelper.key("template_id"),PersistentDataType.STRING)
                && !(rules.allowStorage && data.has(ItemStatHelper.key("storage_origin"),PersistentDataType.STRING)))
            throw new IllegalArgumentException("template");
        var rows=RollLore.pending(data);
        if (rows.isEmpty()) throw new IllegalArgumentException("missing");
        rules.checkCount(rows.size());
        for (var row : rows) {
            if (data.has(ItemStatHelper.key(RollRules.dataKey(row.stat()))) || data.has(ItemStatHelper.key("rolled_"+row.stat())))
                throw new IllegalArgumentException("conflict");
        }
        return rows;
    }
    /** Resolve only explicit item data. Preview, lore changes and reload never sample a value. */
    public static List<Result> identify(ItemStack item, RollRules rules) {
        return resolve(item,inspect(item,rules));
    }
    private static List<Result> resolve(ItemStack item,List<RollRules.Hidden> rows) {
        var data=item.getItemMeta().getPersistentDataContainer();
        String material=item.getType().name();
        String defaultSlot = material.endsWith("_HELMET") ? "head" : material.endsWith("_CHESTPLATE") || material.equals("ELYTRA") ? "chest"
                : material.endsWith("_LEGGINGS") ? "legs" : material.endsWith("_BOOTS") ? "feet" : material.equals("SHIELD") ? "offhand" : "mainhand";
        var editor=new StatEditor();
        var results=new ArrayList<Result>();
        for (var row : rows) {
            double value=row.sample(ThreadLocalRandom.current());
            String slot=data.getOrDefault(ItemStatHelper.key("slot_"+row.stat()),PersistentDataType.STRING,defaultSlot);
            editor.updatePDCNumeric(item,row.stat(),value,slot);
            String key=RollRules.dataKey(row.stat());
            var after=item.getItemMeta().getPersistentDataContainer();
            if (after.getOrDefault(ItemStatHelper.key(key),PersistentDataType.DOUBLE,0.0)!=value)
                throw new IllegalArgumentException("conflict");
            results.add(new Result(row.stat(),value));
        }
        item.editMeta(meta -> RollLore.finish(meta.getPersistentDataContainer(),rows));
        StatsLore.updateLore(item);
        return results;
    }
}
