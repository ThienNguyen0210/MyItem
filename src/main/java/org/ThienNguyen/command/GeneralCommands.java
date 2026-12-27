package org.ThienNguyen.command;

import org.ThienNguyen.Main;
import org.bukkit.command.CommandSender;

public final class GeneralCommands extends FeatureCommands {
    public GeneralCommands(Main plugin) {
        super(plugin);
    }

    public void help(CommandSender sender, String[] args) {
        int page = 1;
        if (args.length > 1) {
            try {
                page = Integer.parseInt(args[1]);
            } catch (NumberFormatException e) {
                sender.sendMessage(PFX_ERR + "Page number must be an integer.");
                return;
            }
        }
        CommandHelp.send(sender, page);
    }

    public void reload(CommandSender sender, String[] args) {
        if (!MyItemRouter.allowed(sender, "reload")) {
            sender.sendMessage(PFX_ERR + "You do not have permission.");
            return;
        }
        if (!plugin.tryReloadPluginConfigs()) {
                sender.sendMessage("§cKhông thể nạp cấu hình. Kiểm tra console và /mi validate.");
                return;
            }
        sender.sendMessage(PFX_OK + "All configurations have been reloaded successfully.");
    }
}
