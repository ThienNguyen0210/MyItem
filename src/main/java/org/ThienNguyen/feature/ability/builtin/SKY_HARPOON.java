package org.ThienNguyen.feature.ability.builtin;

import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;

public final class SKY_HARPOON extends ParticleAbility {
    public SKY_HARPOON() { super("SKY_HARPOON", 0x8BEAFF, 0x317BFF); }

    @Override protected void draw(Frame f, double t) {
        double tip = 0.15 + 1.9 * t;
        for (int i = 0; i < 8; i++) {
            double d = i * 0.1;
            f.dot(0, tip - 2 * d, -0.42, true);
            f.dot(d, tip - d, -0.42, i == 7);
            f.dot(-d, tip - d, -0.42, i == 7);
            f.polar(i * TAU / 8 + 4 * t, 1.2 - t, 0.12, false);
        }
    }

    @Override protected void impact(Player p, LivingEntity e, int rank, double power) {
        hit(p, e, power * (0.27 + 0.06 * rank + (e.isOnGround() ? 0 : 0.22)));
    }
}
