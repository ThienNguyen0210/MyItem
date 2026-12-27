package org.ThienNguyen.core.language;

import java.io.File;
import java.util.HashMap;
import java.util.Map;
import org.ThienNguyen.Main;
import org.ThienNguyen.core.config.PluginConfigs.Folder;
import org.bukkit.ChatColor;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

public class LanguageManager {
    private final Main plugin;
    private FileConfiguration langConfig;
    private final Map<String, String> cache = new HashMap<>();
    public LanguageManager(Main plugin) {
        this.plugin = plugin;
        loadLanguage();
    }
    public void loadLanguage() {
        String fileName = plugin.getConfig().getString("language", "vi.yml");
        if (!fileName.endsWith(".yml")) fileName += ".yml";
        File langFile = new File(Folder.LANGUAGES.in(plugin), fileName);
        if (!langFile.isFile()) {
            plugin.getLogger().warning("Missing language " + fileName + ", using vi.yml");
            langFile = new File(Folder.LANGUAGES.in(plugin), "vi.yml");
        }
        this.langConfig = YamlConfiguration.loadConfiguration(langFile);
        cache.clear();
        // Older server translations may lack recently introduced message keys.
        String bundled = fileName.equalsIgnoreCase("vi.yml") ? "vi.yml" : "en.yml";
        try (var stream = plugin.getResource(Folder.LANGUAGES.path + "/" + bundled)) {
            if (stream != null) {
                var defaults = YamlConfiguration.loadConfiguration(new java.io.InputStreamReader(stream, java.nio.charset.StandardCharsets.UTF_8));
                for (String key : defaults.getKeys(true)) {
                    if (defaults.isString(key)) cache.put(key, ChatColor.translateAlternateColorCodes('&', defaults.getString(key)));
                }
            }
        } catch (java.io.IOException ex) {
            plugin.getLogger().warning("Cannot read bundled translations: " + ex.getMessage());
        }
        for (String key : langConfig.getKeys(true)) {
            if (langConfig.isString(key)) {
                cache.put(key, ChatColor.translateAlternateColorCodes('&', langConfig.getString(key)));
            }
        }
    }
    public String getMessage(String key) {
        return cache.getOrDefault(key, "§cMissing key: " + key);
    }
    public String getMessage(String key, String... placeholders) {
        String message = getMessage(key);
        for (int i = 0; i < placeholders.length; i += 2) {
            if (i + 1 < placeholders.length) {
                message = message.replace(placeholders[i], placeholders[i + 1]);
            }
        }
        return message;
    }
    public FileConfiguration getConfig() {
        if (this.langConfig == null) {
            return new YamlConfiguration();
        }
        return this.langConfig;
    }
}
