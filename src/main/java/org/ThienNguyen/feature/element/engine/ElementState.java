package org.ThienNguyen.feature.element.engine;

import java.util.*;
import org.ThienNguyen.feature.element.engine.ElementRules.*;

/** Only tick numbers and UUIDs are retained, never a strong reference to an entity. */
final class ElementState {
    record Meter(double value, long lastHit) {
        double remaining(Affinity rule, long now) {
            return Math.max(0, value - Math.max(0, now-lastHit-rule.delay()) * rule.decay()/20.0);
        }
    }
    static final class Active {
        final Status rule;
        final long expires;
        final int stacks;
        final UUID owner;
        long next;
        double x, z;
        Active(Status rule, long now, long duration, UUID owner, Active old, double x, double z) {
            this.rule = rule;
            this.owner = owner;
            this.x = old == null ? x : old.x;
            this.z = old == null ? z : old.z;
            expires = now + duration;
            next = old == null ? now + rule.interval() : old.next;
            stacks = old == null ? 1 : Math.min(old.stacks+1,rule.stacks());
        }
    }
    final Map<String, Long> auras = new HashMap<>(), immune = new HashMap<>(), cooldowns = new HashMap<>();
    final Map<String, Meter> meters = new HashMap<>();
    final Map<String, Active> statuses = new HashMap<>();
    long nextReaction;

    boolean ready(Reaction rule,String trigger,long now) {
        String aura = rule.required(trigger);
        return aura != null && nextReaction <= now && auras.getOrDefault(aura,0L) > now
                && cooldowns.getOrDefault(rule.id(),0L) <= now;
    }
    void consume(Reaction reaction, String trigger, long now, int global) {
        if (reaction.consume()) auras.remove(reaction.required(trigger));
        nextReaction = now + global;
        cooldowns.put(reaction.id(),now+reaction.cooldown());
    }
    boolean blocked(String id,long now) { return immune.getOrDefault(id,0L) > now; }
    double accumulate(String id, Affinity rule, double amount, long now) {
        return accumulate(id,rule,amount,now,rule.threshold());
    }
    double accumulate(String id, Affinity rule, double amount, long now,double threshold) {
        if (blocked(rule.full(),now) || !Double.isFinite(amount) || amount <= 0) return 0;
        Meter previous = meters.get(id);
        double value = amount + (previous == null ? 0 : previous.remaining(rule,now));
        if (value >= threshold) { meters.remove(id); return threshold; }
        meters.put(id,new Meter(value,now));
        return value;
    }
    boolean apply(Status status, long now, long duration, UUID owner, double x, double z) {
        if (duration <= 0 || blocked(status.id(),now)) return false;
        Active old = statuses.get(status.id());
        if (old != null && old.expires <= now) old = null;
        Active active = new Active(status,now,duration,owner,old,x,z);
        statuses.put(status.id(),active);
        if (status.immunity() > 0) immune.put(status.id(),active.expires+status.immunity());
        return true;
    }
    void expire(long now,ElementRules rules) {
        if (!auras.isEmpty()) auras.values().removeIf(t -> t <= now);
        if (!immune.isEmpty()) immune.values().removeIf(t -> t <= now);
        if (!cooldowns.isEmpty()) cooldowns.values().removeIf(t -> t <= now);
        if (!meters.isEmpty()) meters.entrySet().removeIf(e -> e.getValue().remaining(rules.affinities.get(e.getKey()),now) <= 0);
    }
    boolean empty(long now) {
        return auras.isEmpty() && meters.isEmpty() && statuses.isEmpty() && immune.isEmpty()
                && cooldowns.isEmpty() && nextReaction <= now;
    }
}
