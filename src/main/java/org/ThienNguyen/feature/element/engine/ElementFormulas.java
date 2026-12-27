package org.ThienNguyen.feature.element.engine;

import java.util.*;
import java.util.regex.*;
import net.objecthunter.exp4j.Expression;
import net.objecthunter.exp4j.ExpressionBuilder;
import net.objecthunter.exp4j.function.Function;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;

/** Bound once at load. Main-thread only: a compiled expression is reused for each evaluation. */
final class ElementFormulas {
    // Avoid exp4j stack allocations for the bundled hot-path formulas. User edits use exp4j.
    private static final Map<String,String> DEFAULTS = Map.of(
        "elements/formulas.yml: formulas.damage", "raw * (1 + bonus_damage / 100)",
        "elements/formulas.yml: formulas.resistance", "resistance - min(max(0, resistance), penetration)",
        "elements/formulas.yml: formulas.critical", "base_crit + crit_damage / 100",
        "elements/formulas.yml: formulas.mastery", "1 + mastery_bonus * mastery / (mastery + half_point)",
        "elements/formulas.yml: formulas.reaction", "damage * mastery_factor * (1 + reaction_damage / 100) * (1 - reaction_resistance / 100)",
        "elements/formulas.yml: formulas.buildup", "(per_hit + per_level * level) * (1 + buildup_power / 100) * (1 - buildup_resistance / 100)",
        "elements/formulas.yml: formulas.duration", "(1 + status_duration / 100) * (1 - status_resistance / 100)");
    private static final Pattern PLACEHOLDER = Pattern.compile("%(?:(target|attacker):)?([a-zA-Z0-9_][a-zA-Z0-9_.:-]*)%");
    private static final Function MIN = new Function("min",2) {
        @Override public double apply(double... v) { return Math.min(v[0],v[1]); }
    };
    private static final Function MAX = new Function("max",2) {
        @Override public double apply(double... v) { return Math.max(v[0],v[1]); }
    };
    private record Binding(String variable,String token,boolean target) {}
    static final class Formula {
        private final Expression compiled;
        private final String[] variables;
        private final List<Binding> bindings;
        private final NumericPlaceholders cache;
        private boolean busy;
        private final boolean usesBonus;
        private final boolean fastDefault;
        Formula(String source,String path,NumericPlaceholders cache,String... variables) {
            this.cache = cache;
            this.variables = variables;
            fastDefault = source != null && source.equals(DEFAULTS.get(path));
            bindings = new ArrayList<>();
            if (source == null || source.isBlank()) { compiled = null; usesBonus = false; return; }
            try {
                if (source.length() > 1024 || source.contains("papiVar")) throw new IllegalArgumentException("expression too long or reserved variable");
                var matcher = PLACEHOLDER.matcher(source);
                Map<String,String> tokens = new LinkedHashMap<>();
                String expression = matcher.replaceAll(m -> tokens.computeIfAbsent(m.group(),k -> {
                    String name = "papiVar" + bindings.size();
                    bindings.add(new Binding(name,"%" + m.group(2) + "%","target".equals(m.group(1))));
                    return name;
                }));
                if (bindings.size() > 16) throw new IllegalArgumentException("too many placeholders");
                var builder = new ExpressionBuilder(expression).functions(MIN,MAX).variables(variables);
                for (var token : bindings) builder.variable(token.variable);
                compiled = builder.build();
                var valid = compiled.validate(false);
                if (!valid.isValid()) throw new IllegalArgumentException(valid.getErrors().toString());
                usesBonus = compiled.getVariableNames().contains("bonus_damage");
            } catch (RuntimeException ex) { throw new IllegalArgumentException(path+": "+ex.getMessage(),ex); }
        }
        boolean usesBonus() { return usesBonus; }
        boolean enabled() { return compiled != null && !fastDefault; }
        double evaluate(LivingEntity source,LivingEntity target,long tick,double fallback,double... values) {
            if (compiled == null || busy) return fallback;
            busy = true;
            try {
                for (int i=0; i<variables.length; i++) compiled.setVariable(variables[i],values[i]);
                for (Binding token : bindings) {
                    Player player = (token.target ? target : source) instanceof Player p ? p : null;
                    compiled.setVariable(token.variable,cache.resolve(player,token.token,tick));
                }
                double result = compiled.evaluate();
                return Double.isFinite(result) ? result : fallback;
            } catch (RuntimeException ex) { return fallback; }
            finally { busy = false; }
        }
    }
    final NumericPlaceholders cache;
    final int passiveLimit;
    final Formula armor,magic,damage,resistance,critical,mastery,reaction,buildup,duration;
    private final ConfigurationSection cfg;
    ElementFormulas(ConfigurationSection cfg) {
        this.cfg = cfg;
        cache = new NumericPlaceholders(cfg);
        passiveLimit = Math.clamp(cfg.getInt("cache.passive-expressions",256),1,4096);
        armor = read("armor","damage","armor");
        magic = read("magic-defense","damage","mDef");
        damage = read("damage","raw","bonus_damage","level");
        resistance = read("resistance","resistance","penetration");
        critical = read("critical","base_crit","crit_damage");
        mastery = read("mastery","mastery","mastery_bonus","half_point");
        reaction = read("reaction","damage","mastery_factor","reaction_damage","reaction_resistance");
        buildup = read("buildup","per_hit","per_level","level","buildup_power","buildup_resistance");
        duration = read("duration","status_duration","status_resistance");
    }
    private Formula read(String name,String... variables) {
        String key = "formulas."+name;
        return new Formula(cfg.getString(key),"elements/formulas.yml: "+key,cache,variables);
    }
}
