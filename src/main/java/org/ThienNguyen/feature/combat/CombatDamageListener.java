package org.ThienNguyen.feature.combat;

import org.ThienNguyen.core.compat.PaperAttributes;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import org.ThienNguyen.Main;
import org.ThienNguyen.feature.ability.AbilityManager;
import org.ThienNguyen.feature.ability.IAbility;
import org.ThienNguyen.feature.passive.PassiveManager;
import org.ThienNguyen.feature.passive.mechanic.RevivalMechanic;
import org.ThienNguyen.feature.passive.trigger.PassiveTrigger;
import org.ThienNguyen.integration.MMOCORE;
import org.bukkit.Bukkit;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.metadata.FixedMetadataValue;

// class này xử lí các event về gây damage
// mọi logic gây damage ở đây
public class CombatDamageListener implements Listener {
    private final DefenseFormulas defense = new DefenseFormulas();
    private static Map<String, String> abilityTriggerCache = null;
    private final Random random = new Random();
    private final Map<UUID, Long> hitTriggerCooldown = new HashMap<>();
    private final String METADATA_CURSE = "CURSED_REDUCTION";
    private static final String METADATA_EXTRA_DAMAGE = "ABILITY_EXTRA_DAMAGE";
    private Double cachedCritMultiplierBase = null;
    private Double cachedCritDamageReductionCap = null;
    private Integer cachedDeepWoundDurationTicks = null;
    private Double cachedDamageReductionMin = null;
    private Double cachedDeathDamageThreshold = null;
    private Boolean mmoCoreEnabledCache = null;
    private int cooldownCleanupCounter = 0;
    // No strong projectile references: arrows can despawn without hitting anything.
    private final java.util.Map<Projectile,Shot> shots = new java.util.WeakHashMap<>();
    private record Shot(java.util.UUID shooter, PlayerCombatCache.CombatStats stats) {}

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void checkBow(org.bukkit.event.entity.EntityShootBowEvent event) {
        if (event.getEntity() instanceof Player player && event.getBow()!=null
                && !MMOCORE.canUse(player,event.getBow())) {
            event.setCancelled(true);
            player.sendMessage("§cBạn không đủ điều kiện sử dụng vũ khí này.");
        }
    }
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void captureShot(org.bukkit.event.entity.EntityShootBowEvent event) {
        if (!(event.getEntity() instanceof Player player) || !(event.getProjectile() instanceof Projectile projectile)) return;
        CombatCacheListener.flushPending(player);
        var stats = PlayerCombatCache.snapshot(PlayerCombatCache.getStats(player.getUniqueId()));
        shots.put(projectile,new Shot(player.getUniqueId(),stats));
    }
    private PlayerCombatCache.CombatStats shotStats(EntityDamageByEntityEvent event, Player source) {
        if (event.getDamager() instanceof Projectile projectile) {
            Shot shot = shots.get(projectile);
            if (shot != null && shot.shooter.equals(source.getUniqueId())) return shot.stats;
        }
        return null;
    }
    private static final int COOLDOWN_CLEANUP_INTERVAL = 200;
    private static final long COOLDOWN_ENTRY_TTL_MS = 5000L;
    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onDamage(EntityDamageByEntityEvent event) {
        if (!(event.getEntity() instanceof LivingEntity target)) return;
        var engine = Main.getInstance().elements();
        if (engine.secondary(target)) return;
        final double healthAtHitStart = target.getHealth();
        if (target.hasMetadata("THORNS_REFLECT")) {
            return;
        }
        if (event.getEntity().hasMetadata("passive_damage_skip")) {
            return;
        }
        if (target.hasMetadata("INVINCIBLE_STATUS")) {
            event.setCancelled(true);
            return;
        }
        double scriptDamage = 0;
        boolean isFromScript = false;
        boolean isFromAbility = false;
        if (target.hasMetadata("SKILL_DAMAGE_VALUE")) {
            scriptDamage = target.getMetadata("SKILL_DAMAGE_VALUE").get(0).asDouble();
            isFromScript = true;
            target.removeMetadata("SKILL_DAMAGE_VALUE", Main.getInstance());
        }
        if (target.hasMetadata("IS_ABILITY") || target.hasMetadata("IS_SKILL_PROCESS")) {
            isFromAbility = true;
            if (target.hasMetadata("IS_ABILITY")) target.removeMetadata("IS_ABILITY", Main.getInstance());
            if (target.hasMetadata("IS_SKILL_PROCESS")) target.removeMetadata("IS_SKILL_PROCESS", Main.getInstance());
        }
        if (isFromAbility) {
            double damageToDisplay = isFromScript ? scriptDamage : event.getDamage();
            TextDisplayManager.setNormalDamage(target, damageToDisplay);
            TextDisplayManager.displayAll(target);
        }
        if (!isFromScript && isFromAbility) {
            return;
        }
        boolean isFromThorns = false;
        boolean isSkillDamage = target.hasMetadata("SKILL_DAMAGE_PROCESSED");
        Player attacker = null;
        if (event.getDamager() instanceof Player p) {
            attacker = p;
        } else if (event.getDamager() instanceof Projectile projectile) {
            if (projectile.getShooter() instanceof Player p) {
                attacker = p;
            }
        }
        if (!isFromScript && event.getDamager().hasMetadata("DISARMED_STATUS") && !isFromAbility) {
            event.setCancelled(true);
            if (attacker != null) attacker.sendActionBar("§c§l✖ Bạn đang bị tước vũ khí!");
            return;
        }
        if (!isFromScript && event.getDamager().hasMetadata("STUNNED_STATUS") && !isFromAbility) {
            event.setCancelled(true);
            if (attacker != null) attacker.sendActionBar("§c§l✖ Bạn đang bị choáng!");
            return;
        }
        boolean isBasicAttack = attacker != null && !isFromScript && !isFromAbility && !isSkillDamage;
        var shot = isBasicAttack ? shotStats(event,attacker) : null;
        if (isBasicAttack && shot == null) CombatCacheListener.flushPending(attacker);
        if (target instanceof Player defender) CombatCacheListener.flushPending(defender);
        if (isBasicAttack && shot == null && isMmoCoreEnabled()) {
            ItemStack weapon = attacker.getInventory().getItemInMainHand();
            if (weapon != null && !weapon.getType().isAir()) {
                if (!MMOCORE.canUse(attacker, weapon)) {
                    event.setCancelled(true);
                    attacker.sendMessage("§cNo Level !:)");
                    return;
                }
            }
        }
        double curseMultiplier = 1.0;
        if (event.getDamager().hasMetadata(METADATA_CURSE)) {
            double reductionPercent = event.getDamager().getMetadata(METADATA_CURSE).get(0).asDouble();
            curseMultiplier = Math.max(0.1, 1.0 - (Math.min(90.0, reductionPercent) / 100.0));
        }
        double currentDamage = isFromScript ? scriptDamage : event.getDamage();
        if (isFromScript && attacker != null) {
            PlayerCombatCache.CombatStats casterStats = PlayerCombatCache.getStats(attacker.getUniqueId());
            double effCasterMagicDamage = PlayerCombatCache.forHit(
                    attacker.getUniqueId(), "magic_damage", casterStats.totalMagicDamage);
            currentDamage += effCasterMagicDamage * curseMultiplier;
        }
        double damageBeforeReduction = currentDamage;
        PlayerCombatCache.CombatStats attackerStats = null;
        PlayerCombatCache.CombatStats victimStats = (target instanceof Player targetAsPlayer)
                ? PlayerCombatCache.getStats(targetAsPlayer.getUniqueId()) : null;

        double effAttackerCritChance = 0.0;
        double effAttackerCritDamage = 0.0;
        boolean isCritHit = false;
        double effVictimDodgeRate = 0.0;
        double effAttackerMagicDamage = 0.0;
        TextDisplayManager.clearDisplayData(target);
        if (isBasicAttack) {
            attackerStats = shot == null ? PlayerCombatCache.getStats(attacker.getUniqueId()) : shot;
            java.util.UUID attackerUuid = attacker.getUniqueId();
            if (event.getDamager() instanceof Projectile) {
                currentDamage += PlayerCombatCache.attackValue(attackerUuid, attackerStats, "bow_damage", attackerStats.totalBowDamage);
            }
            // Sample once for the entire hit. Crit, elements, mitigation and display reuse currentDamage.
            double bonusDamage = PlayerCombatCache.attackValue(attackerUuid, attackerStats, "damage", attackerStats.totalBonusDmg);
            currentDamage += bonusDamage * curseMultiplier;
            double pvpPveMultiplier = (target instanceof Player)
                    ? PlayerCombatCache.attackValue(attackerUuid, attackerStats, "pvp_damage", attackerStats.totalPvpBonus)
                    : PlayerCombatCache.attackValue(attackerUuid, attackerStats, "pve_damage", attackerStats.totalPveBonus);
            currentDamage *= (1 + pvpPveMultiplier / 100.0);
            currentDamage *= (1 + PlayerCombatCache.attackValue(attackerUuid, attackerStats, "all_damage", attackerStats.totalAllDamage) / 100.0);
            effAttackerCritChance = PlayerCombatCache.attackValue(attackerUuid, attackerStats, "critical_chance", attackerStats.totalCritChance);
            effAttackerCritDamage = PlayerCombatCache.attackValue(attackerUuid, attackerStats, "critical_damage", attackerStats.totalCritDamage);
            if (random.nextDouble() * 100 <= effAttackerCritChance) {
                double baseCritMult = getCritMultiplierBase();
                double critMultiplier = baseCritMult + (effAttackerCritDamage / 100.0);
                if (target instanceof Player victimForCrit) {
                    double effectiveCritDmgReduction = PlayerCombatCache.getEffective(
                            victimForCrit.getUniqueId(), "crit_damage_reduction",
                            victimStats != null ? victimStats.totalCritDamageReduction : 0.0);
                    if (effectiveCritDmgReduction > 0) {
                        double maxReduction = getCritDamageReductionCap();
                        double reduction = Math.min(effectiveCritDmgReduction, maxReduction) / 100.0;
                        critMultiplier = Math.max(1.0, critMultiplier * (1.0 - reduction / 100.0));
                    }
                }
                currentDamage *= critMultiplier;
                isCritHit = true;
                TextDisplayManager.setLastHitCrit(target);
                CritEffectManager.playCritEffect(target);
            }
            double effectiveDeepWound = PlayerCombatCache.attackValue(attackerUuid, attackerStats, "deep_wound", attackerStats.totalDeepWound);
            if (effectiveDeepWound > 0) {
                int durationTicks = getDeepWoundDurationTicks();
                double existing = target.hasMetadata("DEEP_WOUND_REDUCTION")
                        ? target.getMetadata("DEEP_WOUND_REDUCTION").get(0).asDouble() : 0.0;
                double newVal = Math.max(existing, Math.min(effectiveDeepWound, 100.0));
                target.setMetadata("DEEP_WOUND_REDUCTION", new FixedMetadataValue(Main.getInstance(), newVal));
                if (target.hasMetadata("DEEP_WOUND_TASK")) {
                    Bukkit.getScheduler().cancelTask(target.getMetadata("DEEP_WOUND_TASK").get(0).asInt());
                    target.removeMetadata("DEEP_WOUND_TASK", Main.getInstance());
                }
                int taskId = Bukkit.getScheduler().runTaskLater(Main.getInstance(), () -> {
                    target.removeMetadata("DEEP_WOUND_REDUCTION", Main.getInstance());
                    target.removeMetadata("DEEP_WOUND_TASK", Main.getInstance());
                }, durationTicks).getTaskId();
                target.setMetadata("DEEP_WOUND_TASK", new FixedMetadataValue(Main.getInstance(), taskId));
            }
            damageBeforeReduction = currentDamage;
            effAttackerMagicDamage = PlayerCombatCache.attackValue(attackerUuid, attackerStats, "magic_damage", attackerStats.totalMagicDamage);
            double magicDmgForAbility = effAttackerMagicDamage * curseMultiplier;
            double totalPowerForAbility = currentDamage + magicDmgForAbility;
            handleCachedAbilities(attacker, target, attackerStats.bestAbilities, totalPowerForAbility, "attack");
            handleCachedAbilities(attacker, target, attackerStats.bestAbilities, totalPowerForAbility, "attack_self");
        } else {
            damageBeforeReduction = currentDamage;
        }
        boolean isSkillLikeDamage = isFromScript || isFromAbility || isSkillDamage;
        LivingEntity origin = event.getDamager() instanceof LivingEntity direct ? direct
                : event.getDamager() instanceof Projectile launched && launched.getShooter() instanceof LivingEntity shooter ? shooter : null;
        boolean isMobOrBasicAttack = (isBasicAttack || (origin != null && attacker == null))
                && !isFromScript && !isFromAbility && !isSkillDamage;
        var elemental = engine.calculate(event, isMobOrBasicAttack ? origin : null, target, attackerStats, victimStats, curseMultiplier, currentDamage);
        currentDamage = elemental.remaining() * elemental.incoming() + elemental.physical();
        if (isMobOrBasicAttack && target instanceof Player victim) {
            java.util.UUID victimUuid = victim.getUniqueId();
            effVictimDodgeRate = (victimStats != null)
                    ? PlayerCombatCache.forHit(victimUuid, "dodge_rate", victimStats.totalDodge) : 0;
            double attackerAccuracy = (attackerStats != null)
                    ? PlayerCombatCache.attackValue(attacker.getUniqueId(), attackerStats, "accuracy", attackerStats.totalAccuracy) : 0.0;
            double finalDodgeChance = Math.max(0, effVictimDodgeRate - attackerAccuracy);
            if (random.nextDouble() * 100 <= finalDodgeChance) {
                TextDisplayManager.setSpecialStatus(target, "DODGE");
                event.setCancelled(true);
                TextDisplayManager.displayAll(target);
                return;
            }
            double blockChance = (victimStats != null)
                    ? PlayerCombatCache.forHit(victimUuid, "block_rate", victimStats.totalBlock) : 0;
            if (random.nextDouble() * 100 <= blockChance) {
                TextDisplayManager.setSpecialStatus(target, "BLOCK");
                event.setCancelled(true);
                TextDisplayManager.displayAll(target);
                return;
            }
            boolean isAttackerAPlayer = (attacker != null);
            double defMultiplier = isAttackerAPlayer
                    ? PlayerCombatCache.forHit(victimUuid, "pvp_defense", victimStats != null ? victimStats.totalPvpDef : 0.0)
                    : PlayerCombatCache.forHit(victimUuid, "pve_defense", victimStats != null ? victimStats.totalPveDef : 0.0);
            currentDamage *= Math.max(0, 1 - defMultiplier / 100.0);
            double allDefPercent = victimStats != null ? PlayerCombatCache.forHit(victimUuid, "all_defense", victimStats.totalAllDefense) : 0.0;
            if (allDefPercent >= 100.0) {
                currentDamage = 0;
            } else {
                currentDamage *= Math.max(0, 1 - allDefPercent / 100.0);
            }
            double finalArmor = victimStats != null ? PlayerCombatCache.forHit(victimUuid, "armor", victimStats.totalArmor) : 0.0;
            if (attackerStats != null && isAttackerAPlayer) {
                java.util.UUID atkUuid = attacker.getUniqueId();
                double effectiveArmorPen = PlayerCombatCache.attackValue(atkUuid, attackerStats, "armor_pen", attackerStats.totalArmorPen);
                double effectivePenetration = PlayerCombatCache.attackValue(atkUuid, attackerStats, "penetration", attackerStats.totalPenetration);
                double armorAfterFlatPen = Math.max(0, finalArmor - effectiveArmorPen);
                finalArmor = armorAfterFlatPen * Math.max(0, 1 - effectivePenetration / 100.0);
            }
            finalArmor *= elemental.armorMultiplier();
            currentDamage = engine.defenseFormula(false,attacker,target,currentDamage,finalArmor,defense.armor(currentDamage,finalArmor));
            double effectiveDamageReduction = (victimStats != null)
                    ? PlayerCombatCache.forHit(victimUuid, "damage_reduction", victimStats.totalDamageReduction) : 0.0;
            if (currentDamage > 0 && effectiveDamageReduction > 0) {
                double minDamage = getDamageReductionMin();
                currentDamage = Math.min(currentDamage, Math.max(minDamage, currentDamage - effectiveDamageReduction));
            }
            if (event.getDamager() instanceof LivingEntity attackerEntity && victimStats != null) {
                handleCachedAbilities(victim, attackerEntity, victimStats.bestAbilities, currentDamage, "defense");
                handleCachedAbilities(victim, attackerEntity, victimStats.bestAbilities, currentDamage, "defense_self");
            }
        } else if (isSkillLikeDamage && target instanceof Player magicVictim) {
            double effectiveMagicDef = (victimStats != null)
                    ? PlayerCombatCache.forHit(magicVictim.getUniqueId(), "magic_defense", victimStats.totalMagicDefense)
                    : 0.0;
            currentDamage = engine.defenseFormula(true,attacker,target,currentDamage,effectiveMagicDef,defense.magic(currentDamage,effectiveMagicDef));
        }
        double extraFromAbilities = 0.0;
        if (target.hasMetadata(METADATA_EXTRA_DAMAGE)) {
            extraFromAbilities = target.getMetadata(METADATA_EXTRA_DAMAGE).get(0).asDouble();
            target.removeMetadata(METADATA_EXTRA_DAMAGE, Main.getInstance());
        }
        double trueDmg = (attackerStats != null)
                ? PlayerCombatCache.attackValue(attacker.getUniqueId(), attackerStats, "true_damage", attackerStats.totalTrueDamage)
                : 0.0;
        double finalMagicDmg = 0.0;
        double effectiveDeathDamage = (attackerStats != null)
                ? PlayerCombatCache.attackValue(attacker.getUniqueId(), attackerStats, "death_damage", attackerStats.totalDeathDamage)
                : 0.0;
        double finalDeathDmg = 0.0;
        if (attackerStats != null && effectiveDeathDamage > 0) {
            double threshold = getDeathDamageThreshold();
            double maxHealth = target.getAttribute(PaperAttributes.MAX_HEALTH).getValue();
            double currentHealthPercent = (target.getHealth() / maxHealth) * 100.0;
            if (currentHealthPercent <= threshold) {
                finalDeathDmg = effectiveDeathDamage * curseMultiplier;
                target.setMetadata("IS_DEATH_STRIKE", new FixedMetadataValue(Main.getInstance(), true));
            }
        }
        double finalElementDamage = elemental.damage()
                + (attackerStats != null ? attackerStats.totalElementDamage * curseMultiplier : 0.0);
        double finalPhysicalDmg = Math.max(0, currentDamage) + extraFromAbilities;
        var passage = engine.shield(event,target,finalPhysicalDmg,finalElementDamage);
        finalPhysicalDmg = passage.physical();
        finalElementDamage = passage.elemental();
        double theoreticalTotal = finalPhysicalDmg + finalElementDamage + trueDmg + finalDeathDmg + finalMagicDmg;
        TextDisplayManager.setMagicDamage(target, finalMagicDmg);
        if (finalElementDamage > 0 && !elemental.display().isEmpty()) {
            TextDisplayManager.setElementsData(target, engine.displayAfterShield(event,elemental.display(),passage.fraction()));
        }
        event.setDamage(theoreticalTotal);
        if (passage.fraction()==0 && theoreticalTotal==0) return;
        final Player attackerFinal = attacker;
        final boolean isCritForPassive = isCritHit;
        boolean isFatalBlows = target instanceof org.bukkit.entity.LivingEntity livingTarget
                && theoreticalTotal >= livingTarget.getHealth();
        if (attackerFinal != null) {
            long now = System.currentTimeMillis();
            UUID targetKey = target.getUniqueId();
            if (hitTriggerCooldown.getOrDefault(targetKey, 0L) + 500 <= now) {
                hitTriggerCooldown.put(targetKey, now);
                if (++cooldownCleanupCounter >= COOLDOWN_CLEANUP_INTERVAL) {
                    cooldownCleanupCounter = 0;
                    long cutoff = now - COOLDOWN_ENTRY_TTL_MS;
                    hitTriggerCooldown.entrySet().removeIf(entry -> entry.getValue() < cutoff);
                }
                if (target instanceof Player victimPlayerPassive) {
                    PassiveManager.getInstance().trigger(
                            PassiveTrigger.ON_HIT,
                            attackerFinal, victimPlayerPassive, theoreticalTotal, isCritForPassive, event
                    );
                } else {
                    PassiveManager.getInstance().trigger(
                            PassiveTrigger.ON_HIT,
                            attackerFinal, target, theoreticalTotal, isCritForPassive, event
                    );
                }
            }
        } else if (attackerFinal != null) {
            PassiveManager.getInstance().trigger(
                    PassiveTrigger.ON_HIT,
                    attackerFinal, target, theoreticalTotal, isCritForPassive, event
            );
        }
        if (target instanceof Player victimAsActor) {
            LivingEntity damageSource = (event.getDamager() instanceof LivingEntity le) ? le : null;
            PassiveManager.getInstance().trigger(
                    PassiveTrigger.ON_TAKE_DAMAGE,
                    victimAsActor, damageSource, theoreticalTotal, false, event
            );
        }
        if (attackerFinal != null && isFatalBlows) {
            PassiveManager.getInstance().trigger(
                    PassiveTrigger.ON_KILL,
                    attackerFinal,
                    target,
                    theoreticalTotal, false, event
            );
        }
        if (isBasicAttack && !isFromThorns && damageBeforeReduction > 0) {
            double effectiveThorns = (victimStats != null && target instanceof Player thornsVictim)
                    ? PlayerCombatCache.forHit(thornsVictim.getUniqueId(), "thorns", victimStats.totalThorns) : 0.0;
            if (effectiveThorns > 0 && event.getDamager() instanceof LivingEntity attackerEntity) {
                double reflected = damageBeforeReduction * (effectiveThorns / 100.0);
                if (reflected > 0) {
                    attackerEntity.setMetadata("THORNS_REFLECT", new FixedMetadataValue(Main.getInstance(), true));
                    try {
                        attackerEntity.damage(reflected, target);
                    } finally {
                        attackerEntity.removeMetadata("THORNS_REFLECT", Main.getInstance());
                    }
                }
            }
            double effectiveLifesteal = (attackerStats != null && attacker != null)
                    ? PlayerCombatCache.attackValue(attacker.getUniqueId(), attackerStats, "lifesteal", attackerStats.totalLifesteal) : 0.0;
            if (effectiveLifesteal > 0 && attacker != null && theoreticalTotal > 0) {
                applyLifesteal(attacker, theoreticalTotal, effectiveLifesteal);
            }
        }
        double displayPhysicalFinal = finalPhysicalDmg;
        if (finalDeathDmg > 0) {
            displayPhysicalFinal += finalDeathDmg;
            target.setMetadata("IS_DEATH_STRIKE_HIT", new FixedMetadataValue(Main.getInstance(), true));
        }
        final double fPhysical = displayPhysicalFinal;
        final double fTrue = trueDmg;
        final double fMagic = finalMagicDmg;
        boolean isFatalBlow = (target.getHealth() - theoreticalTotal) <= 0;
        double displayNormal = fPhysical;
        double displayTrue = fTrue;
        double displayMagic = fMagic;
        boolean hadPendingDisplay = TextDisplayManager.isPending(target);
        if (!hadPendingDisplay) {
            TextDisplayManager.setHealthBeforeHit(target, healthAtHitStart);
        }
        if (hadPendingDisplay) {
            displayNormal += TextDisplayManager.getNormalDamage(target);
            displayTrue += TextDisplayManager.getTrueDamage(target);
            displayMagic += TextDisplayManager.getMagicDamage(target);
        }
        TextDisplayManager.setNormalDamage(target, displayNormal);
        TextDisplayManager.setTrueDamage(target, displayTrue);
        TextDisplayManager.setMagicDamage(target, displayMagic);
        if (isFatalBlow) {
            TextDisplayManager.displayAll(target);
        } else {
            if (!hadPendingDisplay) {
                TextDisplayManager.setPending(target);
            }
            Bukkit.getScheduler().runTask(Main.getInstance(), () -> {
                if (target == null || !target.isValid() || target.isDead()) return;
                Double healthBeforeHit = TextDisplayManager.getHealthBeforeHit(target);
                if (healthBeforeHit != null) {
                    double actualDamage = Math.max(0, healthBeforeHit - target.getHealth());
                    TextDisplayManager.scaleDisplayToActualDamage(target, actualDamage);
                }
                TextDisplayManager.displayAll(target);
                TextDisplayManager.clearPending(target);
            });
        }
    }
    /**
     * Xử lý sát thương từ nguồn không rõ (poison, fall, void, burn, custom skill,...)
     * Áp dụng cho cả Player và Mob
     */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onUnknownDamage(EntityDamageEvent event) {
        if (event instanceof EntityDamageByEntityEvent) return; // Đã xử lý ở event chính
        if (!(event.getEntity() instanceof LivingEntity target)) return;
        if (event.getFinalDamage() <= 0) return;
        if (target.hasMetadata("INVINCIBLE_STATUS")) {
            event.setCancelled(true);
            return;
        }
        if (target instanceof Player selfDamagedPlayer) {
            PassiveManager.getInstance().trigger(
                    PassiveTrigger.ON_TAKE_DAMAGE,
                    selfDamagedPlayer, selfDamagedPlayer, event.getFinalDamage(), false
            );
        }
        clearDisplayMetadata(target);
        double damage = event.getFinalDamage();
        TextDisplayManager.setNormalDamage(target, damage);
        TextDisplayManager.setTrueDamage(target, 0);
        TextDisplayManager.setMagicDamage(target, 0);
        boolean isFatal = (target.getHealth() - damage) <= 0;
        if (isFatal) {
            TextDisplayManager.displayAll(target);
        } else {
            Bukkit.getScheduler().runTask(Main.getInstance(), () -> {
                if (target.isValid() && !target.isDead()) {
                    TextDisplayManager.displayAll(target);
                }
            });
        }
    }
    /**
     * REVIVE_ARMED: chặn đòn chí mạng lên Player đang được "vũ khí hộ mệnh" bảo vệ
     * (StatusMechanic... không, cụ thể là RevivalMechanic — type: REVIVE) và hồi sinh
     * thay vì để họ chết thật.
     *
     * Đăng ký trên EntityDamageEvent (KHÔNG phải EntityDamageByEntityEvent) ở priority
     * MONITOR để bắt được CẢ 2 nguồn damage — entity tấn công lẫn môi trường (fall/fire/
     * poison/void/...) — giống cách onUnknownDamage() ở trên đã làm, nhưng KHÔNG cần guard
     * "instanceof EntityDamageByEntityEvent" vì logic revive ở đây độc lập hoàn toàn với
     * logic hiển thị/tính damage của 2 handler kia — không có gì để double-xử lý cả.
     *
     * MONITOR chạy sau khi onDamage()/onUnknownDamage() đã tính xong final damage (kể cả
     * damage đã bị custom combat system ở trên ghi đè qua event.setDamage()), nên
     * event.getFinalDamage() ở đây phản ánh đúng số damage THẬT SẼ trừ vào máu.
     */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onFatalDamageRevive(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        if (!player.hasMetadata("REVIVE_ARMED")) return;
        boolean wouldBeFatal = (player.getHealth() - event.getFinalDamage()) <= 0;
        if (!wouldBeFatal) return;
        event.setCancelled(true);
        if (!player.hasMetadata("REVIVE_MECHANIC_REF")) return; // an toàn — không nên xảy ra
        Object ref = player.getMetadata("REVIVE_MECHANIC_REF").get(0).value();
        if (ref instanceof RevivalMechanic mechanic) {
            mechanic.onRevive(player);
        }
    }
    private void clearDisplayMetadata(LivingEntity target) {
        TextDisplayManager.clearDisplayData(target);
    }
    /**
     * HÀM QUAN TRỌNG: Cung cấp dữ liệu cho PlaceholderAPI (Sửa lỗi BUILD FAILURE)
     */
    public static Map<String, Double> calculateFullStaticStats(Player player) {
        Map<String, Double> stats = new HashMap<>();
        PlayerCombatCache.CombatStats cached = PlayerCombatCache.getStats(player.getUniqueId());
        java.util.UUID uuid = player.getUniqueId();
        double effBonusDmg   = PlayerCombatCache.getEffective(uuid, "damage", cached.totalBonusDmg);
        double effTrueDmg    = PlayerCombatCache.getEffective(uuid, "true_damage", cached.totalTrueDamage);
        double effCritChance = PlayerCombatCache.getEffective(uuid, "critical_chance", cached.totalCritChance);
        double effCritDamage = PlayerCombatCache.getEffective(uuid, "critical_damage", cached.totalCritDamage);
        double effArmor      = PlayerCombatCache.getEffective(uuid, "armor", cached.totalArmor);
        double effDodge      = PlayerCombatCache.getEffective(uuid, "dodge_rate", cached.totalDodge);
        double effBlock      = PlayerCombatCache.getEffective(uuid, "block_rate", cached.totalBlock);
        double effThorns     = PlayerCombatCache.getEffective(uuid, "thorns", cached.totalThorns);
        double effLifesteal  = PlayerCombatCache.getEffective(uuid, "lifesteal", cached.totalLifesteal);
        double baseTotal = effBonusDmg + effTrueDmg + cached.totalElementDamage;
        stats.put("base", baseTotal);
        stats.put("chance", effCritChance);
        stats.put("damage", effCritDamage);
        stats.put("element", cached.totalElementDamage);
        stats.put("armor", effArmor);
        stats.put("dodge", effDodge);
        stats.put("block", effBlock);
        stats.put("thorns", effThorns);
        stats.put("lifesteal", effLifesteal);
        return stats;
    }
    public static void reloadAbilityTriggerCache() {
        abilityTriggerCache = new HashMap<>();
        var section = Main.getInstance().getAbilityTargetConfig().getConfigurationSection("Abilities");
        if (section != null) {
            for (String key : section.getKeys(false)) {
                abilityTriggerCache.put(key.toUpperCase(), section.getString(key, "attack"));
            }
        }
    }
    private void handleCachedAbilities(Player player, LivingEntity opponent, Map<String, double[]> abilities, double damage, String triggerType) {
        if (abilities == null || abilities.isEmpty()) return;
        if (abilityTriggerCache == null) reloadAbilityTriggerCache();
        if (Main.getInstance().elements().silenced(player)) return;
        for (Map.Entry<String, double[]> entry : abilities.entrySet()) {
            String abilityName = entry.getKey();
            double[] data = entry.getValue();
            String configTrigger = abilityTriggerCache.getOrDefault(abilityName, "attack");
            if (!configTrigger.equalsIgnoreCase(triggerType)) continue;
            if (random.nextDouble() * 100 <= data[1]) {
                IAbility ability = AbilityManager.getAbility(abilityName);
                if (ability != null) {
                    LivingEntity finalTarget = configTrigger.toLowerCase().endsWith("_self") ? player : opponent;
                    ability.execute(player, finalTarget, (int) data[0], damage);
                }
            }
        }
    }
    private void applyLifesteal(Player player, double damage, double percent) {
        double heal = damage * (percent / 100.0);
        if (player.hasMetadata("DEEP_WOUND_REDUCTION")) {
            double reduction = player.getMetadata("DEEP_WOUND_REDUCTION").get(0).asDouble();
            heal *= Math.max(0.0, 1.0 - (reduction / 100.0));
        }
        double maxHp = player.getAttribute(PaperAttributes.MAX_HEALTH).getValue();
        player.setHealth(Math.min(maxHp, player.getHealth() + heal * Main.getInstance().elements().healing(player)));
    }
    private boolean isMmoCoreEnabled() {
        if (mmoCoreEnabledCache == null) {
            mmoCoreEnabledCache = Bukkit.getPluginManager().isPluginEnabled("MMOCore");
        }
        return mmoCoreEnabledCache;
    }
    private double getCritMultiplierBase() {
        if (cachedCritMultiplierBase == null) {
            cachedCritMultiplierBase = Main.getInstance().getCustomListenerConfig().getDouble("crit-multiplier", 1.5);
        }
        return cachedCritMultiplierBase;
    }
    private double getCritDamageReductionCap() {
        if (cachedCritDamageReductionCap == null) {
            cachedCritDamageReductionCap = Main.getInstance().getCustomListenerConfig().getDouble("crit-damage-reduction-cap", 80.0);
        }
        return cachedCritDamageReductionCap;
    }
    private int getDeepWoundDurationTicks() {
        if (cachedDeepWoundDurationTicks == null) {
            cachedDeepWoundDurationTicks = Main.getInstance().getCustomListenerConfig().getInt("deep-wound-duration-ticks", 60);
        }
        return cachedDeepWoundDurationTicks;
    }
    private double getDamageReductionMin() {
        if (cachedDamageReductionMin == null) {
            cachedDamageReductionMin = Main.getInstance().getCustomListenerConfig().getDouble("damage-reduction-min", 1.0);
        }
        return cachedDamageReductionMin;
    }
    private double getDeathDamageThreshold() {
        if (cachedDeathDamageThreshold == null) {
            cachedDeathDamageThreshold = Main.getInstance().getCustomListenerConfig().getDouble("death-damage-threshold", 50.0);
        }
        return cachedDeathDamageThreshold;
    }
    public static CombatDamageListener instance;
    public CombatDamageListener() {
        instance = this;
    }
    public static void resetFormulaCache() {
        if (instance != null) {
            instance.defense.reset();
            instance.cachedCritMultiplierBase = null;
            instance.cachedCritDamageReductionCap = null;
            instance.cachedDeepWoundDurationTicks = null;
            instance.cachedDamageReductionMin = null;
            instance.cachedDeathDamageThreshold = null;
            instance.mmoCoreEnabledCache = null;
        }
    }
}
