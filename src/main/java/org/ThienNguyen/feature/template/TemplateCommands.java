package org.ThienNguyen.feature.template;

import org.ThienNguyen.Main;
import org.ThienNguyen.command.FeatureCommands;
import org.ThienNguyen.core.config.PluginConfigs.Key;
import org.ThienNguyen.feature.history.ItemHistory;
import org.ThienNguyen.feature.set.ItemSets;
import org.ThienNguyen.feature.combat.CombatCacheListener;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public final class TemplateCommands extends FeatureCommands {
    private record Offer(org.bukkit.inventory.ItemStack item, double price, long expires, org.bukkit.configuration.ConfigurationSection definition, int slot) {}
    private final java.util.Map<Player, Offer> offers = new java.util.WeakHashMap<>();

    public TemplateCommands(Main plugin) { super(plugin); }

    public void create(CommandSender sender, String[] args) {
        if (args.length < 3) {
            sender.sendMessage("/mi template <type> <id> [player] — " + String.join(", ", Templates.names()));
            return;
        }
        Player player = args.length > 3 ? Bukkit.getPlayerExact(args[3]) : sender instanceof Player p ? p : null;
        if (player == null) { sender.sendMessage(PFX_ERR + "Player offline"); return; }
        try {
            String name = args[1] + "/" + args[2];
            var item = Templates.create(name);
            deliver(player, item);
            sender.sendMessage(PFX_OK + name + " → " + player.getName());
        } catch (IllegalArgumentException e) { sender.sendMessage(PFX_ERR + e.getMessage()); }
    }

    public void set(CommandSender sender, String[] args) {
        if (!(sender instanceof Player p)) return;
        var held = p.getInventory().getItemInMainHand();
        if (held.getType().isAir() || args.length < 2 || !(args[1].equals("none") || plugin.config(Key.SETS).isConfigurationSection(args[1]))) {
            p.sendMessage("/mi set <id|none>"); return;
        }
        ItemSets.assign(held, args[1]);
        p.sendMessage(PFX_OK + args[1]);
    }

    public void reforge(CommandSender sender, String[] args) {
        if (!(sender instanceof Player p)) return;
        var held = p.getInventory().getItemInMainHand();
        if (held.hasItemMeta() && !org.ThienNguyen.feature.stats.ItemStatHelper.isOwner(p,held.getItemMeta().getPersistentDataContainer())) {
            p.sendMessage(PFX_ERR + "Bạn không phải chủ vật phẩm."); return;
        }
        var def = Templates.definition(held);
        if (held.getAmount() != 1 || def == null || !def.isConfigurationSection("random-stats")) {
            p.sendMessage(PFX_ERR + "Cầm một vật phẩm có chỉ số ngẫu nhiên từ template."); return;
        }
        double cost = def.getDouble("reforge-cost", plugin.config(Key.REFORGE).getDouble("cost", 500));
        cost *= org.ThienNguyen.feature.lore.TiersLore.policy(held).reforge();
        if (!Double.isFinite(cost) || cost<0) { p.sendMessage(PFX_ERR+"Giá không hợp lệ."); return; }
        if (args.length == 1) {
            var ranges = def.getConfigurationSection("random-stats");
            var data = held.getItemMeta().getPersistentDataContainer();
            var details = new java.util.ArrayList<String>();
            for (String id : ranges.getKeys(false)) {
                var saved = org.ThienNguyen.feature.stats.ItemStatHelper.key("rolled_"+id);
                if (!data.has(saved,org.bukkit.persistence.PersistentDataType.DOUBLE)
                        || org.ThienNguyen.feature.stats.StatRange.read(data,id)!=null) {
                    p.sendMessage(PFX_ERR+"Không thể tẩy dòng " + id); return;
                }
                details.add("§7"+id+": §f" + data.get(saved,org.bukkit.persistence.PersistentDataType.DOUBLE)
                        + " §8→ §b"+ranges.getString(id+".min")+" – "+ranges.getString(id+".max"));
            }
            if (details.isEmpty()) { p.sendMessage(PFX_ERR+"Không có dòng để tẩy."); return; }
            offers.put(p, new Offer(held.clone(), cost, System.currentTimeMillis() + 30000L,def,p.getInventory().getHeldItemSlot()));
            org.ThienNguyen.ui.ItemConfirmMenu.open(p,Key.REFORGE_MENU,"reforge",details,
                    java.math.BigDecimal.valueOf(cost).stripTrailingZeros().toPlainString(),
                    () -> reforge(p,new String[]{"reforge","confirm"}));
            return;
        }
        if (args.length != 2 || !args[1].equalsIgnoreCase("confirm")) { p.sendMessage("§e/mi reforge"); return; }
        Offer offer = offers.remove(p);
        if (offer == null || offer.definition()!=def || offer.slot()!=p.getInventory().getHeldItemSlot() || offer.expires() < System.currentTimeMillis() || !offer.item().equals(held) || offer.price() != cost) {
            p.sendMessage(PFX_ERR + "Dùng /mi reforge để xem lại giá và xác nhận trong 30 giây.");
            return;
        }
        var next = held.clone();
        try { Templates.reroll(next, def, false); }
        catch (IllegalArgumentException ex) { p.sendMessage(PFX_ERR + ex.getMessage()); return; }
        if (!org.ThienNguyen.feature.upgrade.Upgrade.charge(p, cost)) return;
        ItemHistory.add(p, next, "Reforge " + cost);
        p.getInventory().setItemInMainHand(next);
        CombatCacheListener.refreshCache(p);
        p.sendMessage(PFX_OK + "Đã tẩy luyện.");
    }
}
