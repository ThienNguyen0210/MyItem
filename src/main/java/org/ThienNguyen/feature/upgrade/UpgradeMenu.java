package org.ThienNguyen.feature.upgrade;

import java.util.*;
import org.ThienNguyen.Main;
import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.*;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;

/** One holder per player view. The slot map stays stable even if the YAML is reloaded. */
public final class UpgradeMenu implements InventoryHolder {
    private final MenuLayout layout;
    private final Inventory inv;
    private final Upgrade upgrade = new Upgrade();
    private final UpgradeTransfer transfer;
    private boolean closed;

    private UpgradeMenu(boolean isTransfer) {
        layout = new MenuLayout(Main.getInstance().getUpgradeMenuConfig(isTransfer), isTransfer);
        transfer = isTransfer ? new UpgradeTransfer(upgrade) : null;
        inv = Bukkit.createInventory(this, layout.size, layout.title);
        layout.decorate(inv);
        refresh();
    }

    static void open(Player player, boolean transfer) {
        try {
            player.openInventory(new UpgradeMenu(transfer).inv);
        } catch (IllegalArgumentException ex) {
            String file = transfer ? "transfer-menu.yml" : "upgrade-menu.yml";
            Main.getInstance().getLogger().warning(file + ": " + ex.getMessage());
            player.sendMessage("§cMyItem: " + file + " — " + ex.getMessage());
        }
    }

    public static void closeAll() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (player.getOpenInventory().getTopInventory().getHolder() instanceof UpgradeMenu) player.closeInventory();
        }
    }

    @Override public Inventory getInventory() { return inv; }
    private ItemStack get(String name) { return inv.getItem(layout.slot(name)); }
    private void set(String name, ItemStack stack) { inv.setItem(layout.slot(name), stack); }
    private static boolean empty(ItemStack item) { return item == null || item.getType().isAir() || item.getAmount() <= 0; }
    private static String number(double n) { return String.format(Locale.US, "%,.2f", n).replaceFirst("[.]00$", ""); }

    private void refresh() {
        if (closed) return;
        Map<String, String> values = new HashMap<>();
        String state;
        if (transfer != null) {
            ItemStack a = get("first"), b = get("second");
            values.put("first", String.valueOf(upgrade.getItemLevel(a)));
            values.put("second", String.valueOf(upgrade.getItemLevel(b)));
            values.put("min", String.valueOf(transfer.minLevel));
            values.put("chance", number(transfer.successRate));
            values.put("cost", number(transfer.cost));
            state = empty(a) || empty(b) ? "missing" : "ready";
        } else {
            ItemStack item = get("item"), gem = get("gem");
            int current = upgrade.getItemLevel(item);
            values.put("level", String.valueOf(current));
            values.put("next", String.valueOf(current + 1));
            values.put("chance", number(upgrade.calculateFinalChance(item, gem)));
            values.put("cost", number(upgrade.costFor(item, current + 1)));
            values.put("protection", upgrade.isProtectionScroll(get("protection"))
                    ? layout.button.getString("protected", "") : "");
            if (!empty(get("result"))) state = "occupied";
            else if (!empty(item) && upgrade.atMax(item)) state = "max";
            else state = empty(item) || empty(gem) ? "missing" : "ready";
        }
        List<String> status = layout.button.isList(state) ? layout.button.getStringList(state)
                : List.of(layout.button.getString(state, ""));
        if (transfer == null && state.equals("ready") && layout.button.getBoolean("show-preview", true)) {
            status = new ArrayList<>(status);
            status.addAll(upgrade.preview(get("item"), upgrade.isProtectionScroll(get("protection"))));
        }
        set("button", MenuLayout.icon(layout.button, values, status));
    }

    private boolean accepts(String name, ItemStack stack) {
        if (empty(stack)) return true;
        return switch (name) {
            case "gem" -> upgrade.isValidGem(stack);
            case "protection" -> upgrade.isProtectionScroll(stack);
            default -> stack.getAmount() == 1 && !upgrade.hasGemTag(stack) && !upgrade.isProtectionScroll(stack);
        };
    }

    private void confirm(Player player) {
        var lang = Main.getInstance().getLangManager();
        for (String name : layout.inputs) {
            if (!accepts(name, get(name))) {
                player.sendMessage(lang.getMessage("upgrade.missing-materials"));
                return;
            }
        }
        Upgrade.Result outcome;
        if (transfer != null) {
            outcome = transfer.execute(player, get("first"), get("second"));
        } else {
            ItemStack item = get("item"), gem = get("gem"), protect = get("protection");
            if (!empty(get("result"))) {
                player.sendMessage(lang.getMessage("upgrade.take-result-first"));
                return;
            }
            if (empty(item) || empty(gem)) {
                player.sendMessage(lang.getMessage("upgrade.missing-materials"));
                return;
            }
            outcome = upgrade.processUpgrade(player, item, gem, protect);
            if (outcome == Upgrade.Result.REJECTED) return;
            ItemStack result = item.clone();
            set("item", null);
            set("result", result);
            if (empty(gem)) set("gem", null);
            if (empty(protect)) set("protection", null);
        }
        if (outcome == Upgrade.Result.REJECTED) return;
        refresh();
        Sound sound = layout.sound(outcome == Upgrade.Result.SUCCESS);
        if (sound != null) player.playSound(player.getLocation(), sound, 1f, 1f);
    }

    private void click(InventoryClickEvent event, Player player) {
        int raw = event.getRawSlot();
        if (closed || event.getClick() == ClickType.DOUBLE_CLICK || event.getAction() == InventoryAction.COLLECT_TO_CURSOR) {
            event.setCancelled(true);
            return;
        }
        if (raw < 0) return;
        if (raw >= inv.getSize()) {
            if (!event.isShiftClick()) return;
            event.setCancelled(true);
            ItemStack source = event.getCurrentItem();
            if (empty(source)) return;
            for (String name : layout.inputs) {
                if (empty(get(name)) && accepts(name, source)) {
                    set(name, source.clone());
                    event.setCurrentItem(null);
                    refresh();
                    return;
                }
            }
            return;
        }
        if (raw == layout.slot("button")) {
            event.setCancelled(true);
            if (event.getClick() == ClickType.LEFT || event.getClick() == ClickType.RIGHT) confirm(player);
            return;
        }
        String input = layout.input(raw);
        boolean result = transfer == null && raw == layout.slot("result");
        if (input == null && !result) {
            event.setCancelled(true);
            return;
        }
        switch (event.getAction()) {
            case PICKUP_ALL, PICKUP_HALF, PICKUP_ONE, PICKUP_SOME, MOVE_TO_OTHER_INVENTORY -> { }
            case PLACE_ALL, PLACE_ONE, PLACE_SOME, SWAP_WITH_CURSOR -> {
                if (result || !accepts(input, event.getCursor())) {
                    event.setCancelled(true);
                    if (!result) {
                        String error = switch (input) {
                            case "gem" -> "upgrade.not-a-gem";
                            case "protection" -> "upgrade.not-a-scroll";
                            default -> "upgrade.only-one-item";
                        };
                        player.sendMessage(Main.getInstance().getLangManager().getMessage(error));
                    }
                    return;
                }
            }
            default -> { event.setCancelled(true); return; }
        }
        Bukkit.getScheduler().runTask(Main.getInstance(), this::refresh);
    }

    private void close(Player player) {
        if (closed) return;
        closed = true;
        for (String key : layout.inputs) giveBack(player, key);
        if (transfer == null) giveBack(player, "result");
    }

    private void giveBack(Player player, String name) {
        ItemStack stack = get(name);
        if (empty(stack)) return;
        ItemStack copy = stack.clone();
        set(name, null);
        player.getInventory().addItem(copy).values().forEach(left ->
                player.getWorld().dropItemNaturally(player.getLocation(), left));
    }

    public static final class Events implements Listener {
        @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
        public void onClick(InventoryClickEvent event) {
            if (event.getInventory().getHolder() instanceof UpgradeMenu menu && event.getWhoClicked() instanceof Player player)
                menu.click(event, player);
        }

        @EventHandler(priority = EventPriority.LOWEST)
        public void onDrag(InventoryDragEvent event) {
            if (event.getInventory().getHolder() instanceof UpgradeMenu menu
                    && event.getRawSlots().stream().anyMatch(i -> i < menu.layout.size)) event.setCancelled(true);
        }

        @EventHandler
        public void onClose(InventoryCloseEvent event) {
            if (event.getInventory().getHolder() instanceof UpgradeMenu menu && event.getPlayer() instanceof Player player)
                menu.close(player);
        }
    }
}
