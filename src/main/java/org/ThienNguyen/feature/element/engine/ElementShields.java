package org.ThienNguyen.feature.element.engine;

import java.util.*;
import org.ThienNguyen.integration.MythicMobHook;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import static org.ThienNguyen.feature.element.engine.ElementCatalog.number;

/** Plan absorption before event.setDamage; debit only on an uncancelled MONITOR event. */
final class ElementShields {
    record Spec(String id,String name,double capacity,int duration,int respawn,int priority,
                List<String> tags,List<String> entities,List<String> mythic,Map<String,Double> multipliers,
                int exposed,double incoming,String progress,String broken) {
        double rate(String id) { return multipliers.getOrDefault(id,multipliers.getOrDefault("DEFAULT",1.0)); }
    }
    record Pool(Spec spec,double hp,long expires,long respawnAt,long exposedUntil) {
        boolean active(long tick) { return hp>0 && tick<expires; }
    }
    record Plan(Pool pool,double spent,double through) {}
    private record Request(UUID target,Plan plan) {}
    private final Map<String,Spec> byId = new TreeMap<>();
    private final List<Spec> automatic = new ArrayList<>();
    private final Map<UUID,Pool> pools = new HashMap<>();
    private final Set<UUID> manual = new HashSet<>();
    private final Map<EntityDamageByEntityEvent,Request> pending = new IdentityHashMap<>();
    private boolean tagged;
    private final LinkedHashMap<UUID,Long> misses = new LinkedHashMap<>(128,0.75f,true);

    void add(ConfigurationSection c,ElementRules rules) {
        if (!c.getBoolean("enabled",true)) return;
        String id = c.getString("id","");
        if (id.isBlank() || byId.containsKey(id)) throw new IllegalArgumentException("id: "+id);
        Map<String,Double> rates = new HashMap<>();
        if (!c.isSet("capacity")) throw new IllegalArgumentException("capacity");
        var section = c.getConfigurationSection("multipliers");
        if (section != null) for (String k : section.getKeys(false)) rates.put(rules.canonical(k),number(section,k,1,0,100));
        Spec spec = new Spec(id,c.getString("name",id),number(c,"capacity",100,0.01,1e12),
                (int)number(c,"duration",0,0,Integer.MAX_VALUE),(int)number(c,"respawn",0,0,Integer.MAX_VALUE),
                c.getInt("priority"),c.getStringList("match.tags"),c.getStringList("match.entities"),c.getStringList("match.mythicmobs"),
                Map.copyOf(rates),(int)number(c,"on-break.duration",0,0,72000),number(c,"on-break.incoming",0,0,10),
                c.getString("progress",""),c.getString("on-break.message",""));
        byId.put(id,spec);
        if (!spec.tags.isEmpty() || !spec.entities.isEmpty() || !spec.mythic.isEmpty()) automatic.add(spec);
        automatic.sort(Comparator.comparingInt(Spec::priority).reversed());
        tagged |= !spec.tags.isEmpty();
    }
    boolean enabled() { return !byId.isEmpty(); }
    Set<String> names() { return Set.copyOf(byId.keySet()); }
    Pool get(UUID id,long tick) {
        Pool pool=pools.get(id);
        if (pool==null) return null;
        if (pool.hp>0 && tick>=pool.expires) {
            pool=ended(pool.spec,pool.expires,false);
            pools.put(id,pool);
        }
        if (pool.hp<=0 && pool.respawnAt==Long.MAX_VALUE && pool.exposedUntil<=tick && manual.remove(id)) {
            pools.remove(id);
            return pool;
        }
        if (pool.hp<=0 && pool.respawnAt<=tick) {
            long start=pool.respawnAt;
            int duration=pool.spec.duration, delay=pool.spec.respawn;
            if (duration>0) {
                long cycle=(long)duration+delay;
                start+=((tick-start)/cycle)*cycle;
                if (tick-start>=duration) {
                    pool=ended(pool.spec,start+duration,false);
                    pools.put(id,pool);
                    return pool;
                }
            }
            pool=fresh(pool.spec,start);
            pools.put(id,pool);
        }
        return pool;
    }
    private static Pool fresh(Spec spec,long now) {
        return new Pool(spec,spec.capacity,spec.duration==0?Long.MAX_VALUE:now+spec.duration,Long.MAX_VALUE,0);
    }
    private static Pool ended(Spec spec,long now,boolean broken) {
        return new Pool(spec,0,0,spec.respawn==0?Long.MAX_VALUE:now+spec.respawn,broken?now+spec.exposed:0);
    }
    boolean grant(UUID id,String name,long tick) {
        Spec spec = byId.get(name);
        if (spec==null) return false;
        misses.remove(id);
        manual.add(id);
        pools.put(id,fresh(spec,tick));
        return true;
    }
    Pool find(LivingEntity target,long tick) {
        UUID id=target.getUniqueId();
        Pool result=get(id,tick);
        if (automatic.isEmpty() || result!=null && pools.containsKey(id)) return result;
        if (misses.getOrDefault(id,0L)>tick) return null;
        String internal = null;
        boolean checkedMythic = false;
        var labels = tagged ? target.getScoreboardTags() : Set.<String>of();
        for (Spec spec : automatic) {
            boolean direct = spec.entities.contains(target.getType().name()) || !Collections.disjoint(spec.tags,labels);
            if (!direct && !spec.mythic.isEmpty() && !checkedMythic && !(target instanceof Player)) {
                internal = MythicMobHook.getMythicName(target);
                checkedMythic = true;
            }
            if (direct || internal != null && spec.mythic.contains(internal)) {
                pools.put(id,fresh(spec,tick));
                return pools.get(id);
            }
        }
        misses.put(id,tick+10);
        if (misses.size()>2048) misses.pollFirstEntry();
        return null;
    }
    static Plan plan(Pool pool,double physical,Map<String,Double> damage) {
        double weighted = physical*pool.spec.rate("PHYSICAL");
        for (var part : damage.entrySet()) {
            weighted+=part.getValue()*pool.spec.rate(part.getKey());
        }
        // Zero-rate components are absorbed, even if another component breaks the shield.
        double through = weighted>pool.hp ? 1-pool.hp/weighted : 0;
        return new Plan(pool,Math.min(weighted,pool.hp),through);
    }
    record Passage(double physical,double elemental, double fraction, Spec shield) {}
    static Passage passage(Plan plan,double physical,Map<String,Double> damage) {
        var spec=plan.pool.spec;
        double elements=0;
        for (var part : damage.entrySet()) if (spec.rate(part.getKey())>0) elements+=part.getValue();
        return new Passage(spec.rate("PHYSICAL")>0 ? physical*plan.through : 0,elements*plan.through,plan.through,spec);
    }
    Passage intercept(EntityDamageByEntityEvent event,LivingEntity target,double physical,double elemental,Map<String,Double> damage,long tick) {
        return intercept(event,target,physical,elemental,damage,damage,tick);
    }
    Passage intercept(EntityDamageByEntityEvent event,LivingEntity target,double physical,double elemental,
                      Map<String,Double> damage,Map<String,Double> shieldDamage,long tick) {
        Pool pool=find(target,tick);
        if (pool==null || !pool.active(tick)) {
            double scale=pool!=null && tick<pool.exposedUntil ? 1+pool.spec.incoming : 1;
            return new Passage(physical*scale,elemental*scale,scale,null);
        }
        // No pending debit, message or passive callback for a zero-damage event.
        if (physical<=0 && elemental<=0) return new Passage(0,0,1,null);
        Plan plan=plan(pool,physical,shieldDamage);
        pending.put(event,new Request(target.getUniqueId(),plan));
        return passage(plan,physical,damage);
    }
    Plan commit(EntityDamageByEntityEvent event,long tick) {
        Request request=pending.remove(event);
        if (request==null || event.isCancelled() || pools.get(request.target)!=request.plan.pool) return null;
        Plan result=request.plan;
        pools.put(request.target,debit(result,tick));
        return result;
    }
    static Pool debit(Plan result,long tick) {
        Pool old=result.pool;
        return result.spent>=old.hp ? ended(old.spec,tick,true)
                : new Pool(old.spec,old.hp-result.spent,old.expires,Long.MAX_VALUE,0);
    }
    void advance() { if (!pending.isEmpty()) pending.clear(); }
    void forget(UUID id) { pools.remove(id); manual.remove(id); misses.remove(id); }
    void clear() { pools.clear(); manual.clear(); misses.clear(); pending.clear(); }
}
