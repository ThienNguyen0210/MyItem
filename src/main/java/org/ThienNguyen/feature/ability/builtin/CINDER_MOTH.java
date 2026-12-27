package org.ThienNguyen.feature.ability.builtin;

import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;

public final class CINDER_MOTH extends ParticleAbility {
    public CINDER_MOTH() { super("CINDER_MOTH", 0xFF6136, 0xF61C79); }

    @Override protected void draw(Frame f, double t) {
        double flap = Math.sin(t * TAU * 2) * 0.95;
        for (int i = 0; i < 32; i++) {
            double a = TAU * i / 32;
            double r = 0.38 + Math.abs(Math.sin(2 * a));
            double x = r * Math.cos(a);
            f.dot(x * Math.cos(flap), 1.3 + r * Math.sin(a), Math.abs(x) * Math.sin(flap), r > 1.3);
        }
    }

    @Override protected void impact(Player p, LivingEntity e, int rank, double power) {
        hit(p, e, power * (0.25 + 0.07 * rank + (e.getFireTicks() > 0 ? 0.2 : 0)));
    }
}
