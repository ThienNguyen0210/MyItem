package org.ThienNguyen.ui;

import java.util.*;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;

public abstract class AbstractPaginatedGui<T> {
    private final String category;
    private final Map<Player, Integer> pages = new WeakHashMap<>();
    protected AbstractPaginatedGui(String category) { this.category = category; }
    public final void open(Player player) { openPage(player, pages.getOrDefault(player, 0)); }
    public final void openPage(Player player, int page) {
        pages.put(player, page);
        PageMenu.open(player, category, "", page, loadEntries(player), entry -> renderEntry(player, entry),
                (entry, event) -> onEntryClick(player, entry, event), next -> openPage(player, next), null);
    }
    protected abstract List<T> loadEntries(Player player);
    protected abstract ItemStack renderEntry(Player player, T entry);
    protected abstract void onEntryClick(Player player, T entry, InventoryClickEvent event);
}
