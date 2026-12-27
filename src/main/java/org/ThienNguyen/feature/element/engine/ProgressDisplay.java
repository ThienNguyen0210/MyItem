package org.ThienNguyen.feature.element.engine;

import java.util.*;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.boss.*;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;

/** Each attacker has at most one temporary, plugin-owned bar. */
public final class ProgressDisplay {
    enum Mode { SENDMESS, BOSSBAR, ACTIONBAR, NONE }
    private record Entry(BossBar bar, long expires) {}
    private final Map<UUID,Entry> bars = new HashMap<>();
    final Mode mode;
    private final BarColor color;
    private final BarStyle style;
    private final int duration;

    public ProgressDisplay(ConfigurationSection cfg) {
        Mode selected = option(cfg,"bar.mode",Mode.SENDMESS);
        mode = cfg.getBoolean("bar.enabled",true) ? selected : Mode.NONE;
        color = option(cfg,"bar.bossbar.color",BarColor.BLUE);
        style = option(cfg,"bar.bossbar.style",BarStyle.SOLID);
        duration = cfg.getInt("bar.bossbar.duration",50);
        if (duration < 1 || duration > 72000) throw new IllegalArgumentException("bar.bossbar.duration");
    }
    private static <T extends Enum<T>> T option(ConfigurationSection c,String key,T fallback) {
        try { return Enum.valueOf(fallback.getDeclaringClass(),c.getString(key,fallback.name()).trim().toUpperCase(Locale.ROOT)); }
        catch (IllegalArgumentException bad) { throw new IllegalArgumentException(key); }
    }
    void show(Player player,String message,double fraction,long tick) {
        if (mode == Mode.NONE || !player.isOnline()) return;
        String text = ChatColor.translateAlternateColorCodes('&',message);
        switch (mode) {
            case SENDMESS -> player.sendMessage(text);
            case ACTIONBAR -> player.sendActionBar(text);
            case BOSSBAR -> {
                Entry previous = bars.get(player.getUniqueId());
                BossBar bar = previous == null ? Bukkit.createBossBar(text,color,style) : previous.bar();
                bar.setTitle(text);
                bar.setProgress(Math.clamp(fraction,0,1));
                if (previous == null) bar.addPlayer(player);
                bars.put(player.getUniqueId(),new Entry(bar,tick+duration));
            }
            case NONE -> { }
        }
    }
    void expire(long tick) {
        if (!bars.isEmpty()) bars.values().removeIf(entry -> {
            if (tick < entry.expires()) return false;
            entry.bar().removeAll();
            return true;
        });
    }
    void remove(UUID id) {
        Entry entry = bars.remove(id);
        if (entry != null) entry.bar().removeAll();
    }
    void clear() { bars.values().forEach(entry -> entry.bar().removeAll()); bars.clear(); }
}
