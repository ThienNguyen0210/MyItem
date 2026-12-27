package org.ThienNguyen.feature.passive.mechanic;

import java.util.List;
import org.ThienNguyen.Main;
import org.ThienNguyen.feature.passive.ExpressionResolver;
import org.ThienNguyen.feature.passive.PassiveContext;
import org.ThienNguyen.feature.passive.PassiveMechanic;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.scheduler.BukkitRunnable;

public class DelayMechanic implements PassiveMechanic {
    private final String rawSeconds;
    private final List<PassiveMechanic> children;
    public DelayMechanic(ConfigurationSection cfg) {
        this.rawSeconds = cfg.getString("seconds", "1");
        this.children   = MechanicChildrenParser.parse(cfg, "children");
    }
    @Override
    public boolean execute(PassiveContext ctx) {
        if (children.isEmpty()) return false;
        int seconds = ExpressionResolver.resolveInt(rawSeconds, ctx.getActor(), 1);
        if (seconds < 0) seconds = 0;
        new BukkitRunnable() {
            @Override
            public void run() {
                if (ctx.getActor() == null || !ctx.getActor().isOnline()) return;
                for (PassiveMechanic m : children) {
                    m.execute(ctx);
                }
            }
        }.runTaskLater(Main.getInstance(), seconds * 20L);
        return true;
    }
}
