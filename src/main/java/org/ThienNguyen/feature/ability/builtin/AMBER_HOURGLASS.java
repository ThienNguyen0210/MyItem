package org.ThienNguyen.feature.ability.builtin;

import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;

public final class AMBER_HOURGLASS extends ParticleAbility {
    public AMBER_HOURGLASS() { super("AMBER_HOURGLASS", 0xFFBE32, 0xFF6027); }

    @Override protected void draw(Frame f, double t) {
        for (int i = 0; i <= 10; i++) {
            double h = (i - 5) * 0.2;
            for (int side = 0; side < 3; side++) {
                f.polar(TAU * (side / 3.0 + t * 0.5), 0.16 + Math.abs(h), 1.1 + h, Math.abs(h) > 0.9);
            }
        }
        f.dot(0, 2.1 - 2 * t, 0, true);
    }

    @Override protected void impact(Player p, LivingEntity e, int rank, double power) {
        double speed = e.getVelocity().setY(0).length();
        hit(p, e, power * (0.24 + 0.07 * rank + (speed < 0.08 ? 0.18 : 0)));
    }
}
