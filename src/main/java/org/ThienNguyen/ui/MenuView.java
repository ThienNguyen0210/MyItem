package org.ThienNguyen.ui;

import org.ThienNguyen.core.compat.PaperNames;
import java.util.*;
import java.util.function.Consumer;
import org.ThienNguyen.Main;
import org.bukkit.*;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.event.*;
import org.bukkit.event.inventory.*;
import org.bukkit.inventory.*;

/** Read-only inventory with per-view bindings. Titles, materials and page order are presentation only. */
public final class MenuView implements InventoryHolder {
    private final Inventory inventory;
    private final Map<Integer, Consumer<InventoryClickEvent>> actions = new HashMap<>();
    private final Player owner;
    private ItemStack held;
    private final int slot;
    private final boolean guardHand;
    private boolean pending;

    public MenuView(Player player, ConfigurationSection cfg, String title, boolean guard) {
        owner = player;
        guardHand = guard;
        held = player.getInventory().getItemInMainHand().clone();
        slot = player.getInventory().getHeldItemSlot();
        int rows = cfg.getInt("rows", 6);
        if (rows < 1 || rows > 6) throw new IllegalArgumentException("rows: 1–6");
        inventory = Bukkit.createInventory(this, rows * 9, color(title));
        if (cfg.isConfigurationSection("filler") && cfg.getBoolean("filler.enabled", true)) {
            ItemStack fill = icon(cfg, "filler", Material.GRAY_STAINED_GLASS_PANE, " ");
            for (int i = 0; i < rows * 9; i++) inventory.setItem(i, fill);
        }
    }

    public static String color(String value) { return ChatColor.translateAlternateColorCodes('&', value); }
    public static ItemStack icon(ConfigurationSection cfg, String path, Material fallback, String name) {
        Material material = PaperNames.matchMaterial(cfg.getString(path + ".material", fallback.name()));
        if (material == null || !material.isItem() || material.isAir()) material = fallback;
        ItemStack icon = new ItemStack(material);
        icon.editMeta(m -> {
            m.setDisplayName(color(cfg.getString(path + ".name", name)));
            if (cfg.isList(path + ".lore")) m.setLore(cfg.getStringList(path + ".lore").stream().map(MenuView::color).toList());
            if (cfg.isInt(path + ".custom-model-data")) m.setCustomModelData(cfg.getInt(path + ".custom-model-data"));
        });
        return icon;
    }

    public static ItemStack customize(ConfigurationSection cfg, String path, ItemStack original) {
        if (!cfg.isConfigurationSection(path)) return original;
        var icon = original.clone();
        Material type = PaperNames.matchMaterial(cfg.getString(path + ".material", icon.getType().name()));
        if (type != null && type.isItem() && !type.isAir()) icon.setType(type);
        icon.editMeta(m -> {
            if (cfg.isString(path + ".name")) m.setDisplayName(color(cfg.getString(path + ".name")));
            if (cfg.isInt(path + ".custom-model-data")) m.setCustomModelData(cfg.getInt(path + ".custom-model-data"));
            if (cfg.isList(path + ".lore")) {
                List<String> lines = new ArrayList<>();
                for (String line : cfg.getStringList(path + ".lore")) {
                    if (line.equals("{lore}")) { if (m.hasLore()) lines.addAll(m.getLore()); }
                    else lines.add(color(line));
                }
                m.setLore(lines);
            }
        });
        return icon;
    }

    public void bind(int raw, ItemStack icon, Consumer<InventoryClickEvent> action) {
        if (raw < 0 || raw >= inventory.getSize() || actions.containsKey(raw)) throw new IllegalArgumentException("slot: " + raw);
        inventory.setItem(raw, icon);
        actions.put(raw, action);
    }

    public void show() { owner.openInventory(inventory); }
    public static void syncHistory(Player player, ItemStack prior) {
        if (player.getOpenInventory().getTopInventory().getHolder() instanceof MenuView open
                && open.held.equals(prior)) open.held = player.getInventory().getItemInMainHand().clone();
    }
    @Override public Inventory getInventory() { return inventory; }
    public static void closeAll() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (player.getOpenInventory().getTopInventory().getHolder() instanceof MenuView) player.closeInventory();
            GUIListener.cancelChatInput(player.getUniqueId());
        }
    }

    public static final class Events implements Listener {
        @EventHandler(priority = EventPriority.LOWEST)
        public void click(InventoryClickEvent event) {
            if (!(event.getInventory().getHolder() instanceof MenuView view)) return;
            event.setCancelled(true);
            Consumer<InventoryClickEvent> action = view.actions.get(event.getRawSlot());
            if (action == null || view.pending || event.getWhoClicked() != view.owner
                    || (!event.isLeftClick() && !event.isRightClick()) || event.getClick() == ClickType.DOUBLE_CLICK) return;
            view.pending = true;
            Bukkit.getScheduler().runTask(Main.getInstance(), () -> {
                view.pending = false;
                var player = view.owner;
                if (!player.isOnline() || player.getOpenInventory().getTopInventory().getHolder() != view) return;
                if (view.guardHand && (player.getInventory().getHeldItemSlot() != view.slot
                        || !player.getInventory().getItemInMainHand().equals(view.held))) {
                    player.closeInventory();
                    player.sendMessage("§cVật phẩm đã thay đổi. Hãy mở lại giao diện.");
                    return;
                }
                action.accept(event);
            });
        }
        @EventHandler public void drag(InventoryDragEvent event) {
            if (event.getInventory().getHolder() instanceof MenuView) event.setCancelled(true);
        }
    }
}
