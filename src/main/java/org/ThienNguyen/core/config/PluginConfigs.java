package org.ThienNguyen.core.config;

import java.io.File;
import java.io.IOException;
import java.util.EnumMap;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

public final class PluginConfigs {
    public enum Key {
        WORLD_EFFECTS("config/world-effects.yml"),
        ENVIRONMENT("elements/environment.yml"),
        ELEMENT_GUI("elements/gui.yml"),
        ELEMENT_FORMULAS("elements/formulas.yml"),
        INFUSIONS("elements/infusions.yml"),
        ELEMENT_ENGINE("elements/settings.yml"),
        ELEMENT_STATUS("elements/statuses.yml"),
        ELEMENT_BUILDUP("elements/buildup.yml"),
        ELEMENT_REACTIONS("elements/reactions.yml"),
        ELEMENT_STATS("elements/stats.yml"),
        MENUS("config/menus/pages.yml"),
        STORAGE_ICONS("config/menus/storage-icons.yml"),
        EDITOR("config/menus/editor.yml"),
        JOURNEY("config/items/journey.yml"),
        FORGE_MENU("config/menus/forge.yml"),
        COMPARE_MENU("config/menus/compare.yml"),
        CRAFT_MENU("config/menus/craft.yml"),
        ROLL_MENU("config/menus/roll.yml"),
        REFORGE_MENU("config/menus/reforge.yml"),
        SOCKET("config/menus/socket.yml"),
        SETS("config/items/sets.yml"),
        ROLL("config/items/roll.yml"),
        REFORGE("config/items/reforge.yml"),

        COMBAT_FORMULAS("config/combat/formulas.yml", "Listener/Custom.yml"),
        STATS_SETTINGS("config/combat/stat-slots.yml", "Listener/StatsSettings.yml"),
        ELEMENT("config/combat/elements.yml", "Listener/Element.yml"),
        MOB_DROP("config/combat/mob-drops.yml", "MobDrop.yml"),

        TEXT_DISPLAY("config/display/damage-numbers.yml"),
        PARTICLE("config/display/particles.yml", "Particle.yml"),
        TOOLTIP("config/display/tooltips.yml", "Tooltip.yml"),

        JEWELRY("config/items/jewelry.yml"),
        COMBO("config/items/combos.yml", "itemcombo.yml"),
        CONSUME("config/items/consumables.yml", "Consume.yml"),
        ENCHANT("config/items/enchants.yml", "Enchant.yml"),
        EVOLUTION("config/items/evolution.yml", "Evolution.yml"),
        EXPIRE("config/items/expiration.yml", "Listener/Expire.yml"),

        GEMS("config/gems/gems.yml", "GemStone/Gems.yml"),
        GEM_TOOLS("config/gems/tools.yml", "GemStone/Tools.yml"),
        GEM_TYPE("config/gems/socket-types.yml", "GemStone/type.yml"),
        GEM_DEBUG("config/gems/debug.yml", "GemStone/Debug.yml"),

        ABILITY_TARGET("config/skills/ability-targets.yml", "Listener/AbilityTarget.yml"),
        SKILL_COMMAND("config/skills/commands.yml", "Listener/SkillCommand.yml"),
        SKILL_MYTHIC("config/skills/mythicmobs.yml", "Listener/SkillMythicMob.yml"),
        SKILL_WEAPON("config/skills/weapons.yml", "Listener/SkillWeapon.yml"),

        UPGRADE_MENU("config/upgrades/upgrade-menu.yml"),
        TRANSFER_MENU("config/upgrades/transfer-menu.yml"),
        UPGRADE("config/upgrades/settings.yml", "Upgrade/upgrade.yml"),
        UPGRADE_GEMS("config/upgrades/gems.yml", "Upgrade/Gem.yml"),
        CHUYEN_HOA("config/upgrades/transfer.yml", "Upgrade/chuyenhoa.yml"),
        PROTECTION("config/upgrades/protection.yml", "Upgrade/protection.yml"),

        STORAGE_CARD("lore/storage.yml"),
        LORE_FORMAT("lore/format.yml", "LoreFormat/Format.yml"),
        ABILITY_LORE("lore/abilities.yml", "LoreFormat/Ability.yml"),
        EFFECT_LORE("lore/effects.yml", "LoreFormat/Effect.yml"),
        ELEMENT_LORE("lore/elements.yml", "LoreFormat/Element.yml"),
        SKILL_LORE("lore/skills.yml", "LoreFormat/Skill.yml"),
        STATS_LORE("lore/stats.yml", "LoreFormat/Stats.yml"),
        TIERS("lore/tiers.yml", "LoreFormat/Tiers.yml");

        public String resourcePath() { return path; }
        final String path;
        final String legacy;

        Key(String path) {
            this(path, null);
        }

        Key(String path, String legacy) {
            this.path = path;
            this.legacy = legacy;
        }
    }

    public enum Folder {
        LANGUAGES("languages", "Language"),
        PASSIVES("passives", "Listener/Passives"),
        SKILLS("scripts/skills", "Skript/Skill"),
        ABILITIES("scripts/abilities", "Skript/Ability"),
        ITEMS("items", "ManagerItem");

        public final String path;
        final String legacy;

        Folder(String path, String legacy) {
            this.path = path;
            this.legacy = legacy;
        }

        public File in(JavaPlugin plugin) {
            return new File(plugin.getDataFolder(), path);
        }
    }

    private org.ThienNguyen.feature.journey.JourneyRules journey;
    public org.ThienNguyen.feature.journey.JourneyRules journey() { return journey; }
    private org.ThienNguyen.feature.loot.DropRules dropRules;
    public org.ThienNguyen.feature.loot.DropRules dropRules() { return dropRules; }
    private org.ThienNguyen.feature.tier.TierRules tierRules;
    public org.ThienNguyen.feature.tier.TierRules tierRules() { return tierRules; }
    private org.ThienNguyen.feature.roll.RollRules rollRules;
    public org.ThienNguyen.feature.roll.RollRules rollRules() { return rollRules; }
    private final JavaPlugin plugin;
    private final EnumMap<Key, FileConfiguration> files = new EnumMap<>(Key.class);

    public PluginConfigs(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    public void initialize() {
        ConfigMigration.run(plugin.getDataFolder().toPath(), plugin.getLogger());
        plugin.saveDefaultConfig();
        reload();
    }

    public void reload() {
        if (!reloading) plugin.reloadConfig();
        for (Key key : Key.values()) reload(key);
        if (reloading) {
            org.ThienNguyen.feature.journey.CompareMenu.validate(get(Key.COMPARE_MENU));
            org.ThienNguyen.feature.journey.CraftMenu.validate(get(Key.CRAFT_MENU));
            org.ThienNguyen.ui.ItemConfirmMenu.validate(get(Key.ROLL_MENU));
            org.ThienNguyen.ui.ItemConfirmMenu.validate(get(Key.REFORGE_MENU));
        }
        try {
            tierRules = new org.ThienNguyen.feature.tier.TierRules(get(Key.TIERS));
        } catch (IllegalArgumentException badTier) {
            if (reloading) throw badTier;
            plugin.getLogger().severe(badTier.getMessage());
            var fallback = new YamlConfiguration();
            fallback.set("tiers.common.display-name", "&7COMMON");
            tierRules = new org.ThienNguyen.feature.tier.TierRules(fallback);
        }
        try {
            journey = new org.ThienNguyen.feature.journey.JourneyRules(get(Key.JOURNEY),tierRules);
            org.ThienNguyen.feature.journey.JourneyRules.validateMenu(get(Key.FORGE_MENU));
        } catch (IllegalArgumentException bad) {
            if (reloading) throw bad;
            plugin.getLogger().severe("Journey disabled: " + bad.getMessage());
            var disabled = new YamlConfiguration();
            disabled.set("enabled",false);
            journey = new org.ThienNguyen.feature.journey.JourneyRules(disabled,tierRules);
        }
        try {
            dropRules = new org.ThienNguyen.feature.loot.DropRules(get(Key.MOB_DROP), tierRules, journey.enabled ? get(Key.JOURNEY) : null);
        } catch (IllegalArgumentException invalid) {
            if (reloading) throw invalid;
            plugin.getLogger().severe(invalid.getMessage());
            var disabled = new YamlConfiguration();
            disabled.set("settings.enabled",false);
            // A malformed optional hunt must not suppress previously valid, independent drop tables.
            disabled.set("enabled",false);
            journey = new org.ThienNguyen.feature.journey.JourneyRules(disabled,tierRules);
            try { dropRules = new org.ThienNguyen.feature.loot.DropRules(get(Key.MOB_DROP),tierRules); }
            catch (IllegalArgumentException baseFailure) {
                dropRules = new org.ThienNguyen.feature.loot.DropRules(disabled,tierRules);
            }
        }
        for (String stat : org.ThienNguyen.feature.element.engine.ElementStats.KEYS) {
            String format = get(Key.ELEMENT_STATS).getString(stat + ".lore", "&d" + stat + " +{value:0}");
            if (!get(Key.STATS_LORE).contains(stat)) get(Key.STATS_LORE).set(stat, format);
            if (!get(Key.STATS_LORE).contains("pct_" + stat)) get(Key.STATS_LORE).set("pct_" + stat, "&8[%] &r" + format);
        }
        try {
            rollRules = new org.ThienNguyen.feature.roll.RollRules(get(Key.ROLL),get(Key.STATS_LORE));
        } catch (IllegalArgumentException invalid) {
            if (reloading) throw invalid;
            plugin.getLogger().severe("config/items/roll.yml: " + invalid.getMessage());
            var disabled = new YamlConfiguration();
            disabled.set("enabled", false);
            rollRules = new org.ThienNguyen.feature.roll.RollRules(disabled);
        }


        FileConfiguration debug = get(Key.GEM_DEBUG);
        if (!debug.isSet("enabled")) {
            debug.set("enabled", false);
            save(Key.GEM_DEBUG);
        }

        // Install samples once; deleted examples must not reappear on reload.
        File shields = new File(plugin.getDataFolder(), "elements/shields");
        if (!shields.isDirectory()) {
            ensureResource("elements/shields/fire-shield.yml");
            ensureResource("elements/shields/ice-guard.yml");
        }
        File marker = new File(plugin.getDataFolder(), "elements/.samples-v2");
        if (!marker.exists()) {
            for (String path : java.util.List.of(
                    "elements/profiles/blaze.yml",
                    "elements/profiles/drowned.yml",
                    "elements/profiles/fire-dragon.yml",
                    "elements/profiles/fire-ward.yml",
                    "elements/profiles/iron_golem.yml",
                    "elements/profiles/wither.yml",
                    "elements/profiles/zombie.yml",
                    "elements/resonances/fire.yml",
                    "elements/resonances/storm.yml",
                    "elements/types/dragon_soul.yml",
                    "passives/fire_deity.yml",
                    "templates/dragon.yml")) ensureResource(path);
            try { marker.createNewFile(); } catch (IOException ex) { plugin.getLogger().warning(ex.getMessage()); }
        }
        for (String file : java.util.List.of("sword", "armor", "bow", "accessory", "elemental", "mystery")) {
            ensureResource("templates/" + file + ".yml");
        }
        if (get(Key.JOURNEY).getBoolean("enabled",false)) ensureResource("templates/journey.yml");
        // Do not install a sample referring to absent IDs on servers with custom rarities.
        if (tierRules.ids().containsAll(java.util.List.of("rare", "epic", "mythic", "legend"))
                && java.util.List.of("rare", "epic", "mythic", "legend").stream().anyMatch(id -> tierRules.require(id).weight() > 0))
            ensureResource("templates/rarity.yml");
        ensureResource(Folder.LANGUAGES.path + "/vi.yml");
        ensureResource(Folder.LANGUAGES.path + "/en.yml");
        ensureResource(Folder.SKILLS.path + "/EXAMPLE_SKILL.yml");
        ensureResource(Folder.ABILITIES.path + "/EXAMPLE_SKILL.yml");
    }

    // Read the root configuration only after a successful engine swap.
    private boolean reloading;
    private FileConfiguration stagedRoot;
    public FileConfiguration root() { return stagedRoot != null ? stagedRoot : plugin.getConfig(); }
    public boolean reloadWithElements(org.ThienNguyen.feature.element.engine.ElementEngine engine, org.ThienNguyen.feature.storage.ItemStorageManager storage) {
        var previous = new EnumMap<>(files);
        var previousRoll = rollRules;
        var previousTiers = tierRules;
        var previousDrops = dropRules;
        var previousJourney = journey;
        reloading = true;
        try {
            var root = new YamlConfiguration();
            root.load(ensureResource("config.yml"));
            var issues = new ConfigValidator().scan(plugin.getDataFolder().toPath());
            if (!issues.isEmpty()) throw new IllegalArgumentException(issues.getFirst());
            reload();
            var templates = org.ThienNguyen.feature.template.Templates.prepareReload((org.ThienNguyen.Main)plugin);
            stagedRoot = root;
            var publishStorage = storage.prepareReload();
            if (engine.reload()) {
                plugin.reloadConfig();
                templates.run();
                publishStorage.run();
                return true;
            }
        } catch (IOException | org.bukkit.configuration.InvalidConfigurationException | RuntimeException bad) {
            plugin.getLogger().severe("Reload failed: " + bad.getMessage());
        } finally {
            stagedRoot = null;
            reloading = false;
        }
        files.clear();
        files.putAll(previous);
        rollRules = previousRoll;
        tierRules = previousTiers;
        dropRules = previousDrops;
        journey = previousJourney;
        return false;
    }
    public void reload(Key key) {
        // Preserve the legacy startup behavior for unrelated optional YAML. A running
        // server must never replace a working module cache with a failed parse.
        if (!reloading) {
            files.put(key,load(key.path));
            return;
        }
        var yaml = new YamlConfiguration();
        try {
            yaml.load(ensureResource(key.path));
        } catch (IOException | org.bukkit.configuration.InvalidConfigurationException error) {
            throw new IllegalArgumentException(key.path + ": " + error.getMessage(),error);
        }
        files.put(key,yaml);
    }

    public FileConfiguration get(Key key) {
        return files.get(key);
    }

    public FileConfiguration load(String path) {
        return YamlConfiguration.loadConfiguration(ensureResource(path));
    }

    public void save(Key key) {
        try {
            get(key).save(new File(plugin.getDataFolder(), key.path));
        } catch (IOException e) {
            plugin.getLogger().severe("Could not save " + key.path + ": " + e.getMessage());
        }
    }

    private File ensureResource(String path) {
        File file = new File(plugin.getDataFolder(), path);
        if (!file.exists()) plugin.saveResource(path, false);
        return file;
    }
}
