package org.ThienNguyen.core.config;

import java.io.IOException;
import java.nio.file.DirectoryNotEmptyException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.logging.Logger;
import org.ThienNguyen.core.config.PluginConfigs.Folder;
import org.ThienNguyen.core.config.PluginConfigs.Key;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;

/** Run before extracting defaults so that existing server settings take priority. */
final class ConfigMigration {
    private final Logger logger;

    private ConfigMigration(Logger logger) {
        this.logger = logger;
    }

    static void run(Path root, Logger logger) {
        if (!Files.isDirectory(root)) return;
        try {
            new ConfigMigration(logger).migrate(root);
        } catch (IOException | InvalidConfigurationException e) {
            throw new IllegalStateException("Cannot migrate MyItem configuration: " + e.getMessage(), e);
        }
    }

    private void migrate(Path root) throws IOException, InvalidConfigurationException {
        for (Key key : Key.values()) {
            if (key.legacy != null) move(root.resolve(key.legacy), root.resolve(key.path));
        }
        for (Folder folder : Folder.values()) {
            move(root.resolve(folder.legacy), root.resolve(folder.path));
        }
        for (String name : new String[]{"Listener", "GemStone", "Upgrade", "LoreFormat", "Skript"}) {
            removeEmptyDirectory(root.resolve(name));
        }
        splitGeneralConfig(root);
    }

    private void move(Path source, Path target) throws IOException {
        if (!Files.exists(source)) return;
        if (Files.isSymbolicLink(source)) {
            throw new IOException("Move linked configuration manually: " + source);
        }
        if (Files.isDirectory(source)) {
            Files.createDirectories(target);
            try (var entries = Files.list(source)) {
                for (Path child : entries.toList()) move(child, target.resolve(child.getFileName()));
            }
            removeEmptyDirectory(source);
        } else if (Files.exists(target)) {
            logger.warning("Using " + target + "; previous file retained at " + source);
        } else {
            Files.createDirectories(target.getParent());
            Files.move(source, target);
        }
    }

    private static void removeEmptyDirectory(Path folder) throws IOException {
        if (!Files.isDirectory(folder) || Files.isSymbolicLink(folder)) return;
        try {
            Files.delete(folder);
        } catch (DirectoryNotEmptyException ignored) {
            // Custom files and conflicting versions stay where the admin put them.
        }
    }

    private void splitGeneralConfig(Path root) throws IOException, InvalidConfigurationException {
        Path file = root.resolve("config.yml");
        if (!Files.isRegularFile(file)) return;
        YamlConfiguration general = new YamlConfiguration();
        general.load(file.toFile());
        if (!general.contains("jewelry") && !general.contains("text-display")) return;

        Path backup = root.resolve("backups/config-before-split.yml");
        Files.createDirectories(backup.getParent());
        if (Files.exists(backup) && Files.mismatch(file, backup) != -1) {
            backup = Files.createTempFile(backup.getParent(), "config-before-split-", ".yml");
            Files.copy(file, backup, StandardCopyOption.REPLACE_EXISTING);
        } else if (!Files.exists(backup)) {
            Files.copy(file, backup);
        }
        extract(general, "jewelry", root.resolve(Key.JEWELRY.path));
        extract(general, "text-display", root.resolve(Key.TEXT_DISPLAY.path));
        save(general, file, true);
        logger.info("Split config.yml. Original settings backed up in " + backup);
    }

    private void extract(YamlConfiguration general, String section, Path target) throws IOException {
        if (!general.contains(section)) return;
        if (Files.exists(target)) {
            logger.warning("Keeping " + target + "; original " + section + " settings are in the backup.");
        } else {
            YamlConfiguration output = new YamlConfiguration();
            output.set(section, general.get(section));
            output.setComments(section, general.getComments(section));
            save(output, target, false);
        }
        general.set(section, null);
    }

    private static void save(YamlConfiguration yaml, Path target, boolean replace) throws IOException {
        Files.createDirectories(target.getParent());
        Path temp = Files.createTempFile(target.getParent(), "myitem-", ".tmp");
        try {
            yaml.save(temp.toFile());
            if (replace) Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING);
            else Files.move(temp, target);
        } finally {
            Files.deleteIfExists(temp);
        }
    }
}
