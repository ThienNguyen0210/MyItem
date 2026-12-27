package org.ThienNguyen.feature.ability.builtin;

import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;

public final class ORBITAL_HARP extends ParticleAbility {
    public ORBITAL_HARP() { super("ORBITAL_HARP", 0xEDD0FF, 0x7936CC); }

    @Override protected void draw(Frame f, double t) {
        for (int string = 0; string < 6; string++) {
            double phase = string * TAU / 6;
            for (int i = 0; i < 6; i++) {
                double wave = 0.55 * Math.sin(i * Math.PI / 5) * Math.sin(TAU * t + phase);
                f.polar(phase - 2 * t, 0.8 + 2.2 * t + wave, 0.18 + 0.36 * i, i == 0 || i == 5);
            }
        }
    }

    @Override protected void impact(Player p, LivingEntity e, int rank, double power) {
        splash(p, e, power * (0.26 + 0.05 * rank), 3, 0.65);
    }
}
