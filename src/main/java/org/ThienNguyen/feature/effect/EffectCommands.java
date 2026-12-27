package org.ThienNguyen.feature.effect;

import org.ThienNguyen.Main;
import org.ThienNguyen.command.FeatureCommands;
import org.ThienNguyen.feature.combat.CombatCacheListener;
import org.ThienNguyen.feature.lore.EffectLore;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffectType;

public final class EffectCommands extends FeatureCommands {
    public EffectCommands(Main plugin) {
        super(plugin);
    }

    public void applyEffect(CommandSender sender, String[] args) {
        String subCommand = args[0].toLowerCase(java.util.Locale.ROOT);
        if (!(sender instanceof Player player)) return;
        if (args.length < 3) {
            EffectMenu.openGuiEffect(player);
            return;
        }
        ItemStack item = player.getInventory().getItemInMainHand();
        if (item == null || item.getType().isAir()) return;
        String effectName = args[1].toUpperCase();
        PotionEffectType type = PotionEffectType.getByName(effectName);
        if (type == null) {
            player.sendMessage(PFX_ERR + "Effect §f" + effectName + " §7does not exist.");
            return;
        }
        try {
            int level = Integer.parseInt(args[2]);
            BuffData.setEffect(item, effectName, level);
            EffectLore.updateLore(item);
            boolean isBuff = subCommand.equals("buff");
            String tag = isBuff ? "§aBuff" : "§cDebuff";
            player.sendMessage(PFX_OK + tag + " §f" + effectName + " §7Lv.§e" + level + " §7applied.");
            CombatCacheListener.refreshCache(player);
        } catch (NumberFormatException e) {
            player.sendMessage(PFX_ERR + "Level must be an integer.");
        }
    }
}
