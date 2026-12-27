package org.ThienNguyen.feature.roll;

import java.util.*;
import org.ThienNguyen.Main;
import org.ThienNguyen.feature.combat.CombatCacheListener;
import org.ThienNguyen.feature.stats.ItemStatHelper;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;

/** Overflow stays with the player across logout/restart. Store actual rolled items, never seeds. */
final class RollDelivery {
    private RollDelivery() {}
    private static final String KEY="roll_pending_v1";
    private static final org.bukkit.persistence.ListPersistentDataType<byte[],byte[]> TYPE=PersistentDataType.LIST.byteArrays();

    static boolean reserved(int slot) {
        var cfg=Main.getInstance().getJewelryConfig();
        return cfg.getBoolean("jewelry.enabled",true) && cfg.getBoolean("jewelry.enable-player-inventory",false)
                && cfg.contains("jewelry.player-slots."+slot);
    }
    private static List<byte[]> stored(Player player) {
        return player.getPersistentDataContainer().getOrDefault(ItemStatHelper.key(KEY),TYPE,List.of());
    }
    static boolean waiting(Player player) {
        int count=stored(player).size();
        if (count==0) return false;
        Identification.message(player,"pending",count);
        return true;
    }
    static void claim(Player player) {
        var saved=stored(player);
        if (saved.isEmpty()) { Identification.message(player,"empty"); return; }
        var items=saved.stream().map(ItemStack::deserializeBytes).toList();
        int received=deliver(player,items,-1,false,List.of());
        if (received>0) {
            CombatCacheListener.refreshCache(player);
            Identification.message(player,"claimed",received);
        }
        waiting(player);
    }
    static void commit(Player player,List<ItemStack> items,int preferred,boolean fromHand) {
        deliver(player,items,preferred,fromHand,stored(player));
    }
    private static int deliver(Player player,List<ItemStack> items,int preferred,boolean fromHand,List<byte[]> existing) {
        var inv=player.getInventory();
        var contents=inv.getStorageContents();
        if (fromHand) contents[preferred]=null;
        var plan=BatchRoll.plan(contents,preferred,i -> (contents[i]==null || contents[i].getType().isAir()) && !reserved(i),items);
        var pending=new ArrayList<>(existing);
        for (var stack : plan.pending()) pending.add(stack.serializeAsBytes());
        var data=player.getPersistentDataContainer();
        var key=ItemStatHelper.key(KEY);
        var previous=data.get(key,TYPE);
        if (pending.isEmpty()) data.remove(key);
        else data.set(key,TYPE,pending);
        try {
            if (items.size()!=plan.pending().size() || fromHand) inv.setStorageContents(plan.contents());
        } catch (RuntimeException failure) {
            if (previous==null) data.remove(key); else data.set(key,TYPE,previous);
            throw failure;
        }
        return items.size()-plan.pending().size();
    }
}
