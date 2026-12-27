package org.ThienNguyen.feature.combat;

import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.entity.LivingEntity;

public class CritEffectManager {
    public static void playCritEffect(LivingEntity target) {
        if (target == null || !target.isValid() || !org.ThienNguyen.Main.getInstance()
                .getParticleConfig().getBoolean("critical-hit",false)) return;
        Location loc = target.getLocation().add(0, target.getHeight() / 2.0, 0);
        target.getWorld().spawnParticle(
                Particle.CRIT,
                loc,
                15,
                0.3, 0.5, 0.3,
                0.1
        );
    }
}
