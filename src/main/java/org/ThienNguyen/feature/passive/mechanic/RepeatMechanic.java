package org.ThienNguyen.feature.passive.mechanic;

import java.util.List;
import org.ThienNguyen.Main;
import org.ThienNguyen.feature.passive.ExpressionResolver;
import org.ThienNguyen.feature.passive.PassiveContext;
import org.ThienNguyen.feature.passive.PassiveMechanic;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.scheduler.BukkitRunnable;

public class RepeatMechanic implements PassiveMechanic {
    private final String rawTimes;
    private final String rawInterval;
    private final List<PassiveMechanic> children;
    public RepeatMechanic(ConfigurationSection cfg) {
        this.rawTimes    = cfg.getString("times", "1");
        this.rawInterval = cfg.getString("interval-seconds", "1");
        this.children    = MechanicChildrenParser.parse(cfg, "children");
    }
    @Override
    public boolean execute(PassiveContext ctx) {
        if (children.isEmpty()) return false;
        int times    = ExpressionResolver.resolveInt(rawTimes,    ctx.getActor(), 1);
        int interval = ExpressionResolver.resolveInt(rawInterval, ctx.getActor(), 1);
        if (times < 1) return false;
        if (interval < 0) interval = 0;
        final long intervalTicks = interval * 20L;
        final int[] count = {0};
        new BukkitRunnable() {
            @Override
            public void run() {
                if (ctx.getActor() == null || !ctx.getActor().isOnline() || count[0] >= times) {
                    cancel();
                    return;
                }
                for (PassiveMechanic m : children) {
                    m.execute(ctx);
                }
                count[0]++;
                if (count[0] >= times) cancel();
            }
        }.runTaskTimer(Main.getInstance(), 0L, Math.max(intervalTicks, 1L));
        return true;
    }
}
