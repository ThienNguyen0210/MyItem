package org.ThienNguyen.feature.element.engine;

import java.util.*;
import java.util.regex.Pattern;
import java.util.function.Supplier;
import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;

/** Main-thread, bounded LRU; only numbers are retained. No Player objects or rendered expressions. */
final class NumericPlaceholders {
    private record Key(UUID player, String token) {}
    private record Value(double number, long expires) {}
    private static final Pattern DECORATION = Pattern.compile("(?i)[§&][0-9a-fk-orx]");
    private static final Pattern NUMBER = Pattern.compile("[+-]?(?:[0-9]+(?:[.][0-9]+)?|[.][0-9]+)(?:[eE][+-]?[0-9]+)?");
    private static final Pattern GROUPS = Pattern.compile("[+-]?[0-9]{1,3}(?:,[0-9]{3})+(?:[.][0-9]+)?");
    private final LinkedHashMap<Key,Value> values = new LinkedHashMap<>(128,0.75f,true);
    private final int ttl, limit;
    private final double fallback;
    private final boolean comma;
    private boolean resolving;

    NumericPlaceholders(ConfigurationSection cfg) {
        ttl = cfg.getInt("cache.ttl-ticks",20);
        limit = cfg.getInt("cache.max-entries",4096);
        fallback = cfg.getDouble("cache.fallback",0);
        String separator = cfg.getString("cache.decimal-separator",".");
        if (ttl < 0 || ttl > 72000) throw new IllegalArgumentException("cache.ttl-ticks");
        if (limit < 1 || limit > 100000) throw new IllegalArgumentException("cache.max-entries");
        if (!Double.isFinite(fallback)) throw new IllegalArgumentException("cache.fallback");
        if (!(separator.equals(".") || separator.equals(","))) throw new IllegalArgumentException("cache.decimal-separator");
        comma = separator.equals(",");
    }
    double resolve(Player player,String token,long tick) {
        if (player == null || resolving) return fallback;
        return cached(player.getUniqueId(),token,tick,() -> {
            if (!Bukkit.getPluginManager().isPluginEnabled("PlaceholderAPI")) return null;
            return me.clip.placeholderapi.PlaceholderAPI.setPlaceholders(player,token);
        });
    }
    double cached(UUID player,String token,long tick,Supplier<String> render) {
        Key key = new Key(player,token);
        Value old = values.get(key);
        if (old != null && tick < old.expires) return old.number;
        if (resolving) return fallback;
        double number;
        resolving = true;
        try { number = parse(render.get()); }
        catch (RuntimeException | LinkageError invalid) { number = fallback; }
        finally { resolving = false; }
        if (ttl > 0) {
            values.put(key,new Value(number,tick+ttl));
            if (values.size() > limit) values.pollFirstEntry();
        }
        return number;
    }
    double parse(String raw) {
        if (raw == null || raw.length() > 128) return fallback;
        String text = DECORATION.matcher(raw).replaceAll("").trim();
        if (text.endsWith("%")) text = text.substring(0,text.length()-1).trim();
        if (comma) {
            if (text.indexOf('#') >= 0) return fallback;
            text = text.replace('.', '#').replace(',', '.').replace('#', ',');
        }
        if (text.contains(",")) {
            if (!GROUPS.matcher(text).matches()) return fallback;
            text = text.replace(",", "");
        }
        if (!NUMBER.matcher(text).matches()) return fallback;
        double result = Double.parseDouble(text);
        return Double.isFinite(result) ? result : fallback;
    }
    void forget(UUID id) { values.keySet().removeIf(key -> key.player.equals(id)); }
}
