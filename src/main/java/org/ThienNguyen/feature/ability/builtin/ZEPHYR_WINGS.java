package org.ThienNguyen.feature.ability.builtin;

import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffectType;

public final class ZEPHYR_WINGS extends ParticleAbility {
    public ZEPHYR_WINGS() { super("ZEPHYR_WINGS", 0xA8FFEF, 0x38A2CA, true); }

    @Override protected void draw(Frame f, double t) {
        for (int i = 1; i <= 16; i++) {
            double u = i / 16.0;
            double x = (1.1 + t) * u;
            double y = 0.85 + 1.4 * u + 0.4 * Math.sin(Math.PI * u) - (i % 3) * 0.25;
            double z = -0.32 - u * (0.65 + 0.55 * Math.sin(TAU * t));
            f.dot(x, y, z, i % 3 == 0);
            f.dot(-x, y, z, i % 3 == 0);
        }
    }

    @Override protected void impact(Player p, LivingEntity e, int rank, double power) {
        buff(p, PotionEffectType.SPEED, 40 + 5 * rank);
    }
}
