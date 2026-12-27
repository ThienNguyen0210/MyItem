package org.ThienNguyen.feature.itemedit;

import org.ThienNguyen.Main;
import org.ThienNguyen.command.FeatureCommands;
import org.bukkit.NamespacedKey;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

public final class InspectionCommands extends FeatureCommands {
    public InspectionCommands(Main plugin) {
        super(plugin);
    }

    public void inspect(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) return;
        ItemStack item = player.getInventory().getItemInMainHand();
        if (item == null || item.getType().isAir()) {
            player.sendMessage(PFX_ERR + "You must be holding an item in your main hand.");
            return;
        }
        player.sendMessage("§8§m──────────§r §b§lItem Inspector §8§m──────────");
        player.sendMessage("§7Material      §8: §f" + item.getType().name());
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            if (meta instanceof org.bukkit.inventory.meta.LeatherArmorMeta leatherMeta) {
                org.bukkit.Color color = leatherMeta.getColor();
                String hexColor = String.format("#%06X", (0xFFFFFF & color.asRGB()));
                player.sendMessage("§7Leather Color §8: §fRGB(" + color.getRed() + ", " + color.getGreen() + ", " + color.getBlue() + ") §8[" + hexColor + "]");
            }
            if (meta.hasCustomModelData()) {
                player.sendMessage("§7Custom Model  §8: §e" + meta.getCustomModelData());
            } else {
                player.sendMessage("§7Custom Model  §8: §8none");
            }
            player.sendMessage("§7PDC Keys:");
            var pdc = meta.getPersistentDataContainer();
            var keys = pdc.getKeys();
            if (keys.isEmpty()) {
                player.sendMessage("  §8(no persistent data on this item)");
            } else {
                for (NamespacedKey key : keys) {
                    String valueStr = "§7[unknown type]";
                    if (pdc.has(key, PersistentDataType.STRING))
                        valueStr = "§6String §f\"" + pdc.get(key, PersistentDataType.STRING) + "\"";
                    else if (pdc.has(key, PersistentDataType.DOUBLE))
                        valueStr = "§aDouble §f" + pdc.get(key, PersistentDataType.DOUBLE);
                    else if (pdc.has(key, PersistentDataType.INTEGER))
                        valueStr = "§bInteger §f" + pdc.get(key, PersistentDataType.INTEGER);
                    else if (pdc.has(key, PersistentDataType.FLOAT))
                        valueStr = "§dFloat §f" + pdc.get(key, PersistentDataType.FLOAT);
                    else if (pdc.has(key, PersistentDataType.LONG))
                        valueStr = "§eLong §f" + pdc.get(key, PersistentDataType.LONG);
                    else if (pdc.has(key, PersistentDataType.BYTE))
                        valueStr = "§5Byte §f" + pdc.get(key, PersistentDataType.BYTE);
                    else if (pdc.has(key, PersistentDataType.SHORT))
                        valueStr = "§3Short §f" + pdc.get(key, PersistentDataType.SHORT);
                    player.sendMessage("  §8• §7" + key + " §8→ " + valueStr);
                }
            }
        } else {
            player.sendMessage(PFX_ERR + "ItemMeta is invalid.");
        }
        player.sendMessage("§8§m────────────────────────────────────");
    }

    public void dyeColor(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) return;
        if (args.length < 4) {
            player.sendMessage(PFX_ERR + "Usage: /myitem dye-color <red> <green> <blue>");
            return;
        }
        ItemStack item = player.getInventory().getItemInMainHand();
        if (item == null || item.getType().isAir()) {
            player.sendMessage(PFX_ERR + "You must be holding an item in your main hand.");
            return;
        }
        ItemMeta meta = item.getItemMeta();
        if (!(meta instanceof org.bukkit.inventory.meta.LeatherArmorMeta leatherMeta)) {
            player.sendMessage(PFX_ERR + "The item in your main hand must be leather armor.");
            return;
        }
        try {
            int red = Integer.parseInt(args[1]);
            int green = Integer.parseInt(args[2]);
            int blue = Integer.parseInt(args[3]);
            red = Math.clamp(red, 0, 255);
            green = Math.clamp(green, 0, 255);
            blue = Math.clamp(blue, 0, 255);
            org.bukkit.Color color = org.bukkit.Color.fromRGB(red, green, blue);
            leatherMeta.setColor(color);
            item.setItemMeta(leatherMeta);
            String hexColor = String.format("#%06X", (0xFFFFFF & color.asRGB()));
            player.sendMessage("§aSuccessfully updated leather color to RGB(" + red + ", " + green + ", " + blue + ") §8[" + hexColor + "]");
        } catch (NumberFormatException e) {
            player.sendMessage(PFX_ERR + "RGB values must be valid integers between 0 and 255.");
        }
    }
}
