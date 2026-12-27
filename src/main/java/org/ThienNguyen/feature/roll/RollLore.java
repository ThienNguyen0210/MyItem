package org.ThienNguyen.feature.roll;

import java.util.*;
import java.nio.charset.StandardCharsets;
import org.ThienNguyen.feature.stats.ItemStatHelper;
import org.ThienNguyen.feature.lore.StatsLore;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.ChatColor;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

/** Track only lines owned by this system. Never roll during a render or cache refresh. */
public final class RollLore {
    private static final String KEY = "identified_stats_v1";
    private RollLore() {}
    public static boolean identified(ItemMeta meta) {
        var data=meta.getPersistentDataContainer();
        return data.has(ItemStatHelper.key(KEY)) || data.has(ItemStatHelper.key(REVEALED));
    }
    private static final String PENDING = "hidden_stat_";
    private static final String REVEALED = "identified_stats_v2";
    private static final String LAST = "hidden_line_";

    public static String mask(PersistentDataContainer data,String key) {
        String id = RollRules.statId(key);
        if (!org.ThienNguyen.feature.stats.StatEditor.TYPES.contains(id)) return null;
        return data.get(ItemStatHelper.key(PENDING+id),PersistentDataType.STRING);
    }
    public static List<RollRules.Hidden> pending(PersistentDataContainer data) {
        var rows = new ArrayList<RollRules.Hidden>();
        String namespace=ItemStatHelper.key(KEY).getNamespace();
        for (var key : data.getKeys()) {
            if (!namespace.equals(key.getNamespace()) || !key.getKey().startsWith(PENDING)) continue;
            String id=key.getKey().substring(PENDING.length());
            rows.add(RollRules.parse(id,data.get(key,PersistentDataType.STRING)));
        }
        rows.sort(Comparator.comparing(RollRules.Hidden::stat));
        return rows;
    }
    public static boolean hidden(ItemMeta meta) { return !pending(meta.getPersistentDataContainer()).isEmpty(); }
    public static void put(PersistentDataContainer data, RollRules.Hidden row) {
        data.set(ItemStatHelper.key(PENDING+row.stat()),PersistentDataType.STRING,row.mask());
    }
    public static void remove(PersistentDataContainer data,String id) {
        if (org.ThienNguyen.feature.stats.StatEditor.TYPES.contains(id)) data.remove(ItemStatHelper.key(PENDING+id));
    }
    public static void finish(PersistentDataContainer data,List<RollRules.Hidden> rows) {
        var ids = new StringJoiner(",",",",",");
        for (var row : rows) {
            remove(data,row.stat());
            ids.add(row.stat());
        }
        data.set(ItemStatHelper.key(REVEALED),PersistentDataType.STRING,ids.toString());
    }
    public static boolean revealed(PersistentDataContainer data,String key) {
        return data.getOrDefault(ItemStatHelper.key(REVEALED),PersistentDataType.STRING,"").contains(","+RollRules.statId(key)+",");
    }
    public static String previous(PersistentDataContainer data,String key) {
        return data.get(ItemStatHelper.key(LAST+RollRules.statId(key)),PersistentDataType.STRING);
    }
    public static void track(PersistentDataContainer data,String key,String line) {
        var saved=ItemStatHelper.key(LAST+RollRules.statId(key));
        if (line==null) data.remove(saved);
        else data.set(saved,PersistentDataType.STRING,line);
    }
    public static boolean internal(String key) { return key.startsWith(LAST) || key.startsWith(PENDING); }
    public static String visible(String text) {
        return ChatColor.stripColor(ChatColor.translateAlternateColorCodes('&',text)).strip();
    }
    // Compatibility only: keep already identified items from earlier releases readable.
    private static String encode(String s) {
        return Base64.getEncoder().encodeToString(s.getBytes(StandardCharsets.UTF_8));
    }
    private static String decode(String s) {
        return new String(Base64.getDecoder().decode(s),StandardCharsets.UTF_8);
    }
    static String renderStat(FileConfiguration config, PersistentDataContainer data, String key, double value) {
        return StatsLore.getFormattedLoreFromConfig(config,RollRules.loreKey(key),value,data);
    }
    private record Line(String key,String marker,String format,String last) {
        String store() { return key+":"+encode(marker)+":"+encode(format)+":"+encode(last); }
        String render(PersistentDataContainer data) {
            var stat = ItemStatHelper.key(key);
            double value = data.getOrDefault(stat,PersistentDataType.DOUBLE,0.0);
            if ("{stats}".equals(format)) {
                return renderStat(org.ThienNguyen.Main.getInstance().getStatsConfig(),data,key,value);
            }
            var boost = org.ThienNguyen.feature.lore.TiersLore.modifiers(data).forStat(key);
            value = boost.total(value);
            if (key.equals("knockback_resistance")) value*=100;
            String number=org.ThienNguyen.feature.tier.TierRules.Boost.numberText(value);
            var range = org.ThienNguyen.feature.stats.StatRange.read(data, key);
            if (range != null) number = boost.interval(range,org.ThienNguyen.Main.getInstance().getCustomConfig().getString("stat-ranges.format"),false);
            return ChatColor.translateAlternateColorCodes('&',format.replace("{value}",number));
        }
    }
    private static List<Line> load(ItemMeta meta) {
        if (!meta.getPersistentDataContainer().has(ItemStatHelper.key(KEY))) return List.of();
        var data=meta.getPersistentDataContainer();
        String raw=data.getOrDefault(ItemStatHelper.key(KEY),PersistentDataType.STRING,"");
        List<Line> lines=new ArrayList<>();
        for (String row:raw.split(";")) {
            String[] fields=row.split(":",-1);
            if (fields.length!=4 || !fields[0].matches("[a-z0-9_]+")) continue;
            try { lines.add(new Line(fields[0],decode(fields[1]),decode(fields[2]),decode(fields[3]))); }
            catch (IllegalArgumentException invalid) { return List.of(); }
        }
        return lines;
    }
    public static Set<String> keys(ItemMeta meta) {
        if (!identified(meta)) return Set.of();
        Set<String> keys=new HashSet<>();
        for (var line:load(meta)) {
            keys.add(line.key);
            keys.add(RollRules.loreKey(line.key));
        }
        return keys;
    }
    public static void refresh(ItemMeta meta,List<String> lore,boolean formatted) {
        List<Line> lines=load(meta);
        if (lines.isEmpty()) return;
        var data=meta.getPersistentDataContainer();
        var updated=new StringJoiner(";");
        Set<Integer> used=new HashSet<>();
        for (Line row:lines) {
            String text=row.render(data);
            int index=-1;
            String last=visible(row.last), marker=visible(row.marker);
            for (int i=0;i<lore.size();i++) {
                if (used.contains(i)) continue;
                String line=visible(lore.get(i));
                if (line.equals(last) || line.equals(marker)) { index=i;break; }
            }
            if (index>=0) {
                lore.set(index,text);
                used.add(index);
            } else if (formatted) {
                used.add(lore.size());
                lore.add(text);
            }
            updated.add(new Line(row.key,row.marker,row.format,text).store());
        }
        data.set(ItemStatHelper.key(KEY),PersistentDataType.STRING,updated.toString());
    }
}
