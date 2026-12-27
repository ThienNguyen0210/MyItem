package org.ThienNguyen.feature.stats;

import org.ThienNguyen.Main;
import org.ThienNguyen.feature.lore.StatsLore;
import org.ThienNguyen.feature.roll.RollRules;
import org.ThienNguyen.feature.roll.RollLore;
import org.ThienNguyen.feature.stats.attribute.*;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

public class StatEditor {
    public static final java.util.Set<String> TYPES;
    static {
        var types = new java.util.LinkedHashSet<>(java.util.List.of(
            "damage", "health", "armor", "pve_damage",
            "pvp_damage", "pve_defense", "pvp_defense", "critical_chance",
            "critical_damage", "lifesteal", "dodge_rate", "block_rate",
            "penetration", "level_require", "true_damage", "thorns",
            "max_mana", "mana_regen", "exp_bonus", "attack_speed",
            "death_damage", "movement_speed", "armor_pen", "health_regen",
            "all_damage", "all_defense", "bow_damage", "knockback_resistance",
            "accuracy", "crit_damage_reduction", "durability", "magic_damage",
            "magic_defense", "effect_resistance", "cooldown_reduction", "deep_wound",
            "damage_reduction", "class_require"));
        types.addAll(org.ThienNguyen.feature.element.engine.ElementStats.KEYS);
        TYPES = java.util.Collections.unmodifiableSet(types);
    }

    /**
     * Cập nhật lại toàn bộ Lore dựa trên PDC hiện có của item.
     */
    public void updateItemLore(ItemStack item) {
        StatsLore.updateLore(item);
    }
    /**
     * HÀM GỐC (2 tham số): Để tránh lỗi COMPILATION ERROR trong MyItemRouter hoặc các class cũ.
     */
    public void handleCommand(Player player, String[] args) {
        handleCommand(player, args, "any");
    }
    /**
     * HÀM MỚI (3 tham số): Hỗ trợ xử lý slot từ lệnh /mi stats <type> <value> [slot]
     */
    public void handleCommand(Player player, String[] args, String slot) {
        if (args.length < 3) {
            player.sendMessage("§cSử dụng: /mi stats <loại> <giá trị> [slot]");
            return;
        }
        String type = args[1].toLowerCase();
        if (!TYPES.contains(type)) {
            player.sendMessage("§cUnknown stat: " + type);
            return;
        }
        String rawValue = args[2];
        ItemStack item = player.getInventory().getItemInMainHand();
        if (item == null || item.getType().isAir()) {
            player.sendMessage("§cBạn phải cầm vật phẩm trên tay!");
            return;
        }
        if (RollRules.mask(rawValue)) {
            try {
                var row=RollRules.parse(type,rawValue);
                var meta=item.getItemMeta();
                if (meta==null || RollLore.identified(meta)) throw new IllegalArgumentException("Không thể ẩn lại món đã giám định.");
                var data=meta.getPersistentDataContainer();
                if (data.has(ItemStatHelper.key(RollRules.dataKey(type))) || data.has(ItemStatHelper.key("rolled_"+type)))
                    throw new IllegalArgumentException("Chỉ số đã có giá trị. Hãy chọn một chỉ số khác.");
                if (RollLore.mask(data,type)==null) Main.getInstance().rollRules().checkCount(RollLore.pending(data).size()+1);
                RollLore.put(data,row);
                if (args.length>3 || !slot.equalsIgnoreCase("any")) data.set(ItemStatHelper.key("slot_"+type),PersistentDataType.STRING,slot.toLowerCase(java.util.Locale.ROOT));
                item.setItemMeta(meta);
            } catch (IllegalArgumentException invalid) {
                player.sendMessage("§c"+invalid.getMessage()); return;
            }
        } else if (type.equals("class_require")) {
            ClassRequire.set(item, rawValue);
        } else {
            try {
                if (rawValue.matches("[0-9.]+-.*")) {
                    if (!StatRange.SUPPORTED.contains(type) || rawValue.endsWith("%")) {
                        player.sendMessage("§cKhoảng min-max chỉ dùng cho chỉ số chiến đấu, không kèm dấu %.");
                        return;
                    }
                    var range = StatRange.parse(rawValue);
                    item.editMeta(meta -> {
                        var data = meta.getPersistentDataContainer();
                        RollLore.remove(data,type);
                    StatRange.set(data, type, range);
                        data.set(ItemStatHelper.key("slot_" + type), PersistentDataType.STRING, slot.toLowerCase(java.util.Locale.ROOT));
                    });
                } else {
                    boolean isPercent = rawValue.endsWith("%");
                    double value = Double.parseDouble(isPercent ? rawValue.substring(0, rawValue.length() - 1) : rawValue);
                    if (!Double.isFinite(value)) throw new NumberFormatException();
                    updatePDCNumeric(item, type, value, slot, isPercent);
                }
            } catch (IllegalArgumentException e) {
                player.sendMessage("§cDùng số, %, hoặc min-max (VD: 50-55). Khoảng: 0 ≤ min ≤ max ≤ 1 tỷ, tối đa 4 số lẻ.");
                return;
            }
        }
        updateItemLore(item);
        player.sendMessage("§8[§bMyItem§8] §e⚠ §7Updated §f" + type + " §7to §e" + rawValue + " §7(Slot: §b" + slot + "§7)");
    }
    /**
     * Hàm vẽ Lore cũ: Giữ lại để đảm bảo tương thích ngược, không gây lỗi logic cũ.
     */
    public void updateItemLore(ItemStack item, String type, String value) {
        updateItemLore(item);
    }
    /**
     * Overload hàm updatePDCNumeric cũ để không làm lỗi các class khác khi gọi.
     */
    public void updatePDCNumeric(ItemStack item, String type, double value, String slot) {
        updatePDCNumeric(item, type, value, slot, false);
    }
    /**
     * Cập nhật chỉ số vào PDC, lưu tách biệt hoàn toàn giữa chỉ số cố định và phần trăm.
     */
    public void updatePDCNumeric(ItemStack item, String type, double value, String slot, boolean isPercent) {
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return;
        var pdc = meta.getPersistentDataContainer();
        if (isPercent) {
            NamespacedKey pctValueKey = new NamespacedKey(Main.getInstance(), "pct_" + type);
            pdc.set(pctValueKey, PersistentDataType.DOUBLE, value);
            NamespacedKey pctSlotKey = new NamespacedKey(Main.getInstance(), "slot_pct_" + type);
            pdc.set(pctSlotKey, PersistentDataType.STRING, slot.toLowerCase());
            item.setItemMeta(meta);
        } else {
            item.setItemMeta(meta);
            switch (type) {
                case "damage" -> Damage.setDamage(item, value);
                case "health" -> Health.setHealth(item, value);
                case "armor" -> Armor.setArmor(item, value);
                case "pve_damage" -> PveDamage.set(item, value);
                case "pvp_damage" -> PvpDamage.set(item, value);
                case "pve_defense" -> PveDefense.set(item, value);
                case "pvp_defense" -> PvpDefense.set(item, value);
                case "critical_chance" -> CriticalChance.set(item, value);
                case "critical_damage" -> CriticalDamage.set(item, value);
                case "lifesteal" -> Lifesteal.set(item, value);
                case "dodge_rate" -> DodgeRate.set(item, value);
                case "block_rate" -> BlockRate.set(item, value);
                case "penetration" -> Penetration.set(item, value);
                case "level_require" -> LevelRequire.set(item, (int) value);
                case "true_damage" -> TrueDamage.set(item, value);
                case "thorns" -> Thorns.set(item, value);
                case "max_mana" -> MaxMana.set(item, value);
                case "mana_regen" -> ManaRegen.set(item, value);
                case "exp_bonus" -> ExpBonus.set(item, value);
                case "attack_speed" -> AttackSpeed.set(item, value);
                case "death_damage" -> DeathDamage.set(item, value);
                case "movement_speed" -> MovementSpeed.set(item, value);
                case "armor_pen" -> ArmorPen.set(item, value);
                case "health_regen" -> HealthRegen.set(item, value);
                case "all_damage" -> AllDamage.set(item, value);
                case "all_defense" -> AllDefense.set(item, value);
                case "bow_damage" -> BowDamage.set(item, value);
                case "knockback_resistance" -> KnockbackResistance.set(item, value);
                case "accuracy" -> Accuracy.set(item, value);
                case "crit_damage_reduction" -> CritDamageReduction.set(item, value);
                case "durability" -> {
                    meta = item.getItemMeta();
                    if (meta instanceof org.bukkit.inventory.meta.Damageable damageable) {
                        var dPdc = damageable.getPersistentDataContainer();
                        dPdc.set(new NamespacedKey(Main.getInstance(), "UNBREAKING"), PersistentDataType.DOUBLE, value);
                        dPdc.set(new NamespacedKey(Main.getInstance(), "max_UNBREAKING"), PersistentDataType.DOUBLE, value);
                        damageable.setDamage(0);
                        item.setItemMeta(damageable);
                    }
                }
                case "magic_damage" -> MagicDamage.set(item, value);
                case "magic_defense" -> MagicDefense.set(item, value);
                case "effect_resistance" -> EffectResistance.set(item, value);
                case "cooldown_reduction" -> CooldownReduction.set(item, value);
                case "deep_wound" -> DeepWound.set(item, value);
                case "damage_reduction" -> DamageReduction.set(item, value);
                default -> {
                    if (org.ThienNguyen.feature.element.engine.ElementStats.KEYS.contains(type)) {
                        meta.getPersistentDataContainer().set(ItemStatHelper.key(type), PersistentDataType.DOUBLE, value);
                        item.setItemMeta(meta);
                    }
                }
            }
            meta = item.getItemMeta();
            if (meta != null) {
                RollLore.remove(meta.getPersistentDataContainer(),type);
                StatRange.set(meta.getPersistentDataContainer(), type, null);
                NamespacedKey slotKey = new NamespacedKey(Main.getInstance(), "slot_" + type);
                meta.getPersistentDataContainer().set(slotKey, PersistentDataType.STRING, slot.toLowerCase());
                item.setItemMeta(meta);
            }
        }
    }
    /**
     * Overload hàm updatePDCNumeric cũ để không lỗi các chỗ gọi khác.
     */
    public void updatePDCNumeric(ItemStack item, String type, double value) {
        updatePDCNumeric(item, type, value, "any", false);
    }
}
