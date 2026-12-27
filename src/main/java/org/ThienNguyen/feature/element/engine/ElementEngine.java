package org.ThienNguyen.feature.element.engine;

import org.ThienNguyen.core.compat.PaperAttributes;
import java.util.*;
import org.ThienNguyen.feature.passive.PassiveManager;
import org.ThienNguyen.feature.passive.trigger.PassiveTrigger;
import static org.ThienNguyen.feature.passive.trigger.PassiveTrigger.*;
import org.ThienNguyen.API.ElementAPI;
import org.ThienNguyen.core.config.PluginConfigs.Key;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Predicate;
import java.util.function.ToDoubleFunction;
import org.ThienNguyen.Main;
import org.ThienNguyen.feature.combat.PlayerCombatCache;
import org.ThienNguyen.feature.element.ElementCore;
import org.ThienNguyen.feature.element.engine.ElementRules.*;
import org.bukkit.*;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.entity.*;
import org.bukkit.event.*;
import org.bukkit.event.entity.*;
import org.bukkit.event.player.*;
import org.bukkit.event.world.EntitiesUnloadEvent;
import io.papermc.paper.event.entity.EntityMoveEvent;

/** One synchronous combat pipeline. Compute before damage and commit only accepted hits. */
public final class ElementEngine implements Listener {
    public record Hit(double remaining, double damage, double physical, double armorMultiplier, double incoming, String display) {}
    private record Pending(LivingEntity source, LivingEntity target, Map<String,Integer> elements,
                           Reaction reaction, String trigger, double power, ElementProfiles.Defense protection, Map<String,Double> damage,
                           Set<String> critical, EnvironmentRules.Result environment, Map<String,Double> shieldDamage, PlayerCombatCache.CombatStats attack) {}
    private record Zone(UUID owner, Location center, Reaction rule, double power, long start) {}
    private final Main plugin;
    // The named registry exists on early Paper 1.21, before Tag.ENTITY_TYPES_UNDEAD.
    private Tag<EntityType> undeadTypes;

    private static Tag<EntityType> resolveUndeadTypes() {
        Tag<EntityType> tag = Bukkit.getTag(Tag.REGISTRY_ENTITY_TYPES, NamespacedKey.minecraft("undead"), EntityType.class);
        return tag != null ? tag : Tag.ENTITY_TYPES_SENSITIVE_TO_SMITE;
    }
    private final NamespacedKey slowKey, attackKey;
    private ElementRules rules;
    private ElementCatalog catalog;
    private ElementFormulas math = new ElementFormulas(new org.bukkit.configuration.file.YamlConfiguration());
    private record Buff(Infusion effect,long expires) {}
    private final LinkedHashMap<String,ElementFormulas.Formula> expressions = new LinkedHashMap<>(64,0.75f,true);
    private final Map<UUID,Map<String,Buff>> temporary = new HashMap<>();
    private final Map<UUID,Map<String,Long>> procCooldowns = new HashMap<>();

    /** For passive expressions. Only cache the original pattern, never a rendered numeric expression. */
    public double resolve(String pattern, Player player, double fallback) {
        if (pattern.length() > 1024 || !Bukkit.isPrimaryThread()) return fallback;
        if (!expressions.containsKey(pattern)) {
            ElementFormulas.Formula formula;
            try { formula = new ElementFormulas.Formula(pattern,"passive",math.cache); }
            catch (IllegalArgumentException invalid) { formula = null; }
            expressions.put(pattern,formula);
            if (expressions.size() > math.passiveLimit) expressions.pollFirstEntry();
        }
        var formula = expressions.get(pattern);
        return formula == null ? fallback : formula.evaluate(player,null,tick,fallback);
    }

    public double defenseFormula(boolean magic,Player source,LivingEntity target,double damage,double amount,double fallback) {
        var formula = magic ? math.magic : math.armor;
        if (!formula.enabled()) return fallback;
        return Math.max(0,formula.evaluate(source,target,tick,fallback,damage,amount));
    }

    public void equip(PlayerCombatCache.CombatStats stats) {
        if (!active()) return;
        var gear = stats.gear;
        if (gear.profiles.isEmpty() && gear.points.isEmpty() && stats.weaponElementLevels.isEmpty() && stats.elementDefenses.isEmpty()) return;
        for (String id : gear.profiles) {
            var profile = catalog.profiles.byId.get(id);
            if (profile != null) gear.defense.merge(profile.defense());
        }
        if (!catalog.resonanceEnabled) return;
        if (!gear.points.isEmpty()) {
            var extra = new HashMap<>(gear.points);
            gear.points.clear();
            extra.forEach((id,v) -> gear.points.merge(rules.canonical(id.toUpperCase(Locale.ROOT)),v,Double::sum));
        }
        stats.weaponElementLevels.forEach((id,lv) -> gear.points.merge(rules.canonical(id),lv*catalog.attackWeight,Double::sum));
        stats.elementDefenses.forEach((id,lv) -> gear.points.merge(rules.canonical(id),lv*catalog.defenseWeight,Double::sum));
        for (var tier : catalog.resonances) tier.grant(stats);
    }
    public boolean infuse(LivingEntity player,String source,Infusion buff) {
        if (player == null || source == null || !active() || (!(player instanceof Player) && !rules.mobAttacks) || catalog.cap <= 0 || buff == null || !catalog.ids.contains(buff.element()) || buff.duration() <= 0) return false;
        temporary.computeIfAbsent(player.getUniqueId(),k -> new LinkedHashMap<>()).put(source,new Buff(buff,tick+buff.duration()));
        return true;
    }
    public void skill(Player player,String id) {
        if (active()) infuse(player,"skill:"+id,catalog.skills.get(id.toUpperCase(Locale.ROOT)));
    }
    private Infusion.Split convert(LivingEntity player,ElementGear gear,double base) {
        if (!active() || catalog.cap <= 0) return new Infusion.Split(base,Map.of());
        var buffs = temporary.get(player.getUniqueId());
        if (buffs == null && gear.infusions.isEmpty()) return new Infusion.Split(base,Map.of());
        List<Infusion> list = new ArrayList<>();
        if (buffs != null) for (var buff : buffs.values()) if (buff.expires()>tick) list.add(buff.effect());
        for (var infusion : gear.infusions) if (catalog.ids.contains(infusion.element())) list.add(infusion);
        return Infusion.split(base,list,catalog.cap);
    }
    private ElementProfiles.Defense protection(LivingEntity target) {
        return catalog.profiles.match(target,target instanceof Player ? PlayerCombatCache.getStats(target.getUniqueId()).gear : null);
    }
    private final Map<UUID,Long> debugUntil = new HashMap<>(), nextTrace = new HashMap<>();
    private boolean dispatching;
    private void signal(PassiveTrigger trigger, LivingEntity source, LivingEntity victim, String id, double damage, boolean crit) {
        if (!(source instanceof Player owner) || !owner.isOnline() || dispatching || PassiveManager.getInstance() == null) return;
        if (!PassiveManager.getInstance().usesTrigger(trigger)) return;
        dispatching = true;
        try { PassiveManager.getInstance().triggerElement(trigger,owner,victim,damage,crit,null,id); }
        finally { dispatching = false; }
    }
    public void resonanceChanges(Player player,Set<String> old,ElementGear gear) {
        for (String id : gear.tiers) if (!old.contains(id)) signal(ON_RESONANCE_ACTIVATE,player,player,id,0,false);
    }
    public boolean grantShield(LivingEntity target,String name) {
        return active() && target != null && name != null && catalog.shields.grant(target.getUniqueId(),name,tick);
    }
    public boolean aura(LivingEntity target,String name) {
        if (!active() || !rules.reactionsEnabled || target == null || name == null) return false;
        String id = rules.canonical(name.toUpperCase(Locale.ROOT));
        if (!rules.affinities.containsKey(id) || protection(target).blocks(id)) return false;
        states.computeIfAbsent(target.getUniqueId(),k -> new ElementState()).auras.put(id,tick+rules.auraTicks);
        return true;
    }
    public boolean status(LivingEntity source,LivingEntity target,String name) {
        if (name == null) return false;
        String id = name.toUpperCase(Locale.ROOT);
        if (source == null || target == null || !active() || !rules.statusesEnabled || !rules.statuses.containsKey(id)) return false;
        var state = states.computeIfAbsent(target.getUniqueId(),k -> new ElementState());
        boolean success = apply(state,target,source,protection(target),id,durationScale(source,target)*mode(target).duration());
        if (success) modifiers(target);
        return success;
    }
    public boolean build(LivingEntity source,LivingEntity target,String name,double amount) {
        if (source == null || target == null || name == null || !active() || !rules.buildupEnabled || !rules.statusesEnabled || !Double.isFinite(amount) || amount<=0) return false;
        String id = rules.canonical(name.toUpperCase(Locale.ROOT));
        var rule = rules.affinities.get(id);
        var defense = protection(target);
        if (rule==null || rule.full()==null || defense.blocks(id) || defense.statuses.contains(rule.full())) return false;
        var state = states.computeIfAbsent(target.getUniqueId(),k -> new ElementState());
        double threshold = defense.thresholds.getOrDefault(id,rule.threshold());
        double value = state.accumulate(id,rule,amount,tick,threshold);
        if (value>=threshold) {
            if (!status(source,target,rule.full())) return false;
            signal(ON_BUILDUP_FULL,source,target,id,value,false);
            return true;
        }
        return value>0;
    }
    public Set<String> ids() { return catalog == null ? Set.of() : catalog.ids; }
    public Set<String> shields() { return !active() ? Set.of() : catalog.shields.names(); }
    ElementCatalog catalog() { return catalog; }
    public ElementAPI.Snapshot snapshot(LivingEntity entity) {
        UUID id=entity.getUniqueId();
        var state=states.get(id);
        Map<String,Double> meters=new TreeMap<>();
        Map<String,Long> statuses=new TreeMap<>(),auras=new TreeMap<>();
        if (state!=null) {
            state.auras.forEach((key,end) -> { if (end>tick) auras.put(key,end-tick); });
            state.statuses.forEach((key,e) -> { if (e.expires>tick) statuses.put(key,e.expires-tick); });
            state.meters.forEach((key,m) -> meters.put(key,m.remaining(rules.affinities.get(key),tick)));
        }
        var shield=active()?catalog.shields.get(id,tick):null;
        var gear=entity instanceof Player ? PlayerCombatCache.getStats(id).gear : new ElementGear();
        return new ElementAPI.Snapshot(Map.copyOf(auras),Map.copyOf(statuses),Map.copyOf(meters),Map.copyOf(gear.points),
                Set.copyOf(gear.tiers),shield!=null && shield.active(tick)?shield.spec().id():"",shield==null?0:shield.hp());
    }
    void debug(Player player,boolean on) {
        UUID id=player.getUniqueId();
        if (on) debugUntil.put(id,tick+Math.max(1,plugin.config(Key.ELEMENT_GUI).getInt("debug.trace-ticks",600)));
        else debugUntil.remove(id);
        nextTrace.remove(id);
    }
    private void trace(Player player,LivingEntity target,Pending hit,ElementShields.Plan plan,double damage) {
        if (player==null || debugUntil.isEmpty()) return;
        UUID id=player.getUniqueId();
        if (debugUntil.getOrDefault(id,0L)<=tick || nextTrace.getOrDefault(id,0L)>tick) return;
        if (!player.hasPermission("myitem.admin") && !player.hasPermission("myitem.elementdebug")) return;
        nextTrace.put(id,tick+Math.max(1,plugin.config(Key.ELEMENT_GUI).getInt("debug.interval",10)));
        player.sendMessage("§8[MyItem] §b"+target.getType()+" §7final="+damage+" shield="+(plan==null?0:plan.spent())
                +(hit==null?"":" elements="+hit.damage()+" environment="+hit.environment().names()+" reaction="+(hit.reaction()==null?"-":hit.reaction().id())));
    }
    public record Absorbed(double physical,double elemental,double fraction) {}
    public Absorbed shield(EntityDamageByEntityEvent event,LivingEntity target,double physical,double elemental) {
        if (!active() || !catalog.shields.enabled() || physical<=0 && elemental<=0) return new Absorbed(physical,elemental,1);
        Pending hit = pending.get(event);
        var result=catalog.shields.intercept(event,target,physical,elemental,hit==null?Map.of():hit.damage(),
                hit==null?Map.of():hit.shieldDamage(),tick);
        if (hit!=null && result.fraction()!=1 && result.fraction()>0) {
            // A zero-rate element cannot apply its status through a shield broken by another component.
            if (result.shield()!=null) hit.elements().keySet().removeIf(id -> result.shield().rate(id)==0);
            hit.damage().keySet().retainAll(hit.elements().keySet());
            hit.damage().replaceAll((id,value) -> value*result.fraction());
            var reaction = hit.trigger()!=null && !hit.elements().containsKey(hit.trigger()) ? null : hit.reaction();
            pending.put(event,new Pending(hit.source(),hit.target(),hit.elements(),reaction,reaction==null?null:hit.trigger(),
                    hit.power()*result.fraction(),hit.protection(),hit.damage(),hit.critical(),hit.environment(),hit.shieldDamage(),hit.attack()));
        }
        return new Absorbed(result.physical(),result.elemental(),result.fraction());
    }
    public String displayAfterShield(EntityDamageByEntityEvent event,String original,double fraction) {
        if (fraction==1 || original.isEmpty()) return original;
        var hit=pending.get(event);
        if (hit==null || fraction<=0) return "";
        return display(hit.elements(),hit.damage(),hit.critical());
    }
    private static String display(Map<String,Integer> levels,Map<String,Double> damage,Set<String> critical) {
        StringJoiner out=new StringJoiner(",");
        for (var part : damage.entrySet()) {
            String id=part.getKey();
            out.add(id+":"+levels.get(id)+":"+(Math.round(part.getValue()*10.0)/10.0)+(critical.contains(id)?":crit":""));
        }
        return out.toString();
    }
    private long tick;
    private final Map<UUID,ElementState> states = new HashMap<>();
    private final Map<EntityDamageByEntityEvent,Pending> pending = new IdentityHashMap<>();
    private final List<Zone> zones = new ArrayList<>();
    private final Set<UUID> secondary = new HashSet<>();

    public ElementEngine(Main plugin) {
        this.plugin = plugin;
        slowKey = new NamespacedKey(plugin,"element_slow");
        attackKey = new NamespacedKey(plugin,"element_fatigue");
    }
    public void start() {
        plugin.getServer().getPluginManager().registerEvents(this,plugin);
        plugin.getServer().getScheduler().runTaskTimer(plugin,this::advance,1,1);
    }
    public boolean reload() {
        try {
            ElementCatalog next = ElementCatalog.load(plugin);
            Tag<EntityType> undead = next.rules.enabled && next.rules.statusesEnabled ? resolveUndeadTypes() : null;
            clear();
            catalog = next;
            undeadTypes = undead;
            math = next.math;
            rules = next.rules;
            return true;
        } catch (RuntimeException ex) {
            plugin.getLogger().severe("elements/: " + ex.getMessage() + " — keeping previous rules. Run /mi validate.");
            return false;
        }
    }
    public void clear() {
        for (UUID id : states.keySet()) if (Bukkit.getEntity(id) instanceof LivingEntity target) removeModifiers(target);
        if (rules != null) rules.progress.clear();
        if (catalog != null) catalog.shields.clear();
        debugUntil.clear(); nextTrace.clear();
        expressions.clear();
        temporary.clear();
        procCooldowns.clear();
        states.clear();
        pending.clear();
        zones.clear();
    }
    public boolean secondary(Entity entity) { return secondary.contains(entity.getUniqueId()); }
    public boolean active() { return rules != null && rules.enabled; }
    private static boolean roll(double chance) { return ThreadLocalRandom.current().nextDouble(100) < chance; }
    private static double stat(LivingEntity entity,String key) {
        if (!(entity instanceof Player)) return 0;
        double result = PlayerCombatCache.getEffectiveByStatName(entity.getUniqueId(),key);
        return Double.isFinite(result) ? result : 0;
    }
    private Mode mode(LivingEntity target) {
        if (target instanceof Player) return rules.player;
        return rules.bosses.contains(target.getType().name()) || target.getScoreboardTags().contains(rules.bossTag) ? rules.boss : rules.monster;
    }
    private boolean has(Entity entity, Predicate<Status> predicate) {
        var state = states.get(entity.getUniqueId());
        if (state != null) for (var effect : state.statuses.values())
            if (effect.expires > tick && predicate.test(effect.rule)) return true;
        return false;
    }
    private double strongest(Entity entity,ToDoubleFunction<Status> property) {
        var state = states.get(entity.getUniqueId());
        double value = 0;
        if (state != null) for (var effect : state.statuses.values())
            if (effect.expires > tick) value = Math.max(value,property.applyAsDouble(effect.rule));
        return value;
    }
    public boolean silenced(Player player) { return has(player,Status::silence); }
    public double healing(LivingEntity target) { return 1 - strongest(target,Status::healingReduction); }
    public int buffLevel(Player target,int level) {
        return (int)Math.floor(level * (1 - strongest(target,Status::buffReduction)));
    }
    private double durationScale(LivingEntity source,LivingEntity target) {
        return durationScale(source,target,null);
    }
    private double durationScale(LivingEntity source,LivingEntity target,PlayerCombatCache.CombatStats attack) {
        double bonus = attackStat(attack,source,"status_duration"), resist = Math.clamp(stat(target,"status_resistance"),0,100);
        double scale = ElementMath.resisted(bonus,resist);
        return math.duration.enabled() ? Math.max(0,math.duration.evaluate(source,target,tick,scale,bonus,resist)) : scale;
    }
    private static LivingEntity attacker(Entity damager) {
        if (damager instanceof Projectile projectile && projectile.getShooter() instanceof LivingEntity shooter) return shooter;
        return damager instanceof LivingEntity living ? living : null;
    }
    private static final ElementGear EMPTY_GEAR = new ElementGear();
    private static double attackStat(PlayerCombatCache.CombatStats stats, LivingEntity source, String key) {
        if (stats == null || !(source instanceof Player)) return stat(source,key);
        double value = PlayerCombatCache.attackValue(source.getUniqueId(),stats,key,stats.elementStats.getOrDefault(key,0.0));
        return Double.isFinite(value) ? value : 0;
    }
    public Hit calculate(EntityDamageByEntityEvent event,LivingEntity source,LivingEntity target,
                         PlayerCombatCache.CombatStats attack,PlayerCombatCache.CombatStats victim,double curse,double physicalPool) {
        if ((attack == null || attack.weaponElementLevels.isEmpty()) && states.isEmpty() && temporary.isEmpty()
                && (attack == null || attack.gear.infusions.isEmpty())
                && (!active() || !rules.mobAttacks || !catalog.profiles.hasAttacks()))
            return new Hit(physicalPool,0,0,1,1,"");
        double armorBreak = strongest(target,Status::armorBreak);
        double incoming = 1 + strongest(target,Status::incoming);
        if (source == null || source instanceof Player && attack == null || source.equals(target))
            return new Hit(physicalPool,0,0,1-armorBreak,incoming,"");
        Map<String,Integer> levels;
        ElementGear gear;
        if (attack != null) {
            levels = attack.weaponElementLevels;
            gear = attack.gear;
        } else {
            if (!active() || !rules.mobAttacks || (!catalog.profiles.hasAttacks() && !temporary.containsKey(source.getUniqueId())))
                return new Hit(physicalPool,0,0,1-armorBreak,incoming,"");
            levels = catalog.profiles.attack(source);
            gear = EMPTY_GEAR;
        }
        if (levels.isEmpty() && gear.infusions.isEmpty() && !temporary.containsKey(source.getUniqueId()))
            return new Hit(physicalPool,0,0,1-armorBreak,incoming,"");
        var converted = convert(source,gear,physicalPool);
        if (levels.isEmpty() && converted.damage().isEmpty()) return new Hit(physicalPool,0,0,1-armorBreak,incoming,"");
        var protection = active() ? protection(target) : new ElementProfiles.Defense();
        EnvironmentRules.Result environment = null;
        var critical = new HashSet<String>();
        var state = states.get(target.getUniqueId());
        Mode mode = active() ? mode(target) : null;
        Map<String,Double> damage = new TreeMap<>();
        var shieldPool = mode != null && catalog.shields.enabled() ? catalog.shields.find(target,tick) : null;
        var barrier = shieldPool != null && shieldPool.active(tick) ? shieldPool.spec() : null;
        Map<String,Double> shieldDamage = barrier == null ? damage : new HashMap<>();
        Map<String,Integer> elements = new TreeMap<>();
        Map<String,Integer> defenses = new HashMap<>();
        if (victim != null) victim.elementDefenses.forEach((id,lv) ->
                defenses.merge(rules == null ? id : rules.canonical(id),lv,ElementCore::sumLevels));
        var sources = new TreeSet<>(levels.keySet());
        sources.addAll(converted.damage().keySet());
        Boolean undead = null;
        for (String id : sources) {
            String key = mode == null ? id : rules.canonical(id);
            if (protection.blocks(key) || (barrier != null && barrier.rate(key)==0)) continue;
            double shieldFactor = 1;
            var type = catalog == null ? null : catalog.types.get(id);
            if (type == null && catalog != null) continue;
            int level = Math.min(levels.getOrDefault(id,0),type == null ? Integer.MAX_VALUE : type.maxLevel());
            double bonus = attackStat(attack,source,"elemental_damage");
            if (mode != null) bonus += gear.damage.getOrDefault(key,0.0);
            double raw = converted.damage().getOrDefault(id,0.0);
            if (level > 0) {
                double base = type == null ? plugin.getElementConfig().getDouble(id+".base-damage",2) : type.base();
                double per = type == null ? plugin.getElementConfig().getDouble(id+".damage-per",5) : type.per();
                var formula = mode == null ? null : type.formula();
                double innate = base+level*per;
                if (formula != null) innate = formula.evaluate(source,target,tick,innate,base,level,per,bonus);
                if (formula != null && formula.usesBonus()) {
                    raw = raw * ElementMath.factor(bonus) + innate * curse;
                    bonus = 0;
                } else raw += innate*curse;
            }
            String defenseKey = rules == null ? id : rules.canonical(id);
            int matchingLevels = defenses.getOrDefault(defenseKey,0);
            double defense = stat(target,"elemental_defense");
            if (mode == null) {
                raw = ElementMath.basic(raw,bonus,defense,matchingLevels,
                        type == null ? 2.0 : type.defense(),type == null ? 90.0 : type.cap());
            } else {
                double resistance = defense + protection.resistance.getOrDefault(key,0.0)
                        + matchingLevels * type.defense();
                double pen = Math.max(0,attackStat(attack,source,"elemental_penetration"));
                double cap = type.cap();
                double adjusted = resistance - Math.min(Math.max(0,resistance),pen);
                if (math.resistance.enabled()) adjusted = math.resistance.evaluate(source,target,tick,adjusted,resistance,pen);
                double power = raw * ElementMath.factor(bonus);
                if (math.damage.enabled()) power = math.damage.evaluate(source,target,tick,power,raw,bonus,level);
                // The shield has its own weakness table. Only the overflow uses the target's resistance.
                if (barrier != null) shieldFactor = ElementMath.damage(1,0,adjusted,0,cap);
                raw = ElementMath.damage(power,0,adjusted,0,cap) * mode.damage();
                if (type.crit() && roll(attackStat(attack,source,"elemental_crit_chance") + type.chance())) {
                    double baseCrit = type.multiplier(), critDamage = attackStat(attack,source,"elemental_crit_damage");
                    double multiplier = baseCrit + critDamage / 100;
                    if (math.critical.enabled()) multiplier = math.critical.evaluate(source,target,tick,multiplier,baseCrit,critDamage);
                    raw *= Math.max(1,multiplier);
                    critical.add(key);
                }
                raw *= ElementMath.factor(strongest(target,s -> s.vulnerable().getOrDefault(key,0.0)));
                double undeadBonus = rules.undeadBonus(key);
                if (undeadBonus != 0) {
                    if (undead == null) undead = undeadTypes != null && undeadTypes.isTagged(target.getType());
                    if (undead) raw *= 1 + undeadBonus;
                }
            }
            if (environment == null) environment = active() ? catalog.environment.forHit(source,target,tick) : EnvironmentRules.Result.NONE;
            raw = ElementMath.safe(raw * incoming * environment.get(key).damage());
            if (raw <= 0) continue;
            damage.merge(key,raw,Double::sum);
            if (barrier != null && shieldFactor>0) shieldDamage.merge(key,raw/shieldFactor,Double::sum);
            elements.merge(key,level,ElementCore::sumLevels);
        }
        Reaction chosen = null;
        String trigger = null;
        double power = 0, physical = 0;
        if (mode != null && rules.reactionsEnabled && state != null && mode.reaction() > 0) {
            outer: for (Reaction reaction : rules.reactions) {
                if (protection.reactions.contains(reaction.id().toLowerCase(Locale.ROOT))) continue;
                for (String id : elements.keySet()) {
                    if (!state.ready(reaction,id,tick) || !roll(reaction.chance())) continue;
                    chosen = reaction;
                    trigger = id;
                    double points = Math.max(0,attackStat(attack,source,"elemental_mastery"));
                    double mastery = rules.mastery(points);
                    if (math.mastery.enabled()) mastery = math.mastery.evaluate(source,target,tick,mastery,points,rules.masteryBonus,rules.half);
                    double boost = attackStat(attack,source,"reaction_damage"), resist = Math.clamp(stat(target,"reaction_resistance"),0,100);
                    double fallback = damage.get(id)*mastery*ElementMath.resisted(boost,resist);
                    double reactionPower = math.reaction.enabled() ? math.reaction.evaluate(source,target,tick,fallback,damage.get(id),mastery,boost,resist) : fallback;
                    power = ElementMath.safe(reactionPower * mode.reaction());
                    double extra = power * reaction.bonus();
                    if (barrier != null && damage.get(id)>0) shieldDamage.merge(id,extra * shieldDamage.getOrDefault(id,0.0) / damage.get(id),Double::sum);
                    damage.merge(id,extra,Double::sum);
                    physical = power * reaction.physical();
                    break outer;
                }
            }
        }
        if (!elements.isEmpty() && (mode != null || !debugUntil.isEmpty())) pending.put(event,new Pending(source,target,elements,chosen,trigger,power,protection,damage,critical,environment,shieldDamage,attack));
        double total = 0;
        for (double value : damage.values()) total += value;
        boolean visible = plugin.getTextDisplayConfig().getBoolean("text-display.enabled",true)
                && plugin.getTextDisplayConfig().getBoolean("text-display.multi-element.enabled",true);
        return new Hit(converted.remaining(),ElementMath.safe(total),ElementMath.safe(physical),1-armorBreak,incoming,
                visible ? display(elements,damage,critical) : "");
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void accepted(EntityDamageByEntityEvent event) {
        Pending hit = pending.remove(event);
        var plan = active() ? catalog.shields.commit(event,tick) : null;
        if (event.isCancelled() || !(event.getEntity() instanceof LivingEntity victim) || secondary(victim)) return;
        if (hit == null && plan == null && debugUntil.isEmpty()) return;
        LivingEntity source = hit!=null ? hit.source() : attacker(event.getDamager());
        Player actor = source instanceof Player p ? p : null;
        trace(actor,victim,hit,plan,event.getFinalDamage());
        if (plan!=null) {
            var spec=plan.pool().spec();
            double left=Math.max(0,plan.pool().hp()-plan.spent());
            if (left==0) signal(ON_ELEMENT_SHIELD_BREAK,actor,victim,spec.id(),plan.spent(),false);
            String message=left==0?spec.broken():spec.progress();
            Player recipient = actor != null ? actor : victim instanceof Player p ? p : null;
            if (recipient!=null && rules.showBar && !message.isBlank()) rules.progress.show(recipient,message.replace("{name}",spec.name())
                    .replace("{value}",String.valueOf((long)Math.ceil(left))).replace("{max}",String.valueOf((long)spec.capacity())),left/spec.capacity(),tick);
            if (plan.through()==0) return;
        }
        if (hit == null || event.getFinalDamage() <= 0 || hit.target().isDead() || hit.elements().isEmpty()) return;
        var target = hit.target();
        if (!active()) return;
        if (rules.visuals) for (String key : hit.elements().keySet()) ElementCore.playEffect(target,key);
        boolean anyStatus = rules.statusesEnabled;
        if (!anyStatus && !rules.reactionsEnabled && !PassiveManager.getInstance().usesTrigger(ON_ELEMENT_HIT)
                && !PassiveManager.getInstance().usesTrigger(ON_ELEMENT_CRIT) && !PassiveManager.getInstance().usesTrigger(ON_ELEMENT_DAMAGED)
                && (actor==null || hit.attack()==null || hit.attack().gear.procs.isEmpty())) return;
        var state = states.computeIfAbsent(target.getUniqueId(),id -> new ElementState());
        var reaction = hit.reaction();
        if (reaction != null) {
            state.consume(reaction,hit.trigger(),tick,rules.cooldown);
            signal(ON_REACTION,hit.source(),target,reaction.id(),hit.power(),false);
            if (target instanceof Player p) signal(ON_REACTION_RECEIVED,p,hit.source(),reaction.id(),hit.power(),false);
        }
        Mode hitMode = mode(target);
        double duration = rules.statusesEnabled ? durationScale(hit.source(),target,hit.attack()) * hitMode.duration() : 0;
        double buildPower = attackStat(hit.attack(),hit.source(),"buildup_power"), buildResist = Math.clamp(stat(target,"buildup_resistance"),0,100);
        double fraction = 1;
        String progress = "", label = "", key = hit.trigger();
        for (var entry : hit.elements().entrySet()) {
            String id = entry.getKey();
            double dealt = hit.damage().get(id);
            boolean crit = hit.critical().contains(id);
            signal(ON_ELEMENT_HIT,hit.source(),target,id,dealt,crit);
            if (crit) signal(ON_ELEMENT_CRIT,hit.source(),target,id,dealt,true);
            if (target instanceof Player p) signal(ON_ELEMENT_DAMAGED,p,hit.source(),id,dealt,crit);
            var affinity = rules.affinities.get(id);
            if (affinity == null) continue;
            if (key == null) key = id;
            if (rules.reactionsEnabled && (reaction == null || !reaction.consume() || !id.equals(reaction.required(hit.trigger()))))
                state.auras.put(id,tick+rules.auraTicks);
            if (rules.statusesEnabled && affinity.status() != null && roll(affinity.chance())) {
                var effect = rules.statuses.get(affinity.status());
                double scale = duration * catalog.durations.getOrDefault(id,effect.duration()) / effect.duration();
                apply(state,target,hit.source(),hit.protection(),affinity.status(),scale);
            }
            if (!rules.buildupEnabled || !rules.statusesEnabled || affinity.full() == null || state.blocked(affinity.full(),tick) || duration <= 0 || hitMode.buildup()<=0) continue;
            if (hit.protection().statuses.contains(affinity.full())) continue;
            double threshold = hit.protection().thresholds.getOrDefault(id,affinity.threshold());
            double baseGain = (affinity.hit()+affinity.level()*entry.getValue())*ElementMath.resisted(buildPower,buildResist);
            double gain = math.buildup.enabled() ? math.buildup.evaluate(hit.source(),target,tick,baseGain,affinity.hit(),affinity.level(),entry.getValue(),buildPower,buildResist) : baseGain;
            double value = state.accumulate(id,affinity,ElementMath.safe(gain*hitMode.buildup()*hit.environment().get(id).buildup()),tick,threshold);
            if (value <= 0) continue;
            boolean full = value >= threshold;
            if (full) {
                full = apply(state,target,hit.source(),hit.protection(),affinity.full(),duration);
                if (full) signal(ON_BUILDUP_FULL,hit.source(),target,id,value,false);
            }
            if (actor != null && rules.showBar && (progress.isEmpty() || full || id.equals(hit.trigger()))) {
                key = id;
                fraction = value / threshold;
                progress = bar(value,threshold);
                label = full ? affinity.full() : "";
            }
        }
        if (reaction != null) {
            for (String id : reaction.clear()) state.statuses.remove(id);
            if (reaction.status() != null) apply(state,target,hit.source(),hit.protection(),reaction.status(),duration);
            if (reaction.drain() > 0) {
                LivingEntity owner = hit.source();
                double amount = Math.min(event.getFinalDamage(), hit.power()*reaction.drain()) * healing(owner);
                if (!owner.isDead()) owner.setHealth(Math.min(owner.getMaxHealth(),owner.getHealth()+amount));
            }
            Location center = target.getLocation().add(0,0.8,0);
            particles(center,reaction);
            if (reaction.zone() > 0) {
                if (zones.size() < rules.zoneLimit) zones.add(new Zone(hit.source().getUniqueId(),center,reaction,hit.power(),tick));
            } else if (rules.splashEnabled && (reaction.splash() > 0 || reaction.spread() != null)) {
                splash(hit.source(),center,target,reaction,hit.power());
            }
        }
        if (rules.splashEnabled && actor != null && hit.attack()!=null) for (var proc : hit.attack().gear.procs) {
            double power = hit.damage().getOrDefault(proc.trigger(),0.0);
            if (power <= 0 || !roll(proc.chance())) continue;
            var timers = procCooldowns.computeIfAbsent(hit.source().getUniqueId(),k -> new HashMap<>());
            if (timers.getOrDefault(proc.id(),0L) > tick) continue;
            timers.put(proc.id(),tick+proc.cooldown());
            var at = target.getLocation().add(0,0.8,0);
            particles(at,proc);
            splash(hit.source(),at,target,proc,power);
        }
        if (!state.statuses.isEmpty() || reaction!=null && !reaction.clear().isEmpty()) modifiers(target);
        if (state.empty(tick)) states.remove(target.getUniqueId(),state);
        if (actor != null && key != null && (reaction != null || !progress.isEmpty()) && rules.showBar) {
            String format = reaction == null ? rules.barText : rules.reactionText;
            String[] parts = progress.split(":",-1);
            String message = format.replace("{name}",reaction == null ? "" : reaction.name()).replace("{element}",key)
                    .replace("{bar}",parts[0]).replace("{status}",label).replace("{value}",parts.length>1?parts[1]:"")
                    .replace("{max}",parts.length>2?parts[2]:"");
            rules.progress.show(actor,message,fraction,tick);
        }
    }
    private String bar(double value,double max) {
        int width = rules.width;
        int filled = Math.clamp((int)(width*value/max),0,width);
        return "█".repeat(filled)+"░".repeat(width-filled)+":"+(int)value+":"+(int)max;
    }
    private boolean apply(ElementState state,LivingEntity target,LivingEntity owner,ElementProfiles.Defense protection,String status,double scale) {
        if (!rules.statusesEnabled || protection.statuses.contains(status) || !(scale > 0) || !Double.isFinite(scale)) return false;
        var effect = rules.statuses.get(status);
        Location loc = target.getLocation();
        boolean success = state.apply(effect,tick,Math.clamp(Math.round(effect.duration()*scale),0,72000),owner.getUniqueId(),loc.getX(),loc.getZ());
        if (success) signal(ON_STATUS_APPLY,owner,target,status,0,false);
        return success;
    }
    private void particles(Location at,Reaction rule) {
        if (rules.visuals && rule.particle() != null) at.getWorld().spawnParticle(rule.particle(),at,8,0.4,0.3,0.4,0.04);
    }
    private void splash(LivingEntity owner,Location center,LivingEntity primary,Reaction rule,double power) {
        Set<UUID> seen = new HashSet<>();
        seen.add(owner.getUniqueId());
        if (primary != null) seen.add(primary.getUniqueId());
        Location origin = center;
        int remaining = rule.targets();
        do {
            final Location at = origin;
            var nearby = new ArrayList<>(at.getWorld().getNearbyLivingEntities(at,rule.radius()));
            nearby.sort(Comparator.comparingDouble(e -> e.getLocation().distanceSquared(at)));
            boolean jumped = false;
            for (LivingEntity other : nearby) {
                if (other instanceof ArmorStand || !other.isValid() || other.isDead() || other.isInvulnerable()
                        || other.getLocation().distanceSquared(at) > rule.radius()*rule.radius() || !seen.add(other.getUniqueId())) continue;
                if (other instanceof Player && (!rules.secondaryPlayers || owner instanceof Player && !at.getWorld().getPVP())) continue;
                if (other instanceof Tameable pet && owner.equals(pet.getOwner())) continue;
                var resist = protection(other);
                if (resist.reactions.contains(rule.id().toLowerCase(Locale.ROOT)) || resist.blocks(rule.trigger())) continue;
                double amount = ElementMath.damage(rule.splash()*power,0,resist.resistance.getOrDefault(rule.trigger(),0.0),0,rules.maxDefense);
                if (rule.splash() > 0 && !deal(owner,other,amount)) continue;
                if (rules.statusesEnabled && rule.spread() != null && !other.isDead()) {
                    var state = states.computeIfAbsent(other.getUniqueId(),id -> new ElementState());
                    apply(state,other,owner,resist,rule.spread(),mode(other).duration()*durationScale(owner,other));
                    modifiers(other);
                }
                particles(other.getLocation().add(0,1,0),rule);
                if (--remaining == 0) return;
                if (rule.chain()) { origin = other.getLocation(); jumped = true; break; }
            }
            if (!jumped) return;
        } while (remaining > 0);
    }
    private boolean deal(LivingEntity owner,LivingEntity victim,double damage) {
        if (owner == null || owner.isDead() || !owner.isValid() || owner.getWorld() != victim.getWorld() || owner.equals(victim)
                || victim.hasMetadata("INVINCIBLE_STATUS") || victim.isDead() || !(damage > 0) || !Double.isFinite(damage)) return false;
        if (!secondary.add(victim.getUniqueId())) return false;
        double before = victim.getHealth()+victim.getAbsorptionAmount();
        try {
            victim.damage(damage,owner);
            return victim.getHealth()+victim.getAbsorptionAmount() < before;
        } finally { secondary.remove(victim.getUniqueId()); }
    }
    private static LivingEntity living(UUID uuid) {
        return Bukkit.getEntity(uuid) instanceof LivingEntity entity && entity.isValid() && !entity.isDead() ? entity : null;
    }
    // Status damage and callbacks may mutate the original maps. Snapshot references only when
    // work is due, and reuse the buffers on the server thread rather than allocating per mob/tick.
    private final ArrayList<UUID> tickIds = new ArrayList<>();
    private final ArrayList<ElementState.Active> tickStatuses = new ArrayList<>();

    private void advance() {
        tick++;
        if (!pending.isEmpty()) pending.clear();
        if (!active()) return;
        catalog.shields.advance();
        if (!debugUntil.isEmpty() && tick%20==0) {
            debugUntil.values().removeIf(until -> until<=tick);
            nextTrace.keySet().retainAll(debugUntil.keySet());
        }
        rules.progress.expire(tick);
        if (!temporary.isEmpty()) temporary.values().removeIf(map -> { map.values().removeIf(buff -> buff.expires() <= tick); return map.isEmpty(); });
        if (states.isEmpty() && zones.isEmpty()) return;
        boolean sweep = tick % 10 == 0;
        tickIds.clear();
        for (var entry : states.entrySet()) {
            var state = entry.getValue();
            if (sweep || !state.statuses.isEmpty()) tickIds.add(entry.getKey());
        }
        for (UUID id : tickIds) {
            var state = states.get(id);
            if (state == null) continue;
            if (state.statuses.isEmpty()) {
                if (tick % 10 == 0) {
                    state.expire(tick,rules);
                    if (state.empty(tick)) states.remove(id);
                }
                continue;
            }
            if (!(Bukkit.getEntity(id) instanceof LivingEntity entity) || !entity.isValid() || entity.isDead()) {
                states.remove(id); continue;
            }
            boolean changed = false;
            tickStatuses.clear();
            for (var status : state.statuses.values()) {
                if (status.expires <= tick || (status.rule.damage() > 0 && status.next <= tick)) tickStatuses.add(status);
            }
            for (var active : tickStatuses) {
                var rule = active.rule;
                if (rule.damage() > 0 && active.next <= tick && tick <= active.expires) {
                    active.next = tick + rule.interval();
                    boolean applies = true;
                    if (rule.movingOnly()) {
                        Location pos = entity.getLocation();
                        double dx = pos.getX()-active.x, dz = pos.getZ()-active.z;
                        active.x = pos.getX(); active.z = pos.getZ();
                        applies = dx*dx+dz*dz > 0.01;
                    }
                    if (applies) {
                        LivingEntity owner = living(active.owner);
                        if (owner != null) deal(owner,entity,rule.damage()*active.stacks);
                    }
                }
                if (active.expires <= tick && state.statuses.remove(rule.id(),active)) {
                    changed = true;
                    signal(ON_STATUS_EXPIRE,living(active.owner),entity,rule.id(),0,false);
                }
            }
            if (changed && !entity.isDead()) modifiers(entity);
            state.expire(tick,rules);
            if (state.empty(tick)) states.remove(id);
        }
        tickStatuses.clear();
        tickIds.clear();
        if (zones.isEmpty()) return;
        for (var zone : new ArrayList<>(zones)) {
            long age = tick-zone.start();
            var owner = living(zone.owner());
            var center = zone.center();
            if (owner == null || owner.getWorld() != center.getWorld() || age > zone.rule().zone()
                    || !center.getWorld().isChunkLoaded(center.getBlockX() >> 4,center.getBlockZ() >> 4)) {
                zones.remove(zone); continue;
            }
            if (age % zone.rule().interval() == 0) {
                particles(center,zone.rule());
                splash(owner,center,null,zone.rule(),zone.power());
            }
        }
    }
    private void modifiers(LivingEntity target) {
        change(target,PaperAttributes.MOVEMENT_SPEED,slowKey,strongest(target,Status::slow));
        change(target,PaperAttributes.ATTACK_SPEED,attackKey,strongest(target,Status::attackSlow));
    }
    private void removeModifiers(LivingEntity target) {
        change(target,PaperAttributes.MOVEMENT_SPEED,slowKey,0);
        change(target,PaperAttributes.ATTACK_SPEED,attackKey,0);
    }
    private void change(LivingEntity target,Attribute attribute,NamespacedKey key,double amount) {
        var instance = target.getAttribute(attribute);
        if (instance == null) return;
        var old = instance.getModifier(key);
        if (old != null && old.getAmount() == -amount) return;
        if (old != null) instance.removeModifier(old);
        if (amount > 0) instance.addTransientModifier(new AttributeModifier(key,-amount,AttributeModifier.Operation.MULTIPLY_SCALAR_1));
    }
    @EventHandler(ignoreCancelled = true)
    public void onRegain(EntityRegainHealthEvent event) {
        if (states.isEmpty() || !(event.getEntity() instanceof LivingEntity entity)) return;
        double factor = healing(entity);
        if (factor != 1) event.setAmount(event.getAmount()*factor);
    }
    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void disarm(EntityDamageByEntityEvent event) {
        if (states.isEmpty() || secondary(event.getEntity())) return;
        LivingEntity source = attacker(event.getDamager());
        if (source != null && has(source,Status::disarm)) event.setCancelled(true);
    }
    @EventHandler(ignoreCancelled = true)
    public void onMove(PlayerMoveEvent event) {
        if (!states.isEmpty() && !(event instanceof PlayerTeleportEvent) && event.hasChangedPosition() && has(event.getPlayer(),Status::root))
            event.setTo(lock(event.getFrom(),event.getTo()));
    }
    @EventHandler(ignoreCancelled = true)
    public void onMobMove(EntityMoveEvent event) {
        if (!states.isEmpty() && has(event.getEntity(),Status::root)) event.setTo(lock(event.getFrom(),event.getTo()));
    }
    private Location lock(Location from,Location to) {
        Location result = to.clone();
        result.setX(from.getX()); result.setZ(from.getZ());
        result.setY(Math.min(from.getY(),to.getY()));
        return result;
    }
    private void forget(LivingEntity entity) {
        if (catalog!=null) {
            catalog.shields.forget(entity.getUniqueId());
            catalog.environment.forget(entity.getUniqueId());
        }
        debugUntil.remove(entity.getUniqueId()); nextTrace.remove(entity.getUniqueId());
        temporary.remove(entity.getUniqueId());
        procCooldowns.remove(entity.getUniqueId());
        if (rules != null) rules.progress.remove(entity.getUniqueId());
        if (states.remove(entity.getUniqueId()) != null) removeModifiers(entity);
    }
    @EventHandler public void quit(PlayerQuitEvent e) {
        math.cache.forget(e.getPlayer().getUniqueId());
        forget(e.getPlayer());
    }
    @EventHandler public void death(EntityDeathEvent e) { forget(e.getEntity()); }
    @EventHandler public void unload(EntitiesUnloadEvent e) {
        for (Entity entity : e.getEntities()) if (entity instanceof LivingEntity living) forget(living);
    }
}
