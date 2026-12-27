package org.ThienNguyen.feature.stats;

import java.util.*;
import org.ThienNguyen.API.StatBoostAPI;
import org.ThienNguyen.Main;
import org.ThienNguyen.feature.combat.PlayerCombatCache;
import org.ThienNguyen.feature.combo.ComboListener;
import org.ThienNguyen.feature.gem.GemLogic;
import org.ThienNguyen.feature.jewelry.JewelryManager;
import org.ThienNguyen.feature.mana.ManaManager;
import org.ThienNguyen.feature.particle.ParticleManager;
import org.ThienNguyen.integration.MMOCORE;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.ThienNguyen.core.compat.PaperAttributes;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.metadata.FixedMetadataValue;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionEffect;

public class StatsListener implements Listener {
    private static StatsListener instance;
    public StatsListener() { instance = this; }
    public static StatsListener getInstance() { return instance; }
    private final UUID WINDY_HEALTH_UUID = UUID.fromString("73223631-6164-4231-6232-313436353335");
    private final UUID WINDY_ATTACK_SPEED_UUID = UUID.fromString("11111111-2222-3333-4444-555555555555");
    private final UUID WINDY_MOVEMENT_SPEED_UUID = UUID.fromString("66666666-7777-8888-9999-000000000000");
    private final NamespacedKey PARTICLE_KEY = new NamespacedKey(Main.getInstance(), "item_particle");
    private final String MODIFIER_KEY = "windy_custom_stats";
    private final org.bukkit.inventory.EquipmentSlot[] VALID_PLAYER_SLOTS = {
            org.bukkit.inventory.EquipmentSlot.HEAD,
            org.bukkit.inventory.EquipmentSlot.CHEST,
            org.bukkit.inventory.EquipmentSlot.LEGS,
            org.bukkit.inventory.EquipmentSlot.FEET,
            org.bukkit.inventory.EquipmentSlot.HAND,
            org.bukkit.inventory.EquipmentSlot.OFF_HAND
    };
    /**
     * Kiểm tra xem người chơi có phải là chủ sở hữu của vật phẩm hay không.
     * Nếu vật phẩm không có Tag Owner -> Trả về true (cho phép xài).
     */
    public void updateGemBuffsOnly(Player player) {
        FileConfiguration gemConfig = Main.getInstance().getGemConfig();
        for (org.bukkit.inventory.EquipmentSlot slot : VALID_PLAYER_SLOTS) {
            ItemStack item = player.getInventory().getItem(slot);
            if (item == null || item.getType().isAir() || !item.hasItemMeta()) continue;
            var data = item.getItemMeta().getPersistentDataContainer();
            var gems = GemLogic.gemsFrom(data);
            if (gems.isEmpty() || !ItemStatHelper.isOwner(player, data) || !MMOCORE.meetsRequirements(player, data)) continue;
            for (String gemId : gems) {
                for (var buff : ItemStatHelper.gem(gemConfig, gemId).buffs) {
                    int effective = Main.getInstance().elements().buffLevel(player, buff.amplifier() + 1);
                    if (effective > 0) player.addPotionEffect(new PotionEffect(buff.type(), 80, effective - 1, true, false, false));
                }
            }
        }
    }
    @EventHandler(priority = EventPriority.HIGHEST)
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        Bukkit.getScheduler().runTaskLater(Main.getInstance(), () -> {
            if (!player.isOnline()) return;
            Attribute maxHealth = PaperAttributes.MAX_HEALTH;
            AttributeInstance hpAttr = maxHealth != null ? player.getAttribute(maxHealth) : null;
            if (hpAttr != null) {
                player.setHealth(hpAttr.getValue());
            }
        }, 40L);
    }
    @EventHandler(priority = EventPriority.HIGHEST)
    public void onRespawn(PlayerRespawnEvent event) {
        Player player = event.getPlayer();
        Bukkit.getScheduler().runTaskLater(Main.getInstance(), () -> {
            if (!player.isOnline()) return;
            Attribute maxHealth = PaperAttributes.MAX_HEALTH;
            AttributeInstance hpAttr = maxHealth != null ? player.getAttribute(maxHealth) : null;
            if (hpAttr != null) {
                player.setHealth(hpAttr.getValue());
            }
        }, 2L);
    }
    public void updatePlayerStats(Player player) {
        if (player == null || !player.isOnline()) return;
        updatePlayerStats(player, ComboListener.getFullSetComboId(player));
    }
    /** comboId = full-set combo đã tính sẵn (null nếu không có); tránh tính lại getFullSetComboId. */
    public void updatePlayerStats(Player player, String comboId) {
        if (player == null || !player.isOnline()) return;
        double totalHealth = 0;
        double totalMaxMana = 0;
        double totalManaRegen = 0;
        double totalAttackSpeed = 0;
        double totalMovementSpeed = 0;
        double totalHealthRegen = 0;
        double totalArmor = 0;
        double pctHealth = 0.0;
        double pctMaxMana = 0.0;
        double pctManaRegen = 0.0;
        double pctAttackSpeed = 0.0;
        double pctMovementSpeed = 0.0;
        double pctHealthRegen = 0.0;
        double pctArmor = 0.0;
        String foundParticleId = null;
        FileConfiguration config = Main.getInstance().getStatsSettingsConfig();
        FileConfiguration gemConfig = Main.getInstance().getGemConfig();
        UUID uuid = player.getUniqueId();
        for (org.bukkit.inventory.EquipmentSlot slot : VALID_PLAYER_SLOTS) {
            try {
                ItemStack item = player.getInventory().getItem(slot);
                if (item == null || item.getType().isAir() || !item.hasItemMeta()) continue;
                var pdc = item.getItemMeta().getPersistentDataContainer();
                var tierMods = org.ThienNguyen.feature.lore.TiersLore.modifiers(pdc);
                if (!ItemStatHelper.isOwner(player, pdc) || !MMOCORE.meetsRequirements(player, pdc)) continue;
                if (foundParticleId == null) {
                    String pId = pdc.get(PARTICLE_KEY, PersistentDataType.STRING);
                    if (pId != null) foundParticleId = pId;
                }
                if (ItemStatHelper.allowed(pdc, config, "health", slot, false)) totalHealth += ItemStatHelper.effective(pdc, "health", tierMods);
                if (ItemStatHelper.allowed(pdc, config, "max_mana", slot, false)) totalMaxMana += ItemStatHelper.effective(pdc, "max_mana", tierMods);
                if (ItemStatHelper.allowed(pdc, config, "mana_regen", slot, false)) totalManaRegen += ItemStatHelper.effective(pdc, "mana_regen", tierMods);
                if (ItemStatHelper.allowed(pdc, config, "attack_speed", slot, false)) totalAttackSpeed += ItemStatHelper.effective(pdc, "attack_speed", tierMods);
                if (ItemStatHelper.allowed(pdc, config, "movement_speed", slot, false)) totalMovementSpeed += ItemStatHelper.effective(pdc, "movement_speed", tierMods);
                if (ItemStatHelper.allowed(pdc, config, "health_regen", slot, false)) totalHealthRegen += ItemStatHelper.effective(pdc, "health_regen", tierMods);
                if (ItemStatHelper.allowed(pdc, config, "armor", slot, false)) totalArmor += ItemStatHelper.effective(pdc, "armor", tierMods);
                if (ItemStatHelper.allowed(pdc, config, "health", slot, true)) pctHealth += ItemStatHelper.number(pdc, "pct_health");
                if (ItemStatHelper.allowed(pdc, config, "max_mana", slot, true)) pctMaxMana += ItemStatHelper.number(pdc, "pct_max_mana");
                if (ItemStatHelper.allowed(pdc, config, "mana_regen", slot, true)) pctManaRegen += ItemStatHelper.number(pdc, "pct_mana_regen");
                if (ItemStatHelper.allowed(pdc, config, "attack_speed", slot, true)) pctAttackSpeed += ItemStatHelper.number(pdc, "pct_attack_speed");
                if (ItemStatHelper.allowed(pdc, config, "movement_speed", slot, true)) pctMovementSpeed += ItemStatHelper.number(pdc, "pct_movement_speed");
                if (ItemStatHelper.allowed(pdc, config, "health_regen", slot, true)) pctHealthRegen += ItemStatHelper.number(pdc, "pct_health_regen");
                if (ItemStatHelper.allowed(pdc, config, "armor", slot, true)) pctArmor += ItemStatHelper.number(pdc, "pct_armor");
                for (String gemId : GemLogic.gemsFrom(pdc)) {
                    for (var gem : ItemStatHelper.gem(gemConfig, gemId).stats) {
                        if (!ItemStatHelper.allowed(pdc, config, gem.type(), slot, false)) continue;
                        switch (gem.type()) {
                            case "health" -> totalHealth += gem.value();
                            case "max_mana" -> totalMaxMana += gem.value();
                            case "mana_regen" -> totalManaRegen += gem.value();
                            case "attack_speed" -> totalAttackSpeed += gem.value();
                            case "movement_speed" -> totalMovementSpeed += gem.value();
                            case "health_regen" -> totalHealthRegen += gem.value();
                        }
                    }
                }
            } catch (Exception ignored) {}
        }
        for (var effectiveItem : ItemStatHelper.equippedJewelry(player)) {
            try {
                var pdc = effectiveItem.getItemMeta().getPersistentDataContainer();
                var tierMods = org.ThienNguyen.feature.lore.TiersLore.modifiers(pdc);
                totalHealth += ItemStatHelper.effective(pdc, "health", tierMods);
                totalMaxMana += ItemStatHelper.effective(pdc, "max_mana", tierMods);
                totalManaRegen += ItemStatHelper.effective(pdc, "mana_regen", tierMods);
                totalAttackSpeed += ItemStatHelper.effective(pdc, "attack_speed", tierMods);
                totalMovementSpeed += ItemStatHelper.effective(pdc, "movement_speed", tierMods);
                totalHealthRegen += ItemStatHelper.effective(pdc, "health_regen", tierMods);
                pctHealth += ItemStatHelper.number(pdc, "pct_health");
                pctMaxMana += ItemStatHelper.number(pdc, "pct_max_mana");
                pctManaRegen += ItemStatHelper.number(pdc, "pct_mana_regen");
                pctAttackSpeed += ItemStatHelper.number(pdc, "pct_attack_speed");
                pctMovementSpeed += ItemStatHelper.number(pdc, "pct_movement_speed");
                pctHealthRegen += ItemStatHelper.number(pdc, "pct_health_regen");
                for (String gemId : GemLogic.gemsFrom(pdc)) {
                    for (var gem : ItemStatHelper.gem(gemConfig, gemId).stats) {
                        switch (gem.type()) {
                            case "health" -> totalHealth += gem.value();
                            case "max_mana" -> totalMaxMana += gem.value();
                            case "mana_regen" -> totalManaRegen += gem.value();
                            case "attack_speed" -> totalAttackSpeed += gem.value();
                            case "movement_speed" -> totalMovementSpeed += gem.value();
                            case "health_regen" -> totalHealthRegen += gem.value();
                        }
                    }
                }
            } catch (IllegalArgumentException bad) {
                Main.getInstance().getLogger().warning("Jewelry: "+bad.getMessage());
            }
        }
        if (comboId != null) {
            ConfigurationSection comboStats = Main.getInstance().getComboConfig().getConfigurationSection(comboId + ".stats");
            if (comboStats != null) {
                for (String key : comboStats.getKeys(false)) {
                    double val = comboStats.getDouble(key);
                    String k = key.toLowerCase();
                    if (k.equals("health")) totalHealth += val;
                    else if (k.equals("max_mana")) totalMaxMana += val;
                    else if (k.equals("mana_regen")) totalManaRegen += val;
                    else if (k.equals("attack_speed")) totalAttackSpeed += val;
                    else if (k.equals("movement_speed")) totalMovementSpeed += val;
                    else if (k.equals("health_regen")) totalHealthRegen += val;
                }
            }
        }
        for (Map.Entry<String, StatBoostAPI.StatBoost> entry : StatBoostAPI.getBoosts(uuid).entrySet()) {
            StatBoostAPI.StatBoost boost = entry.getValue();
            String statKey = boost.statKey();
            switch (statKey) {
                case "health" -> {
                    if (boost.type() == StatBoostAPI.BoostType.FLAT) totalHealth += boost.value();
                    else if (boost.type() == StatBoostAPI.BoostType.PERCENT) pctHealth += boost.value();
                }
                case "max_mana" -> {
                    if (boost.type() == StatBoostAPI.BoostType.FLAT) totalMaxMana += boost.value();
                    else if (boost.type() == StatBoostAPI.BoostType.PERCENT) pctMaxMana += boost.value();
                }
                case "mana_regen" -> {
                    if (boost.type() == StatBoostAPI.BoostType.FLAT) totalManaRegen += boost.value();
                    else if (boost.type() == StatBoostAPI.BoostType.PERCENT) pctManaRegen += boost.value();
                }
                case "attack_speed" -> {
                    if (boost.type() == StatBoostAPI.BoostType.FLAT) totalAttackSpeed += boost.value();
                    else if (boost.type() == StatBoostAPI.BoostType.PERCENT) pctAttackSpeed += boost.value();
                }
                case "movement_speed" -> {
                    if (boost.type() == StatBoostAPI.BoostType.FLAT) totalMovementSpeed += boost.value();
                    else if (boost.type() == StatBoostAPI.BoostType.PERCENT) pctMovementSpeed += boost.value();
                }
                case "health_regen" -> {
                    if (boost.type() == StatBoostAPI.BoostType.FLAT) totalHealthRegen += boost.value();
                    else if (boost.type() == StatBoostAPI.BoostType.PERCENT) pctHealthRegen += boost.value();
                }
            }
        }
        double baseMinecraftHealth = 20.0;
        Attribute maxHealthAttr = PaperAttributes.MAX_HEALTH;
        org.bukkit.attribute.AttributeInstance hpInstance = maxHealthAttr != null ? player.getAttribute(maxHealthAttr) : null;
        if (hpInstance != null) {
            baseMinecraftHealth = hpInstance.getBaseValue();
        }
        totalHealth += baseMinecraftHealth;
        if (pctHealth != 0.0)        totalHealth        *= (1.0 + (pctHealth / 100.0));
        if (pctMaxMana != 0.0)       totalMaxMana       *= (1.0 + (pctMaxMana / 100.0));
        if (pctManaRegen != 0.0)     totalManaRegen     *= (1.0 + (pctManaRegen / 100.0));
        if (pctAttackSpeed != 0.0)   totalAttackSpeed   *= (1.0 + (pctAttackSpeed / 100.0));
        if (pctMovementSpeed != 0.0) totalMovementSpeed *= (1.0 + (pctMovementSpeed / 100.0));
        if (pctHealthRegen != 0.0)   totalHealthRegen   *= (1.0 + (pctHealthRegen / 100.0));
        totalHealth -= baseMinecraftHealth;
        PlayerCombatCache.getStats(uuid).totalAttackSpeed = totalAttackSpeed;
        double effectiveHealthBonus = PlayerCombatCache.getEffective(uuid, "health", totalHealth);
        totalHealth = effectiveHealthBonus;
        if (foundParticleId != null) ParticleManager.setEffect(player, foundParticleId);
        else ParticleManager.removeEffect(player);
        if (maxHealthAttr != null) applyVanillaAttribute(player, maxHealthAttr, WINDY_HEALTH_UUID, totalHealth);
        Attribute attackSpeedAttr = PaperAttributes.ATTACK_SPEED;
        double effectiveAttackSpeed = PlayerCombatCache.getEffective(uuid, "attack_speed", totalAttackSpeed);
        if (attackSpeedAttr != null) applyVanillaAttribute(player, attackSpeedAttr, WINDY_ATTACK_SPEED_UUID, (4.0 * effectiveAttackSpeed) / 100.0);
        Attribute movementSpeedAttr = PaperAttributes.MOVEMENT_SPEED;
        if (movementSpeedAttr != null) applyVanillaAttribute(player, movementSpeedAttr, WINDY_MOVEMENT_SPEED_UUID, (0.1 * totalMovementSpeed) / 100.0);
        if (pctArmor != 0.0) totalArmor *= (1.0 + (pctArmor / 100.0));
        player.setMetadata("windy_armor", new FixedMetadataValue(Main.getInstance(), totalArmor));
        player.setMetadata("windy_health_regen", new FixedMetadataValue(Main.getInstance(), totalHealthRegen));
        player.setMetadata("windy_health_regen_percent", new FixedMetadataValue(Main.getInstance(), pctHealthRegen));
        ManaManager.applyMana(player, totalMaxMana, totalManaRegen);
    }
    private boolean isPlaceholder(ItemStack item) {
        if (item == null || !item.hasItemMeta()) return false;
        return item.getItemMeta().getPersistentDataContainer().has(ItemStatHelper.key("is_placeholder"), PersistentDataType.BOOLEAN);
    }
    private void applyVanillaAttribute(Player player, Attribute attr, UUID uuid, double value) {
        AttributeInstance instance = player.getAttribute(attr);
        if (instance == null) return;
        AttributeModifier previous = null;
        for (var modifier : instance.getModifiers()) {
            if (modifier.getUniqueId().equals(uuid)) {
                previous = modifier;
                break;
            }
        }
        boolean unchanged = previous != null && value != 0 && previous.getAmount() == value
                && previous.getOperation() == AttributeModifier.Operation.ADD_NUMBER;
        if (previous != null && !unchanged) instance.removeModifier(previous);
        if (value != 0 && !unchanged) {
            AttributeModifier mod = new AttributeModifier(uuid, MODIFIER_KEY, value, AttributeModifier.Operation.ADD_NUMBER);
            instance.addModifier(mod);
        }
        if (java.util.Objects.equals(attr, PaperAttributes.MAX_HEALTH) && player.getHealth() > instance.getValue()) {
            player.setHealth(instance.getValue());
        }
    }
}
