package org.ThienNguyen.feature.passive.mechanic;

import org.ThienNguyen.core.compat.PaperNames;
import org.ThienNguyen.feature.passive.AbstractMechanic;
import org.ThienNguyen.feature.passive.PassiveContext;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.LivingEntity;

public class SoundMechanic extends AbstractMechanic {
    private final Sound sound;
    private final float volume;
    private final float pitch;
    public SoundMechanic(ConfigurationSection cfg) {
        super(cfg);
        Sound parsed = null;
        try {
            parsed = PaperNames.sound(cfg.getString("sound", "").toUpperCase());
        } catch (IllegalArgumentException ignored) {
        }
        this.sound = parsed;
        this.volume = (float) cfg.getDouble("volume", 1.0);
        this.pitch = (float) cfg.getDouble("pitch", 1.0);
    }
    @Override
    protected boolean doExecute(PassiveContext ctx) {
        if (sound == null) return false;
        LivingEntity entity = resolveTarget(ctx);
        if (entity == null || !entity.isValid()) return false;
        Location loc = entity.getLocation();
        World world = loc.getWorld();
        if (world == null) return false;
        world.playSound(loc, sound, volume, pitch);
        return true;
    }
}
