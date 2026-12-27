package org.ThienNguyen.ui;

import java.util.*;
import java.util.function.*;
import org.ThienNguyen.Main;
import org.ThienNguyen.core.config.PluginConfigs.Key;
import org.ThienNguyen.feature.history.ItemHistory;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;

public final class PageMenu {
    private PageMenu() {}
    public static List<Integer> slots(ConfigurationSection cfg) {
        int rows = cfg.getInt("rows");
        if (rows < 3 || rows > 6) throw new IllegalArgumentException("rows: 3-6");
        Set<Integer> used = new HashSet<>();
        for (String path : List.of("held", "previous.slot", "info.slot", "next.slot", "back.slot")) {
            int slot = cfg.getInt(path, -1);
            if (slot < 0 || slot >= rows * 9 || !used.add(slot)) throw new IllegalArgumentException(path);
        }
        List<Integer> cells = new ArrayList<>(cfg.getIntegerList("content-slots"));
        if (!cfg.contains("content-slots")) for (int i = 9; i < rows * 9 - 9; i++) if (!used.contains(i)) cells.add(i);
        if (cells.isEmpty()) throw new IllegalArgumentException("content-slots");
        for (int cell : cells) if (cell < 0 || cell >= rows * 9 || !used.add(cell)) throw new IllegalArgumentException("content-slots: " + cell);
        return cells;
    }
    public static <T> void open(Player player, String category, String type, int requested, List<T> entries,
            Function<T, ItemStack> icon, BiConsumer<T, InventoryClickEvent> click, IntConsumer navigate, Runnable back) {
        var cfg = Main.getInstance().config(Key.MENUS).getConfigurationSection(category);
        if (cfg == null) { player.sendMessage("§cMissing pages.yml: " + category); return; }
        render(player, cfg, category, type, requested, entries, icon, click, navigate, back, !category.equals("storage"));
    }

    public static <T> void readOnly(Player player, ConfigurationSection cfg, String type, int requested, List<T> entries,
            Function<T,ItemStack> icon, Consumer<T> click, IntConsumer navigate, Runnable back) {
        render(player, cfg, "MyItem", type, requested, entries, icon, (entry,event) -> click.accept(entry), navigate, back, false);
    }

    private static <T> void render(Player player, ConfigurationSection cfg, String category, String type, int requested,
            List<T> entries, Function<T,ItemStack> icon, BiConsumer<T,InventoryClickEvent> click,
            IntConsumer navigate, Runnable back, boolean editor) {
        List<Integer> cells;
        try { cells = slots(cfg); }
        catch (IllegalArgumentException ex) { player.sendMessage("§c" + category + ": " + ex.getMessage()); return; }
        int pages = Math.max(1, Math.ceilDiv(entries.size(), cells.size()));
        int page = Math.clamp(requested, 0, pages - 1);
        MenuView view = new MenuView(player, cfg, cfg.getString("title", category).replace("{type}", type), editor);
        ItemStack hand = player.getInventory().getItemInMainHand().clone();
        if (editor && !hand.getType().isAir()) view.bind(cfg.getInt("held"), hand, e -> {});
        for (int i = 0; i < cells.size() && page * cells.size() + i < entries.size(); i++) {
            T entry = entries.get(page * cells.size() + i);
            ItemStack stack = icon.apply(entry);
            if (stack == null) continue;
            view.bind(cells.get(i), MenuView.customize(cfg, "entries." + entry, stack), e -> {
                click.accept(entry, e);
                if (editor) ItemHistory.changed(player, hand, category + " " + entry);
            });
        }
        if (page > 0) view.bind(cfg.getInt("previous.slot"), MenuView.icon(cfg, "previous", Material.ARROW, "«"), e -> navigate.accept(page - 1));
        if (page + 1 < pages) view.bind(cfg.getInt("next.slot"), MenuView.icon(cfg, "next", Material.ARROW, "»"), e -> navigate.accept(page + 1));
        if (back != null) view.bind(cfg.getInt("back.slot"), MenuView.icon(cfg, "back", Material.BARRIER, "Back"), e -> back.run());
        ItemStack info = MenuView.icon(cfg, "info", Material.PAPER, "{page}/{pages}");
        info.editMeta(meta -> meta.setDisplayName(meta.getDisplayName().replace("{page}", String.valueOf(page+1)).replace("{pages}", String.valueOf(pages))));
        view.bind(cfg.getInt("info.slot"), info, e -> {});
        view.show();
    }
}
