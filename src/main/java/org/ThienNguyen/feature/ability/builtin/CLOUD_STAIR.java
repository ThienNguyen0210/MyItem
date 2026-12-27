package org.ThienNguyen.feature.ability.builtin;

import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffectType;

public final class CLOUD_STAIR extends ParticleAbility {
    public CLOUD_STAIR() { super("CLOUD_STAIR", 0xEAFBFF, 0x74A5F6, true); }

    @Override protected void draw(Frame f, double t) {
        for (int step = 0; step < 8; step++) {
            for (int i = 0; i < 4; i++) {
                f.polar(step * TAU / 8 + t * TAU, 0.52 + 0.18 * i, 0.08 + step * 0.18, i == 3);
            }
        }
    }

    @Override protected void impact(Player p, LivingEntity e, int rank, double power) {
        buff(p, PotionEffectType.JUMP_BOOST, 50 + 5 * rank);
        buff(p, PotionEffectType.SLOW_FALLING, 70 + 5 * rank);
    }
}
