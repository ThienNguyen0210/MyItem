package org.ThienNguyen.feature.ability.builtin;

import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffectType;

public final class JADE_CITADEL extends ParticleAbility {
    public JADE_CITADEL() { super("JADE_CITADEL", 0x38F7A5, 0x136A73, true); }

    @Override protected void draw(Frame f, double t) {
        for (int side = 0; side < 6; side++) {
            for (int i = 0; i < 6; i++) {
                double a = TAU * i / 6;
                f.polar(side * TAU / 6 + t + 0.42 * Math.sin(a), 1.1, 0.92 + (0.2 + 0.6 * t) * Math.cos(a), i == 0);
            }
        }
    }

    @Override protected void impact(Player p, LivingEntity e, int rank, double power) {
        buff(p, PotionEffectType.RESISTANCE, 25 + 4 * rank);
    }
}
