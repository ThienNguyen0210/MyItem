package org.ThienNguyen.feature.lore;

import org.ThienNguyen.Main;
import org.ThienNguyen.command.FeatureCommands;
import org.bukkit.NamespacedKey;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

public final class LoreCommands extends FeatureCommands {
    public LoreCommands(Main plugin) {
        super(plugin);
    }

    public void applyFormat(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) return;
        if (args.length < 2) {
            player.sendMessage(PFX_ERR + "Usage: §f/mi loreformat <id>");
            return;
        }
        String formatId = args[1];
        ItemStack item = player.getInventory().getItemInMainHand();
        if (item == null || item.getType().isAir()) {
            player.sendMessage(PFX_ERR + "You must be holding an item in your main hand.");
            return;
        }
        if (!plugin.getLoreFormatConfig().contains(formatId)) {
            player.sendMessage(PFX_ERR + "Format ID §f" + formatId + " §7does not exist.");
            return;
        }
        ItemMeta meta = item.getItemMeta();
        NamespacedKey key = new NamespacedKey(plugin, "lore_format_id");
        meta.getPersistentDataContainer().set(key, PersistentDataType.STRING, formatId);
        item.setItemMeta(meta);
        LoreGenerator.rebuild(item);
        player.sendMessage(PFX_OK + "Lore format §e" + formatId + " §7applied successfully.");
    }

    public static final java.util.List<String> TIER_ACTIONS = java.util.List.of(
            "add", "info", "list", "none", "refresh", "reroll", "random");

    public static boolean validTierArgs(String[] args) {
        if (args.length == 1) return true;
        if (args.length < 2) return false;
        String action = args[1].toLowerCase(java.util.Locale.ROOT);
        if (action.equals("add")) return args.length == 3 && !args[2].isBlank();
        return args.length == 2 && TIER_ACTIONS.contains(action);
    }

    public void tiers(CommandSender sender, String[] args) {
        var rules = plugin.tierRules();
        if (args.length == 1 || (args.length == 2 && args[1].equalsIgnoreCase("list"))) {
            sender.sendMessage("§6Phẩm chất: §f" + String.join(", ", rules.ids()));
            sender.sendMessage("§7Dùng /mi help để xem lệnh bạn có quyền sử dụng.");
            return;
        }
        if (!(sender instanceof Player player) || !validTierArgs(args)) {
            sender.sendMessage(PFX_ERR + "Cầm một món và dùng /mi tiers add <tiers>. Ví dụ: /mi tiers add legend");
            return;
        }
        var held = player.getInventory().getItemInMainHand();
        if (held.getType().isAir() || held.getAmount() != 1) {
            player.sendMessage(PFX_ERR + "Hãy cầm đúng một vật phẩm ở tay chính.");
            return;
        }
        String action = args[1].toLowerCase(java.util.Locale.ROOT);
        var current = TiersLore.current(held);
        if (action.equals("info")) {
            if (current == null) {
                player.sendMessage("§7Món này chưa có phẩm chất hợp lệ.");
                return;
            }
            for (String line : TiersLore.info(held)) player.sendMessage(line);
            var policy = current.policy();
            int cap = policy.cap(plugin.getUpgradeConfig().getInt("max-level",15));
            player.sendMessage("§7Giới hạn +" + cap + " • Thưởng thành công: " + policy.chance() + " điểm %");
            player.sendMessage("§7Phí cường hóa ×" + policy.cost() + " • Phí tẩy luyện ×" + policy.reforge());
            return;
        }
        try {
            String target = switch (action) {
                case "random" -> rules.choose(rules.ids(),java.util.concurrent.ThreadLocalRandom.current()).id();
                case "refresh", "reroll" -> {
                    if (current == null) throw new IllegalArgumentException("Món này chưa có phẩm chất hợp lệ.");
                    if (action.equals("reroll") && current.count() == 0)
                        throw new IllegalArgumentException("Phẩm chất này không có thưởng ngẫu nhiên.");
                    yield current.id();
                }
                case "none" -> "none";
                case "add" -> rules.require(args[2].toLowerCase(java.util.Locale.ROOT)).id();
                default -> throw new IllegalArgumentException("Dùng /mi tiers add <tiers>.");
            };
            var copy = held.clone();
            TiersLore.apply(copy,target,action.equals("reroll"));
            player.getInventory().setItemInMainHand(copy);
            org.ThienNguyen.feature.combat.CombatCacheListener.refreshCache(player);
            player.sendMessage(PFX_OK + (target.equals("none") ? "Đã gỡ phẩm chất." : "Phẩm chất: " + TiersLore.getTierLine(copy)));
        } catch (IllegalArgumentException invalid) {
            player.sendMessage(PFX_ERR + invalid.getMessage());
        }
    }
}
