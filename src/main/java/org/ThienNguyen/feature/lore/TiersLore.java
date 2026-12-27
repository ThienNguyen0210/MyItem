package org.ThienNguyen.feature.lore;

import java.util.ArrayList;
import java.util.List;
import java.util.Arrays;
import java.util.Collections;
import java.util.concurrent.ThreadLocalRandom;
import org.ThienNguyen.feature.tier.TierRules;
import org.ThienNguyen.feature.stats.ItemStatHelper;
import org.ThienNguyen.feature.roll.RollLore;
import org.ThienNguyen.feature.roll.RollRules;
import org.ThienNguyen.feature.tooltip.Tooltips;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.ThienNguyen.Main;
import org.bukkit.ChatColor;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

public class TiersLore {
    private static final NamespacedKey TIER_KEY = new NamespacedKey(Main.getInstance(), "item_tier_id");
    private static final NamespacedKey ROLLS = ItemStatHelper.key("tier_affixes_v1");
    private static final NamespacedKey LINES = ItemStatHelper.key("tier_lines_v1");
    private static TierRules rules() { return Main.getInstance().tierRules(); }

    private static TierRules.Tier tier(PersistentDataContainer data) {
        if (!data.has(TIER_KEY,PersistentDataType.STRING)) return null;
        return rules().find(data.get(TIER_KEY, PersistentDataType.STRING));
    }
    public static TierRules.Tier current(ItemStack item) {
        return item == null || !item.hasItemMeta() ? null : tier(item.getItemMeta().getPersistentDataContainer());
    }
    public static TierRules.Policy policy(ItemStack item) {
        var t = current(item);
        return t == null ? TierRules.Policy.DEFAULT : t.policy();
    }
    public static TierRules.Modifiers modifiers(PersistentDataContainer data) {
        var t = tier(data);
        return t == null ? TierRules.Modifiers.NONE : new TierRules.Modifiers(t,rules().decode(t,data.get(ROLLS,PersistentDataType.STRING)));
    }
    private static boolean present(PersistentDataContainer data,String id) {
        String key = RollRules.dataKey(id);
        return ItemStatHelper.number(data,key)>0 || RollLore.mask(data,id)!=null
                || (data.has(ItemStatHelper.key(key),PersistentDataType.INTEGER)
                    && data.get(ItemStatHelper.key(key),PersistentDataType.INTEGER)>0);
    }
    public static List<String> info(ItemStack item) {
        var data = item.getItemMeta().getPersistentDataContainer();
        var mods = modifiers(data);
        if (mods.tier()==null) return List.of();
        var result = new ArrayList<String>();
        result.add(formatColor(mods.tier().name()));
        result.add("§7Khuếch đại chỉ số gốc: §a+" + TierRules.Boost.numberText(mods.tier().amplifyPercent()) + "%");
        for (var entries : List.of(mods.tier().bonuses(),mods.rolls())) entries.forEach((id,amount) -> {
            if (present(data,id)) result.add("§7"+rules().label(id)+": §a+"+TierRules.Boost.numberText(amount)+" §7điểm cố định");
        });
        return result;
    }
    public static void applyTier(ItemStack item, String tierId) { apply(item, tierId, false); }
    public static void apply(ItemStack item, String tierId, boolean reroll) {
        var meta = item.getItemMeta();
        if (meta == null) throw new IllegalArgumentException("Cần một vật phẩm.");
        var data = meta.getPersistentDataContainer();
        String oldId = data.get(TIER_KEY, PersistentDataType.STRING);
        var previous = rules().find(oldId);
        var next = "none".equals(tierId) ? null : rules().require(tierId);
        if (next != null && next != previous && data.getOrDefault(ItemStatHelper.key("upgrade_level"),PersistentDataType.INTEGER,0) > next.policy().limit())
            throw new IllegalArgumentException("Cấp cường hóa hiện tại vượt giới hạn phẩm chất mới.");
        String last = data.get(LINES,PersistentDataType.STRING);
        if (next == null) {
            data.remove(TIER_KEY);
            data.remove(ROLLS);
        } else {
            if (reroll || previous != next || !data.has(ROLLS,PersistentDataType.STRING)) {
                var rolled = rules().draw(next,ThreadLocalRandom.current(),id -> present(data,id));
                data.set(ROLLS,PersistentDataType.STRING,TierRules.encode(rolled));
            }
            data.set(TIER_KEY,PersistentDataType.STRING,next.id());
        }
        data.remove(LINES); // Remove previously generated standalone bonuses on legacy items.
        if (data.has(ItemStatHelper.key("lore_format_id"),PersistentDataType.STRING)) {
            item.setItemMeta(meta);
            LoreGenerator.rebuild(item);
            return;
        }
        var originalKey = ItemStatHelper.key("original_lore");
        String tooltip = data.get(ItemStatHelper.key("tooltip_type"),PersistentDataType.STRING);
        String original = data.get(originalKey,PersistentDataType.STRING);
        List<String> lore = meta.hasLore() ? new ArrayList<>(meta.getLore()) : new ArrayList<>();
        if (tooltip != null && original != null) lore = original.isEmpty() ? new ArrayList<>() :
                new ArrayList<>(Arrays.asList(original.split(Pattern.quote(Tooltips.SEPARATOR),-1)));
        List<String> old = last != null ? Arrays.asList(last.split("\n",-1))
                : previous == null ? List.of() : List.of(formatColor(previous.name()));
        int index = old.isEmpty() ? -1 : Collections.lastIndexOfSubList(plain(lore),plain(old));
        if (index >= 0) lore.subList(index,index + old.size()).clear();
        meta.setLore(lore);
        if (tooltip != null) {
            data.set(originalKey,PersistentDataType.STRING,String.join(Tooltips.SEPARATOR,lore));
            Tooltips.wrapMetaWithTooltip(meta,tooltip);
        }
        item.setItemMeta(meta);
        StatsLore.updateLore(item);
    }
    private static List<String> plain(List<String> text) {
        return text.stream().map(ChatColor::stripColor).map(String::strip).toList();
    }
    private static List<String> lines(PersistentDataContainer data) {
        var t = tier(data);
        if (t == null) return List.of();
        return rules().lines(t)
                .stream().map(TiersLore::formatColor).toList();
    }
    public static List<String> getTierLines(ItemStack item) {
        return item == null || !item.hasItemMeta() ? List.of() : lines(item.getItemMeta().getPersistentDataContainer());
    }
    public static String getTierLine(ItemStack item) {
        var t = current(item);
        return t == null ? "" : formatColor(t.name());
    }
    private static String formatColor(String text) {
        if (text == null || text.isEmpty()) return text;
        Pattern hexPattern = Pattern.compile("&#([A-Fa-f0-9]{6})");
        Matcher matcher = hexPattern.matcher(text);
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
