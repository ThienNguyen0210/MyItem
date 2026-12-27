package org.ThienNguyen.feature.ability.builtin;

import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;

public final class SAKURA_FAN extends ParticleAbility {
    public SAKURA_FAN() { super("SAKURA_FAN", 0xFF9BCF, 0xAB4286); }

    @Override protected void draw(Frame f, double t) {
        for (int petal = 0; petal < 6; petal++) {
            for (int i = 0; i < 6; i++) {
                double a = TAU * i / 6;
                double r = (0.2 + 0.8 * t) * (1.3 + 0.7 * Math.cos(a));
                f.polar(petal * TAU / 6 + t + 0.32 * Math.sin(a), r, 0.14 + 0.18 * r * r, i == 0);
            }
        }
    }

    @Override protected void impact(Player p, LivingEntity e, int rank, double power) {
        splash(p, e, power * (0.25 + 0.05 * rank), 2, 0.9);
    }
}
