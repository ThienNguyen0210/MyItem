package org.ThienNguyen.feature.skill;

import java.util.ArrayList;
import java.util.List;
import org.ThienNguyen.Main;
import org.ThienNguyen.command.FeatureCommands;
import org.ThienNguyen.feature.combat.CombatCacheListener;
import org.ThienNguyen.feature.lore.SkillLore;
import org.bukkit.NamespacedKey;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;

public final class SkillCommands extends FeatureCommands {
    public static final java.util.List<String> TRIGGERS = java.util.List.of(
            "HIT", "SNEAK", "RIGHT_CLICK", "LEFT_CLICK", "SHIFT_LEFT", "SHIFT_RIGHT", "DOUBLE_SNEAK");

    public SkillCommands(Main plugin) {
        super(plugin);
    }

    public void skill(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) return;
        if (args.length < 6) {
            player.sendMessage(PFX_ERR + "Usage: §f/mi skill <type> <name> <trigger> <cooldown> <level>");
            return;
        }
        ItemStack item = player.getInventory().getItemInMainHand();
        if (item == null || item.getType().isAir()) return;
        String typeInput = args[1];
        String skillName = args[2];
        String trigger = args[3].toUpperCase(java.util.Locale.ROOT);
        if (!TRIGGERS.contains(trigger)) {
            player.sendMessage(PFX_ERR + "Unknown trigger. Use: " + String.join(", ", TRIGGERS));
            return;
        }
        try {
            int cooldown = Integer.parseInt(args[4]);
            int level = Integer.parseInt(args[5]);
            if (cooldown < 0 || level < 1) {
                player.sendMessage(PFX_ERR + "Cooldown must be non-negative and level must be positive.");
                return;
            }
            ISkill skill = SkillManager.getSkill(skillName);
            if (skill == null) {
                player.sendMessage(PFX_ERR + "Skill §f" + skillName + " §7does not exist.");
                return;
            }
            boolean mythic = typeInput.equalsIgnoreCase("Mythicmob") && skill.getType().equalsIgnoreCase("MythicMobs");
            boolean script = typeInput.equalsIgnoreCase("Script") && skill instanceof org.ThienNguyen.feature.skill.provider.ScriptSkill;
            if (!mythic && !script && !typeInput.equalsIgnoreCase(skill.getType())) {
                player.sendMessage(PFX_ERR + "Expected skill type: " + skill.getType());
                return;
            }
            var meta = item.getItemMeta();
            if (meta != null) {
                NamespacedKey key = new NamespacedKey(plugin, "item_skills");
                String skillEntry = skill.getName() + ":" + trigger + ":" + cooldown + ":" + level + ":" + typeInput;
                String oldData = meta.getPersistentDataContainer().get(key, PersistentDataType.STRING);
                String newData = (oldData == null || oldData.isEmpty()) ? skillEntry : oldData + "," + skillEntry;
                meta.getPersistentDataContainer().set(key, PersistentDataType.STRING, newData);
                item.setItemMeta(meta);
                SkillLore.updateLore(item);
                CombatCacheListener.refreshCache(player);
                player.sendMessage(PFX_OK + "Skill §b" + skill.getName() + " §7added to item.");
            }
        } catch (NumberFormatException e) {
            player.sendMessage(PFX_ERR + "Invalid number format.");
        }
    }

    public void removeSkill(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) return;
        if (args.length < 2) {
            player.sendMessage(PFX_ERR + "Usage: §f/mi unskill <skill_name>");
            return;
        }
        ItemStack item = player.getInventory().getItemInMainHand();
        if (item == null || item.getType().isAir()) {
            player.sendMessage(PFX_ERR + "You must be holding an item in your main hand.");
            return;
        }
        String skillToRemove = args[1].toUpperCase().trim();
        var meta = item.getItemMeta();
        if (meta == null) return;
        NamespacedKey skillKey = new NamespacedKey(plugin, "item_skills");
        NamespacedKey loreStartKey = new NamespacedKey(plugin, "skill_lore_start");
        NamespacedKey loreEndKey = new NamespacedKey(plugin, "skill_lore_end");
        String oldData = meta.getPersistentDataContainer().get(skillKey, PersistentDataType.STRING);
        if (oldData == null || oldData.trim().isEmpty()) {
            player.sendMessage(PFX_WRN + "This item has no skills to remove.");
            return;
        }
        List<String> skillList = new ArrayList<>();
        boolean removed = false;
        for (String entry : oldData.split(",")) {
            entry = entry.trim();
            if (entry.isEmpty()) continue;
            String[] parts = entry.split(":", 2);
            if (parts.length >= 1 && parts[0].trim().equalsIgnoreCase(skillToRemove)) {
                removed = true;
                continue;
            }
            skillList.add(entry);
        }
        if (!removed) {
            player.sendMessage(PFX_ERR + "Skill §f" + skillToRemove + " §7not found on this item.");
            return;
        }
        if (meta.hasLore()) {
            List<String> lore = new ArrayList<>(meta.getLore());
            Integer oldStart = meta.getPersistentDataContainer().get(loreStartKey, PersistentDataType.INTEGER);
            Integer oldEnd   = meta.getPersistentDataContainer().get(loreEndKey,   PersistentDataType.INTEGER);
            if (oldStart != null && oldEnd != null && oldStart >= 0 && oldEnd >= oldStart && oldEnd < lore.size()) {
                for (int i = oldEnd; i >= oldStart; i--) lore.remove(i);
                meta.setLore(lore);
            }
        }
        if (skillList.isEmpty()) {
            meta.getPersistentDataContainer().remove(skillKey);
            meta.getPersistentDataContainer().remove(loreStartKey);
            meta.getPersistentDataContainer().remove(loreEndKey);
        } else {
            meta.getPersistentDataContainer().set(skillKey, PersistentDataType.STRING, String.join(",", skillList));
        }
        item.setItemMeta(meta);
        SkillLore.updateLore(item);
        player.sendMessage(PFX_OK + "Skill §f" + skillToRemove + " §7removed from item.");
    }
}
