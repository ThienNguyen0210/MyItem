package org.ThienNguyen;

import org.ThienNguyen.core.compat.PaperAttributes;
import java.io.File;
import org.ThienNguyen.feature.element.engine.ElementEngine;
import net.milkbowl.vault.economy.Economy;
import org.ThienNguyen.command.CommandRegistry;
import org.ThienNguyen.core.bootstrap.ListenerRegistry;
import org.ThienNguyen.core.config.PluginConfigs;
import org.ThienNguyen.core.config.PluginConfigs.Key;
import org.ThienNguyen.core.language.LanguageManager;
import org.ThienNguyen.feature.ability.AbilityManager;
import org.ThienNguyen.feature.combat.CombatDamageListener;
import org.ThienNguyen.feature.combat.TextDisplayManager;
import org.ThienNguyen.feature.effect.EffectUpdater;
import org.ThienNguyen.feature.expiration.ExpirationTask;
import org.ThienNguyen.feature.particle.ParticleManager;
import org.ThienNguyen.feature.passive.PassiveManager;
import org.ThienNguyen.feature.skill.SkillManager;
import org.ThienNguyen.feature.station.StationDatabase;
import org.ThienNguyen.feature.stats.StatsListener;
import org.ThienNguyen.feature.storage.ItemBrowserMenu;
import org.ThienNguyen.feature.storage.ItemDatabase;
import org.ThienNguyen.feature.storage.ItemStorageManager;
import org.ThienNguyen.integration.MyItemExpansion;
import org.ThienNguyen.integration.MythicMobHook;
import org.bukkit.Bukkit;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.plugin.RegisteredServiceProvider;
import org.bukkit.plugin.java.JavaPlugin;

public class Main extends JavaPlugin {
    private static Main instance;
    private ElementEngine elements;
    public ElementEngine elements() { return elements; }
    private static Economy economy;

    private final PluginConfigs configs = new PluginConfigs(this);
    private LanguageManager langManager;
    private StationDatabase stationDatabase;
    private ItemDatabase itemDatabase;
    private ItemStorageManager itemStorageManager;
    private ItemBrowserMenu miBrowseGUI;

    @Override
    public void onEnable() {
        instance = this;
        configs.initialize();
        elements = new ElementEngine(this);
        elements.reload();
        elements.start();
        langManager = new LanguageManager(this);
        registerHooks();

        stationDatabase = new StationDatabase(this);
        itemDatabase = new ItemDatabase(new File(getDataFolder(), "items.db").getAbsolutePath());
        itemDatabase.prepareLoot(dropRules().databaseIds());
        PassiveManager.init();
        loadGameDefinitions();
        itemStorageManager = new ItemStorageManager(this);
        miBrowseGUI = new ItemBrowserMenu(this);

        new ListenerRegistry(this).registerAll();
        new org.ThienNguyen.feature.set.ItemSets(this).start();
        new CommandRegistry(this).registerAll();
        startTasks();
        getLogger().info("MyItem " + getDescription().getVersion() + " enabled.");
    }

    @Override
    public void onDisable() {
        org.ThienNguyen.feature.jewelry.JewelryManager.closeAll();
        org.ThienNguyen.ui.MenuView.closeAll();
        org.ThienNguyen.feature.roll.RollMenu.closeAll();
        org.ThienNguyen.feature.upgrade.UpgradeMenu.closeAll();
        if (elements != null) elements.clear();
        TextDisplayManager.removeAllDisplays();
        if (stationDatabase != null) stationDatabase.closeConnection();
        if (itemDatabase != null) itemDatabase.closeConnection();
        economy = null;
        instance = null;
    }

    public void reloadPluginConfigs() { tryReloadPluginConfigs(); }
    public boolean tryReloadPluginConfigs() {
        org.ThienNguyen.feature.jewelry.JewelryManager.closeAll();
        org.ThienNguyen.ui.MenuView.closeAll();
        org.ThienNguyen.feature.roll.RollMenu.closeAll();
        org.ThienNguyen.feature.upgrade.UpgradeMenu.closeAll();
        if (!configs.reloadWithElements(elements,itemStorageManager)) return false;
        itemDatabase.prepareLoot(dropRules().databaseIds());
        langManager.loadLanguage();
        PassiveManager.getInstance().loadAll();
        loadGameDefinitions();
        org.ThienNguyen.feature.stats.ItemStatHelper.invalidateAll();
        for (Player player : getServer().getOnlinePlayers()) {
            org.ThienNguyen.feature.jewelry.JewelryManager.invalidateJewelryCache(player.getUniqueId());
            org.ThienNguyen.feature.jewelry.JewelryManager.loadDataToCache(player);
            org.ThienNguyen.feature.combat.CombatCacheListener.refreshCache(player);
        }
        return true;
    }

    private void loadGameDefinitions() {
        SkillManager.loadSkills();
        AbilityManager.clearAbilities();
        AbilityManager.loadExternalAbilities();
        CombatDamageListener.resetFormulaCache();
        CombatDamageListener.reloadAbilityTriggerCache();
        if (itemStorageManager == null) org.ThienNguyen.feature.template.Templates.reload(this);
    }

    private void registerHooks() {
        var plugins = getServer().getPluginManager();
        if (plugins.getPlugin("Vault") != null) {
            RegisteredServiceProvider<Economy> provider = getServer().getServicesManager().getRegistration(Economy.class);
            if (provider != null) economy = provider.getProvider();
        }
        if (economy == null) getLogger().warning("No Vault economy provider found.");
        if (plugins.getPlugin("PlaceholderAPI") != null) {
            new MyItemExpansion().register();
        }
        if (!MythicMobHook.isMythicMobsEnabled()) {
            getLogger().info("MythicMobs not found. Only vanilla mob drop tables are active.");
        }
    }

    private void startTasks() {
        new ExpirationTask().runTaskLater(this, 100L);
        startRegenTask();
        EffectUpdater effects = new EffectUpdater();
        getServer().getScheduler().runTaskTimer(this, () -> {
            for (Player player : getServer().getOnlinePlayers()) {
                effects.updatePlayerEffects(player);
            }
        }, 20L, 40L);
        ParticleManager.startTask();
    }

    private void startRegenTask() {
        Bukkit.getScheduler().runTaskTimer(this, () -> {
            if (!getConfig().getBoolean("regeneration.enabled", false)) return;
            double globalRegenPercent = getConfig().getDouble("regeneration.percent-per-second", 0.0);
            for (Player p : Bukkit.getOnlinePlayers()) {
                if (!p.isOnline() || p.isDead()) continue;
                double maxHp = p.getAttribute(PaperAttributes.MAX_HEALTH).getValue();
                double currentHp = p.getHealth();
                if (currentHp >= maxHp) continue;
                double finalRegen = 0;
                if (p.hasMetadata("windy_health_regen")) {
                    finalRegen += p.getMetadata("windy_health_regen").get(0).asDouble();
                }
                if (p.hasMetadata("windy_health_regen_percent")) {
                    double percent = p.getMetadata("windy_health_regen_percent").get(0).asDouble();
                    if (percent > 0) {
                        finalRegen += (maxHp * (percent / 100.0));
                    }
                }
                if (globalRegenPercent > 0) {
                    finalRegen += (maxHp * (globalRegenPercent / 100.0));
                }
                if (finalRegen > 0 && p.hasMetadata("DEEP_WOUND_REDUCTION")) {
                    double reduction = p.getMetadata("DEEP_WOUND_REDUCTION").get(0).asDouble();
                    finalRegen *= Math.max(0.0, 1.0 - (reduction / 100.0));
                }
                if (finalRegen > 0) {
                    p.setHealth(Math.min(maxHp, currentHp + finalRegen * elements.healing(p)));
                }
                StatsListener.getInstance().updateGemBuffsOnly(p);
            }
        }, 0L, 20L);
    }

    public static Main getInstance() { return instance; }
    public static Economy getEconomy() { return economy; }
    public LanguageManager getLangManager() { return langManager; }
    public ItemDatabase getItemDatabase() { return itemDatabase; }
    public StationDatabase getStationDatabase() { return stationDatabase; }
    public ItemStorageManager getItemStorageManager() { return itemStorageManager; }
    public ItemBrowserMenu getMiBrowseGUI() { return miBrowseGUI; }

    // Preserve existing accessors for integrations and item scripts.
    public FileConfiguration setupConfig(String path) { return configs.load(path); }
    public void loadAbilityTargetConfig() { configs.reload(Key.ABILITY_TARGET); }
    public void saveComboConfig() { configs.save(Key.COMBO); }
    public boolean isGemDebugEnabled() { return getGemDebugConfig().getBoolean("enabled", false); }
    public FileConfiguration getCustomConfig() { return configs.root(); }
    public FileConfiguration getJewelryConfig() { return configs.get(Key.JEWELRY); }
    public FileConfiguration getTextDisplayConfig() { return configs.get(Key.TEXT_DISPLAY); }
    public FileConfiguration getUpgradeMenuConfig(boolean transfer) {
        return configs.get(transfer ? Key.TRANSFER_MENU : Key.UPGRADE_MENU);
    }
    public org.ThienNguyen.feature.roll.RollRules rollRules() { return configs.rollRules(); }
    public FileConfiguration config(Key key) { return configs.get(key); }
    public FileConfiguration getUpgradeConfig() { return configs.get(Key.UPGRADE); }
    public FileConfiguration upgradeGemConfig() { return getUpgradeGemConfig(); }

    public FileConfiguration getComboConfig() { return configs.get(Key.COMBO); }
    public FileConfiguration getConsumeConfig() { return configs.get(Key.CONSUME); }
    public FileConfiguration getEnchantConfig() { return configs.get(Key.ENCHANT); }
    public FileConfiguration getEvolutionConfig() { return configs.get(Key.EVOLUTION); }
    public org.ThienNguyen.feature.journey.JourneyRules journey() { return configs.journey(); }
    public org.ThienNguyen.feature.loot.DropRules dropRules() { return configs.dropRules(); }
    public FileConfiguration getMobDropConfig() { return configs.get(Key.MOB_DROP); }
    public FileConfiguration getParticleConfig() { return configs.get(Key.PARTICLE); }
    public FileConfiguration getTooltipConfig() { return configs.get(Key.TOOLTIP); }
    public FileConfiguration getGemConfig() { return configs.get(Key.GEMS); }
    public FileConfiguration getGemToolsConfig() { return configs.get(Key.GEM_TOOLS); }
    public FileConfiguration getGemTypeConfig() { return configs.get(Key.GEM_TYPE); }
    public FileConfiguration getGemDebugConfig() { return configs.get(Key.GEM_DEBUG); }
    public FileConfiguration getUpgradeGemConfig() { return configs.get(Key.UPGRADE_GEMS); }
    public FileConfiguration getChuyenHoaConfig() { return configs.get(Key.CHUYEN_HOA); }
    public FileConfiguration getProtectionConfig() { return configs.get(Key.PROTECTION); }
    public FileConfiguration getAbilityTargetConfig() { return configs.get(Key.ABILITY_TARGET); }
    public FileConfiguration getCustomListenerConfig() { return configs.get(Key.COMBAT_FORMULAS); }
    public FileConfiguration getElementConfig() { return configs.get(Key.ELEMENT); }
    public FileConfiguration getExpireConfig() { return configs.get(Key.EXPIRE); }
    public FileConfiguration getSkillCommandConfig() { return configs.get(Key.SKILL_COMMAND); }
    public FileConfiguration getSkillMythicLibConfig() { return configs.get(Key.SKILL_MYTHIC); }
    public FileConfiguration getSkillWeaponConfig() { return configs.get(Key.SKILL_WEAPON); }
    public FileConfiguration getStatsSettingsConfig() { return configs.get(Key.STATS_SETTINGS); }
    public FileConfiguration getLoreFormatConfig() { return configs.get(Key.LORE_FORMAT); }
    public FileConfiguration getAbilityConfig() { return configs.get(Key.ABILITY_LORE); }
    public FileConfiguration getEffectConfig() { return configs.get(Key.EFFECT_LORE); }
    public FileConfiguration getElementLoreConfig() { return configs.get(Key.ELEMENT_LORE); }
    public FileConfiguration getSkillConfig() { return configs.get(Key.SKILL_LORE); }
    public FileConfiguration getStatsConfig() { return configs.get(Key.STATS_LORE); }
    public org.ThienNguyen.feature.tier.TierRules tierRules() { return configs.tierRules(); }
    public FileConfiguration getTiersConfig() { return configs.get(Key.TIERS); }
}
