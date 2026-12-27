package org.ThienNguyen.feature.jewelry;

import org.ThienNguyen.core.compat.PaperNames;
import java.sql.SQLException;
import java.util.*;
import java.util.Base64;
import java.util.concurrent.ConcurrentHashMap;
import org.ThienNguyen.Main;
import org.ThienNguyen.feature.ability.AbilityData;
import org.ThienNguyen.feature.combat.CombatCacheListener;
import org.ThienNguyen.feature.combat.PlayerCombatCache;
import org.ThienNguyen.feature.element.ElementCore;
import org.ThienNguyen.feature.gem.GemLogic;
import org.ThienNguyen.feature.stats.attribute.*;
import org.ThienNguyen.integration.MMOCORE;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

public class JewelryManager implements InventoryHolder, org.bukkit.event.Listener {
    private static final Map<UUID, Map<Integer, ItemStack>> jewelryCache = new ConcurrentHashMap<>(); // Cache item per player (slot -> item)
    private static final NamespacedKey JEWELRY_TYPE_KEY = new NamespacedKey(Main.getInstance(), "jewelry_type");
    private final Main plugin = Main.getInstance();
    private final JewelryRepository repository = new JewelryRepository(plugin);
    private final Player player;
    private boolean loadFailed;
    public boolean ready() { return player != null && !loadFailed && isJewelryEnabled(); }
    public static void closeAll() {
        for (Player online : Bukkit.getOnlinePlayers())
            if (online.getOpenInventory().getTopInventory().getHolder() instanceof JewelryManager) online.closeInventory();
    }
    private final Inventory gui;
    private final List<JewelrySlot> jewelrySlots = new ArrayList<>();
    private final Map<Integer, ItemStack> currentJewelry = new HashMap<>();
    private final Map<String, Integer> displaySlots = new HashMap<>(); // e.g., "head" -> slot index
    public JewelryManager(Player player) {
        this.player = player;
        loadConfigSlots();
        loadDisplaySlots();
        if (player == null) {
            this.gui = null;
            return; // Thoát sớm để không gây lỗi NullPointerException
        }
        if (!isJewelryEnabled()) {
            player.sendMessage("§8[§bMyItem§8] §cThe jewelry feature is currently disabled!");
            this.gui = Bukkit.createInventory(null, 9, "§cOff");
            return;
        }
        this.gui = Bukkit.createInventory(this, getGuiSize(), getGuiTitle());
        var taken = new java.util.HashSet<>(displaySlots.values());
        if (taken.size()!=displaySlots.size() || taken.stream().anyMatch(i -> i < 0 || i >= gui.getSize())
                || jewelrySlots.stream().anyMatch(js -> js.slot >= gui.getSize() || !taken.add(js.slot))) {
            loadFailed = true;
            player.sendMessage("§cÔ trang sức trùng hoặc vượt kích thước. Báo quản trị viên.");
            return;
        }
        loadFromDatabase();
        if (!loadFailed) setupGui();
        else player.sendMessage("§cKhông đọc được kho trang sức. Thao tác đã bị khóa để bảo vệ đồ.");
    }
    private boolean isJewelryEnabled() {
        return plugin.getJewelryConfig().getBoolean("jewelry.enabled", true);
    }
    private void loadConfigSlots() {
        jewelrySlots.clear();
        ConfigurationSection jewelrySec = plugin.getJewelryConfig().getConfigurationSection("jewelry");
        if (jewelrySec == null) {
            plugin.getLogger().warning("[Jewelry] Không tìm thấy phần 'jewelry' trong config/items/jewelry.yml!");
            return;
        }
        ConfigurationSection slotsSec = jewelrySec.getConfigurationSection("slots");
        if (slotsSec == null) return;
        for (String key : slotsSec.getKeys(false)) {
            if (slotsSec.isList(key)) {
                List<?> list = slotsSec.getList(key);
                if (list == null) continue;
                for (Object obj : list) {
                    if (!(obj instanceof Map<?, ?> slotMap)) continue;
                    Object nameObj = slotMap.get("name");
                    Object slotObj = slotMap.get("slot");
                    String name = (nameObj instanceof String) ? (String) nameObj : key;
                    int slot = (slotObj instanceof Number) ? ((Number) slotObj).intValue() : -1;
                    if (slot < 0 || slot >= 54) continue;
                    jewelrySlots.add(new JewelrySlot(key, name.replace("&", "§"), slot));
                }
            }
            else if (slotsSec.isConfigurationSection(key)) {
                ConfigurationSection singleSlot = slotsSec.getConfigurationSection(key);
                if (singleSlot == null) continue;
                String name = singleSlot.getString("name", key);
                int slot = singleSlot.getInt("slot", -1);
                if (slot < 0 || slot >= 54) continue;
                jewelrySlots.add(new JewelrySlot(key, name.replace("&", "§"), slot));
            }
        }
        jewelrySlots.sort(Comparator.comparingInt(s -> s.slot));
    }
    private void loadDisplaySlots() {
        displaySlots.clear();
        ConfigurationSection jewelrySec = plugin.getJewelryConfig().getConfigurationSection("jewelry");
        if (jewelrySec == null) return;
        ConfigurationSection displaySec = jewelrySec.getConfigurationSection("gui.display-slots");
        if (displaySec == null) return;
        for (String key : displaySec.getKeys(false)) {
            int slot = displaySec.getInt(key, -1);
            if (slot >= 0 && slot < getGuiSize()) {
                displaySlots.put(key, slot);
            }
        }
    }
    private int getGuiSize() {
        int size = plugin.getJewelryConfig().getInt("jewelry.gui.size", 27);
        return Math.max(9, Math.min(54, (size / 9) * 9));
    }
    private String getGuiTitle() {
        String title = plugin.getJewelryConfig().getString("jewelry.gui.title", "&6&l Trang Sức");
        return title.replace("&", "§");
    }
    private Material getFillerMaterial() {
        String matStr = plugin.getJewelryConfig().getString("jewelry.gui.filler-material", "BLACK_STAINED_GLASS_PANE");
        try {
            return PaperNames.requireMaterial(matStr.toUpperCase());
        } catch (IllegalArgumentException e) {
            return Material.BLACK_STAINED_GLASS_PANE; // fallback
        }
    }
    private ItemStack createFillerItem() {
        ConfigurationSection guiSec = plugin.getJewelryConfig().getConfigurationSection("jewelry.gui");
        String matStr = (guiSec != null) ? guiSec.getString("filler-material", "BLACK_STAINED_GLASS_PANE") : "BLACK_STAINED_GLASS_PANE";
        Material mat;
        try {
            mat = PaperNames.requireMaterial(matStr.toUpperCase());
        } catch (IllegalArgumentException e) {
            mat = Material.BLACK_STAINED_GLASS_PANE;
        }
        ItemStack filler = new ItemStack(mat);
        ItemMeta meta = filler.getItemMeta();
        if (meta != null && guiSec != null) {
            String name = guiSec.getString("filler-name", " ");
            meta.setDisplayName(name.replace("&", "§"));
            List<String> lore = guiSec.getStringList("filler-lore");
            if (!lore.isEmpty()) {
                meta.setLore(lore.stream().map(line -> line.replace("&", "§")).toList());
            }
            int modelId = guiSec.getInt("filler-model-id", 0);
            if (modelId != 0) {
                meta.setCustomModelData(modelId);
            }
            filler.setItemMeta(meta);
        }
        return filler;
    }
    private void setupGui() {
        ItemStack filler = createFillerItem();
        for (int i = 0; i < gui.getSize(); i++) {
            gui.setItem(i, filler);
        }
        for (JewelrySlot js : jewelrySlots) {
            ItemStack itemInSlot = currentJewelry.get(js.slot);
            if (itemInSlot == null || itemInSlot.getType().isAir()) {
                gui.setItem(js.slot, createPlaceholderItem(js));
            } else {
                gui.setItem(js.slot, itemInSlot);
            }
        }
        updatePlayerEquipmentDisplay();
    }
    private ItemStack createPlaceholderItem(JewelrySlot js) {
        ConfigurationSection placeholderSec = plugin.getJewelryConfig().getConfigurationSection("jewelry.placeholder");
        if (placeholderSec == null) {
            return new ItemStack(Material.BARRIER); // fallback nếu không config
        }
        Material mat = PaperNames.requireMaterial(placeholderSec.getString("material", "BARRIER").toUpperCase());
        ItemStack placeholder = new ItemStack(mat);
        ItemMeta meta = placeholder.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(placeholderSec.getString("name", "&7Slot Trống").replace("&", "§").replace("%slot_name%", js.name));
            meta.setLore(placeholderSec.getStringList("lore").stream().map(line -> line.replace("&", "§").replace("%slot_name%", js.name)).toList());
            meta.setCustomModelData(placeholderSec.getInt("model-id", 0));
            placeholder.setItemMeta(meta);
        }
        return placeholder;
    }
    private void updatePlayerEquipmentDisplay() {
        ItemStack[] armor = player.getInventory().getArmorContents();
        ItemStack mainHand = player.getInventory().getItemInMainHand();
        ItemStack offHand = player.getInventory().getItemInOffHand();
        updateSingleDisplaySlot("head", armor[3]);
        updateSingleDisplaySlot("chest", armor[2]);
        updateSingleDisplaySlot("legs", armor[1]);
        updateSingleDisplaySlot("feet", armor[0]);
        updateSingleDisplaySlot("mainhand", mainHand);
        updateSingleDisplaySlot("offhand", offHand);
    }
    @Override
    public Inventory getInventory() {
        return gui;
    }
    // Handle the entire top inventory ourselves. A copy of a display item must never reach a cursor.
    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void routeClick(InventoryClickEvent e) {
        if (e.getView().getTopInventory().getHolder() instanceof JewelryManager view) view.onClick(e);
    }
    public void onClick(InventoryClickEvent e) {
        e.setCancelled(true);
        if (loadFailed || e.getWhoClicked() != player || !player.hasPermission("myitem.rpginv")) return;
        int raw = e.getRawSlot();
        if (raw < 0) return;
        boolean shift = e.isShiftClick();
        switch (e.getClick()) {
            case LEFT, RIGHT, SHIFT_LEFT, SHIFT_RIGHT -> { }
            default -> { return; }
        }
        var cursor = e.getCursor();
        boolean empty = cursor == null || cursor.getType().isAir();
        if (shift && !empty) return;
        if (raw >= gui.getSize()) {
            if (reserved(player, e.getSlot())) return;
            if (!shift) {
                e.setCancelled(false);
                Bukkit.getScheduler().runTask(plugin, () -> {
                    if (player.isOnline() && player.getOpenInventory().getTopInventory().getHolder() == this) updatePlayerEquipmentDisplay();
                });
                return;
            }
            var source = e.getCurrentItem();
            if (source == null || source.getType().isAir() || !source.hasItemMeta()) return;
            String type = source.getItemMeta().getPersistentDataContainer().get(JEWELRY_TYPE_KEY,PersistentDataType.STRING);
            for (var js : jewelrySlots) {
                if (type == null || !js.key.equalsIgnoreCase(type) || currentJewelry.containsKey(js.slot)) continue;
                if (!isValidJewelry(source,js)) return;
                ItemStack one = source.clone();
                one.setAmount(1);
                if (!commitSlot(js,one)) return;
                var left = source.clone();
                left.setAmount(source.getAmount()-1);
                e.setCurrentItem(left.getAmount() > 0 ? left : null);
                updatePlayerEquipmentDisplay();
                return;
            }
            player.sendMessage("§eKhông có ô trống phù hợp với món này.");
            return;
        }
        JewelrySlot slot = jewelrySlots.stream().filter(js -> js.slot == raw).findFirst().orElse(null);
        if (slot == null) return;
        var old = currentJewelry.get(raw);
        if (shift) {
            if (old == null) return;
            int index = player.getInventory().firstEmpty();
            if (index < 0 || reserved(player,index)) { player.sendMessage("§eCần một ô trống trong túi."); return; }
            if (commitSlot(slot,null)) player.getInventory().setItem(index,old.clone());
        } else {
            if (empty && old == null) return;
            if (!empty && (cursor.getAmount()!=1 || !isValidJewelry(cursor,slot))) {
                if (cursor.getAmount()!=1) player.sendMessage("§eĐặt một món hoặc Shift-click để đeo một món.");
                return;
            }
            if (commitSlot(slot,empty ? null : cursor.clone())) e.getView().setCursor(old == null ? null : old.clone());
        }
        updatePlayerEquipmentDisplay();
    }
    private boolean commitSlot(JewelrySlot js, ItemStack replacement) {
        var next = new HashMap<>(currentJewelry);
        if (replacement == null) next.remove(js.slot); else next.put(js.slot,replacement);
        var icon = replacement == null ? createPlaceholderItem(js) : replacement.clone();
        try {
            repository.save(player.getUniqueId(), replacement == null ? java.util.Map.of() : java.util.Map.of(js.slot,replacement),
                    java.util.Set.of(js.slot));
        } catch (SQLException | RuntimeException failure) {
            plugin.getLogger().severe("Jewelry save " + player.getUniqueId() + ": " + failure.getMessage());
            player.sendMessage("§cKhông lưu được trang sức. Vật phẩm được giữ nguyên.");
            return false;
        }
        currentJewelry.clear();
        currentJewelry.putAll(next);
        gui.setItem(js.slot,icon);
        updateJewelryCache(player.getUniqueId(),next);
        CombatCacheListener.scheduleRefresh(player);
        return true;
    }
    private static boolean reserved(Player player,int index) {
        var cfg = Main.getInstance().getJewelryConfig();
        return cfg.getBoolean("jewelry.enabled",true) && cfg.getBoolean("jewelry.enable-player-inventory",false) && cfg.contains("jewelry.player-slots."+index);
    }
    private boolean isValidJewelry(ItemStack item, JewelrySlot slot) {
        if (!MMOCORE.canUse(player, item) || !item.hasItemMeta() || !org.ThienNguyen.feature.stats.ItemStatHelper.isOwner(player,item.getItemMeta().getPersistentDataContainer())) {
            player.sendMessage("§8[§bMyItem§8] §cKhông đủ điều kiện hoặc không phải chủ trang sức.");
            return false;
        }
        String itemType = (item.getItemMeta() != null) ?
                item.getItemMeta().getPersistentDataContainer().get(JEWELRY_TYPE_KEY, PersistentDataType.STRING) : null;
        if (itemType == null || !itemType.equalsIgnoreCase(slot.key)) {
            player.sendMessage("§8[§bMyItem§8] §cVật phẩm không phù hợp với ô " + slot.name + ".");
            return false;
        }
        return true;
    }
    /**
     * Cập nhật 1 slot hiển thị, nếu trống thì fill Placeholder
     */
    private void updateSingleDisplaySlot(String type, ItemStack item) {
        if (!displaySlots.containsKey(type)) return;
        int slotIdx = displaySlots.get(type);
        if (item == null || item.getType().isAir()) {
            gui.setItem(slotIdx, createEquipmentPlaceholder(type));
        } else {
            gui.setItem(slotIdx, item.clone());
        }
    }
    /**
     * Tạo icon gợi ý cho các ô trang bị khi trống
     */
    private ItemStack createEquipmentPlaceholder(String type) {
        ConfigurationSection sec = plugin.getJewelryConfig().getConfigurationSection("jewelry.gui.display-placeholders." + type);
        Material mat = (sec != null) ? PaperNames.requireMaterial(sec.getString("material", "BARRIER").toUpperCase()) : Material.BARRIER;
        ItemStack placeholder = new ItemStack(mat);
        ItemMeta meta = placeholder.getItemMeta();
        if (meta != null) {
            String name = (sec != null) ? sec.getString("name", "§7Ô trang bị trống") : "§7Trống";
            meta.setDisplayName(name.replace("&", "§"));
            meta.setCustomModelData((sec != null) ? sec.getInt("model-id", 0) : 0);
            placeholder.setItemMeta(meta);
        }
        return placeholder;
    }
    /**
     * Xử lý trường hợp người chơi kéo thả item (Drag) vào nhiều slot cùng lúc
     */
    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onDrag(org.bukkit.event.inventory.InventoryDragEvent e) {
        if (e.getView().getTopInventory().getHolder() instanceof JewelryManager) { e.setCancelled(true); return; }
        if (!(e.getWhoClicked() instanceof Player p)) return;
        for (int raw : e.getRawSlots()) {
            if (raw >= e.getView().getTopInventory().getSize() && reserved(p,e.getView().convertSlot(raw))) {
                e.setCancelled(true);
                return;
            }
        }
    }
    // Every accepted edit is committed synchronously. Never persist decorative GUI contents on close.
    public void onClose(InventoryCloseEvent e) { if (plugin.isEnabled()) CombatCacheListener.scheduleRefresh(player); }
    private void loadFromDatabase() {
        currentJewelry.clear();
        currentJewelry.putAll(loadCachedItems(player.getUniqueId()));
    }

    private Map<Integer, ItemStack> loadCachedItems(UUID uuid) {
        Map<Integer, ItemStack> cached = jewelryCache.get(uuid);
        if (cached != null) return cached;
        try {
            var items = repository.load(uuid, slot -> jewelrySlots.stream().anyMatch(js -> js.slot == slot));
            jewelryCache.put(uuid, items);
            return items;
        } catch (SQLException ex) {
            loadFailed = true;
            plugin.getLogger().severe("Could not load jewelry for " + uuid + ": " + ex.getMessage());
            return Map.of();
        }
    }

    public static Map<Integer, ItemStack> getCachedJewelry(UUID uuid) {
        return jewelryCache.getOrDefault(uuid, java.util.Collections.emptyMap());
    }
    public static void updateJewelryCache(UUID uuid, Map<Integer, ItemStack> items) {
        jewelryCache.put(uuid, new HashMap<>(items));
    }
    public static void invalidateJewelryCache(UUID uuid) {
        jewelryCache.remove(uuid);
    }
    public static void addJewelryStatsToCache(Player player) {
        UUID uuid = player.getUniqueId();
        Map<Integer, ItemStack> cachedItems = getCachedJewelry(uuid);
        if (cachedItems.isEmpty()) return;
        PlayerCombatCache.CombatStats stats = PlayerCombatCache.getStats(uuid);
        PlayerCombatCache.CombatStats jewelryOnly = new PlayerCombatCache.CombatStats();
        var slotConfig = Main.getInstance().getStatsSettingsConfig();
        var gemConfig = Main.getInstance().getGemConfig();
        var eConfig = Main.getInstance().getElementConfig();
        for (ItemStack item : cachedItems.values()) {
            if (item == null || item.getType().isAir()) continue;
            jewelryOnly.totalBonusDmg += Damage.getDamage(item);
            jewelryOnly.totalPveBonus += PveDamage.get(item);
            jewelryOnly.totalPvpBonus += PvpDamage.get(item);
            jewelryOnly.totalCritChance += CriticalChance.get(item);
            jewelryOnly.totalCritDamage += CriticalDamage.get(item);
            jewelryOnly.totalLifesteal += Lifesteal.get(item);
            jewelryOnly.totalTrueDamage += TrueDamage.get(item);
            jewelryOnly.totalPenetration += Penetration.get(item);
            jewelryOnly.totalArmorPen += ArmorPen.get(item);
            jewelryOnly.totalArmor += Armor.getArmor(item);
            jewelryOnly.totalPveDef += PveDefense.get(item);
            jewelryOnly.totalPvpDef += PvpDefense.get(item);
            jewelryOnly.totalDodge += DodgeRate.get(item);
            jewelryOnly.totalBlock += BlockRate.get(item);
            jewelryOnly.totalThorns += Thorns.get(item);
            Map<String, Integer> elements = ElementCore.getAllElements(item);
            for (Map.Entry<String, Integer> entry : elements.entrySet()) {
                String eid = entry.getKey().toUpperCase();
                int lv = entry.getValue();
                double base = eConfig.getDouble(eid + ".base-damage", 0.0);
                double per = eConfig.getDouble(eid + ".damage-per", 0.0);
                jewelryOnly.totalElementDamage += base + (lv * per);
            }
            List<String> gemIds = GemLogic.getGemsOnItem(item);
            for (String gemId : gemIds) {
                if (gemConfig.contains(gemId + ".apply.stats")) {
                    for (String line : gemConfig.getStringList(gemId + ".apply.stats")) {
                        String[] p = line.split(":");
                        if (p.length < 2) continue;
                        String type = p[0].trim().toLowerCase();
                        double val = Double.parseDouble(p[1].trim());
                        updateStat(jewelryOnly, type, val); // Reuse hàm updateStat từ CombatCacheListener
                    }
                }
            }
            for (String data : AbilityData.getAbilityList(item)) {
                processAbilityLineLegacy(data, jewelryOnly.bestAbilities); // Reuse hàm từ CombatCacheListener
            }
        }
        stats.totalBonusDmg += jewelryOnly.totalBonusDmg;
        stats.totalPveBonus += jewelryOnly.totalPveBonus;
        stats.totalPvpBonus += jewelryOnly.totalPvpBonus;
        stats.totalCritChance += jewelryOnly.totalCritChance;
        stats.totalCritDamage += jewelryOnly.totalCritDamage;
        stats.totalLifesteal += jewelryOnly.totalLifesteal;
        stats.totalTrueDamage += jewelryOnly.totalTrueDamage;
        stats.totalPenetration += jewelryOnly.totalPenetration;
        stats.totalArmorPen += jewelryOnly.totalArmorPen;
        stats.totalArmor += jewelryOnly.totalArmor;
        stats.totalPveDef += jewelryOnly.totalPveDef;
        stats.totalPvpDef += jewelryOnly.totalPvpDef;
        stats.totalDodge += jewelryOnly.totalDodge;
        stats.totalBlock += jewelryOnly.totalBlock;
        stats.totalThorns += jewelryOnly.totalThorns;
        stats.totalElementDamage += jewelryOnly.totalElementDamage;
        for (Map.Entry<String, double[]> entry : jewelryOnly.bestAbilities.entrySet()) {
            String name = entry.getKey();
            double[] val = entry.getValue();
            double[] current = stats.bestAbilities.get(name);
            if (current == null || val[0] > current[0]) {
                stats.bestAbilities.put(name, val);
            }
        }
        PlayerCombatCache.updateCache(uuid, stats);
    }
    private static void updateStat(PlayerCombatCache.CombatStats stats, String type, double val) {
        switch (type.toLowerCase()) {
            case "damage" -> stats.totalBonusDmg += val;
            case "pve_damage" -> stats.totalPveBonus += val;
            case "pvp_damage" -> stats.totalPvpBonus += val;
            case "critical_chance" -> stats.totalCritChance += val;
            case "critical_damage" -> stats.totalCritDamage += val;
            case "lifesteal" -> stats.totalLifesteal += val;
            case "true_damage" -> stats.totalTrueDamage += val;
            case "penetration" -> stats.totalPenetration += val;
            case "armor_pen" -> stats.totalArmorPen += val;
            case "armor" -> stats.totalArmor += val;
            case "pve_defense" -> stats.totalPveDef += val;
            case "pvp_defense" -> stats.totalPvpDef += val;
            case "dodge_rate" -> stats.totalDodge += val;
            case "block_rate" -> stats.totalBlock += val;
            case "thorns" -> stats.totalThorns += val;
        }
    }
    private static void processAbilityLineLegacy(String data, Map<String, double[]> best) {
        String[] parts = data.split(":");
        if (parts.length < 3) return;
        try {
            String name = parts[0].toUpperCase();
            int lv = Integer.parseInt(parts[1]);
            double ch = Double.parseDouble(parts[2]);
            double[] curr = best.get(name);
            if (curr == null || lv > (int) curr[0]) {
                best.put(name, new double[]{lv, ch});
            }
        } catch (Exception ignored) {}
    }
    private static class JewelrySlot {
        final String key;
        final String name;
        final int slot;
        JewelrySlot(String key, String name, int slot) {
            this.key = key;
            this.name = name;
            this.slot = slot;
        }
    }
    public static boolean setJewelryType(Player player, String id) {
        ItemStack item = player.getInventory().getItemInMainHand();
        if (item == null || item.getType().isAir()) {
            player.sendMessage("§cBạn cần cầm vật phẩm trên tay!");
            return false;
        }
        if (id == null) {
            item.editMeta(meta -> {
                meta.getPersistentDataContainer().remove(JEWELRY_TYPE_KEY);
            });
            player.sendMessage("§aĐã xóa loại trang sức khỏi vật phẩm này!");
            return true;
        }
        FileConfiguration config = Main.getInstance().getJewelryConfig();
        boolean isValid = false;
        ConfigurationSection playerSlotsSec = config.getConfigurationSection("jewelry.player-slots");
        if (playerSlotsSec != null) {
            for (String key : playerSlotsSec.getKeys(false)) {
                String typeInConfig = playerSlotsSec.getString(key + ".type");
                if (id.equalsIgnoreCase(typeInConfig)) {
                    isValid = true;
                    break;
                }
            }
        }
        if (!isValid) {
            ConfigurationSection oldSlotsSec = config.getConfigurationSection("jewelry.slots");
            if (oldSlotsSec != null && oldSlotsSec.contains(id)) {
                isValid = true;
            }
        }
        if (!isValid) {
            player.sendMessage("§cID loại trang sức không tồn tại: §e" + id);
            return false;
        }
        item.editMeta(meta -> {
            meta.getPersistentDataContainer().set(JEWELRY_TYPE_KEY, PersistentDataType.STRING, id.toLowerCase());
        });
        player.sendMessage("§aĐã gán loại §e" + id + " §achơ vật phẩm trên tay!");
        return true;
    }
    public static void loadDataToCache(Player player) {
        UUID uuid = player.getUniqueId();
        if (!jewelryCache.containsKey(uuid)) new JewelryManager(null).loadCachedItems(uuid);
    }

    public ItemStack createInventoryPlaceholder(int slotIndex) {
        FileConfiguration config = plugin.getJewelryConfig();
        ConfigurationSection pSlots = config.getConfigurationSection("jewelry.player-slots." + slotIndex);
        ItemStack item = new ItemStack(Material.PAPER);
        ItemMeta meta = item.getItemMeta();
        if (meta != null && pSlots != null) {
            meta.setDisplayName(pSlots.getString("name", "&7Slot Trang Sức").replace("&", "§"));
            meta.setCustomModelData(pSlots.getInt("model-data", 0));
            meta.getPersistentDataContainer().set(new NamespacedKey(plugin, "is_placeholder"), PersistentDataType.BOOLEAN, true);
            item.setItemMeta(meta);
        }
        return item;
    }
    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onPlayerInventoryInteract(InventoryClickEvent e) {
        if (e.getInventory().getHolder() instanceof JewelryManager) return;
        FileConfiguration config = plugin.getJewelryConfig();
        if (!config.getBoolean("jewelry.enabled",true) || !config.getBoolean("jewelry.enable-player-inventory", false)) return;
        if (e.getAction()==org.bukkit.event.inventory.InventoryAction.COLLECT_TO_CURSOR) { e.setCancelled(true); return; }
        if (e.getHotbarButton()>=0 && e.getWhoClicked() instanceof Player who && reserved(who,e.getHotbarButton())) {
            e.setCancelled(true);
            return;
        }
        Inventory clickedInv = e.getClickedInventory();
        if (clickedInv == null || clickedInv.getType() != InventoryType.PLAYER) return;
        int slot = e.getSlot();
        ConfigurationSection slotsSec = config.getConfigurationSection("jewelry.player-slots");
        if (slotsSec == null || !slotsSec.contains(String.valueOf(slot))) return;
        e.setCancelled(true); // Chặn cầm kéo bình thường
        if (e.getClick() != org.bukkit.event.inventory.ClickType.LEFT && e.getClick() != org.bukkit.event.inventory.ClickType.RIGHT) return;
        Player p = (Player) e.getWhoClicked();
        ItemStack cursor = e.getCursor();
        ItemStack current = e.getCurrentItem();
        String requiredType = slotsSec.getString(slot + ".type");
        String fullPath = "jewelry.player-slots." + slot + ".name";
        String rawName = plugin.getJewelryConfig().getString(fullPath);
        String slotDisplayName = (rawName != null && !rawName.isEmpty())
                ? rawName.replace("&", "§")
                : requiredType;
        String wrongTypeMsg = plugin.getJewelryConfig().getString(
                "jewelry.messages.wrong-type",
                "&cÔ này chỉ dành cho: &e%slot_name%"
        ).replace("&", "§").replace("%slot_name%", slotDisplayName);
        if (cursor != null && !cursor.getType().isAir()) {
            String itemType = (cursor.getItemMeta() != null) ?
                    cursor.getItemMeta().getPersistentDataContainer().get(JEWELRY_TYPE_KEY, PersistentDataType.STRING) : null;
            if (cursor.getAmount()==1 && itemType != null && itemType.equalsIgnoreCase(requiredType) && MMOCORE.canUse(p,cursor)
                    && org.ThienNguyen.feature.stats.ItemStatHelper.isOwner(p,cursor.getItemMeta().getPersistentDataContainer())) {
                ItemStack toCursor = (current != null && !isPlaceholder(current)) ? current.clone() : new ItemStack(Material.AIR);
                clickedInv.setItem(slot, cursor.clone());
                e.getView().setCursor(toCursor);
                CombatCacheListener.refreshCache(p);
            } else {
                p.sendMessage(wrongTypeMsg);
            }
            return;
        }
        if (current != null && !current.getType().isAir() && !isPlaceholder(current)) {
            e.getView().setCursor(current.clone());
            clickedInv.setItem(slot, createInventoryPlaceholder(slot));
            CombatCacheListener.refreshCache(p);
        }
    }
    private boolean isPlaceholder(ItemStack item) {
        if (item == null || !item.hasItemMeta()) return false;
        return item.getItemMeta().getPersistentDataContainer()
                .has(new NamespacedKey(plugin, "is_placeholder"), PersistentDataType.BOOLEAN);
    }
    @EventHandler
    public void onJoinFillSlots(PlayerJoinEvent e) {
        Player p = e.getPlayer();
        FileConfiguration config = plugin.getJewelryConfig();
        if (!config.getBoolean("jewelry.enable-player-inventory", false)) return;
        ConfigurationSection pSlots = config.getConfigurationSection("jewelry.player-slots");
        if (pSlots == null) return;
        for (String key : pSlots.getKeys(false)) {
            int slotIdx;
            try { slotIdx = Integer.parseInt(key); } catch (NumberFormatException invalid) { continue; }
            if (slotIdx<0 || slotIdx>=36) continue;
            ItemStack item = p.getInventory().getItem(slotIdx);
            if (item == null || item.getType() == Material.AIR) {
                p.getInventory().setItem(slotIdx, createInventoryPlaceholder(slotIdx));
            }
        }
    }
}
