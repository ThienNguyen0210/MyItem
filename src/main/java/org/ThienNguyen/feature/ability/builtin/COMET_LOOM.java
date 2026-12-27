package org.ThienNguyen.feature.ability.builtin;

import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;

public final class COMET_LOOM extends ParticleAbility {
    public COMET_LOOM() { super("COMET_LOOM", 0x56DFFF, 0x6843FF); }

    @Override protected void draw(Frame f, double t) {
        for (int strand = 0; strand < 3; strand++) {
            for (int i = 0; i < 10; i++) {
                double u = t - i * 0.025;
                f.polar(strand * TAU / 3 + u * TAU, 1.5 - 1.3 * u, 3.6 - 2.8 * u, i < 2);
            }
        }
    }

    @Override protected void impact(Player p, LivingEntity e, int rank, double power) {
        double distance = Math.min(12, p.getLocation().distance(e.getLocation()));
        hit(p, e, power * (0.22 + 0.06 * rank + 0.02 * distance));
    }
}
