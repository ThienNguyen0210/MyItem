package org.ThienNguyen.feature.lore;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.ThienNguyen.Main;
import org.ThienNguyen.feature.stats.StatRange;
import org.ThienNguyen.feature.tier.TierRules.Boost;
import org.ThienNguyen.feature.stats.ItemStatHelper;
import org.ThienNguyen.feature.roll.RollLore;
import org.ThienNguyen.feature.roll.RollRules;
import org.bukkit.ChatColor;
import org.bukkit.NamespacedKey;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

public class StatsLore {
    private static final Pattern ALIGNED_VALUE = Pattern.compile("\\{value:(\\d+)\\}");
    private static final Pattern HEX_COLOR = Pattern.compile("&#([A-Fa-f0-9]{6})");
    // Optional suffix, including its own sign, colors and unit. Preserve the base unit.
    private static final String COLOR = "(?:[&§](?:#[a-fA-F0-9]{6}|[0-9a-fA-Fk-oK-OrRxX]))*";
    private static final String TIER_TERM = COLOR + "\\s*\\+?" + COLOR + "\\s*\\{tiers\\}(?:%|/s)?";
    private static final Pattern OPTIONAL_TIER = Pattern.compile("\\s*(?:" + COLOR + "\\(\\s*" + TIER_TERM + COLOR + "\\s*\\)|" + TIER_TERM + ")");
    public static boolean internal(String key) { return key.startsWith("tier_stat_line_"); }
    private static int getCharWidth(char c) {
        if ("i!|;:,.".indexOf(c) != -1) return 2;
        if ("l'".indexOf(c) != -1) return 3;
        if ("tI[] ".indexOf(c) != -1) return 4;
        if ("fk<>()*".indexOf(c) != -1) return 5;
        return 6;
    }
    static int getStringPixelWidth(String text) {
        int width = 0;
        String stripped = ChatColor.stripColor(text);
        for (char c : stripped.toCharArray()) {
            width += getCharWidth(c);
        }
        return width;
    }
    public static void updateLore(ItemStack item, boolean allowRebuild) {
        if (item == null || !item.hasItemMeta()) return;
        ItemMeta meta = item.getItemMeta();
        PersistentDataContainer pdc = meta.getPersistentDataContainer();
        NamespacedKey formatKey = new NamespacedKey(Main.getInstance(), "lore_format_id");
        if (pdc.has(formatKey, PersistentDataType.STRING) && (allowRebuild || StorageCard.ID.equals(pdc.get(formatKey,PersistentDataType.STRING)) || RollLore.identified(meta)
                || pdc.getKeys().stream().anyMatch(k -> k.getKey().startsWith("range_")))) {
            LoreGenerator.rebuild(item);
            return;
        }
        List<String> lore = meta.hasLore() ? new ArrayList<>(meta.getLore()) : new ArrayList<>();
        var rolled=RollLore.keys(meta);
        var originalKey=new NamespacedKey(Main.getInstance(),"original_lore");
        String tooltip=pdc.get(new NamespacedKey(Main.getInstance(),"tooltip_type"),PersistentDataType.STRING);
        boolean wrapped=tooltip!=null && pdc.has(originalKey,PersistentDataType.STRING);
        if (wrapped) lore=new ArrayList<>(java.util.Arrays.asList(pdc.get(originalKey,PersistentDataType.STRING)
                .split(Pattern.quote(org.ThienNguyen.feature.tooltip.Tooltips.SEPARATOR),-1)));
        RollLore.refresh(meta,lore,false);
        FileConfiguration statsConfig = Main.getInstance().getStatsConfig();
        if (statsConfig == null) return;

        var mods = TiersLore.modifiers(pdc);
        for (String configKey : statsConfig.getKeys(false)) {
            String key = configKey.equals("Accuracy") ? "accuracy" : configKey;
            if (rolled.contains(key.toLowerCase(java.util.Locale.ROOT))) continue;
            String mask = RollLore.mask(pdc,key);
            Object rawValue = displayStat(pdc,key);
            String previous = RollLore.previous(pdc,key);
            String format = statsConfig.getString(configKey);
            if (format == null) continue;

            // Dòng "khung" của stat này ở cấu trúc hiện tại: dùng giá trị thật nếu có,
            // hoặc 0 làm giá trị mẫu chỉ để dò phần chữ/màu tĩnh (không quan tâm con số).
            Object sampleValue = (rawValue != null) ? rawValue : 0.0;
            var boost = mods.forStat(key);
            String skeletonLine = formatStat(statsConfig,key,sampleValue,pdc,0,boost);
            var tierLineKey = ItemStatHelper.key("tier_stat_line_" + key.toLowerCase(java.util.Locale.ROOT));
            String oldTierLine = pdc.get(tierLineKey,PersistentDataType.STRING);

            var range = StatRange.read(pdc, key);
            var lastKey = StatRange.SUPPORTED.contains(key) ? new NamespacedKey(Main.getInstance(), "range_line_" + key) : null;
            String last = lastKey == null ? null : pdc.get(lastKey, PersistentDataType.STRING);
            String ordinary = range == null ? null : getFormattedLoreFromConfig(statsConfig, key, sampleValue, null);
            String baseLine = boost == Boost.NONE || rawValue == null ? null : formatStat(statsConfig,key,sampleValue,pdc,0,Boost.NONE);
            int foundIndex = -1;
            for (int i = 0; i < lore.size(); i++) {
                if ((previous != null && RollLore.visible(lore.get(i)).equals(RollLore.visible(previous)))
                        || matchesStatLine(lore.get(i), skeletonLine, ordinary, last)
                        || (oldTierLine != null && RollLore.visible(lore.get(i)).equals(RollLore.visible(oldTierLine)))
                        || (baseLine != null && (sameLineIgnoringNumbers(lore.get(i),baseLine)
                            || RollLore.visible(lore.get(i)).equals(RollLore.visible(baseLine))))) { foundIndex = i; break; }
            }

            if (mask!=null || previous!=null || RollLore.revealed(pdc,key))
                RollLore.track(pdc,key,mask!=null || RollLore.revealed(pdc,key) ? skeletonLine : null);
            if (lastKey != null && last != null && range == null) pdc.remove(lastKey);
            if (baseLine != null && rawValue != null && !baseLine.equals(skeletonLine))
                pdc.set(tierLineKey,PersistentDataType.STRING,skeletonLine);
            else if (oldTierLine != null) pdc.remove(tierLineKey);
            if (rawValue != null) {
                String newLine = skeletonLine;
                if (range != null) pdc.set(lastKey, PersistentDataType.STRING, newLine);
                if (foundIndex != -1) {
                    lore.set(foundIndex, newLine);
                } else if (range != null || isValidToAdd(key, rawValue) || RollLore.revealed(pdc,key)) {
                    lore.add(newLine);
                }
            } else if (foundIndex != -1) {
                lore.remove(foundIndex);
            }
        }

        meta.setLore(lore);
        if (wrapped) {
            pdc.set(originalKey,PersistentDataType.STRING,String.join(org.ThienNguyen.feature.tooltip.Tooltips.SEPARATOR,lore));
            org.ThienNguyen.feature.tooltip.Tooltips.wrapMetaWithTooltip(meta,tooltip);
        }
        item.setItemMeta(meta);
    }

    /**
     * So sánh hai dòng lore theo từng ký tự: mọi ký tự không phải số (chữ, icon, mã màu
     * §..., kể cả mã hex) phải khớp CHÍNH XÁC theo đúng thứ tự; các đoạn số liên tiếp
     * (kể cả dấu chấm thập phân) được coi là khớp bất kể nội dung/độ dài khác nhau.
     * Nhờ vậy dòng flat (màu &#C1E1C1) và dòng percent (màu &#7FFFD4) của cùng một
     * label không bao giờ bị nhận nhầm là cùng một dòng, vì phần mã màu (không phải số)
     * đã khác nhau ngay từ đầu.
     */
    static boolean matchesStatLine(String line, String current, String ordinary, String last) {
        return (last != null && ChatColor.stripColor(line).equals(ChatColor.stripColor(last)))
                || sameLineIgnoringNumbers(line, current)
                || (ordinary != null && sameLineIgnoringNumbers(line, ordinary));
    }

    private static boolean sameLineIgnoringNumbers(String a, String b) {
        int i = 0, j = 0;
        while (i < a.length() && j < b.length()) {
            char ca = a.charAt(i);
            char cb = b.charAt(j);
            if (Character.isDigit(ca) && Character.isDigit(cb)) {
                while (i < a.length() && (Character.isDigit(a.charAt(i)) || a.charAt(i) == '.')) i++;
                while (j < b.length() && (Character.isDigit(b.charAt(j)) || b.charAt(j) == '.')) j++;
                continue;
            }
            if (ca != cb) return false;
            i++; j++;
        }
        return i == a.length() && j == b.length();
    }
    /**
     * Hàm Overload để giữ tương thích với các lệnh gọi cũ.
     * Mặc định sẽ cho phép rebuild nếu có template.
     */
    public static void updateLore(ItemStack item) {
        updateLore(item, true);
    }
    /**
     * Hàm phụ trợ tìm vị trí bắt đầu của keyword trong chuỗi có chứa mã màu
     */
    private static int findIndexInColorRaw(String raw, String keyword) {
        String stripped = ChatColor.stripColor(raw);
        int indexInStripped = stripped.indexOf(keyword);
        if (indexInStripped == -1) return 0;
        int currentStrippedPos = 0;
        for (int i = 0; i < raw.length(); i++) {
            if (currentStrippedPos == indexInStripped) return i;
            char c = raw.charAt(i);
            if (c == '§' || c == '&') {
                i++;
            } else {
                currentStrippedPos++;
            }
        }
        return 0;
    }
    public static List<String> getStatsList(ItemStack item, List<String> excludedKeys) {
        return getStatsList(item,excludedKeys,0);
    }
    static List<String> getStatsList(ItemStack item, List<String> excludedKeys, int column) {
        return getStatsList(item,excludedKeys,column,null);
    }
    static List<String> getStatsList(ItemStack item, List<String> excludedKeys, int column,
                                     org.bukkit.configuration.ConfigurationSection overrides) {
        List<String> statsLore = new ArrayList<>();
        if (item == null || !item.hasItemMeta()) return statsLore;
        PersistentDataContainer pdc = item.getItemMeta().getPersistentDataContainer();
        FileConfiguration statsConfig = Main.getInstance().getStatsConfig();
        if (statsConfig == null) return statsLore;
        var mods = TiersLore.modifiers(pdc);
        for (String configKey : statsConfig.getKeys(false)) {
            String key = configKey.equals("Accuracy") ? "accuracy" : configKey;
            if (excludedKeys != null && excludedKeys.contains(key.toLowerCase())) {
                continue;
            }
            Object value = displayStat(pdc,key);
            if (value != null && (isValidToAdd(key, value) || RollLore.revealed(pdc,key) || StatRange.read(pdc, key) != null)) {
                var source=overrides!=null && overrides.isString(key) ? overrides : statsConfig;
                statsLore.add(formatStat(source,key,value,pdc,column,mods.forStat(key)));
            }
        }
        return statsLore;
    }
    /**
     * Hàm Overload để giữ tương thích nếu cần gọi không có list loại trừ
     */
    public static List<String> getStatsList(ItemStack item) {
        return getStatsList(item, new ArrayList<>());
    }
    /**
     * Lấy nội dung đã format của một chỉ số duy nhất.
     */
    public static String getSingleStat(ItemStack item, String statKey) {
        if (item == null || !item.hasItemMeta()) return "";
        PersistentDataContainer pdc = item.getItemMeta().getPersistentDataContainer();
        FileConfiguration statsConfig = Main.getInstance().getStatsConfig();
        if (statsConfig == null) return "";
        statKey = RollRules.loreKey(statKey.toLowerCase(java.util.Locale.ROOT));
        Object value = displayStat(pdc,statKey);
        if (value != null && (isValidToAdd(statKey, value) || RollLore.revealed(pdc,statKey) || StatRange.read(pdc, statKey) != null)) {
            return getFormattedLoreFromConfig(statsConfig, statKey, value, pdc);
        }
        return "";
    }
    /** The same renderer is used by ordinary, formatted and identified stats. */
    public static String getFormattedLoreFromConfig(FileConfiguration config, String statType, Object value, PersistentDataContainer pdc) {
        return formatStat(config,statType,value,pdc,0);
    }
    static String formatStat(FileConfiguration config, String statType,Object value,PersistentDataContainer pdc,int column) {
        var boost = pdc == null ? Boost.NONE : TiersLore.modifiers(pdc).forStat(statType);
        return formatStat(config,statType,value,pdc,column,boost);
    }
    static String formatStat(org.bukkit.configuration.ConfigurationSection config, String statType,Object value,PersistentDataContainer pdc,int column,Boost boost) {
        String format = config.getString(statType.toLowerCase(java.util.Locale.ROOT));
        if (format == null && statType.equalsIgnoreCase("accuracy")) format = config.getString("Accuracy");
        if (format == null) format = "&7" + statType + " {value}";
        var range = StatRange.read(pdc, statType);
        String separator = null;
        if (range != null) {
            var settings = Main.getInstance().getCustomConfig();
            separator = settings.getString("stat-ranges.format");
            String damageLine = settings.getString("stat-ranges.damage-line", "&fSát thương: &e{value}");
            if (statType.equals("damage") && (damageLine.contains("{value}") || ALIGNED_VALUE.matcher(damageLine).find())) format = damageLine;
        }
        return render(format,statType,value,pdc,column,boost,range,separator);
    }
    static String render(String format,String statType,Object value,PersistentDataContainer pdc,int column,
                         Boost boost,StatRange range,String separator) {
        String displayValue = range == null ? getDisplayValue(statType,value,pdc) : range.format(separator);
        boolean separate = format.contains("{tiers}");
        // A mask or preview string is not a base stat: never expose the future bonus.
        double base = value instanceof Number n ? n.doubleValue() : 0;
        boolean active = boost.added(range == null ? base : range.max()) > 0;
        if (separate) {
            if (!active) format = OPTIONAL_TIER.matcher(format).replaceAll("");
            else {
                String delta = range == null ? Boost.numberText(boost.added(base)) : boost.interval(range,separator,true);
                format = format.replace("{tiers}",delta);
                if (range == null) displayValue = Boost.numberText(base);
            }
        } else if (active) {
            displayValue = range == null ? Boost.numberText(boost.total(base)) : boost.interval(range,separator,false);
        }
        if (column>0) {
            String aligned = "{value:"+Math.min(column,60)+"}";
            format = format.replace("{value:0}",aligned).replace("{value}",aligned);
        }
        Matcher matcher = ALIGNED_VALUE.matcher(format);
        if (matcher.find()) {
            int targetCharPos = Integer.parseInt(matcher.group(1));
            int targetPixelWidth = targetCharPos * 6;
            String prefix = format.substring(0, matcher.start());
            int currentPixelWidth = getStringPixelWidth(formatColor(prefix));
            int pixelNeeded = targetPixelWidth - currentPixelWidth;
            StringBuilder sb = new StringBuilder();
            while (pixelNeeded > 0) {
                sb.append(" ");
                pixelNeeded -= 4;
            }
            if (format.contains("+" + matcher.group(0))) {
                format = format.replace("+" + matcher.group(0), sb.toString() + "+" + displayValue);
            } else {
                format = format.replace(matcher.group(0), sb.toString() + displayValue);
            }
        } else {
            format = format.replace("{value}", displayValue);
        }
        return formatColor(format);
    }
    private static String getDisplayValue(String statType, Object value, PersistentDataContainer pdc) {
        if (value == null) {
            return "0";
        }
        if (value instanceof String) {
            return (String) value;
        }
        if (value instanceof Number) {
            double val = ((Number) value).doubleValue();
            if (statType.equalsIgnoreCase("UNBREAKING")) {
                double cur = val;
                double maxDur = (pdc != null) ?
                        pdc.getOrDefault(new NamespacedKey(Main.getInstance(), "max_UNBREAKING"),
                                PersistentDataType.DOUBLE, cur) : cur;
                return String.format("%d/%d", (long) cur, (long) maxDur);
            }
            if (statType.equalsIgnoreCase("knockback_resistance")) {
                val *= 100;
            }
            return (val == (long) val) ? String.valueOf((long) val) : String.format("%.2f", val);
        }
        return value.toString();
    }
    public static String getFormattedLore(ItemStack item, String statType, Object value) {
        FileConfiguration config = Main.getInstance().getStatsConfig();
        if (config == null) return "§7" + statType + ": §f" + value;
        PersistentDataContainer pdc = (item != null && item.hasItemMeta()) ? item.getItemMeta().getPersistentDataContainer() : null;
        return getFormattedLoreFromConfig(config, statType, value, pdc);
    }
    private static Object displayStat(PersistentDataContainer data,String key) {
        var mask = RollLore.mask(data,key);
        if (mask != null) return mask;
        var value = getRawValue(data,new NamespacedKey(Main.getInstance(),RollRules.dataKey(key)));
        if (value==null && RollLore.revealed(data,key)) return 0.0;
        return value;
    }
    private static Object getRawValue(PersistentDataContainer pdc, NamespacedKey key) {
        if (pdc.has(key, PersistentDataType.DOUBLE)) return pdc.get(key, PersistentDataType.DOUBLE);
        if (pdc.has(key, PersistentDataType.INTEGER)) return pdc.get(key, PersistentDataType.INTEGER);
        if (pdc.has(key, PersistentDataType.STRING)) return pdc.get(key, PersistentDataType.STRING);
        if (pdc.has(key, PersistentDataType.FLOAT)) return pdc.get(key, PersistentDataType.FLOAT);
        return null;
    }
    private static boolean isValidToAdd(String key, Object value) {
        if (value instanceof String) return !((String) value).isEmpty();
        if (value instanceof Number) {
            double d = ((Number) value).doubleValue();
            return d != 0 || key.equalsIgnoreCase("level_require");
        }
        return false;
    }
    private static String formatColor(String text) {
        if (text == null || text.isEmpty()) return text;
        Matcher matcher = HEX_COLOR.matcher(text);
        StringBuilder sb = new StringBuilder();
        while (matcher.find()) {
            String color = matcher.group(1);
            StringBuilder replacement = new StringBuilder("§x");
            for (char c : color.toCharArray()) {
                replacement.append('§').append(c);
            }
            matcher.appendReplacement(sb, replacement.toString());
        }
        matcher.appendTail(sb);
        return ChatColor.translateAlternateColorCodes('&', sb.toString());
    }
}
