package org.ThienNguyen.feature.ability.builtin;

import org.ThienNguyen.core.compat.PaperAttributes;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;

public final class ECLIPSE_FANG extends ParticleAbility {
    public ECLIPSE_FANG() { super("ECLIPSE_FANG", 0x9B4DFF, 0x30165F); }

    @Override protected void draw(Frame f, double t) {
        for (int i = 0; i <= 14; i++) {
            double a = (i / 14.0 - 0.5) * Math.PI;
            double x = 1.65 - 1.35 * t - 0.7 * Math.cos(a);
            f.dot(x, 1 + Math.sin(a), 0.2, i == 7);
            f.dot(-x, 1 - Math.sin(a), -0.2, i == 7);
        }
    }

    @Override protected void impact(Player p, LivingEntity e, int rank, double power) {
        var health = e.getAttribute(PaperAttributes.MAX_HEALTH);
        boolean wounded = health != null && e.getHealth() <= health.getValue() * 0.35;
        hit(p, e, power * (0.28 + 0.07 * rank) * (wounded ? 1.5 : 1));
    }
}
