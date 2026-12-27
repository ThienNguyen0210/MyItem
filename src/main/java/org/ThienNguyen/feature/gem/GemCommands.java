package org.ThienNguyen.feature.gem;

import org.ThienNguyen.core.compat.PaperNames;
import java.util.ArrayList;
import java.util.List;
import org.ThienNguyen.Main;
import org.ThienNguyen.command.FeatureCommands;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;

public final class GemCommands extends FeatureCommands {
    public GemCommands(Main plugin) {
        super(plugin);
    }

    public void gemstone(CommandSender sender, String[] args) {
        if (args.length < 5 || !args[1].equalsIgnoreCase("give")) {
            sender.sendMessage(PFX_ERR + "Usage: §f/mi gemstone give <gem|drill|remover|socket_remover> <id> <player> <amount>");
            sender.sendMessage(PFX + "Examples:");
            sender.sendMessage("  §f/mi gemstone give gem ruby1 Steve 1");
            sender.sendMessage("  §f/mi gemstone give drill drill_common Steve 5");
            sender.sendMessage("  §f/mi gemstone give remover remover_basic Steve 10");
            sender.sendMessage("  §f/mi gemstone give socket_remover socket_remover_legendary Steve 3");
            return;
        }
        String type = args[2].toLowerCase();
        String id = args[3];
        Player target = Bukkit.getPlayer(args[4]);
        int amount = 1;
        try {
            if (args.length >= 6) amount = Integer.parseInt(args[5]);
        } catch (NumberFormatException ignored) {
            sender.sendMessage(PFX_ERR + "Amount must be an integer.");
            return;
        }
        if (target == null) {
            sender.sendMessage(PFX_ERR + "Player not found: §f" + args[4]);
            return;
        }
        ItemStack itemResult = null;
        String itemTag = "";
        switch (type) {
            case "gem" -> {
                FileConfiguration gemConfig = plugin.getGemConfig();
                String realPath = resolveIdCaseInsensitive(gemConfig, id);
                if (realPath != null) {
                    itemResult = createGemItem(id, realPath, gemConfig, "GEMSTONE");
                    itemTag = "GEMSTONE";
                }
            }
            case "drill" -> {
                FileConfiguration typeConfig = plugin.getGemTypeConfig();
                String drillPath = GemType.resolveDrillPath(id);
                if (drillPath != null) {
                    itemResult = createGemItem(id, drillPath, typeConfig, "DRILL");
                    itemTag = "DRILL";
                } else {
                    sender.sendMessage(PFX_ERR + "Drill '" + id + "' was not found in config/gems/socket-types.yml.");
                }
            }
            case "remover" -> {
                FileConfiguration removerConfig = plugin.getGemToolsConfig();
                String realPath = resolveIdCaseInsensitive(removerConfig, id);
                if (realPath != null) {
                    itemResult = createGemItem(id, realPath, removerConfig, "REMOVER");
                    itemTag = "REMOVER";
                }
            }
            case "socket_remover" -> {
                FileConfiguration socketRemoverConfig = plugin.getGemToolsConfig();
                String realPath = resolveIdCaseInsensitive(socketRemoverConfig, id);
                if (realPath != null) {
                    itemResult = createGemItem(id, realPath, socketRemoverConfig, "SOCKET_REMOVER");
                    itemTag = "SOCKET_REMOVER";
                }
            }
            default -> {
                sender.sendMessage(PFX_ERR + "Invalid type. Use: §egem §7| §edrill §7| §eremover §7| §esocket_remover");
                return;
            }
        }
        if (itemResult != null) {
            if (!validAmount(sender, amount)) return;
            itemResult.setAmount(amount);
            deliver(target, itemResult);
            sender.sendMessage(PFX_OK + "Gave §e" + amount + "x §f" + id +
                    " §7(" + type.toUpperCase() + ") to §e" + target.getName() + "§7.");
            target.playSound(target.getLocation(), Sound.ENTITY_ITEM_PICKUP, 1f, 1.2f);
        } else {
            sender.sendMessage(PFX_ERR + "ID §f" + id + " §7not found in type §f" + type + "§7.");
        }
    }

    public static ItemStack createGemItem(String storedId, String configPath, FileConfiguration config, String itemTag) {
        try {
            String matStr = config.getString(configPath + ".material", "STONE");
            org.bukkit.Material mat = PaperNames.requireMaterial(matStr.toUpperCase());
            ItemStack item = new ItemStack(mat);
            org.bukkit.inventory.meta.ItemMeta meta = item.getItemMeta();
            if (meta != null) {
                meta.setDisplayName(org.bukkit.ChatColor.translateAlternateColorCodes('&',
                        config.getString(configPath + ".display-name", storedId)));
                List<String> lore = new ArrayList<>();
                for (String line : config.getStringList(configPath + ".lore"))
                    lore.add(org.bukkit.ChatColor.translateAlternateColorCodes('&', line));
                meta.setLore(lore);
                if (config.contains(configPath + ".model-id"))
                    meta.setCustomModelData(config.getInt(configPath + ".model-id"));
                NamespacedKey typeKey = new NamespacedKey(Main.getInstance(), "gem_item_type");
                NamespacedKey idKey   = new NamespacedKey(Main.getInstance(), "gem_item_id");
                meta.getPersistentDataContainer().set(typeKey, PersistentDataType.STRING, itemTag);
                meta.getPersistentDataContainer().set(idKey,   PersistentDataType.STRING, storedId);
                item.setItemMeta(meta);
            }
            return item;
        } catch (Exception e) {
            Main.getInstance().getLogger().warning("Failed to create gem item: " + storedId);
            return null;
        }
    }
    private String resolveIdCaseInsensitive(FileConfiguration config, String id) {
        if (config.contains(id)) return id; // exact match, fast path
        for (String key : config.getKeys(false)) {
            if (key.equalsIgnoreCase(id)) return key;
        }
        return findKeyRecursive(config, id);
    }
    private String findKeyRecursive(ConfigurationSection section, String id) {
        for (String key : section.getKeys(false)) {
            if (key.equalsIgnoreCase(id)) {
                String path = section.getCurrentPath();
                return path.isEmpty() ? key : path + "." + key;
            }
            ConfigurationSection child = section.getConfigurationSection(key);
            if (child != null) {
                String found = findKeyRecursive(child, id);
                if (found != null) return found;
            }
        }
        return null;
    }
}
