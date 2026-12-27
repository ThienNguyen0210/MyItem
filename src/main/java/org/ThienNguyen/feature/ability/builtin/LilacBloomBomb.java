package org.ThienNguyen.feature.ability.builtin;

import org.ThienNguyen.core.config.WorldEffects;

import org.ThienNguyen.feature.ability.IAbility;
import java.util.ArrayList;
import java.util.List;
import org.ThienNguyen.Main;
import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.metadata.FixedMetadataValue;
import org.bukkit.scheduler.BukkitRunnable;

public class LilacBloomBomb implements IAbility {
    @Override
    public String getName() {
        return "LILAC_BLOOM_BOMB";
    }
    @Override
    public void execute(Player attacker, LivingEntity target, int level, double baseDamage) {
        if (!WorldEffects.BLOCKS.enabled()) return;
        if (attacker == null || target == null || target.isDead()) return;
        double multiplier = 0.50 + (Math.max(0, level - 1) * 0.15);
        double damageToDeal = baseDamage * multiplier;
        Location center = target.getLocation();
        List<Block> placedFlowers = new ArrayList<>();
        for (double t = 0; t < 2 * Math.PI; t += Math.PI / 6) {
            double x = 3.0 * Math.cos(t);
            double z = 3.0 * Math.sin(t);
            Location flowerLoc = center.clone().add(x, 0, z);
            Block block = flowerLoc.getBlock();
            if (block.getType() == Material.AIR) {
                block.setType(Material.LILAC);
                block.setMetadata("UNBREAKABLE_FLOWER", new FixedMetadataValue(Main.getInstance(), true));
                placedFlowers.add(block);
                flowerLoc.getWorld().spawnParticle(Particle.HAPPY_VILLAGER, flowerLoc.clone().add(0, 1, 0), 3, 0.2, 0.5, 0.2, 0.01);
            }
        }
        center.getWorld().playSound(center, Sound.BLOCK_AZALEA_PLACE, 1.0f, 1.2f);
        new BukkitRunnable() {
            @Override
            public void run() {
                for (Block b : placedFlowers) {
                    if (b.getType() == Material.LILAC) {
                        b.removeMetadata("UNBREAKABLE_FLOWER", Main.getInstance());
                        b.setType(Material.AIR);
                    }
                }
                if (!target.isValid() || target.isDead()) return;
                Location explosionLoc = target.getLocation().add(0, 1, 0);
                explosionLoc.getWorld().spawnParticle(Particle.EXPLOSION_EMITTER, explosionLoc, 1);
                explosionLoc.getWorld().spawnParticle(Particle.CHERRY_LEAVES, explosionLoc, 30, 1, 1, 1, 0.1);
                explosionLoc.getWorld().playSound(explosionLoc, Sound.ENTITY_GENERIC_EXPLODE, 1.0f, 1.5f);
                explosionLoc.getWorld().playSound(explosionLoc, Sound.ENTITY_FIREWORK_ROCKET_TWINKLE, 1.0f, 0.8f);
                target.setNoDamageTicks(0);
                target.setMetadata("IS_ABILITY", new FixedMetadataValue(Main.getInstance(), true));
                target.damage(damageToDeal, attacker);
                target.removeMetadata("IS_ABILITY", Main.getInstance());
            }
        }.runTaskLater(Main.getInstance(), 40L);
    }
}
