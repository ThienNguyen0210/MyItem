package org.ThienNguyen.feature.roll;

import java.util.*;
import org.ThienNguyen.Main;
import org.ThienNguyen.core.config.PluginConfigs.Key;
import org.ThienNguyen.ui.ItemConfirmMenu;
import org.ThienNguyen.ui.MenuView;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.event.*;
import org.bukkit.event.inventory.*;
import org.bukkit.inventory.*;

/** Only the input slot contains real items. All other slots are locked. */
public final class RollMenu implements InventoryHolder {
    private final Main plugin=Main.getInstance();
    private final ConfigurationSection cfg=plugin.config(Key.ROLL_MENU);
    private final RollRules rules=plugin.rollRules();
    private final Inventory inv;
    private final Player owner;
    private final String requested;
    private final int input;
    private int preferred=-1;
    private boolean busy,closed;

    private RollMenu(Player owner,String requested) {
        this.owner=owner;
        this.requested=requested;
        ItemConfirmMenu.validate(cfg);
        input=cfg.getInt("held");
        inv=Bukkit.createInventory(this,cfg.getInt("rows")*9,MenuView.color(cfg.getString("title","Giám định")));
        if (cfg.getBoolean("filler.enabled",true)) {
            var filler=MenuView.icon(cfg,"filler",Material.GRAY_STAINED_GLASS_PANE," ");
            for (int i=0;i<inv.getSize();i++) if (i!=input) inv.setItem(i,filler);
        }
        refresh();
    }
    static void open(Player p,String requested) {
        RollMenu menu;
        try { menu=new RollMenu(p,requested); }
        catch (IllegalArgumentException error) { p.sendMessage("§cconfig/menus/roll.yml: "+error.getMessage()); return; }
        var inventory=p.getInventory();
        int slot=inventory.getHeldItemSlot();
        var expected=inventory.getItemInMainHand().clone();
        p.openInventory(menu.inv);
        if (!menu.active() || !menu.cfg.getBoolean("auto-hand",true) || slot!=inventory.getHeldItemSlot()
                || !expected.equals(inventory.getItemInMainHand()) || empty(expected) || !expected.hasItemMeta()
                || !RollLore.hidden(expected.getItemMeta()) || !empty(p.getItemOnCursor())) return;
        menu.insert(slot,expected);
    }
    public static void closeAll() {
        for (Player player : Bukkit.getOnlinePlayers())
            if (player.getOpenInventory().getTopInventory().getHolder() instanceof RollMenu) player.closeInventory();
    }
    @Override public Inventory getInventory() { return inv; }
    private boolean active() {
        return !closed && owner.isOnline() && owner.getOpenInventory().getTopInventory().getHolder()==this
                && rules==plugin.rollRules() && rules.enabled && rules.command
                && (owner.hasPermission("myitem.roll") || owner.hasPermission("myitem.admin"));
    }
    private static boolean empty(ItemStack stack) { return stack==null || stack.getType().isAir() || stack.getAmount()<1; }
    private boolean accepts(ItemStack stack) {
        try { Identification.check(owner,stack,rules); return true; }
        catch (IllegalArgumentException bad) { Identification.message(owner,bad.getMessage()); return false; }
    }
    private void insert(int slot,ItemStack stack) {
        if (!empty(inv.getItem(input)) || empty(stack) || RollDelivery.reserved(slot) || !accepts(stack)) return;
        if (!stack.equals(owner.getInventory().getItem(slot))) return;
        preferred=slot;
        inv.setItem(input,stack.clone());
        owner.getInventory().setItem(slot,null);
        org.ThienNguyen.feature.combat.CombatCacheListener.scheduleRefresh(owner);
        refresh();
    }
    private void refresh() {
        if (closed) return;
        var stack=inv.getItem(input);
        var lines=new ArrayList<String>();
        int amount=empty(stack) ? 0 : stack.getAmount();
        int count=0;
        if (amount==0) lines.add(MenuView.color(cfg.getString("insert","&eKéo đồ vào ô trống phía trên hoặc Shift + nhấp.")));
        else try {
            count=BatchRoll.amount(requested,amount,rules.maxBatch);
            var rows=Identification.check(owner,stack,rules);
            lines.add(MenuView.color(cfg.getString("quantity","&6Giám định: &f{count}/{amount} món")
                    .replace("{count}",String.valueOf(count)).replace("{amount}",String.valueOf(amount))));
            lines.addAll(rules.preview(rows));
            lines.add(MenuView.color(cfg.getString("overflow","&7Túi đầy? Nhận phần còn lại: &e/mi roll claim")));
        } catch (IllegalArgumentException bad) {
            lines.add(MenuView.color(rules.message(bad.getMessage()).replace("{max}",String.valueOf(rules.maxBatch))));
        }
        for (String key : List.of("info","confirm","cancel")) {
            var icon=MenuView.icon(cfg,key,Material.PAPER,key);
            String qty=String.valueOf(count);
            icon.editMeta(meta -> {
                if (meta.hasDisplayName()) meta.setDisplayName(meta.getDisplayName().replace("{count}",qty));
                List<String> lore=new ArrayList<>();
                for (String line : cfg.getStringList(key+".lore")) {
                    if (line.equals("{details}")) lore.addAll(lines);
                    else lore.add(MenuView.color(line.replace("{count}",qty).replace("{amount}",String.valueOf(amount))));
                }
                meta.setLore(lore);
            });
            inv.setItem(cfg.getInt(key+".slot"),icon);
        }
    }
    private void confirm() {
        var item=inv.getItem(input);
        if (empty(item)) { Identification.message(owner,"insert"); return; }
        ItemStack expected=item.clone();
        busy=true;
        Bukkit.getScheduler().runTask(plugin,() -> {
            try {
                if (!active() || !expected.equals(inv.getItem(input)) || !empty(owner.getItemOnCursor())) {
                    if (!closed) Identification.message(owner,"changed");
                    return;
                }
                if (RollDelivery.waiting(owner)) return;
                int count=BatchRoll.amount(requested,expected.getAmount(),rules.maxBatch);
                var results=Identification.generate(owner,expected,requested,rules);
                if (!active() || !expected.equals(inv.getItem(input))) return;
                RollDelivery.commit(owner,results,preferred,false);
                inv.setItem(input,null);
                owner.closeInventory();
                Identification.success(owner,count);
            } catch (IllegalArgumentException bad) { Identification.message(owner,bad.getMessage()); }
            finally { busy=false; }
        });
    }
    private void click(InventoryClickEvent event) {
        int raw=event.getRawSlot();
        if (busy || closed || event.getWhoClicked()!=owner || raw<0) { event.setCancelled(true); return; }
        switch (event.getClick()) {
            case LEFT, RIGHT, SHIFT_LEFT, SHIFT_RIGHT -> { }
            default -> { event.setCancelled(true); return; }
        }
        if (raw>=inv.getSize()) {
            if (RollDelivery.reserved(event.getSlot())) { event.setCancelled(true); return; }
            if (!event.isShiftClick()) return;
            event.setCancelled(true);
            if (active() && empty(event.getCursor())) insert(event.getSlot(),event.getCurrentItem());
            return;
        }
        event.setCancelled(true);
        if (raw==input) {
            if (event.isShiftClick()) {
                if (!empty(inv.getItem(input)) && empty(event.getCursor())) { giveBack(); refresh(); }
                return;
            }
            switch (event.getAction()) {
                case PICKUP_ALL, PICKUP_HALF, PICKUP_ONE, PICKUP_SOME -> { }
                case PLACE_ONE, PLACE_ALL, PLACE_SOME -> {
                    if (!active() || !accepts(event.getCursor())) return;
                    if (empty(inv.getItem(input))) preferred=-1;
                }
                default -> { return; }
            }
            event.setCancelled(false);
            Bukkit.getScheduler().runTask(plugin,this::refresh);
        } else if (raw==cfg.getInt("cancel.slot")) {
            Bukkit.getScheduler().runTask(plugin,() -> { if (!closed && owner.getOpenInventory().getTopInventory().getHolder()==this) owner.closeInventory(); });
        } else if (raw==cfg.getInt("confirm.slot") && active() && empty(event.getCursor())) confirm();
    }
    private void drag(InventoryDragEvent event) {
        if (busy || closed || event.getWhoClicked()!=owner) { event.setCancelled(true); return; }
        if (event.getRawSlots().stream().noneMatch(i -> i<inv.getSize())) return;
        if (!event.getRawSlots().equals(Set.of(input)) || !active() || !accepts(event.getNewItems().get(input))) {
            event.setCancelled(true); return;
        }
        if (empty(inv.getItem(input))) preferred=-1;
        Bukkit.getScheduler().runTask(plugin,this::refresh);
    }
    private void giveBack() {
        ItemStack stack=inv.getItem(input);
        if (empty(stack)) return;
        RollDelivery.commit(owner,List.of(stack.clone()),preferred,false);
        inv.setItem(input,null);
        preferred=-1;
        RollDelivery.waiting(owner);
    }
    public static final class Events implements Listener {
        @EventHandler(priority=EventPriority.LOWEST,ignoreCancelled=true)
        public void click(InventoryClickEvent e) {
            if (e.getInventory().getHolder() instanceof RollMenu menu) menu.click(e);
        }
        @EventHandler(priority=EventPriority.LOWEST,ignoreCancelled=true)
        public void drag(InventoryDragEvent e) {
            if (e.getInventory().getHolder() instanceof RollMenu menu) menu.drag(e);
        }
        @EventHandler public void close(InventoryCloseEvent e) {
            if (e.getInventory().getHolder() instanceof RollMenu menu && e.getPlayer()==menu.owner && !menu.closed) {
                menu.closed=true;
                menu.giveBack();
            }
        }
    }
}
