package org.ThienNguyen.feature.ability.builtin;

import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffectType;

public final class SPRING_CHALICE extends ParticleAbility {
    public SPRING_CHALICE() { super("SPRING_CHALICE", 0x98FF74, 0xFFD355, true); }

    @Override protected void draw(Frame f, double t) {
        for (int i = 0; i < 32; i++) {
            double u = i / 32.0;
            f.polar(3 * TAU * u + 4 * t, 0.4 + u * u, 0.1 + u * (0.5 + t), i % 5 == 0);
        }
    }

    @Override protected void impact(Player p, LivingEntity e, int rank, double power) {
        buff(p, PotionEffectType.REGENERATION, 60 + 10 * rank);
    }
}
