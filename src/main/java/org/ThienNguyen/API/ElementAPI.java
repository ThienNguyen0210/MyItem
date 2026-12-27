package org.ThienNguyen.API;

import java.util.*;
import org.ThienNguyen.Main;
import org.ThienNguyen.feature.element.engine.ElementEngine;
import org.ThienNguyen.feature.element.engine.Infusion;
import org.bukkit.Bukkit;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;

/** Public synchronous API. Durations and remaining times use server ticks. */
public final class ElementAPI {
    private ElementAPI() {}
    public record Snapshot(Map<String,Long> auras, Map<String,Long> statuses, Map<String,Double> buildup,
                           Map<String,Double> resonancePoints, Set<String> activeTiers, String shield, double shieldHp) {}
    private static ElementEngine engine() {
        if (!Bukkit.isPrimaryThread()) throw new IllegalStateException("ElementAPI requires the server thread");
        return Main.getInstance().elements();
    }
    public static Set<String> elements() { return engine().ids(); }
    public static Set<String> shields() { return engine().shields(); }
    public static Snapshot snapshot(LivingEntity entity) { return engine().snapshot(entity); }
    public static boolean grantShield(LivingEntity entity,String id) { return engine().grantShield(entity,id); }
    public static boolean applyAura(LivingEntity entity,String id) { return engine().aura(entity,id); }
    // Keep Player signatures for existing binary callers. Mob sources never get player-only callbacks.
    public static boolean applyStatus(LivingEntity source,LivingEntity target,String id) { return engine().status(source,target,id); }
    public static boolean addBuildup(LivingEntity source,LivingEntity target,String id,double amount) { return engine().build(source,target,id,amount); }
    public static boolean infuse(LivingEntity entity,String source,String element,double percent,int duration,int priority,boolean stackable) {
        return engine().infuse(entity,"api:"+source,new Infusion(element,percent,priority,stackable,duration));
    }
    public static boolean applyStatus(Player source,LivingEntity target,String id) { return engine().status(source,target,id); }
    public static boolean addBuildup(Player source,LivingEntity target,String id,double amount) { return engine().build(source,target,id,amount); }
    public static boolean infuse(Player player,String source,String element,double percent,int duration,int priority,boolean stackable) {
        return engine().infuse(player,"api:"+source,new Infusion(element,percent,priority,stackable,duration));
    }
}
