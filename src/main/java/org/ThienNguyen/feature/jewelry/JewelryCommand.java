package org.ThienNguyen.feature.jewelry;

import java.util.Collection;
import java.util.List;
import java.util.Locale;
import org.ThienNguyen.Main;
import org.bukkit.Sound;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;

public final class JewelryCommand implements TabExecutor {
    private static final String PREFIX = "§8[§bMyItem§8] §7";
    private final Main plugin;

    public JewelryCommand(Main plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(PREFIX + "This command is only for players.");
            return true;
        }
        if (args.length > 0 && !args[0].equalsIgnoreCase("reload") && !canEdit(sender)) {
            sender.sendMessage("§cBạn chỉ có thể mở kho bằng /rpginv.");
            return true;
        }
        if (args.length == 0) {
            if (!plugin.getJewelryConfig().getBoolean("jewelry.enabled",true)) {
                player.sendMessage(PREFIX+"§cMáy chủ đã tắt trang sức."); return true;
            }
            var view = new JewelryManager(player);
            if (view.ready()) player.openInventory(view.getInventory());
            return true;
        }

        switch (args[0].toLowerCase(Locale.ROOT)) {
            case "type" -> {
                if (args.length < 2) {
                    player.sendMessage(PREFIX + "Usage: §e/rpginv type <id>");
                } else {
                    setType(player, args[1].toLowerCase(Locale.ROOT));
                }
            }
            case "untype" -> setType(player, null);
            case "reload" -> {
                if (!player.hasPermission("myitem.admin")) {
                    player.sendMessage(PREFIX + "§cYou do not have permission.");
                    return true;
                }
                if (!plugin.tryReloadPluginConfigs()) {
                sender.sendMessage("§cKhông thể nạp cấu hình. Kiểm tra console và /mi validate.");
                return true;
            }
                player.sendMessage(PREFIX + "Jewelry configurations reloaded.");
            }
            default -> player.sendMessage(PREFIX + "Usage: §e/rpginv [type <id> | untype | reload]");
        }
        return true;
    }

    private static boolean canEdit(CommandSender sender) {
        return sender.hasPermission("myitem.admin") || sender.hasPermission("myitem.jewelry.edit");
    }
    private void setType(Player player, String id) {
        if (!JewelryManager.setJewelryType(player, id)) {

            return;
        }

        Sound sound = id == null ? Sound.BLOCK_GRINDSTONE_USE : Sound.ENTITY_EXPERIENCE_ORB_PICKUP;
        player.playSound(player.getLocation(), sound, 1f, 1f);
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (!canEdit(sender)) return List.of();
        Collection<String> choices;
        if (args.length == 1) {
            choices = sender.hasPermission("myitem.admin")
                    ? List.of("type", "untype", "reload") : List.of("type", "untype");
        } else if (args.length == 2 && args[0].equalsIgnoreCase("type")) {
            ConfigurationSection slots = plugin.getJewelryConfig().getConfigurationSection("jewelry.slots");
            if (slots == null) return List.of();
            choices = slots.getKeys(false);
        } else {
            return List.of();
        }
        String prefix = args[args.length - 1].toLowerCase(Locale.ROOT);
        return choices.stream().filter(key -> key.toLowerCase(Locale.ROOT).startsWith(prefix)).toList();
    }
}
