package org.ThienNguyen.feature.ability.builtin;

import org.ThienNguyen.core.compat.PaperAttributes;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;

public final class RUBY_PULSE extends ParticleAbility {
    public RUBY_PULSE() { super("RUBY_PULSE", 0xFF3863, 0x95083A); }

    @Override protected void draw(Frame f, double t) {
        double scale = 0.062 + 0.016 * Math.sin(2 * TAU * t);
        for (int i = 0; i < 32; i++) {
            double a = TAU * i / 32;
            double y = 13 * Math.cos(a) - 5 * Math.cos(2 * a) - 2 * Math.cos(3 * a) - Math.cos(4 * a);
            f.dot(16 * scale * Math.pow(Math.sin(a), 3), 1.36 + scale * y, -0.55, i % 8 == 0);
        }
    }

    @Override protected void impact(Player p, LivingEntity e, int rank, double power) {
        double missing = 1 - p.getHealth() / p.getAttribute(PaperAttributes.MAX_HEALTH).getValue();
        hit(p, e, power * (0.22 + 0.06 * rank + 0.32 * Math.clamp(missing, 0, 1)));
    }
}
