package org.ThienNguyen.feature.ability.builtin;

import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;

public final class NIGHT_DIAL extends ParticleAbility {
    public NIGHT_DIAL() { super("NIGHT_DIAL", 0x8076FF, 0x281761); }

    @Override protected void draw(Frame f, double t) {
        for (int i = 0; i < 24; i++) {
            double a = TAU * i / 24;
            f.dot(Math.sin(a), 1.12 + Math.cos(a), -0.5, i % 6 == 0);
        }
        for (int i = 0; i < 9; i++) {
            f.dot(0.11 * i * Math.sin(TAU * t), 1.12 + 0.11 * i * Math.cos(TAU * t), -0.5, true);
        }
    }

    @Override protected void impact(Player p, LivingEntity e, int rank, double power) {
        long time = e.getWorld().getTime();
        hit(p, e, power * (0.26 + 0.06 * rank + (time >= 13000 && time < 23000 ? 0.16 : 0)));
    }
}
