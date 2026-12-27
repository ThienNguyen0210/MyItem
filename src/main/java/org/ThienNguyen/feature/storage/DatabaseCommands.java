package org.ThienNguyen.feature.storage;

import org.ThienNguyen.Main;
import org.ThienNguyen.command.FeatureCommands;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

public final class DatabaseCommands extends FeatureCommands {
    public DatabaseCommands(Main plugin) {
        super(plugin);
    }

    public void save(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) return;
        if (args.length < 2) {
            player.sendMessage(PFX_ERR + "Usage: §f/mi save <id>");
            return;
        }
        ItemStack item = player.getInventory().getItemInMainHand();
        if (item.getType().isAir()) {
            player.sendMessage(PFX_ERR + "You must be holding an item in your main hand.");
            return;
        }
        String id = args[1];
        try {
            if (!plugin.getItemDatabase().saveItem(id,item)) { player.sendMessage(PFX_ERR+"Không ghi được SQLite."); return; }
        } catch (java.sql.SQLException failure) {
            plugin.getLogger().severe("SQLite save: "+failure.getMessage());
            player.sendMessage(PFX_ERR+"Không lưu được. Kiểm tra console."); return;
        }
        player.sendMessage(PFX_OK + "Item saved to database with ID: §f" + id);
    }

    public void load(CommandSender sender, String[] args) {
        if (args.length < 2) {
            sender.sendMessage(PFX_ERR + "Usage: §f/mi load <id> [player]");
            return;
        }
        String id = args[1];
        Player target;
        if (args.length >= 3) {
            target = Bukkit.getPlayer(args[2]);
            if (target == null) {
                sender.sendMessage(PFX_ERR + "Player §f" + args[2] + " §7is not online.");
                return;
            }
        } else {
            if (sender instanceof Player p) {
                target = p;
            } else {
                sender.sendMessage(PFX_ERR + "Console must specify a target: §f/mi load <id> <player>");
                return;
            }
        }
        ItemStack loadedItem = plugin.getItemDatabase().loadItem(id);
        if (loadedItem != null) {
            deliver(target, loadedItem);
            sender.sendMessage(PFX_OK + "Sent item §f" + id + " §7to §e" + target.getName() + "§7.");
            if (target != sender) {
                target.sendMessage(plugin.getLangManager().getMessage("item.receive-msg", "{id}", id));
            }
        } else {
            sender.sendMessage(PFX_ERR + "No item found with ID: §f" + id);
        }
    }

    public void delete(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) return;
        if (args.length < 2) {
            player.sendMessage(PFX_ERR + "Usage: §f/mi delete <id>");
            return;
        }
        String id = args[1];
        if (plugin.getItemDatabase().loadItem(id) == null) {
            player.sendMessage(PFX_ERR + "No item found with ID: §f" + id);
            return;
        }
        if (args.length!=3 || !args[2].equalsIgnoreCase("confirm")) {
            player.sendMessage(PFX_WRN+"Xóa bản SQLite: /mi legacy delete "+id+" confirm"); return;
        }
        try {
            if (!plugin.getItemDatabase().deleteItem(id)) { player.sendMessage(PFX_ERR+"Không xóa được SQLite."); return; }
        } catch (java.sql.SQLException failure) {
            plugin.getLogger().severe("SQLite delete: "+failure.getMessage());
            player.sendMessage(PFX_ERR+"Không xóa được. Kiểm tra console."); return;
        }
        player.sendMessage(PFX_OK + "Item §f" + id + " §7deleted from database.");
    }
}
