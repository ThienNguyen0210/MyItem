package org.ThienNguyen.feature.ability.builtin;

import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffectType;

public final class VIPER_KNOT extends ParticleAbility {
    public VIPER_KNOT() { super("VIPER_KNOT", 0xBCFF3B, 0x12885A); }

    @Override protected void draw(Frame f, double t) {
        for (int i = 0; i < 36; i++) {
            double a = TAU * i / 36;
            double r = 1.15 - 0.65 * t + 0.35 * Math.cos(3 * a);
            f.polar(2 * a + TAU * t, r, 1 + 0.55 * Math.sin(3 * a), i % 12 < 2);
        }
    }

    @Override protected void impact(Player p, LivingEntity e, int rank, double power) {
        hit(p, e, power * (0.26 + 0.07 * rank + (e.hasPotionEffect(PotionEffectType.POISON) ? 0.25 : 0)));
    }
}
