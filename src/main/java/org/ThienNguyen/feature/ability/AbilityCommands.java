package org.ThienNguyen.feature.ability;

import org.ThienNguyen.Main;
import org.ThienNguyen.command.FeatureCommands;
import org.ThienNguyen.feature.combat.CombatCacheListener;
import org.ThienNguyen.feature.lore.AbilityLore;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

public final class AbilityCommands extends FeatureCommands {
    public AbilityCommands(Main plugin) {
        super(plugin);
    }

    public void ability(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) return;
        if (args.length < 4) {
            AbilityMenu.openGuiAbility(player);
            return;
        }
        ItemStack item = player.getInventory().getItemInMainHand();
        if (item == null || item.getType().isAir()) return;
        String abilityName = args[1].toUpperCase(java.util.Locale.ROOT);
        if (AbilityManager.getAbility(abilityName) == null) {
            player.sendMessage(PFX_ERR + "Unknown ability: " + abilityName);
            return;
        }
        try {
            int level = Integer.parseInt(args[2]);
            double chance = Double.parseDouble(args[3]);
            if (level < 0 || !Double.isFinite(chance) || chance < 0 || chance > 100) {
                player.sendMessage(PFX_ERR + "Level must be non-negative and chance must be 0-100%.");
                return;
            }
            AbilityData.setAbility(item, abilityName, level, chance);
            AbilityLore.updateLore(item);
            player.sendMessage(PFX_OK + "Ability §f" + abilityName + " §7Lv.§e" + level + " §7(§b" + chance + "%§7) applied.");
            CombatCacheListener.refreshCache(player);
        } catch (NumberFormatException e) {
            player.sendMessage(PFX_ERR + "Invalid number format.");
        }
    }
}
