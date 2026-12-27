package org.ThienNguyen.feature.ability.builtin;

import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;

public final class PEARL_TIDE extends ParticleAbility {
    public PEARL_TIDE() { super("PEARL_TIDE", 0x52FFE3, 0x1575C9); }

    @Override protected void draw(Frame f, double t) {
        for (int i = 0; i < 32; i++) {
            double a = i * TAU / 32;
            double wave = Math.sin(3 * a - TAU * t);
            f.polar(a, 1.3 - t + 0.25 * wave, 0.48 + t + 0.38 * wave, wave > 0.85);
        }
    }

    @Override protected void impact(Player p, LivingEntity e, int rank, double power) {
        hit(p, e, power * (0.29 + 0.06 * rank + (e.isInWater() ? 0.25 : 0)));
    }
}
