package org.ThienNguyen.feature.lore;

import java.util.*;
import java.util.function.Function;
import org.ThienNguyen.feature.stats.ItemStatHelper;
import org.bukkit.ChatColor;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

/** Presentation only. All gameplay sections come from the same live resolvers as LoreFormat. */
public final class StorageCard {
    public static final String ID = "storage_rpg";
    private static final String PREFIX = "storage_card_";
    private static final List<String> FIELDS = List.of("accent","title","subtitle","seal","grade");
    private static final Set<String> SECTIONS = Set.of("tier","stats","element","ability","skill","effect","sockets");
    private StorageCard() {}

    public static void validate(ConfigurationSection cfg) {
        if (cfg==null || !cfg.isList("header") || !cfg.isList("footer") || !cfg.isConfigurationSection("sections"))
            throw new IllegalArgumentException("lore/storage.yml: header, sections, footer");
        if (!cfg.isInt("width") || cfg.getInt("width")<60 || cfg.getInt("width")>360)
            throw new IllegalArgumentException("width: 60–360");
        if (!cfg.isInt("stat-column") || cfg.getInt("stat-column")<0 || cfg.getInt("stat-column")>60)
            throw new IllegalArgumentException("stat-column: 0–60");
        for (String key : cfg.getConfigurationSection("sections").getKeys(false))
            if (!SECTIONS.contains(key) || !cfg.isString("sections."+key)) throw new IllegalArgumentException("sections."+key);
    }
    public static void attach(ItemMeta meta,ConfigurationSection def) {
        var data=meta.getPersistentDataContainer();
        for (String key : FIELDS) {
            String value=def.getString("card."+key);
            if (value!=null) data.set(ItemStatHelper.key(PREFIX+key),PersistentDataType.STRING,value);
        }
        if (def.isList("lore")) data.set(ItemStatHelper.key("external_lore"),PersistentDataType.STRING,String.join("\n",def.getStringList("lore")));
    }
    public static boolean internal(String key) { return key.startsWith(PREFIX) || key.equals("external_lore"); }
    public static List<String> save(ItemMeta meta,ConfigurationSection config,String path) {
        var data=meta.getPersistentDataContainer();
        for (String key : FIELDS) config.set(path+"card."+key,data.get(ItemStatHelper.key(PREFIX+key),PersistentDataType.STRING));
        String raw=data.get(ItemStatHelper.key("external_lore"),PersistentDataType.STRING);
        return raw==null || raw.isEmpty() ? List.of() : Arrays.asList(raw.split("\n",-1));
    }
    static Map<String,String> fields(ItemMeta meta) {
        var data=meta.getPersistentDataContainer();
        Map<String,String> result=new HashMap<>();
        for (String key : FIELDS) result.put(key,data.getOrDefault(ItemStatHelper.key(PREFIX+key),PersistentDataType.STRING,""));
        return result;
    }
    public static List<String> render(ConfigurationSection cfg,Map<String,String> fields,Function<String,List<String>> resolve) {
        var values=new HashMap<>(fields);
        var tier=resolve.apply("tier");
        if (tier!=null && !tier.isEmpty()) values.put("grade",tier.getFirst());
        var themes=cfg.getConfigurationSection("themes");
        if (themes!=null) {
            String accent=fields.getOrDefault("accent","").replace('§','&');
            String name=cfg.getString("palette."+accent,"default");
            var theme=themes.getConfigurationSection(name);
            if (theme==null) theme=themes.getConfigurationSection("default");
            if (theme!=null) for (String key : theme.getKeys(false)) values.put(key,theme.getString(key,""));
            values.put("type",typeLabel(fields.getOrDefault("title","")));
            String seal=fields.getOrDefault("seal","");
            // Most samples use the item name as the seal. Only repeat it if it is a distinct epithet.
            values.put("ending",seal.isBlank() || seal.equalsIgnoreCase(fields.get("subtitle")) ? "Kết Thúc" : seal);
        }
        int width=cfg.getInt("width",196);
        var output=new ArrayList<String>();
        for (String line : cfg.getStringList("header")) {
            if (line.equals("{lore}")) {
                var story=resolve.apply("lore");
                if (story!=null) {
                    if (cfg.getBoolean("reflow-story")) addStory(output,story,width);
                    else for (String text : story) output.add(color(text));
                }
            } else output.add(style(line,values,width));
        }
        var sections=cfg.getConfigurationSection("sections");
        if (sections!=null) for (String key : sections.getKeys(false)) {
            List<String> body = key.equals("tier") ? tier : resolve.apply(key);
            if (body==null || body.isEmpty()) continue;
            output.add("");
            output.add(style(sections.getString(key,""),values,width));
            output.addAll(body);
        }
        output.add("");
        for (String line : cfg.getStringList("footer")) output.add(style(line,values,width));
        return output;
    }
    private static String typeLabel(String title) {
        var words=new StringJoiner(" ");
        for (String word : title.split(" +")) if (!word.isEmpty())
            words.add(word.substring(0,1)+word.substring(1).toLowerCase(Locale.ROOT));
        return words.toString();
    }

    // Older sample files wrap the same sentence across several &8&o lines.
    // Join only those fragments; custom colors and deliberate paragraph breaks stay intact.
    private static void addStory(List<String> out,List<String> lines,int width) {
        var sentence=new StringBuilder();
        for (String raw : lines) {
            String line=color(raw);
            if (!line.startsWith("§8§o")) {
                wrap(out,sentence.toString(),width);
                sentence.setLength(0);
                out.add(line);
                continue;
            }
            if (!sentence.isEmpty()) sentence.append(' ');
            sentence.append(line.substring(4).strip());
            if (!sentence.isEmpty() && ".!?…".indexOf(sentence.charAt(sentence.length()-1))>=0) {
                wrap(out,sentence.toString(),width);
                sentence.setLength(0);
            }
        }
        wrap(out,sentence.toString(),width);
    }

    private static void wrap(List<String> out,String text,int width) {
        if (text.isBlank()) return;
        int pixels=StatsLore.getStringPixelWidth(text);
        int rows=(pixels+width-1)/width;
        int target=(pixels+rows-1)/rows;
        String line="";
        int used=0;
        for (String word : text.split(" +")) {
            int size=StatsLore.getStringPixelWidth(word);
            int next=used+4+size;
            if (used>0 && (next>width || (rows>1 && next-target>target-used))) {
                out.add("§7§o"+line);
                line="";
                used=0;
                rows--;
            }
            line+=used==0 ? word : " "+word;
            used=used==0 ? size : next;
        }
        if (!line.isEmpty()) out.add("§7§o"+line);
    }
    private static String color(String value) { return ChatColor.translateAlternateColorCodes('&',value); }
    private static String style(String line,Map<String,String> fields,int width) {
        boolean center=line.startsWith("center:");
        if (center) line=line.substring(7);
        for (var entry : fields.entrySet()) line=line.replace("{"+entry.getKey()+"}",entry.getValue());
        for (String key : FIELDS) line=line.replace("{"+key+"}","");
        String text=color(line);
        return center ? " ".repeat(Math.max(0,(Math.min(360,width)-StatsLore.getStringPixelWidth(text))/8))+text : text;
    }
}
