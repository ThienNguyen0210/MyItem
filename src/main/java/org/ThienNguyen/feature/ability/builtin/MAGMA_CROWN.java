package org.ThienNguyen.feature.ability.builtin;

import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;

public final class MAGMA_CROWN extends ParticleAbility {
    public MAGMA_CROWN() { super("MAGMA_CROWN", 0xFF9821, 0xDD1F0C); }

    @Override protected void draw(Frame f, double t) {
        for (int i = 0; i < 36; i++) {
            double a = TAU * i / 36;
            double tooth = Math.abs(i % 6 - 3) / 3.0;
            f.polar(a + t, 0.65 + 0.85 * t, 2.5 - t * t * 2.3 + tooth, tooth == 1);
        }
    }

    @Override protected void impact(Player p, LivingEntity e, int rank, double power) {
        splash(p, e, power * (0.31 + 0.06 * rank), 1.5, 1);
    }
}
