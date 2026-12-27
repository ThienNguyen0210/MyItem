package org.ThienNguyen.feature.passive.mechanic;

import org.ThienNguyen.Main;
import org.ThienNguyen.feature.element.engine.Infusion;
import org.ThienNguyen.feature.passive.AbstractMechanic;
import org.ThienNguyen.feature.passive.PassiveContext;
import org.bukkit.configuration.ConfigurationSection;

public final class InfusionMechanic extends AbstractMechanic {
    private final Infusion infusion;
    public InfusionMechanic(ConfigurationSection config) {
        super(config);
        Infusion parsed;
        try { parsed = Infusion.read(config); }
        catch (IllegalArgumentException invalid) {
            Main.getInstance().getLogger().warning("ELEMENT_INFUSION: " + invalid.getMessage());
            parsed = null;
        }
        infusion = parsed;
    }
    @Override protected boolean doExecute(PassiveContext context) {
        var target = resolveTarget(context);
        return infusion != null && target != null && target.isValid() && !target.isDead() && Main.getInstance().elements()
                .infuse(target,"passive:" + infusion.element(),infusion);
    }
}
