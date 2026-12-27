package org.ThienNguyen.feature.ability.builtin;

import org.ThienNguyen.Main;
import org.ThienNguyen.feature.ability.IAbility;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Monster;
import org.bukkit.entity.Player;
import org.bukkit.metadata.FixedMetadataValue;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;

/** Shared, stateless renderer. Each activation owns its timer and follows its subject. */
abstract class ParticleAbility implements IAbility {
    protected static final double TAU = 2 * Math.PI;
    private static final int LAST_FRAME = 8;
    private final String id;
    private final Particle.DustTransition trail;
    private final Particle.DustTransition light;
    private final boolean self;

    ParticleAbility(String id, int primary, int accent) {
        this(id, primary, accent, false);
    }

    ParticleAbility(String id, int primary, int accent, boolean self) {
        this.id = id;
        this.self = self;
        Color from = Color.fromRGB(primary);
        Color to = Color.fromRGB(accent);
        trail = new Particle.DustTransition(from, to, 0.85f);
        light = new Particle.DustTransition(Color.WHITE, from, 1.05f);
    }

    @Override public final String getName() { return id; }

    protected abstract void draw(Frame frame, double progress);
    protected abstract void impact(Player caster, LivingEntity subject, int rank, double power);

    @Override
    public final void execute(Player caster, LivingEntity target, int level, double baseDamage) {
        LivingEntity subject = self ? caster : target;
        if (caster == null || subject == null || (!self && caster.equals(subject))) return;
        World world = caster.getWorld();
        int rank = Math.clamp(level, 1, 10) - 1;
        double yaw = Math.toRadians(caster.getLocation().getYaw());
        double cos = Math.cos(yaw), sin = Math.sin(yaw);
        new BukkitRunnable() {
            int step;

            @Override public void run() {
                if (!caster.isOnline() || !caster.isValid() || caster.isDead() || caster.getWorld() != world
                        || !subject.isValid() || subject.isDead() || subject.getWorld() != world) {
                    cancel();
                    return;
                }
                Location at = subject.getLocation();
                draw(new Frame(at, cos, sin), (double) step / LAST_FRAME);
                if (step == 0) {
                    world.playSound(at, Sound.BLOCK_AMETHYST_BLOCK_CHIME, 0.5f, self ? 1.6f : 0.8f);
                    if (self) impact(caster, subject, rank, baseDamage);
                }
                if (step++ == LAST_FRAME) {
                    cancel();
                    world.spawnParticle(self ? Particle.END_ROD : Particle.ELECTRIC_SPARK,
                            at.add(0, 1, 0), 10, 0.35, 0.4, 0.35, 0.06);
                    world.playSound(at, self ? Sound.BLOCK_AMETHYST_BLOCK_CHIME : Sound.ENTITY_PLAYER_ATTACK_SWEEP,
                            0.65f, self ? 1.9f : 1.3f);
                    if (!self) impact(caster, subject, rank, baseDamage);
                }
            }
        }.runTaskTimer(Main.getInstance(), 1L, 2L);
    }

    /** Coordinates relative to the feet, rotated to face the caster at cast time. */
    protected final class Frame {
        private final Location at;
        private final double cos, sin;

        Frame(Location at, double cos, double sin) {
            this.at = at;
            this.cos = cos;
            this.sin = sin;
        }

        void dot(double x, double y, double z, boolean bright) {
            at.getWorld().spawnParticle(Particle.DUST_COLOR_TRANSITION,
                    at.getX() + x * cos - z * sin, at.getY() + y, at.getZ() + x * sin + z * cos,
                    1, 0, 0, 0, 0, bright ? light : trail);
        }

        void polar(double angle, double radius, double y, boolean bright) {
            dot(Math.cos(angle) * radius, y, Math.sin(angle) * radius, bright);
        }
    }

    protected static void hit(Player caster, LivingEntity victim, double damage) {
        if (!Double.isFinite(damage) || damage <= 0 || victim.isDead() || !victim.isValid()
                || victim.equals(caster) || victim.getWorld() != caster.getWorld()) return;
        Main plugin = Main.getInstance();
        victim.setMetadata("IS_ABILITY", new FixedMetadataValue(plugin, true));
        try {
            victim.damage(damage, caster);
        } finally {
            // Also clear the guard when another plugin cancels the synchronous event.
            victim.removeMetadata("IS_ABILITY", plugin);
        }
    }

    /** The original opponent takes the full hit; only nearby monsters can take splash damage. */
    protected static void splash(Player caster, LivingEntity target, double damage, double radius, double fraction) {
        Location center = target.getLocation();
        hit(caster, target, damage);
        int remaining = 6;
        for (var entity : center.getWorld().getNearbyEntities(center, radius, radius, radius)) {
            if (!(entity instanceof Monster mob) || mob.equals(target) || !mob.isValid() || mob.isDead()
                    || center.distanceSquared(mob.getLocation()) > radius * radius || !caster.hasLineOfSight(mob)) continue;
            hit(caster, mob, damage * fraction);
            if (--remaining == 0) break;
        }
    }

    protected static void buff(Player caster, PotionEffectType effect, int ticks) {
        caster.addPotionEffect(new PotionEffect(effect, ticks, 0, false, false, true));
    }
}
