package org.ThienNguyen.feature.storage;

import org.ThienNguyen.core.compat.PaperNames;
import java.io.IOException;
import java.util.*;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import org.ThienNguyen.Main;
import org.ThienNguyen.feature.roll.RollLore;
import org.ThienNguyen.feature.roll.RollRules;
import org.ThienNguyen.core.config.PluginConfigs.Folder;
import org.ThienNguyen.feature.lore.LoreGenerator;
import org.ThienNguyen.feature.lore.StorageCard;
import org.ThienNguyen.feature.tooltip.Tooltips;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.ThienNguyen.core.compat.PaperAttributes;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

public class ItemStorageManager {
    private final Main plugin;
    private final StorageFiles files;
    private Map<String,Map<String,ItemStack>> itemsByType = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
    private final Map<String,ItemStack> unique = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
    private final Map<String,List<String>> ids = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
    private List<String> types = List.of();
    private static final String PDC_NAMESPACE = "myitem";
    private static final String KEY_LORE_FORMAT_ID = "lore_format_id";
    private static final String KEY_TOOLTIP_TYPE = "tooltip_type";
    private static final String KEY_ORIGINAL_NAME = "original_name";
    private static final String KEY_ORIGINAL_LORE = "original_lore";

    public ItemStorageManager(Main plugin) {
        this.plugin = plugin;
        var root = Folder.ITEMS.in(plugin).toPath();
        files = new StorageFiles(root);
        if (plugin.getConfig().getBoolean("storage.install-samples",true)) {
            try { StorageSamples.install(root,plugin::getResource); }
            catch (IOException failure) { plugin.getLogger().warning("Storage samples: " + failure.getMessage()); }
        }
        loadAllItems();
    }
    public void loadAllItems() { reload(); }
    public boolean reload() {
        try { prepareReload().run(); return true; }
        catch (RuntimeException bad) { plugin.getLogger().severe("Storage: " + bad.getMessage()); return false; }
    }
    public Runnable prepareReload() {
        var next = new TreeMap<String,Map<String,ItemStack>>(String.CASE_INSENSITIVE_ORDER);
        try {
            for (var file : files.index().entrySet()) {
                next.put(file.getKey(),parse(file.getKey(),StorageFiles.load(file.getValue())));
            }
        } catch (IOException | RuntimeException bad) {
            throw new IllegalArgumentException("items/: " + bad.getMessage(),bad);
        }
        return () -> { itemsByType = next; reindex(); };
    }
    private Map<String,ItemStack> parse(String type,YamlConfiguration yaml) {
        var items = new TreeMap<String,ItemStack>(String.CASE_INSENSITIVE_ORDER);
        for (String id : yaml.getKeys(false)) {
            try {
                var item = buildItemFromConfig(yaml,id);
                if (item == null || item.getType().isAir()) throw new IllegalArgumentException("material không hợp lệ");
                // Mark only items with hidden lines, so plain materials still stack with vanilla drops.
                boolean masked = item.hasItemMeta() && RollLore.hidden(item.getItemMeta());
                if (masked || (item.hasItemMeta() && RollLore.identified(item.getItemMeta())))
                    item.editMeta(meta -> meta.getPersistentDataContainer().set(
                            org.ThienNguyen.feature.stats.ItemStatHelper.key("storage_origin"),PersistentDataType.STRING,type+"/"+id));
                if (yaml.contains(id+".auto-lore") && !yaml.isBoolean(id+".auto-lore")) throw new IllegalArgumentException("auto-lore: true/false");
                if (yaml.isString(id+".lore-format") && !StorageCard.ID.equals(yaml.getString(id+".lore-format")) && !plugin.getLoreFormatConfig().isList(yaml.getString(id+".lore-format")))
                    throw new IllegalArgumentException("lore-format: "+yaml.getString(id+".lore-format"));
                if (yaml.getBoolean(id+".auto-lore",false) && !yaml.isString(id+".lore-format")) {
                    var meta = item.getItemMeta();
                    List<String> lines = meta.hasLore() ? new ArrayList<>(meta.getLore()) : new ArrayList<>();
                    var rolled = org.ThienNguyen.feature.roll.RollLore.keys(meta);
                    lines.addAll(org.ThienNguyen.feature.lore.StatsLore.getStatsList(item,new ArrayList<>(rolled)));
                    for (var row : RollLore.pending(meta.getPersistentDataContainer())) {
                        String key = RollRules.loreKey(row.stat());
                        RollLore.track(meta.getPersistentDataContainer(),key,org.ThienNguyen.feature.lore.StatsLore.getSingleStat(item,key));
                    }
                    org.ThienNguyen.feature.roll.RollLore.refresh(meta,lines,false);
                    if (yaml.isConfigurationSection(id+".element"))
                        lines.addAll(org.ThienNguyen.feature.lore.ElementLore.getElementList(item));
                    meta.setLore(lines);
                    item.setItemMeta(meta);
                    var tier = org.ThienNguyen.feature.lore.TiersLore.current(item);
                    if (tier != null) org.ThienNguyen.feature.lore.TiersLore.applyTier(item,tier.id());
                }
                if (masked && !yaml.getBoolean(id+".auto-lore",false) && !yaml.isString(id+".lore-format")) org.ThienNguyen.feature.lore.StatsLore.updateLore(item);
                var tooltip = yaml.getString(id+".tooltip");
                if (tooltip != null && !tooltip.isEmpty()) Tooltips.reapplyTooltipSilent(item,tooltip);
                else if (yaml.isString(id+".lore-format")) LoreGenerator.rebuild(item);
                items.put(id,item);
            } catch (RuntimeException e) {
                throw new IllegalArgumentException(type+"/"+id+": "+e.getMessage(),e);
            }
        }
        return items;
    }
    private void reindex() {
        unique.clear();
        ids.clear();
        types = List.copyOf(itemsByType.keySet());
        for (var entry : itemsByType.entrySet()) {
            ids.put(entry.getKey(),List.copyOf(entry.getValue().keySet()));
            entry.getValue().forEach((id,item) -> unique.put(id,unique.containsKey(id) ? null : item));
        }
    }
    /** Read the representative material from the cache without cloning a whole item. */
    Material firstMaterial(String type) {
        var group = itemsByType.get(type);
        return group == null || group.isEmpty() ? null : group.values().iterator().next().getType();
    }
    public List<String> getTypeNames() { return types; }
    public List<String> getIdsByType(String type) { return ids.getOrDefault(type,List.of()); }
    public List<String> getAllIds() { return List.copyOf(unique.keySet()); }
    public ItemStack getItem(String type,String id) {
        var group = itemsByType.get(type);
        var item = group == null ? null : group.get(id);
        return item == null ? null : item.clone();
    }
    public ItemStack getItem(String ref) {
        int slash = ref.indexOf('/');
        if (slash >= 0) return getItem(ref.substring(0,slash),ref.substring(slash+1));
        var item = unique.get(ref);
        return item == null ? null : item.clone();
    }
    public boolean createTypeFile(String type) {
        try {
            var file = files.resolve(type);
            if (itemsByType.containsKey(type) || java.nio.file.Files.exists(file)) return false;
            StorageFiles.commit(file,StorageFiles.load(file));
            itemsByType.put(type,new TreeMap<>(String.CASE_INSENSITIVE_ORDER));
            reindex();
            return true;
        } catch (IOException | IllegalArgumentException e) {
            plugin.getLogger().warning("Storage: " + e.getMessage());
            return false;
        }
    }
    public boolean saveItemToType(String type,String id,ItemStack item) {
        try { store(type,id,item,true); return true; }
        catch (IOException | RuntimeException bad) { plugin.getLogger().warning("Storage: "+bad.getMessage()); return false; }
    }
    public void store(String type,String id,ItemStack item,boolean overwrite) throws IOException {
        StorageFiles.validate(type,id);
        var file = files.resolve(type);
        var config = StorageFiles.load(file);
        String current = StorageFiles.existing(config,id);
        if (current != null && !overwrite) throw new IllegalArgumentException("Đã có ID này. Để ghi đè: /mi save "+type+" "+id+" confirm");
        if (current != null) id = current;
        boolean auto = config.getBoolean(id+".auto-lore", false);
        var comments = config.getComments(id);
        config.set(id,null);
        writeItem(config,id,item,auto || RollLore.hidden(item.getItemMeta()));
        config.setComments(id,comments);
        publish(file,config);
    }
    public void delete(String type,String id) throws IOException {
        StorageFiles.validate(type,id);
        var file = files.resolve(type);
        var config = StorageFiles.load(file);
        String current = StorageFiles.existing(config,id);
        if (current == null) throw new IllegalArgumentException("Không có "+type+"/"+id);
        config.set(current,null);
        publish(file,config);
    }
    private void publish(java.nio.file.Path file,YamlConfiguration yaml) throws IOException {
        String filename = file.getFileName().toString();
        String type = filename.substring(0,filename.length()-4);
        var updated = parse(type,yaml);
        StorageFiles.commit(file,yaml);
        itemsByType.put(type,updated);
        reindex();
    }
    private void writeItem(YamlConfiguration config,String id,ItemStack item,boolean auto) {
        ItemMeta meta = item.getItemMeta();
        if (meta == null) throw new IllegalArgumentException("Không thể lưu vật phẩm này.");
        String path = id + ".";
        config.set(path + "material", item.getType().name());
        if (item.getAmount() != 1) config.set(path + "amount", item.getAmount());
        // Keep subtype metadata (potions, books, skulls, third-party tags) outside the editable projection.
        var base = item.clone();
        var residual = base.getItemMeta();
        residual.setDisplayName(null);
        residual.setLore(null);
        residual.setUnbreakable(false);
        residual.removeItemFlags(residual.getItemFlags().toArray(ItemFlag[]::new));
        for (var enchant : residual.getEnchants().keySet()) residual.removeEnchant(enchant);
        if (residual.hasCustomModelData()) residual.setCustomModelData(null);
        var extra = residual.getPersistentDataContainer();
        PersistentDataContainer formatPdc = meta.getPersistentDataContainer();
        String loreFormatId = formatPdc.get(new NamespacedKey(Main.getInstance(), KEY_LORE_FORMAT_ID), PersistentDataType.STRING);
        String tooltipType  = formatPdc.get(new NamespacedKey(Main.getInstance(), KEY_TOOLTIP_TYPE), PersistentDataType.STRING);
        boolean isGenerated = (loreFormatId != null && !loreFormatId.isEmpty())
                || (tooltipType != null && !tooltipType.isEmpty());
        config.set(path + "lore-format", (loreFormatId != null && !loreFormatId.isEmpty()) ? loreFormatId : null);
        config.set(path + "tooltip", (tooltipType != null && !tooltipType.isEmpty()) ? tooltipType : null);
        String nameToSave = null;
        if (isGenerated) {
            String rawOriginalName = formatPdc.get(new NamespacedKey(Main.getInstance(), KEY_ORIGINAL_NAME), PersistentDataType.STRING);
            if (rawOriginalName != null && !rawOriginalName.isEmpty()) nameToSave = rawOriginalName;
        }
        if (nameToSave == null && meta.hasDisplayName()) {
            nameToSave = meta.getDisplayName();
        }
        config.set(path + "name", nameToSave == null ? null : nameToSave.replace('§','&'));
        if (meta.hasCustomModelData()) config.set(path + "model-id", meta.getCustomModelData());
        List<String> loreToSave = null;
        if (isGenerated) {
            String rawOriginalLore = formatPdc.get(new NamespacedKey(Main.getInstance(), KEY_ORIGINAL_LORE), PersistentDataType.STRING);
            if (rawOriginalLore != null) {
                loreToSave = rawOriginalLore.isEmpty()
                        ? new ArrayList<>()
                        : new ArrayList<>(Arrays.asList(rawOriginalLore.split(Pattern.quote(Tooltips.SEPARATOR))));
            }
        }
        if (loreToSave == null && meta.hasLore()) {
            loreToSave = meta.getLore();
        }
        if (StorageCard.ID.equals(loreFormatId)) loreToSave=StorageCard.save(meta,config,path);
        if (auto) {
            config.set(path+"auto-lore",true);
            if (loreToSave != null && loreFormatId == null) {
                var custom = new ArrayList<>(loreToSave);
                var rolled = org.ThienNguyen.feature.roll.RollLore.keys(meta);
                var generated = new ArrayList<>(org.ThienNguyen.feature.lore.StatsLore.getStatsList(item,new ArrayList<>(rolled)));
                generated.addAll(org.ThienNguyen.feature.lore.ElementLore.getElementList(item));
                for (String line : generated) {
                    String visible = org.bukkit.ChatColor.stripColor(line);
                    for (int i=custom.size()-1;i>=0;i--) if (org.bukkit.ChatColor.stripColor(custom.get(i)).equals(visible)) {
                        custom.remove(i);
                        break;
                    }
                }
                loreToSave = custom;
            }
        }
        if (loreToSave != null && !loreToSave.isEmpty()) {
            List<String> lore = loreToSave.stream()
                    .map(line -> line.replace("§", "&"))
                    .collect(Collectors.toList());
            config.set(path + "lore", lore);
        } else {
            config.set(path + "lore", null);
        }
        if (!item.getEnchantments().isEmpty()) {
            for (Map.Entry<Enchantment, Integer> entry : item.getEnchantments().entrySet()) {
                config.set(path + "enchants." + entry.getKey().getKey().toString(), entry.getValue());
            }
        }
        // Native bytes retain exact modifier keys, slots and operations.
        if (!meta.getItemFlags().isEmpty()) {
            List<String> flags = new ArrayList<>();
            for (ItemFlag flag : meta.getItemFlags()) flags.add(flag.name());
            config.set(path + "flags", flags);
        } else {
            config.set(path + "flags", null);
        }
        if (meta.isUnbreakable()) {
            config.set(path + "unbreakable", true);
        } else {
            config.set(path + "unbreakable", null);
        }
        PersistentDataContainer pdc = meta.getPersistentDataContainer();
        if (!pdc.getKeys().isEmpty()) {
            config.set(path + "stats", null);
            config.set(path + "element", null);
            config.set(path + "effect", null);
            config.set(path + "ability", null);
            config.set(path + "pdc", null);
            for (NamespacedKey key : pdc.getKeys()) {
                if (!PDC_NAMESPACE.equals(key.getNamespace()) || key.getKey().contains(".")) continue;
                String fullKey = key.getKey();
                if (((auto || loreFormatId != null) && org.ThienNguyen.feature.lore.StatsLore.internal(fullKey)) || (StorageCard.ID.equals(loreFormatId) && StorageCard.internal(fullKey)) || RollLore.internal(fullKey) || fullKey.equals("storage_origin") || fullKey.equalsIgnoreCase(KEY_LORE_FORMAT_ID)
                        || fullKey.equalsIgnoreCase(KEY_TOOLTIP_TYPE)
                        || fullKey.equalsIgnoreCase(KEY_ORIGINAL_NAME)
                        || fullKey.equalsIgnoreCase(KEY_ORIGINAL_LORE)) {
                    extra.remove(key);
                    continue;
                }
                Object value = null;
                if (pdc.has(key, PersistentDataType.STRING)) {
                    value = pdc.get(key, PersistentDataType.STRING);
                } else if (pdc.has(key, PersistentDataType.INTEGER)) {
                    value = pdc.get(key, PersistentDataType.INTEGER);
                } else if (pdc.has(key, PersistentDataType.DOUBLE)) {
                    value = pdc.get(key, PersistentDataType.DOUBLE);
                }
                if (value == null) continue;
                extra.remove(key);
                if (fullKey.equalsIgnoreCase("item_abilities")) {
                    String raw = value.toString();
                    if (!raw.isEmpty()) {
                        for (String part : raw.split(",")) {
                            String[] bits = part.trim().split(":", 2);
                            if (bits.length >= 2) {
                                config.set(path + "ability." + bits[0].trim(), bits[1].trim());
                            }
                        }
                    }
                }
                else if (fullKey.equalsIgnoreCase("item_effects_map")) {
                    String raw = value.toString();
                    if (!raw.isEmpty()) {
                        for (String part : raw.split(";")) {
                            if (part.trim().isEmpty()) continue;
                            String[] bits = part.trim().split(":", 2);
                            if (bits.length >= 2) {
                                try {
                                    config.set(path + "effect." + bits[0].trim(), Integer.parseInt(bits[1].trim()));
                                } catch (NumberFormatException e) {
                                    config.set(path + "effect." + bits[0].trim(), bits[1].trim());
                                }
                            }
                        }
                    }
                }
                else if (fullKey.toLowerCase().startsWith("elem_")) {
                    String elemName = fullKey.substring(5);
                    config.set(path + "element." + elemName, value);
                }
                else {
                    config.set(path + "stats." + fullKey, value);
                }
            }
        }
        for (var hidden : RollLore.pending(pdc)) config.set(path+"stats."+hidden.stat(),hidden.mask());
        base.setItemMeta(residual);
        if (base.hasItemMeta()) config.set(path+"native-data", Base64.getEncoder().encodeToString(base.serializeAsBytes()));
    }
    private ItemStack buildItemFromConfig(FileConfiguration config, String id) {
        String path = id + ".";
        String materialName = config.getString(path + "material");
        if (materialName == null) return null;
        Material material = PaperNames.material(materialName);
        if (material == null || material.isAir() || !material.isItem()) return null;
        String extra = config.getString(path+"native-data");
        ItemStack item = extra == null ? new ItemStack(material) : ItemStack.deserializeBytes(Base64.getDecoder().decode(extra));
        if (item.getType() != material) throw new IllegalArgumentException("material khác native-data");
        if (config.contains(path+"amount") && !config.isInt(path+"amount")) throw new IllegalArgumentException("amount phải là số nguyên");
        int count = config.getInt(path+"amount",1);
        if (count < 1 || count > item.getMaxStackSize()) throw new IllegalArgumentException("amount vượt giới hạn");
        item.setAmount(count);
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return item;
        if (config.contains(path + "name")) {
            meta.setDisplayName(org.bukkit.ChatColor.translateAlternateColorCodes('&',config.getString(path + "name")));
        }
        if (config.contains(path + "model-id")) {
            meta.setCustomModelData(config.getInt(path + "model-id"));
        }
        if (config.contains(path + "lore")) {
            List<String> lore = config.getStringList(path + "lore");
            lore.replaceAll(line -> org.bukkit.ChatColor.translateAlternateColorCodes('&',line));
            meta.setLore(lore);
        }
        if (config.contains(path + "enchants")) {
            ConfigurationSection enchantSection = config.getConfigurationSection(path + "enchants");
            if (enchantSection != null) {
                for (String key : enchantSection.getKeys(false)) {
                    Enchantment enchant = Enchantment.getByKey(NamespacedKey.fromString(key.toLowerCase(Locale.ROOT)));
                    if (enchant != null) {
                        meta.addEnchant(enchant, enchantSection.getInt(key), true);
                    }
                }
            }
        }
        if (config.contains(path + "attributes")) {
            ConfigurationSection attrSection = config.getConfigurationSection(path + "attributes");
            if (attrSection != null) {
                for (String attrKey : attrSection.getKeys(false)) {
                    try {
                        Attribute attribute = PaperAttributes.find(attrKey);
                        if (attribute == null) continue;
                        ConfigurationSection modSection = attrSection.getConfigurationSection(attrKey);
                        if (modSection != null) {
                            for (String modKey : modSection.getKeys(false)) {
                                String name = modSection.getString(modKey + ".name");
                                double amount = modSection.getDouble(modKey + ".amount");
                                AttributeModifier.Operation op = AttributeModifier.Operation.valueOf(
                                        modSection.getString(modKey + ".operation"));
                                String slotStr = modSection.getString(modKey + ".slot");
                                EquipmentSlot slot = (slotStr == null || slotStr.equalsIgnoreCase("ALL"))
                                        ? null : EquipmentSlot.valueOf(slotStr);
                                AttributeModifier modifier = new AttributeModifier(
                                        UUID.randomUUID(),
                                        name != null ? name : "attr",
                                        amount, op, slot);
                                meta.addAttributeModifier(attribute, modifier);
                            }
                        }
                    } catch (IllegalArgumentException ignored) {}
                }
            }
        }
        if (config.contains(path + "flags")) {
            for (String flagName : config.getStringList(path + "flags")) {
                try {
                    meta.addItemFlags(ItemFlag.valueOf(flagName));
                } catch (IllegalArgumentException ignored) {}
            }
        }
        if (config.contains(path + "unbreakable")) {
            meta.setUnbreakable(config.getBoolean(path + "unbreakable"));
        }
        PersistentDataContainer pdc = meta.getPersistentDataContainer();
        for (var row : plugin.rollRules().fromConfig(config.getConfigurationSection(id))) RollLore.put(pdc,row);
        if (config.contains(path + "stats")) {
            ConfigurationSection sec = config.getConfigurationSection(path + "stats");
            if (sec != null) {
                for (String key : sec.getKeys(false)) {
                    if (!RollRules.mask(sec.get(key))) setPdcValue(pdc, key, sec.get(key));
                }
            }
        }
        if (config.contains(path + "element")) {
            ConfigurationSection sec = config.getConfigurationSection(path + "element");
            if (sec != null) {
                for (String key : sec.getKeys(false)) {
                    setPdcValue(pdc, "elem_" + key, sec.get(key));
                }
            }
        }
        if (config.contains(path + "effect")) {
            ConfigurationSection sec = config.getConfigurationSection(path + "effect");
            if (sec != null) {
                StringBuilder sb = new StringBuilder();
                for (String key : sec.getKeys(false)) {
                    sb.append(key).append(":").append(sec.get(key)).append(";");
                }
                if (sb.length() > 0) {
                    setPdcValue(pdc, "item_effects_map", sb.toString());
                }
            }
        }
        if (config.contains(path + "ability")) {
            ConfigurationSection sec = config.getConfigurationSection(path + "ability");
            if (sec != null) {
                StringBuilder sb = new StringBuilder();
                for (String key : sec.getKeys(false)) {
                    if (sb.length() > 0) sb.append(",");
                    sb.append(key).append(":").append(sec.get(key));
                }
                if (sb.length() > 0) {
                    setPdcValue(pdc, "item_abilities", sb.toString());
                }
            }
        }
        if (config.contains(path + "pdc")) {
            ConfigurationSection pdcSection = config.getConfigurationSection(path + "pdc");
            if (pdcSection != null) {
                for (String keyStr : pdcSection.getKeys(false)) {
                    String[] parts = keyStr.split(":");
                    NamespacedKey key = (parts.length > 1)
                            ? new NamespacedKey(parts[0], parts[1])
                            : new NamespacedKey(PDC_NAMESPACE, parts[0]);
                    Object value = pdcSection.get(keyStr);
                    if (value instanceof String) pdc.set(key, PersistentDataType.STRING, (String) value);
                    else if (value instanceof Integer) pdc.set(key, PersistentDataType.INTEGER, (Integer) value);
                    else if (value instanceof Double) pdc.set(key, PersistentDataType.DOUBLE, (Double) value);
                    else if (value instanceof Byte) pdc.set(key, PersistentDataType.BYTE, (Byte) value);
                    else if (value instanceof Float) pdc.set(key, PersistentDataType.FLOAT, (Float) value);
                }
            }
        }
        String loreFormatId = config.getString(path + "lore-format");
        String tooltipType  = config.getString(path + "tooltip");
        if (loreFormatId != null && !loreFormatId.isEmpty()) {
            pdc.set(new NamespacedKey(Main.getInstance(), KEY_LORE_FORMAT_ID), PersistentDataType.STRING, loreFormatId);
            if (StorageCard.ID.equals(loreFormatId)) StorageCard.attach(meta, config.getConfigurationSection(id));
        }
        if (tooltipType != null && !tooltipType.isEmpty()) {
            pdc.set(new NamespacedKey(Main.getInstance(), KEY_TOOLTIP_TYPE), PersistentDataType.STRING, tooltipType);
        }
        item.setItemMeta(meta);
        return item;
    }
    /** Helper: set giá trị vào PDC với namespace myitem */
    private void setPdcValue(PersistentDataContainer pdc, String key, Object value) {
        NamespacedKey nsKey = new NamespacedKey(PDC_NAMESPACE, key);
        if (value instanceof Number numeric && (org.ThienNguyen.feature.stats.StatEditor.TYPES.contains(key)
                && !key.equals("level_require") && !key.equals("class_require") || key.startsWith("pct_")
                || key.equals("effectresistance") || key.equals("critical_damage_reduction"))) {
            pdc.set(nsKey, PersistentDataType.DOUBLE, numeric.doubleValue());
        } else if (value instanceof String) {
            pdc.set(nsKey, PersistentDataType.STRING, (String) value);
        } else if (value instanceof Integer) {
            pdc.set(nsKey, PersistentDataType.INTEGER, (Integer) value);
        } else if (value instanceof Double) {
            pdc.set(nsKey, PersistentDataType.DOUBLE, (Double) value);
        } else if (value instanceof Float) {
            pdc.set(nsKey, PersistentDataType.FLOAT, (Float) value);
        } else if (value instanceof Byte) {
            pdc.set(nsKey, PersistentDataType.BYTE, (Byte) value);
        } else if (value instanceof Number) {
            pdc.set(nsKey, PersistentDataType.DOUBLE, ((Number) value).doubleValue());
        }
    }
}
