package org.ThienNguyen.feature.upgrade;

import org.ThienNguyen.core.compat.PaperNames;
import org.ThienNguyen.feature.history.ItemHistory;
import java.util.*;
import org.ThienNguyen.Main;
import org.ThienNguyen.feature.lore.StatsLore;
import org.ThienNguyen.feature.lore.TiersLore;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

public class Upgrade {
    private static final NamespacedKey FAILURES = new NamespacedKey(Main.getInstance(), "upgrade_failures");
    private final FileConfiguration settings = Main.getInstance().getUpgradeConfig();
    private static final NamespacedKey LEVEL_KEY = new NamespacedKey(Main.getInstance(), "upgrade_level");
    private static final NamespacedKey GEM_ID_KEY = new NamespacedKey(Main.getInstance(), "gem_id");
    private static final NamespacedKey PROTECT_KEY = new NamespacedKey(Main.getInstance(), "protection_scroll");
    private static final NamespacedKey BASE_NAME_KEY = new NamespacedKey(Main.getInstance(), "base_name");
    private final Map<Integer, GemConfig> gemConfigs = new HashMap<>();
    private final Map<Integer, Double> levelChances = new HashMap<>();
    private final Map<String, Double> statMultipliers = new HashMap<>();
    private final TreeMap<Integer, String> colorLevels = new TreeMap<>();
    private UpgradeCosts upgradeCosts;
    private String displayFormat;
    private int maxLevel;
    private double defaultChance;
    public Upgrade() {
        loadConfig();
    }
    public void loadConfig() {
        FileConfiguration gConfig = Main.getInstance().getUpgradeGemConfig();
        gemConfigs.clear();
        if (gConfig != null) {
            for (String key : gConfig.getKeys(false)) {
                try {
                    int id = Integer.parseInt(key);
                    ConfigurationSection sec = gConfig.getConfigurationSection(key);
                    gemConfigs.put(id, new GemConfig(
                            sec.getDouble("chance-per-level", 0.0),
                            sec.getDouble("percent-chance", 0.0),
                            PaperNames.matchMaterial(sec.getString("material", "EMERALD")),
                            sec.getString("display-name", "&fĐá Cường Hóa")
                    ));
                } catch (Exception ignored) {}
            }
        }
        FileConfiguration config = Main.getInstance().getUpgradeConfig();
        displayFormat = config.getString("display-format", "%name% %color%[+ %level%]");
        maxLevel = config.getInt("max-level", 15);
        levelChances.clear();
        ConfigurationSection lvSec = config.getConfigurationSection("levels");
        if (lvSec != null) {
            for (String key : lvSec.getKeys(false)) {
                if (!key.equals("default-chance")) {
                    try {
                        levelChances.put(Integer.parseInt(key), lvSec.getDouble(key));
                    } catch (NumberFormatException ignored) {}
                }
            }
            defaultChance = lvSec.getDouble("default-chance", 30.0);
        }
        statMultipliers.clear();
        ConfigurationSection statSec = config.getConfigurationSection("upgrade-stats");
        if (statSec != null) {
            for (String stat : statSec.getKeys(false)) {
                double factor = statSec.getDouble(stat);
                if (Double.isFinite(factor) && factor > -1 && stat.matches("[a-z0-9._/-]+")) {
                    statMultipliers.put(stat, factor);
                } else {
                    Main.getInstance().getLogger().warning("Invalid upgrade-stats entry: " + stat);
                }
            }
        }
        colorLevels.clear();
        ConfigurationSection colorSec = config.getConfigurationSection("color-levels");
        if (colorSec != null) {
            for (String key : colorSec.getKeys(false)) {
                try {
                    colorLevels.put(Integer.parseInt(key), colorSec.getString(key));
                } catch (NumberFormatException ignored) {}
            }
        }
        upgradeCosts = new UpgradeCosts(config);
    }
    enum Result { REJECTED, SUCCESS, FAILURE }

    int limit(ItemStack item) { return TiersLore.policy(item).cap(maxLevel); }
    boolean atMax(ItemStack item) { return getItemLevel(item) >= limit(item); }
    double costFor(ItemStack item, int level) { return TiersLore.policy(item).price(getUpgradeCost(level)); }

    public static boolean charge(Player player, double cost) {
        if (cost == 0) return true;
        if (Main.getInstance().getServer().getPluginManager().getPlugin("Vault") == null) {
            player.sendMessage("§cVault is required for paid actions.");
            return false;
        }
        var economy = Main.getEconomy();
        if (!Double.isFinite(cost) || cost < 0 || economy == null) {
            player.sendMessage("§cEconomy unavailable or invalid cost.");
            return false;
        }
        if (!economy.has(player, cost) || !economy.withdrawPlayer(player, cost).transactionSuccess()) {
            player.sendMessage(Main.getInstance().getLangManager().getMessage("upgrade.not-enough-money",
                    "{cost}", String.valueOf(cost)));
            return false;
        }
        return true;
    }

    Result processUpgrade(Player player, ItemStack item, ItemStack gem, ItemStack protect) {
        var lang = Main.getInstance().getLangManager();
        int currentLevel = getItemLevel(item);
        int nextLevel = currentLevel + 1;
        if (atMax(item)) {
            player.sendMessage(lang.getMessage("upgrade.max-level"));
            return Result.REJECTED;
        }
        double cost = costFor(item,nextLevel);
        boolean hasProtection = isProtectionScroll(protect);
        double finalChance = calculateFinalChance(item, gem);
        if (!isValidGem(gem) || !Double.isFinite(finalChance)) return Result.REJECTED;
        if (cost != 0) {
            if (!charge(player, cost)) return Result.REJECTED;
            player.sendMessage(lang.getMessage("upgrade.pay-success", "{cost}", String.valueOf(cost)));
        }
        gem.setAmount(gem.getAmount() - 1);
        if (hasProtection) {
            protect.setAmount(protect.getAmount() - 1);
        }
        if (new Random().nextDouble() * 100 < finalChance) {
            if (pityEnabled()) item.editMeta(meta -> meta.getPersistentDataContainer().remove(FAILURES));
            applyStats(item, true);
            setItemLevel(item, nextLevel);
            updateItemName(item, nextLevel);
            StatsLore.updateLore(item, false);
            player.sendMessage(lang.getMessage("upgrade.success",
                    "{level}", String.valueOf(nextLevel),
                    "{chance}", String.valueOf((int)finalChance),
                    "{cost}", String.valueOf((int)cost)));
            ItemHistory.add(player, item, "Upgrade +" + currentLevel + " → +" + nextLevel);
            return Result.SUCCESS;
        } else {
            if (pityEnabled()) {
                int count = Math.min(1_000_000, failures(item) + 1);
                item.editMeta(meta -> meta.getPersistentDataContainer().set(FAILURES, PersistentDataType.INTEGER, count));
            }
            ItemHistory.add(player, item, "Upgrade failed +" + currentLevel + " → +" +
                    (hasProtection ? currentLevel : Math.max(0, currentLevel - 1)) + (hasProtection ? " (protected)" : ""));
            if (hasProtection) {
                player.sendMessage(lang.getMessage("upgrade.protected",
                        "{cost}", String.valueOf((int)cost)));
                return Result.FAILURE;
            }
            if (currentLevel > 0) {
                applyStats(item, false);
                int backLevel = currentLevel - 1;
                setItemLevel(item, backLevel);
                updateItemName(item, backLevel);
                StatsLore.updateLore(item, false);
                String levelStr = (backLevel == 0) ? lang.getMessage("upgrade.base-level-name") : "+" + backLevel;
                player.sendMessage(lang.getMessage("upgrade.failed-down",
                        "{level}", levelStr,
                        "{chance}", String.valueOf((int)finalChance),
                        "{cost}", String.valueOf((int)cost)));
            } else {
                player.sendMessage(lang.getMessage("upgrade.failed-keep",
                        "{chance}", String.valueOf((int)finalChance),
                        "{cost}", String.valueOf((int)cost)));
            }
            return Result.FAILURE;
        }
    }
    public static ItemStack createGemFromConfig(int id) {
        FileConfiguration config = Main.getInstance().getUpgradeGemConfig();
        if (config == null) return null;
        String path = String.valueOf(id);
        ConfigurationSection sec = config.getConfigurationSection(path);
        if (sec == null) {
            for (String key : config.getKeys(false)) {
                try {
                    if (Integer.parseInt(key) == id) {
                        sec = config.getConfigurationSection(key);
                        break;
                    }
                } catch (NumberFormatException ignored) {}
            }
        }
        if (sec == null) return null;
        String materialName = sec.getString("material", "EMERALD");
        Material mat = PaperNames.matchMaterial(materialName);
        if (mat == null || !mat.isItem() || mat.isAir()) return null;
        int amount = sec.getInt("amount", 1);
        ItemStack item = new ItemStack(mat, amount);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(ChatColor.translateAlternateColorCodes('&', sec.getString("display-name", "&fĐá Cường Hóa")));
            List<String> lore = new ArrayList<>();
            for (String line : sec.getStringList("lore")) lore.add(ChatColor.translateAlternateColorCodes('&', line));
            meta.setLore(lore);
            if (sec.contains("custom-model-data")) {
                meta.setCustomModelData(sec.getInt("custom-model-data"));
            }
            meta.getPersistentDataContainer().set(GEM_ID_KEY, PersistentDataType.INTEGER, id);
            item.setItemMeta(meta);
        }
        return item;
    }
    /**
     * Tạo vật phẩm Bùa Hộ Mệnh lấy từ cấu hình đã nạp trong Main
     */
    public static ItemStack createProtectionScroll() {
        FileConfiguration config = Main.getInstance().getProtectionConfig();
        if (config == null) {
            Main.getInstance().getLogger().warning("Khong the tim thay cau hinh protection.yml trong Main!");
            return null;
        }
        ConfigurationSection sec = config.getConfigurationSection("protection-scroll");
        if (sec == null) return null;
        Material mat = PaperNames.matchMaterial(sec.getString("material", "PAPER"));
        if (mat == null || !mat.isItem() || mat.isAir()) return null;
        ItemStack item = new ItemStack(mat);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(ChatColor.translateAlternateColorCodes('&',
                    sec.getString("display-name", "&bBùa Hộ Mệnh")));
            List<String> lore = new ArrayList<>();
            for (String line : sec.getStringList("lore")) {
                lore.add(ChatColor.translateAlternateColorCodes('&', line));
            }
            meta.setLore(lore);
            if (sec.contains("custom-model-data")) {
                meta.setCustomModelData(sec.getInt("custom-model-data"));
            }
            meta.getPersistentDataContainer().set(PROTECT_KEY, PersistentDataType.BYTE, (byte) 1);
            item.setItemMeta(meta);
        }
        return item;
    }
    public boolean isProtectionScroll(ItemStack item) {
        if (item == null || !item.hasItemMeta()) return false;
        return item.getItemMeta().getPersistentDataContainer().has(PROTECT_KEY, PersistentDataType.BYTE);
    }
    public double calculateFinalChance(ItemStack item, ItemStack gem) {
        int currentLevel = getItemLevel(item);
        int gemId = getGemId(gem);
        GemConfig gConfig = gemConfigs.get(gemId);
        double baseChance = levelChances.getOrDefault(currentLevel + 1, defaultChance);
        if (gConfig == null) return Math.clamp(baseChance + TiersLore.policy(item).chance(), 0.0, 100.0);
        double chanceFromPercent = baseChance * (gConfig.percentChance / 100.0);
        double bonusChancePerLevel = gConfig.chancePerLevel * currentLevel;
        double finalChance = baseChance + chanceFromPercent + bonusChancePerLevel + TiersLore.policy(item).chance();
        return pityEnabled() ? Pity.chance(finalChance, failures(item), settings)
                : Math.clamp(finalChance, 0.0, 100.0);
    }
    boolean pityEnabled() { return settings.getBoolean("pity.enabled", true); }

    int failures(ItemStack item) {
        if (item == null || !item.hasItemMeta()) return 0;
        return Math.clamp(item.getItemMeta().getPersistentDataContainer().getOrDefault(FAILURES, PersistentDataType.INTEGER, 0), 0, 1_000_000);
    }

    List<String> preview(ItemStack item, boolean protectedItem) {
        List<String> lines = new ArrayList<>();
        if (item == null || !item.hasItemMeta()) return lines;
        var data = item.getItemMeta().getPersistentDataContainer();
        var tierMods = TiersLore.modifiers(data);
        String format = settings.getString("preview.line", "&7{stat}: &f{old} &a→ {new} (+{delta}) &7| &c{fail}");
        for (var entry : statMultipliers.entrySet()) {
            var key = new NamespacedKey(Main.getInstance(), entry.getKey());
            if (!data.has(key, PersistentDataType.DOUBLE)) continue;
            Double value = data.get(key, PersistentDataType.DOUBLE);
            if (value == null) continue;
            var boost = tierMods.forStat(entry.getKey());
            var interval = org.ThienNguyen.feature.stats.StatRange.read(data,entry.getKey());
            if (interval != null) {
                var up = scaleRange(interval,entry.getValue(),true);
                var down = protectedItem || getItemLevel(item)==0 ? interval : scaleRange(interval,entry.getValue(),false);
                String pattern = Main.getInstance().getConfig().getString("stat-ranges.format");
                String delta = String.format(java.util.Locale.ROOT,"%.2f / %.2f",boost.total(up.min())-boost.total(interval.min()),boost.total(up.max())-boost.total(interval.max()));
                lines.add(format.replace("{stat}",entry.getKey()).replace("{old}",boost.interval(interval,pattern,false))
                        .replace("{new}",boost.interval(up,pattern,false)).replace("{delta}",delta).replace("{fail}",boost.interval(down,pattern,false)));
                continue;
            }
            double next = scaled(value, entry.getValue(), true);
            double failed = protectedItem || getItemLevel(item) == 0 ? value : scaled(value, entry.getValue(), false);
            value = boost.total(value);
            next = boost.total(next);
            failed = boost.total(failed);
            lines.add(format.replace("{stat}", entry.getKey()).replace("{old}", org.ThienNguyen.feature.tier.TierRules.Boost.numberText(value))
                    .replace("{new}", org.ThienNguyen.feature.tier.TierRules.Boost.numberText(next)).replace("{delta}", String.valueOf(Math.round((next-value)*100.0)/100.0))
                    .replace("{fail}", org.ThienNguyen.feature.tier.TierRules.Boost.numberText(failed)));
        }
        if (pityEnabled()) lines.add(settings.getString("preview.pity", "&6Bảo hiểm: {failures} lần trượt (+{bonus}%)")
                .replace("{failures}", String.valueOf(failures(item)))
                .replace("{bonus}", String.valueOf(Pity.chance(0, failures(item), settings))));
        return lines;
    }

    private static org.ThienNguyen.feature.stats.StatRange scaleRange(org.ThienNguyen.feature.stats.StatRange range, double percent, boolean success) {
        return range.resized(scaled(range.min(),percent,success), scaled(range.max(),percent,success));
    }
    static double scaled(double value, double percent, boolean up) {
        double result = up ? value * (1 + percent) : value / (1 + percent);
        return Math.round(result * 100.0) / 100.0;
    }

    public void applyStats(ItemStack item, boolean success) {
        item.editMeta(meta -> {
            PersistentDataContainer pdc = meta.getPersistentDataContainer();
            for (Map.Entry<String, Double> entry : statMultipliers.entrySet()) {
                NamespacedKey key = new NamespacedKey(Main.getInstance(), entry.getKey());
                if (pdc.has(key, PersistentDataType.DOUBLE)) {
                    double currentVal = pdc.get(key, PersistentDataType.DOUBLE);
                    double percent = entry.getValue();
                    var range = org.ThienNguyen.feature.stats.StatRange.read(pdc, entry.getKey());
                    if (range != null) {
                        var adjusted = scaleRange(range, percent, success);
                        org.ThienNguyen.feature.stats.StatRange.set(pdc, entry.getKey(), adjusted);
                    } else {
                        pdc.set(key, PersistentDataType.DOUBLE, scaled(currentVal, percent, success));
                    }
                }
            }
        });
    }
    public int getGemId(ItemStack gem) {
        if (gem == null || !gem.hasItemMeta()) return 0;
        return gem.getItemMeta().getPersistentDataContainer().getOrDefault(GEM_ID_KEY, PersistentDataType.INTEGER, 0);
    }
    public int getItemLevel(ItemStack item) {
        if (item == null || !item.hasItemMeta()) return 0;
        return item.getItemMeta().getPersistentDataContainer().getOrDefault(LEVEL_KEY, PersistentDataType.INTEGER, 0);
    }
    private void setItemLevel(ItemStack item, int level) {
        item.editMeta(meta -> {
            PersistentDataContainer pdc = meta.getPersistentDataContainer();
            if (level <= 0) {
                pdc.remove(LEVEL_KEY);
            } else {
                pdc.set(LEVEL_KEY, PersistentDataType.INTEGER, level);
            }
        });
    }
    public void updateItemName(ItemStack item, int level) {
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return;
        PersistentDataContainer pdc = meta.getPersistentDataContainer();
        String baseName;
        if (pdc.has(BASE_NAME_KEY, PersistentDataType.STRING)) {
            baseName = pdc.get(BASE_NAME_KEY, PersistentDataType.STRING);
        } else {
            String currentName = meta.hasDisplayName() ? meta.getDisplayName() : item.getType().name();
            baseName = currentName.replaceAll("(?i)\\s*([§&][0-9a-fk-or])*([\\[\\(]).*?\\+.*([\\]\\)])", "")
                    .replaceAll("(?i)\\s*([§&][0-9a-fk-or])*\\+.*", "")
                    .trim();
            if (level > 0) {
                pdc.set(BASE_NAME_KEY, PersistentDataType.STRING, baseName);
            }
        }
        if (level <= 0) {
            pdc.remove(BASE_NAME_KEY);
            pdc.remove(LEVEL_KEY);
            meta.setDisplayName(ChatColor.translateAlternateColorCodes('&', baseName));
        } else {
            String lvColor = "&a";
            Map.Entry<Integer, String> entry = colorLevels.floorEntry(level);
            if (entry != null) lvColor = entry.getValue();
            String formattedLevel = displayFormat.contains("%color%") ? String.valueOf(level) : lvColor + level;
            String finalName = displayFormat.replace("%color%", lvColor).replace("%name%", baseName)
                    .replace("%level%", formattedLevel);
            meta.setDisplayName(ChatColor.translateAlternateColorCodes('&', finalName));
            pdc.set(LEVEL_KEY, PersistentDataType.INTEGER, level);
        }
        item.setItemMeta(meta);
    }
    public boolean isValidGem(ItemStack item) {
        if (item == null || item.getType().isAir() || !item.hasItemMeta()) return false;
        return hasGemTag(item) && gemConfigs.containsKey(getGemId(item));
    }
    boolean hasGemTag(ItemStack item) {
        return item != null && item.hasItemMeta() && item.getItemMeta().getPersistentDataContainer().has(GEM_ID_KEY, PersistentDataType.INTEGER);
    }
    private static class GemConfig {
        double chancePerLevel;
        double percentChance;
        Material material;
        String displayName;
        GemConfig(double cpl, double pc, Material mat, String dn) {
            this.chancePerLevel = cpl;
            this.percentChance = pc;
            this.material = mat;
            this.displayName = dn;
        }
    }
    public double getUpgradeCost(int nextLevel) {
        return upgradeCosts.forLevel(nextLevel);
    }
}
