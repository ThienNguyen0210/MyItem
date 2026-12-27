package org.ThienNguyen.feature.passive.mechanic;

import java.util.Locale;
import org.ThienNguyen.Main;
import org.ThienNguyen.feature.passive.*;
import org.bukkit.configuration.ConfigurationSection;

public final class ElementMechanic extends AbstractMechanic {
    private final String type, id, amount;
    public ElementMechanic(ConfigurationSection config) {
        super(config);
        type = config.getString("type", "").toUpperCase(Locale.ROOT);
        id = config.getString("id",config.getString("element", ""));
        amount = config.getString("amount", "0");
    }
    @Override protected boolean doExecute(PassiveContext ctx) {
        var target = resolveTarget(ctx);
        if (target == null || !target.isValid() || target.isDead()) return false;
        var engine = Main.getInstance().elements();
        return switch (type) {
            case "ELEMENT_SHIELD" -> engine.grantShield(target,id);
            case "APPLY_ELEMENT" -> engine.aura(target,id);
            case "ELEMENT_STATUS" -> engine.status(ctx.getActor(),target,id);
            case "ADD_BUILDUP" -> engine.build(ctx.getActor(),target,id,ExpressionResolver.resolve(amount,ctx.getActor(),0));
            default -> false;
        };
    }
}
