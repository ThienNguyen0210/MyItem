package org.ThienNguyen.feature.ability.builtin;

import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;

public final class THUNDER_COMPASS extends ParticleAbility {
    public THUNDER_COMPASS() { super("THUNDER_COMPASS", 0xFFF757, 0x578AFF); }

    @Override protected void draw(Frame f, double t) {
        for (int arm = 0; arm < 4; arm++) {
            for (int i = 0; i < 9; i++) {
                double zigzag = i % 2 == 0 ? 0 : 0.16 * Math.cos(4 * TAU * t);
                f.polar(arm * TAU / 4 + zigzag + 1 - t, i * (0.1 + 0.4 * t), 0.3 + 0.09 * i, i == 8);
            }
        }
    }

    @Override protected void impact(Player p, LivingEntity e, int rank, double power) {
        splash(p, e, power * (0.22 + 0.05 * rank), 4, 0.45);
    }
}
