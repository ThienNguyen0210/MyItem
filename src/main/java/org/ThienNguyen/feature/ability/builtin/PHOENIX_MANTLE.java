package org.ThienNguyen.feature.ability.builtin;

import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffectType;

public final class PHOENIX_MANTLE extends ParticleAbility {
    public PHOENIX_MANTLE() { super("PHOENIX_MANTLE", 0xFFCA49, 0xFF3C2E, true); }

    @Override protected void draw(Frame f, double t) {
        for (int feather = -2; feather <= 2; feather++) {
            for (int i = 0; i < 7; i++) {
                double u = i / 6.0;
                double x = feather * (0.12 + u * t * 0.58);
                double y = 1.4 - u + u * u * (1.7 - Math.abs(feather) * 0.52) * t;
                f.dot(x, y, -0.4 - u * 1.55, i > 4);
            }
        }
    }

    @Override protected void impact(Player p, LivingEntity e, int rank, double power) {
        if (p.getFireTicks() > 0) p.setFireTicks(0);
        buff(p, PotionEffectType.FIRE_RESISTANCE, 50 + 10 * rank);
    }
}
