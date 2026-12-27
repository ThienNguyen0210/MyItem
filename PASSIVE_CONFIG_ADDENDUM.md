## Addendum — Behaviors not obvious from the tables above (verified against source)

### 1. BUFF_STAT does NOT stack with itself
Buffs are stored under the key `playerUUID:stat`. Applying `BUFF_STAT` for a stat that already has an active buff **replaces** the old buff (the old amount is removed and its timer cancelled). Two `BUFF_STAT` actions on the same `stat` never add up; the last one wins.

To build "+5% per stack", write the **total** for each stack count in each milestone:

```yaml
milestones:
  "1": [{type: BUFF_STAT, target: SELF, stat: damage, amount: "%myitem_stats_damage% * 0.05", duration-seconds: "6"}]
  "2": [{type: BUFF_STAT, target: SELF, stat: damage, amount: "%myitem_stats_damage% * 0.10", duration-seconds: "6"}]
  # amount = base * rate * N
```

BUFF_STAT is always a **flat addition** to the stat. There is no percent mode. For a percent of the base, multiply a placeholder that returns the base stat (see section 4).

### 2. Numbers are truncated to integers in several places
`duration-seconds` (BUFF_STAT), `decay-seconds` and `max-stacks` (STACK_COUNTER) are converted with an integer cast. `"5.5"` becomes `5`. Use whole numbers.
`decay-seconds` and `max-stacks` are clamped to a minimum of 1.
Set a buff's `duration-seconds` slightly longer than `decay-seconds` (for example 6 vs 5) so the buff outlasts the stack timer.

### 3. Silent failures (nothing is logged)
- **BUFF_STAT with `amount` evaluating to 0 does nothing and logs nothing.** Causes: the placeholder is not expanded, returns a formatted string (`&c12.5`, `12,5`, `+12`, `12.5%`), or the base stat really is 0.
- An expression that cannot be evaluated falls back to **0** silently. An unexpanded `%placeholder%` breaks the expression, because `%` is the modulo operator in the math parser.
- Test any placeholder first with `/papi parse me <placeholder>`. It must print a plain number such as `3.0`.
- To confirm BUFF_STAT works at all, temporarily use `amount: "5"`.

### 4. Placeholders that give an item's base stat
`%myitem_stats_<stat>%` returns the player's stat value (for example `%myitem_stats_damage%`, `%myitem_stats_lifesteal%`). The result depends on which item/slot the placeholder reads, so check it while holding the item that carries the passive.

### 5. STACK_COUNTER exact semantics
- Every trigger first refreshes the decay timer, then adds 1 stack.
- Only the milestone whose key **equals** the new stack count runs. A stack count with no milestone key does nothing.
- Milestone keys must be integers (`"1"`, `"2"`, ...).
- `trigger-at-max: true` keeps the stack at max and re-runs the max milestone. With `false`, the hit after max resets to 0, runs `on-empty` and **no** milestone, so that hit gives no buff.
- `on-empty` also fires on that overload reset, not only on decay.
- Stack state is per player, per STACK_COUNTER instance (one passive file = one counter).
- BUFF_STAT runs for milestone N only; the buff from milestone N-1 is replaced (see section 1), not removed first.

### 6. Stat key names (use exactly these)
Accepted by BUFF_STAT (unknown names only log a warning and have no effect):

`damage, pve_damage, pvp_damage, critical_chance, critical_damage, lifesteal, dodge_rate, block_rate, penetration, true_damage, thorns, max_mana, mana_regen, exp_bonus, movement_speed, armor_pen, health_regen, all_damage, all_defense, bow_damage, knockback_resistance, death_damage, accuracy, crit_damage_reduction, magic_damage, magic_defense, armor, pve_defense, pvp_defense, deep_wound, damage_reduction, effect_resistance, health, attack_speed, cooldown_reduction`

Corrections to the Stat List above: the key is `crit_damage_reduction` (not `critical_damage_reduction`), and `attack_speed`, `cooldown_reduction`, `deep_wound`, `effect_resistance` also exist.

### 7. A buff only matters if the damage code reads it
BUFF_STAT writes into a temporary buff list. It has an effect only if the combat code reads stats through the buff-aware accessor (`PlayerCombatCache.getEffective`). A stat that combat code reads directly from the base value is not affected. If a buff "does nothing", verify this first.

### 8. Quick troubleshooting order
1. Console after reload: look for `[Passive] STACK_COUNTER: đã đăng ký milestone ...` lines and any warnings.
2. `/papi parse me <placeholder>` returns a plain number?
3. Replace `amount` with `"5"` — does the stat change?
4. Passive id is on the item and the item is in one of the 6 equipment slots (re-equip to refresh the cache).
5. Trigger/condition: `ON_HIT` with `target-type` and `must-be-crit` that do not filter out your test hits.
