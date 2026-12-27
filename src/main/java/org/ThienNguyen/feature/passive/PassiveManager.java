package org.ThienNguyen.feature.passive;

import org.ThienNguyen.core.config.WorldEffects;

import java.io.File;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;
import org.ThienNguyen.Main;
import org.ThienNguyen.core.config.PluginConfigs.Folder;
import org.ThienNguyen.feature.passive.mechanic.DamageMechanic;
import org.ThienNguyen.feature.passive.trigger.PassiveTrigger;
import org.bukkit.NamespacedKey;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

public class PassiveManager {
    private static PassiveManager INSTANCE;
    public static PassiveManager getInstance() { return INSTANCE; }
    public static void init() { INSTANCE = new PassiveManager(); INSTANCE.loadAll(); }
    private final java.util.EnumSet<PassiveTrigger> activeTriggers = java.util.EnumSet.noneOf(PassiveTrigger.class);
    public boolean usesTrigger(PassiveTrigger trigger) { return activeTriggers.contains(trigger); }
    private void reindexTriggers() {
        activeTriggers.clear();
        for (var def : registry.values()) activeTriggers.add(def.getTrigger());
    }
    private final Map<String, PassiveDef> registry = new ConcurrentHashMap<>();
    private final Map<UUID, Map<String, Long>> cooldowns = new ConcurrentHashMap<>();
    private final Map<UUID, Set<String>> passiveIdsCache = new ConcurrentHashMap<>();
    private static final NamespacedKey PDC_KEY = new NamespacedKey(Main.getInstance(), "passive_ids");
    public void loadAll() {
        registry.clear();
        activeTriggers.clear();
        File folder = Folder.PASSIVES.in(Main.getInstance());
        if (!folder.exists()) {
            Main.getInstance().saveResource(Folder.PASSIVES.path + "/example_execute.yml", false);
        }
        File[] files = folder.listFiles((dir, name) -> name.endsWith(".yml"));
        if (files == null || files.length == 0) {
            Main.getInstance().getLogger().info("[Passive] Không tìm thấy file passive nào.");
            return;
        }
        int loaded = 0;
        for (File f : files) {
            YamlConfiguration cfg = YamlConfiguration.loadConfiguration(f);
            PassiveDef def = PassiveDef.fromYaml(cfg, f.getName());
            if (def != null) {
                registry.put(def.getId(), def);
                activeTriggers.add(def.getTrigger());
                loaded++;
            }
        }
        Main.getInstance().getLogger().info("[Passive] Đã load " + loaded + " passive(s).");
    }
    /** Key PDC "passive_ids" (dùng chung với editor để gán passive vào vật phẩm). */
    public static NamespacedKey pdcKey() { return PDC_KEY; }
    /**
     * Nạp lại ĐÚNG 1 passive từ file, không đụng tới passive khác -> state nội bộ của mechanic
     * (HIT_COUNTER, STACK_COUNTER...) của các passive còn lại và cooldown được giữ nguyên.
     * Mechanic của chính passive này được dựng mới (config đã đổi nên state cũ không còn ý nghĩa).
     * @param oldId id trước khi lưu (null nếu passive mới); khác id mới (đổi tên) thì gỡ id cũ.
     * @return false nếu file lỗi (thiếu id / trigger sai) -> registry KHÔNG bị đổi, caller nên dùng loadAll().
     */
    public boolean reloadOne(File file, String oldId) {
        if (file == null || !file.isFile()) return false;
        YamlConfiguration cfg = YamlConfiguration.loadConfiguration(file);
        PassiveDef def = PassiveDef.fromYaml(cfg, file.getName());
        if (def == null) return false;
        if (oldId != null && !oldId.equals(def.getId())) registry.remove(oldId);
        registry.put(def.getId(), def);
        reindexTriggers();
        return true;
    }
    /** Gỡ 1 passive khỏi registry (khi xóa file). */
    public void unloadOne(String id) {
        if (id != null && registry.remove(id) != null) reindexTriggers();
    }
    public void trigger(PassiveTrigger triggerType,
                        Player actor,
                        LivingEntity victim,
                        double damage,
                        boolean isCrit,
                        EntityDamageByEntityEvent event) {
        triggerElement(triggerType, actor, victim, damage, isCrit, event, "");
    }
    public void triggerElement(PassiveTrigger triggerType, Player actor, LivingEntity victim, double damage,
                               boolean isCrit, EntityDamageByEntityEvent event, String eventId) {
        if (actor == null) return;
        if (actor.hasMetadata(DamageMechanic.META_KEY_NORMAL_SOURCE)) return;
        if (victim != null && victim.hasMetadata(DamageMechanic.META_KEY_NORMAL_SOURCE)) return;
        Set<String> passiveIds = getCachedPassiveIds(actor);
        if (passiveIds.isEmpty()) return;
        PassiveContext ctx = new PassiveContext(actor, victim, damage, event);
        for (String pid : passiveIds) {
            PassiveDef def = registry.get(pid);
            if (def == null) continue;
            if (def.getTrigger() != triggerType || !def.matchesElementEvent(eventId)) continue;
            if (!def.checkConditions(ctx, isCrit)) continue;
            if (!rollChance(def.getChance(ctx))) continue;
            if (isOnCooldown(actor.getUniqueId(), pid)) continue;
            for (PassiveMechanic m : def.getMechanics()) {
                m.execute(ctx);
            }
            applyCooldown(actor.getUniqueId(), pid, def.getCooldownSeconds());
        }
    }
    public void trigger(PassiveTrigger triggerType,
                        Player actor,
                        LivingEntity victim,
                        double damage,
                        boolean isCrit) {
        trigger(triggerType, actor, victim, damage, isCrit, null);
    }
    public void triggerBlockBreak(Player actor, org.bukkit.block.Block block) {
        if (!WorldEffects.BLOCK_TRIGGERS.enabled()) return;
        if (actor == null || block == null) return;
        Set<String> passiveIds = getCachedPassiveIds(actor);
        if (passiveIds.isEmpty()) return;
        PassiveContext ctx = new PassiveContext(actor, null, 0, null, block);
        for (String pid : passiveIds) {
            PassiveDef def = registry.get(pid);
            if (def == null) continue;
            if (def.getTrigger() != PassiveTrigger.ON_BLOCK_BREAK) continue;
            if (!def.checkConditions(ctx)) continue;
            if (!rollChance(def.getChance(ctx))) continue;
            if (isOnCooldown(actor.getUniqueId(), pid)) continue;
            for (PassiveMechanic m : def.getMechanics()) {
                m.execute(ctx);
            }
            applyCooldown(actor.getUniqueId(), pid, def.getCooldownSeconds());
        }
    }
    private Set<String> getCachedPassiveIds(Player player) {
        var bound = passiveIdsCache.computeIfAbsent(player.getUniqueId(), uuid -> collectPassiveIds(player));
        var extra = org.ThienNguyen.feature.combat.PlayerCombatCache.getStats(player.getUniqueId()).gear.passives();
        if (extra.isEmpty()) return bound;
        var combined = new java.util.LinkedHashSet<>(bound);
        combined.addAll(extra);
        return combined;
    }
    public void invalidatePassiveCache(UUID uuid) {
        passiveIdsCache.remove(uuid);
    }
    private Set<String> collectPassiveIds(Player player) {
        Set<String> ids = new HashSet<>();
        ItemStack[] equip = {
                player.getInventory().getHelmet(),
                player.getInventory().getChestplate(),
                player.getInventory().getLeggings(),
                player.getInventory().getBoots(),
                player.getInventory().getItemInMainHand(),
                player.getInventory().getItemInOffHand()
        };
        for (ItemStack item : equip) {
            if (item == null) continue;
            ItemMeta meta = item.getItemMeta();
            if (meta == null) continue;
            String raw = meta.getPersistentDataContainer().get(PDC_KEY, PersistentDataType.STRING);
            if (raw == null || raw.isEmpty()) continue;
            for (String id : raw.split(",")) {
                String trimmed = id.trim();
                if (!trimmed.isEmpty()) ids.add(trimmed);
            }
        }
        return ids;
    }
    private boolean rollChance(int chance) {
        if (chance >= 100) return true;
        if (chance <= 0)   return false;
        return ThreadLocalRandom.current().nextInt(100) < chance;
    }
    private boolean isOnCooldown(UUID uuid, String passiveId) {
        Map<String, Long> map = cooldowns.get(uuid);
        if (map == null) return false;
        Long expire = map.get(passiveId);
        return expire != null && System.currentTimeMillis() < expire;
    }
    private void applyCooldown(UUID uuid, String passiveId, int seconds) {
        if (seconds <= 0) return;
        cooldowns.computeIfAbsent(uuid, k -> new ConcurrentHashMap<>())
                .put(passiveId, System.currentTimeMillis() + (long) seconds * 1000L);
    }
    public void handlePlayerDeath(Player player) {
        if (player == null) return;
        for (PassiveDef def : registry.values()) {
            for (PassiveMechanic m : def.getMechanics()) {
                if (m instanceof DeathAware aware) {
                    aware.onPlayerDeath(player);
                }
            }
        }
    }
    public void clearPlayer(UUID uuid) {
        cooldowns.remove(uuid);
        passiveIdsCache.remove(uuid);
        for (PassiveDef def : registry.values()) {
            for (PassiveMechanic m : def.getMechanics()) {
                clearPlayerAware(m, uuid);
            }
        }
    }
    private void clearPlayerAware(PassiveMechanic mechanic, UUID uuid) {
        if (mechanic instanceof PlayerAware aware) {
            aware.onPlayerQuit(uuid);
        }
    }
    public Optional<PassiveDef> getDef(String id) {
        return Optional.ofNullable(registry.get(id));
    }
    public Collection<PassiveDef> getAllDefs() { return registry.values(); }
}
