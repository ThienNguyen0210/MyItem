package org.ThienNguyen.feature.roll;

import java.util.*;
import java.util.random.RandomGenerator;
import org.ThienNguyen.feature.stats.StatEditor;
import org.ThienNguyen.feature.lore.StatsLore;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;

/** A mask is a stat value, not an instruction embedded in player-visible lore. */
public final class RollRules {
    private static final Set<String> EXCLUDED = Set.of("class_require", "level_require", "durability");
    public static final int MAX_DIGITS = 9;
    final boolean enabled, command, interact, templatesOnly, allowStorage;
    private final int maxLines;
    final int maxBatch;
    private final FileConfiguration statLore;
    private final Map<String,String> messages = new HashMap<>();

    public RollRules(ConfigurationSection cfg) { this(cfg,null); }
    public RollRules(ConfigurationSection cfg, FileConfiguration statLore) {
        this.statLore = statLore;
        for (String key : List.of("enabled","triggers.command","triggers.sneak-right-click","templates-only","allow-storage")) {
            if (cfg.contains(key) && !cfg.isBoolean(key)) throw new IllegalArgumentException(key+": true/false");
        }
        enabled = cfg.getBoolean("enabled",true);
        command = cfg.getBoolean("triggers.command",true);
        interact = cfg.getBoolean("triggers.sneak-right-click",false);
        templatesOnly = cfg.getBoolean("templates-only",false);
        allowStorage = cfg.getBoolean("allow-storage",true);
        // 36 was the old inventory-size default, not a Minecraft stack limit.
        int configured = cfg.getInt("max-batch",64);
        maxBatch = configured==36 && !cfg.contains("batch-limit") ? 64 : cfg.getInt("batch-limit",configured);
        if (cfg.contains("batch-limit") && !cfg.isInt("batch-limit")) throw new IllegalArgumentException("batch-limit: 1–64");
        if (maxBatch<1 || maxBatch>64 || (cfg.contains("max-batch") && !cfg.isInt("max-batch")))
            throw new IllegalArgumentException("max-batch: 1–64");
        maxLines = cfg.getInt("max-lines",8);
        if (maxLines < 1 || maxLines > 32 || (cfg.contains("max-lines") && !cfg.isInt("max-lines")))
            throw new IllegalArgumentException("max-lines: 1–32");
        var text = cfg.getConfigurationSection("messages");
        if (text != null) for (String name : text.getKeys(false)) messages.put(name,text.getString(name,name));
    }
    public boolean enabled() { return enabled; }
    public int maxBatch() { return maxBatch; }
    String message(String key) {
        return messages.getOrDefault(key,switch(key) {
            case "pending" -> "&eCòn {count} món chờ nhận. Dọn túi rồi dùng /mi roll claim.";
            case "claimed" -> "&aĐã nhận {count} món từ giám định.";
            case "empty" -> "&7Không còn món chờ nhận.";
            case "insert" -> "&eĐặt vật phẩm có chỉ số ẩn vào ô giám định.";
            case "changed" -> "&cVật phẩm hoặc cấu hình đã thay đổi. Hãy mở lại giao diện.";
            case "amount" -> "&eChọn số lượng từ 1 đến {max}, không vượt số món cầm tay.";
            case "success-batch" -> "&aĐã giám định {count} món, mỗi món có kết quả riêng.";
            default -> "&cMyItem: "+key;
        });
    }
    public static String dataKey(String id) {
        return switch (id) {
            case "crit_damage_reduction" -> "critical_damage_reduction";
            case "effect_resistance" -> "effectresistance";
            default -> id;
        };
    }
    public static String loreKey(String id) {
        return dataKey(id).equals("effectresistance") ? "effect_resistance" : dataKey(id);
    }
    public static String statId(String key) {
        return switch (key) {
            case "effectresistance" -> "effect_resistance";
            case "critical_damage_reduction" -> "crit_damage_reduction";
            default -> key;
        };
    }
    public static boolean mask(Object value) {
        return value instanceof String s && !s.isEmpty() && s.chars().allMatch(c -> c=='?');
    }
    public record Hidden(String stat,String mask,int min,int max) {
        public double sample(RandomGenerator rng) {
            int n = rng.nextInt(min,max+1);
            return stat.equals("knockback_resistance") ? n/100.0 : n;
        }
    }
    public static Hidden parse(String key,String mask) {
        String id=statId(key);
        if (!StatEditor.TYPES.contains(id) || EXCLUDED.contains(id)) throw new IllegalArgumentException("Chỉ số không hỗ trợ giám định: "+key);
        if (!mask(mask) || mask.length()>MAX_DIGITS || (id.equals("knockback_resistance") && mask.length()>2))
            throw new IllegalArgumentException("Số dấu ? không hợp lệ: "+id);
        int end=1;
        for (int i=0;i<mask.length();i++) end*=10;
        return new Hidden(id,mask,mask.length()==1 ? 0 : end/10,end-1);
    }
    public void checkCount(int count) {
        if (count>maxLines) throw new IllegalArgumentException("limit");
    }
    public List<Hidden> fromConfig(ConfigurationSection def) {
        var stats=def.getConfigurationSection("stats");
        if (stats==null) return List.of();
        var result=new ArrayList<Hidden>();
        var ids=new HashSet<String>();
        for (String key : stats.getKeys(false)) {
            if (!mask(stats.get(key))) continue;
            Hidden hidden=parse(key,stats.getString(key));
            if (!ids.add(hidden.stat()) || def.contains("random-stats."+hidden.stat()) || stats.contains("range_"+hidden.stat())
                    || (!key.equals(dataKey(key)) && stats.contains(dataKey(key))) || (!key.equals(hidden.stat()) && stats.contains(hidden.stat())))
                throw new IllegalArgumentException("Trùng chỉ số: "+key);
            result.add(hidden);
        }
        checkCount(result.size());
        return result;
    }
    public List<String> preview(List<Hidden> hidden) {
        if (hidden.isEmpty()) throw new IllegalArgumentException("missing");
        checkCount(hidden.size());
        var lines=new ArrayList<String>();
        for (var row : hidden) {
            String range=row.min()+" → "+row.max();
            lines.add(statLore==null ? row.stat()+": "+range : StatsLore.getFormattedLoreFromConfig(statLore,loreKey(row.stat()),range,null));
        }
        return lines;
    }
}
