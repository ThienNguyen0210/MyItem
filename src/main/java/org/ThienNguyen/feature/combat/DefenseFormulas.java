package org.ThienNguyen.feature.combat;

import net.objecthunter.exp4j.Expression;
import net.objecthunter.exp4j.ExpressionBuilder;
import org.ThienNguyen.Main;

/** Compiled once per configuration revision, evaluated on the combat event thread. */
final class DefenseFormulas {
    private Formula armor;
    private Formula magic;

    double armor(double damage, double amount) {
        if (armor == null) armor = load("armor-formula", "armor");
        return armor.apply(damage, amount);
    }

    double magic(double damage, double amount) {
        if (amount <= 0) return damage;
        if (magic == null) magic = load("magic-defense-formula", "mDef");
        return magic.apply(damage, amount);
    }

    void reset() {
        armor = null;
        magic = null;
    }

    private Formula load(String key, String variable) {
        String source = Main.getInstance().getCustomListenerConfig().getString(key, "default");
        return compile(source, variable);
    }

    static Formula compile(String source, String variable) {
        String standard = "damage * (100 / (100 + " + variable + "))";
        if ("default".equals(source) || standard.equals(source)) return DefenseFormulas::standard;
        try {
            Expression expression = new ExpressionBuilder(source).variables("damage", variable).build();
            return (damage, amount) -> {
                try {
                    return expression.setVariable("damage", damage).setVariable(variable, amount).evaluate();
                } catch (RuntimeException invalidValue) {
                    return standard(damage, amount);
                }
            };
        } catch (RuntimeException invalidFormula) {
            return DefenseFormulas::standard;
        }
    }

    private static double standard(double damage, double amount) {
        return amount <= 0 ? damage : damage * (100.0 / (100.0 + amount));
    }

    @FunctionalInterface
    interface Formula {
        double apply(double damage, double amount);
    }
}
