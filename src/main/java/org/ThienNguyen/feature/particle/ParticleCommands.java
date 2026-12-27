package org.ThienNguyen.feature.particle;

import org.ThienNguyen.Main;
import org.ThienNguyen.command.FeatureCommands;
import org.ThienNguyen.feature.stats.StatsListener;
import org.bukkit.NamespacedKey;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;

public final class ParticleCommands extends FeatureCommands {
    public ParticleCommands(Main plugin) {
        super(plugin);
    }

    public void particle(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(PFX_ERR + "This command can only be used by players.");
            return;
        }
        if (args.length < 2) {
            player.sendMessage(PFX_ERR + "Usage: §f/mi particle <id>");
            return;
        }
        ItemStack item = player.getInventory().getItemInMainHand();
        if (item == null || item.getType().isAir()) {
            player.sendMessage(PFX_ERR + "You must be holding an item in your main hand.");
            return;
        }
        String particleId = args[1];
        if (!plugin.getParticleConfig().contains("effects." + particleId)) {
            player.sendMessage(PFX_WRN + "ID '§f" + particleId + "§7' is not defined in §nconfig/display/particles.yml§7. It will still be stored.");
        }
        var meta = item.getItemMeta();
        if (meta != null) {
            meta.getPersistentDataContainer().set(
                    new NamespacedKey(plugin, "item_particle"),
                    PersistentDataType.STRING,
                    particleId
            );
            item.setItemMeta(meta);
            player.sendMessage(PFX_OK + "Particle effect §f" + particleId + " §7applied to item.");
            StatsListener.getInstance().updatePlayerStats(player);
        }
    }

    public void removeParticle(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) return;
        ItemStack item = player.getInventory().getItemInMainHand();
        if (item == null || item.getType().isAir()) {
            player.sendMessage(PFX_ERR + "You must be holding an item in your main hand.");
            return;
        }
        var meta = item.getItemMeta();
        if (meta != null) {
            NamespacedKey key = new NamespacedKey(plugin, "item_particle");
            if (!meta.getPersistentDataContainer().has(key, PersistentDataType.STRING)) {
                player.sendMessage(PFX_WRN + "This item has no particle effect attached.");
                return;
            }
            meta.getPersistentDataContainer().remove(key);
            item.setItemMeta(meta);
            player.sendMessage(PFX_OK + "Particle effect removed from item.");
            StatsListener.getInstance().updatePlayerStats(player);
        }
    }
}
