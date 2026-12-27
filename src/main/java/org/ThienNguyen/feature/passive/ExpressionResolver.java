package org.ThienNguyen.feature.passive;

import org.ThienNguyen.Main;
import net.objecthunter.exp4j.Expression;
import net.objecthunter.exp4j.ExpressionBuilder;
import org.bukkit.entity.Player;

public final class ExpressionResolver {
    private ExpressionResolver() {}
    public static double resolve(String raw, Player player, double fallback) {
        if (raw == null || raw.isBlank()) return fallback;
        String expr = raw.trim();
        // A placeholder or an arithmetic expression is not a plain literal. Avoid parse exceptions on each hit.
        if (expr.charAt(0) != '%' && expr.indexOf('%') < 0 && numeric(expr)) {
            try {
                double literal = Double.parseDouble(expr);
                return Double.isFinite(literal) ? literal : fallback;
            } catch (NumberFormatException ignored) { }
        }
        Main plugin = Main.getInstance();
        if (plugin != null && plugin.elements() != null) return plugin.elements().resolve(expr,player,fallback);
        try {
            Expression e = new ExpressionBuilder(expr).build();
            if (!e.validate(false).isValid()) return fallback;
            return e.evaluate();
        } catch (Exception ex) {
            return fallback;
        }
    }
    private static boolean numeric(String value) {
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            if (c >= '0' && c <= '9' || c == '.' || c == 'e' || c == 'E') continue;
            if ((c == '+' || c == '-') && (i == 0 || value.charAt(i-1) == 'e' || value.charAt(i-1) == 'E')) continue;
            return false;
        }
        return true;
    }
    public static int resolveInt(String raw, Player player, int fallback) {
        double val = resolve(raw, player, fallback);
        return (int) val;
    }
}
