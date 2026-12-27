package org.ThienNguyen.feature.ability.builtin;

import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffectType;

public final class DEW_BELL extends ParticleAbility {
    public DEW_BELL() { super("DEW_BELL", 0x69EEFF, 0xB684FF, true); }

    @Override protected void draw(Frame f, double t) {
        for (int i = 0; i < 12; i++) {
            double a = TAU * i / 12;
            double swing = 0.22 * Math.sin(2 * TAU * t);
            f.polar(a, 0.35, 2.28, true);
            f.dot(0.76 * Math.cos(a) + swing, 1.79, 0.76 * Math.sin(a), false);
            f.dot(1.17 * Math.cos(a) + 2 * swing, 1.02, 1.17 * Math.sin(a), i % 2 == 0);
        }
    }

    @Override protected void impact(Player p, LivingEntity e, int rank, double power) {
        p.removePotionEffect(PotionEffectType.POISON);
        buff(p, PotionEffectType.WATER_BREATHING, 80 + 10 * rank);
    }
}
