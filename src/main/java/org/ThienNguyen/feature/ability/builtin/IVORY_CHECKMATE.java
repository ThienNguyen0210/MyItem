package org.ThienNguyen.feature.ability.builtin;

import org.ThienNguyen.core.compat.PaperAttributes;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;

public final class IVORY_CHECKMATE extends ParticleAbility {
    public IVORY_CHECKMATE() { super("IVORY_CHECKMATE", 0xFFF2BA, 0xA286CE); }

    @Override protected void draw(Frame f, double t) {
        double r = 1.4 - 0.95 * t;
        for (int i = -4; i <= 4; i++) {
            double d = i * r / 4;
            double h = 0.1 + t * 1.6;
            f.dot(d, h, r, i % 2 == 0);
            f.dot(-d, h, -r, i % 2 == 0);
            f.dot(r, h, -d, i % 2 != 0);
            f.dot(-r, h, d, i % 2 != 0);
        }
    }

    @Override protected void impact(Player p, LivingEntity e, int rank, double power) {
        var armor = e.getAttribute(PaperAttributes.ARMOR);
        double points = armor == null ? 0 : Math.clamp(armor.getValue(), 0, 20);
        hit(p, e, power * (0.24 + 0.06 * rank + points * 0.012));
    }
}
