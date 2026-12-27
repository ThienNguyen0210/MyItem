package org.ThienNguyen.feature.loot;

import java.util.*;
import java.util.concurrent.ThreadLocalRandom;
import java.util.random.RandomGenerator;
import org.ThienNguyen.Main;
import org.ThienNguyen.core.compat.PaperAttributes;
import org.ThienNguyen.feature.lore.TiersLore;
import org.ThienNguyen.feature.template.Templates;
import org.ThienNguyen.integration.MythicMobHook;
import org.bukkit.ChatColor;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.Damageable;
import org.bukkit.persistence.PersistentDataType;

/** Process only this kill's drops. Overflow stays in the event for Paper to spawn. */
public final class MobDrop implements Listener {
    private DropRules active;
    private final Set<String> warned = new HashSet<>();
    private final Map<String,NamespacedKey> keys = new HashMap<>();

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onMobDeath(EntityDeathEvent event) {
        LivingEntity mob = event.getEntity();
        if (mob instanceof Player) return;
        Main plugin = Main.getInstance();
        DropRules rules = plugin.dropRules();
        if (rules == null || !rules.enabled) return;
        if (active != rules) {
            active = rules;
            warned.clear();
            keys.clear();
        }
        Player killer = mob.getKiller();
        if (killer != null && (!killer.isOnline() || killer.isDead())) killer = null;
        boolean collect = killer != null && rules.autoAll && !event.getDrops().isEmpty();
        String type = mob.getType().name();
        boolean match = rules.mayMatch(type);
        if (!match && !collect) return;
        String mythic = match ? MythicMobHook.getMythicName(mob) : null;
        boolean custom = mythic != null;
        String name = custom ? mythic : type;
        var direct = rules.lookup(custom,name);
        var global = name.equals("ALL") ? List.<DropRules.Table>of() : rules.lookup(custom,"ALL");
        if (direct.isEmpty() && global.isEmpty() && !collect) return;
        var kill = new Kill(plugin, rules, mob, killer, name, event.getDrops());
        if (collect) kill.collectExisting();
        kill.run(direct);
        kill.run(global);
        if (kill.picked && rules.sound) killer.playSound(killer.getLocation(),Sound.ENTITY_ITEM_PICKUP,0.4f,1.8f);
    }

    private final class Kill {
        private final Main plugin;
        private final DropRules rules;
        private final LivingEntity mob;
        private final Player player;
        private final String name;
        private final List<ItemStack> drops;
        private final RandomGenerator random = ThreadLocalRandom.current();
        private int remaining;
        private boolean picked;
        private int looting = -1;
        private double health = -1;
        private Set<String> tags;

        Kill(Main plugin, DropRules rules, LivingEntity mob, Player player, String name, List<ItemStack> drops) {
            this.plugin = plugin;
            this.rules = rules;
            this.mob = mob;
            this.player = player;
            this.name = name;
            this.drops = drops;
            remaining = rules.budget;
        }

        void collectExisting() {
            // Do not clear drops wholesale: excluded stacks and partial leftovers must survive.
            ListIterator<ItemStack> it = drops.listIterator();
            while (it.hasNext()) {
                var item = it.next();
                if (item == null || item.getType().isAir() || item.getAmount() <= 0) continue;
                if (item.hasItemMeta()) {
                    var meta = item.getItemMeta();
                    if (meta instanceof Damageable damaged && damaged.hasDamage()) continue;
                    if (meta.hasDisplayName()) {
                        String plain = ChatColor.stripColor(meta.getDisplayName());
                        boolean excluded = false;
                        for (String prefix : rules.excluded) if (plain.startsWith(prefix)) { excluded = true; break; }
                        if (excluded) continue;
                    }
                }
                var left = deposit(item.clone());
                if (left == null) it.remove();
                else it.set(left);
            }
        }

        private ItemStack deposit(ItemStack item) {
            int before = item.getAmount();
            var left = player.getInventory().addItem(item).get(0);
            if (left == null || left.getAmount() < before) picked = true;
            return left;
        }

        private NamespacedKey key(String id) {
            return keys.computeIfAbsent(id,s -> new NamespacedKey(plugin,"loot_" + s));
        }

        void run(List<DropRules.Table> tables) {
            for (var table : tables) {
                if (remaining <= 0) return;
                if (table.playerOnly() && player == null) continue;
                if (rules.journeyHunt(table.id()) && !org.ThienNguyen.feature.journey.JourneyCommands.qualifies(player,table.id().substring(8))) continue;
                if (!table.permission().isEmpty() && !player.hasPermission(table.permission())) continue;
                if (health < 0 && (table.healthStep() > 0 || table.minHealth() > 0)) {
                    var attr = mob.getAttribute(PaperAttributes.MAX_HEALTH);
                    health = attr == null ? mob.getMaxHealth() : attr.getValue();
                }
                if (tags == null && !table.tags().isEmpty()) tags = mob.getScoreboardTags();
                if (!table.eligible(player != null, player == null ? 0 : player.getLevel(), Math.max(0,health),
                        mob.getWorld().getName(), tags == null ? Set.of() : tags)) continue;
                var data = player == null ? null : player.getPersistentDataContainer();
                var timer = table.cooldown() > 0 ? key("until_" + table.id()) : null;
                long now = timer == null ? 0 : System.currentTimeMillis();
                if (timer != null && data.getOrDefault(timer,PersistentDataType.LONG,0L) > now) continue;
                var pity = table.guarantee() > 0 ? key("miss_" + table.id()) : null;
                int misses = pity == null ? 0 : data.getOrDefault(pity,PersistentDataType.INTEGER,0);
                if (looting < 0 && player != null && table.lootingBonus() > 0)
                    looting = player.getInventory().getItemInMainHand().getEnchantmentLevel(Enchantment.LOOTING);
                if (!table.hit(Math.max(0,health),Math.max(0,looting),misses,random)) {
                    if (pity != null) data.set(pity,PersistentDataType.INTEGER,misses+1);
                    continue;
                }
                int before = remaining;
                for (var reward : table.select(random)) {
                    if (remaining <= 0) break;
                    try { deliver(reward); }
                    catch (IllegalArgumentException | IllegalStateException failure) {
                        if (warned.add(table.id()+":"+reward.id())) plugin.getLogger().warning(
                                "mob-drops.yml • " + table.id() + " → " + reward.id() + ": " + failure.getMessage());
                    }
                }
                if (before == remaining) continue;
                if (pity != null) data.remove(pity);
                if (timer != null) data.set(timer,PersistentDataType.LONG,now + table.cooldown() * 1000L);
            }
        }

        private ItemStack create(DropRules.Reward reward) {
            var item = switch (reward.source()) {
                case MATERIAL -> new ItemStack(reward.material());
                case DATABASE -> plugin.getItemDatabase().lootItem(reward.id());
                case TEMPLATE -> Templates.create(reward.id());
                case STORAGE -> {
                    int split = reward.id().indexOf('/');
                    yield plugin.getItemStorageManager().getItem(reward.id().substring(0,split),reward.id().substring(split+1));
                }
            };
            if (item == null || item.getType().isAir()) throw new IllegalArgumentException("Không tìm thấy vật phẩm");
            if (!reward.tiers().isEmpty()) {
                var tier = plugin.tierRules().choose(reward.tiers(),random);
                TiersLore.apply(item,tier.id(),true);
            }
            return item;
        }

        private void deliver(DropRules.Reward reward) {
            var first = create(reward);
            int requested = reward.min() == 0 ? first.getAmount() : reward.quantity(random);
            int count = Math.min(remaining,requested);
            boolean unique = reward.source() == DropRules.Source.TEMPLATE || !reward.tiers().isEmpty();
            for (int i=0; i<count;) {
                var stack = i==0 ? first : unique ? create(reward) : first.clone();
                int size = unique ? 1 : Math.min(Math.max(1,stack.getMaxStackSize()),count-i);
                stack.setAmount(size);
                var left = player != null && rules.autoInventory ? deposit(stack) : stack;
                if (left != null) drops.add(left);
                remaining -= size;
                i += size;
            }
            if (player != null && !reward.message().isEmpty()) {
                player.sendMessage(ChatColor.translateAlternateColorCodes('&',reward.message()
                        .replace("{mob}",name).replace("{amount}",Integer.toString(count)).replace("{id}",reward.id())
                        .replace("{player}",player.getName())));
            }
        }
    }
}
