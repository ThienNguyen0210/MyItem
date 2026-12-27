package org.ThienNguyen.ui;

import java.util.*;
import org.ThienNguyen.Main;
import org.ThienNguyen.core.config.PluginConfigs.Key;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;

/** Read-only preview. Nothing moves into the menu and no random result is generated here. */
public final class ItemConfirmMenu {
    private ItemConfirmMenu() {}
    public static void validate(ConfigurationSection cfg) {
        if (!cfg.isInt("rows") || cfg.getInt("rows")<1 || cfg.getInt("rows")>6)
            throw new IllegalArgumentException("rows: 1–6");
        var used = new HashSet<Integer>();
        for (var key : List.of("held","info.slot","confirm.slot","cancel.slot")) {
            int slot = cfg.getInt(key,-1);
            if (!cfg.isInt(key) || slot<0 || slot>=cfg.getInt("rows")*9 || !used.add(slot))
                throw new IllegalArgumentException(key+": ô trùng hoặc ngoài menu");
        }
    }
    public static void open(Player player,Key menu,String action,List<String> details,String cost,Runnable accept) {
        var cfg = Main.getInstance().config(menu);
        try {
            validate(cfg);
            var view = new MenuView(player,cfg,cfg.getString("title",action),true);
            view.bind(cfg.getInt("held"),player.getInventory().getItemInMainHand().clone(),e -> {});
            for (String id : List.of("info","confirm","cancel")) {
                var icon = MenuView.icon(cfg,id,Material.PAPER,id);
                icon.editMeta(m -> {
                    var lines = new ArrayList<String>();
                    for (String text : cfg.getStringList(id+".lore")) {
                        if (text.equals("{details}")) lines.addAll(details);
                        else lines.add(MenuView.color(text.replace("{cost}",cost)));
                    }
                    m.setLore(lines);
                });
                view.bind(cfg.getInt(id+".slot"),icon,e -> {
                    if (id.equals("info")) return;
                    var expected = view.getInventory().getItem(cfg.getInt("held"));
                    int slot = player.getInventory().getHeldItemSlot();
                    player.closeInventory();
                    if (id.equals("confirm")) {
                        if (!player.isOnline() || player.getInventory().getHeldItemSlot() != slot || expected == null
                                || !expected.equals(player.getInventory().getItemInMainHand())) {
                            player.sendMessage("§cVật phẩm đã đổi, hãy mở lại giao diện."); return;
                        }
                        if (!player.hasPermission("myitem.admin") && !player.hasPermission("myitem."+action)) {
                            player.sendMessage("§cBạn không còn quyền dùng tính năng này.");
                            return;
                        }
                        accept.run();
                    }
                });
            }
            view.show();
        } catch (IllegalArgumentException bad) { player.sendMessage("§cconfig/menus/"+action+".yml"+": "+bad.getMessage()); }
    }
}
