package org.ThienNguyen.command;

import java.util.*;
import java.util.stream.Collectors;
import org.ThienNguyen.Main;
import org.ThienNguyen.feature.passive.PassiveManager;
import org.ThienNguyen.feature.gem.GemType;
import org.ThienNguyen.feature.skill.SkillManager;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class MyItemTabCompleter implements TabCompleter {
    private static final List<String> ELEMENT_TYPES = Arrays.asList("attack", "defense");
    private static final List<String> COMMON_SLOTS = Arrays.asList(
            "mainhand", "offhand", "head", "chest", "legs", "feet", "any", "offhand,mainhand"
    );
    private final Set<String> subcommands;

    MyItemTabCompleter(Set<String> subcommands) {
        this.subcommands = subcommands;
    }

    private static final List<String> IC_SUBCOMMANDS = Arrays.asList("add", "unadd");
    private static final List<String> MI_SUBCOMMANDS = List.of("create","save","load","get","give","list","delete","reload","browse","edit","import");
    private static final List<String> SKILL_TYPES = Arrays.asList("Weapon", "Command", "Mythicmob", "Script");
    private static final List<String> TRIGGERS = org.ThienNguyen.feature.skill.SkillCommands.TRIGGERS;
    private static final List<String> COMMON_COOLDOWN = Arrays.asList("5", "10", "15", "20", "30", "45", "60", "90", "120", "300");
    private static final List<String> COMMON_LEVEL = Arrays.asList("1", "2", "3", "4", "5", "10", "20", "50", "100");
    private static final List<String> COMMON_AMPLIFIER = Arrays.asList("0", "1", "2", "3", "4", "5", "10");
    private static final List<String> COMMON_CENT = Arrays.asList("5", "10", "20", "30", "50", "70", "100");
    private static final List<String> COMMON_AMOUNTS = Arrays.asList("1", "16", "32", "64");
    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String alias, @NotNull String[] args) {
        if (args.length > 1 && args[0].equalsIgnoreCase("storage") && !MyItemRouter.storageAccess(sender)) return List.of();
        if (args.length == 2) return complete(sender,args);
        return complete(sender,CommandSyntax.expand(args));
    }
    private List<String> complete(CommandSender sender, String[] args) {
        List<String> suggestions = new ArrayList<>();
        if (args.length == 0) return List.of();
        String root = args[0].toLowerCase(Locale.ROOT);
        if (args.length > 1 && !MyItemRouter.visible(sender,root)) return List.of();
        if (args.length > 1 && root.equals("legacy")) {
            List<String> options = switch(args.length) {
                case 2 -> List.of("delete");
                case 3 -> args[1].equalsIgnoreCase("delete") ? getItemDatabaseIds() : List.of();
                case 4 -> args[1].equalsIgnoreCase("delete") ? List.of("confirm") : List.of();
                default -> List.of();
            };
            return options.stream().filter(id -> id.toLowerCase(Locale.ROOT).startsWith(args[args.length-1].toLowerCase(Locale.ROOT))).toList();
        }
        if (args.length > 1 && root.equals("tiers")) {
            String prefix = args[args.length-1].toLowerCase(Locale.ROOT);
            if (args.length == 2) return org.ThienNguyen.feature.lore.LoreCommands.TIER_ACTIONS.stream()
                    .filter(action -> MyItemRouter.tierAllowed(sender,action) && action.startsWith(prefix)).sorted().toList();
            if (args.length == 3 && args[1].equalsIgnoreCase("add") && MyItemRouter.tierAllowed(sender,"add"))
                return Main.getInstance().tierRules().ids().stream().filter(id -> id.startsWith(prefix)).sorted().toList();
            return List.of();
        }
        if (args.length == 2 && CommandSyntax.GROUPS.containsKey(root)) {
            CommandSyntax.GROUPS.get(root).forEach((action,verb) -> {
                if (MyItemRouter.allowed(sender,verb)) suggestions.add(action);
            });
        }
        if (args.length > 1 && CommandSyntax.GROUPS.containsKey(root) && !MyItemRouter.allowed(sender,root))
            return suggestions.stream().filter(a -> a.startsWith(args[1].toLowerCase(Locale.ROOT))).toList();
        if (args.length > 1 && CommandSyntax.BASIC.containsKey(root)) {
            var basic = Main.getInstance().getCommand(CommandSyntax.BASIC.get(root));
            if (basic == null || basic.getTabCompleter() == null) return List.of();
            var result = basic.getTabCompleter().onTabComplete(sender,basic,basic.getName(),Arrays.copyOfRange(args,1,args.length));
            return result == null ? List.of() : result;
        }
        if (args.length == 1) {
            subcommands.stream().filter(name -> MyItemRouter.visible(sender, name)).forEach(suggestions::add);
        }
        else if (args.length == 2 && args[0].equalsIgnoreCase("ic")) {
            suggestions.addAll(IC_SUBCOMMANDS);
        }
        else if (args.length >= 3 && args[0].equalsIgnoreCase("ic")) {
            String icSub = args[1].toLowerCase();
            if (icSub.equals("add") || icSub.equals("unadd")) {
                FileConfiguration comboConfig = Main.getInstance().getComboConfig();
                if (comboConfig != null) {
                    suggestions.addAll(comboConfig.getKeys(false));
                }
            }
        }
        else if (root.equals("storage")) {
            if (args.length==2) for (String action : MI_SUBCOMMANDS) {
                if (action.equals("edit") && !MyItemRouter.allowed(sender,"edit")) continue;
                if (action.equals("import") && !MyItemRouter.allowed(sender,"load")) continue;
                suggestions.add(action);
            }
            if (args[1].equalsIgnoreCase("import") && MyItemRouter.allowed(sender,"load")) {
                if (args.length==3) suggestions.addAll(Main.getInstance().getItemStorageManager().getTypeNames());
                if (args.length==4) suggestions.addAll(getItemDatabaseIds());
            }
        }
        else if (Set.of("create","save","get","give","list","browse","edit","delete").contains(root)) {
            var storage = Main.getInstance().getItemStorageManager();
            if (args.length == 2 && root.equals("delete") && MyItemRouter.allowed(sender,"delete")) suggestions.addAll(getItemDatabaseIds());
            if (MyItemRouter.storageAccess(sender) || root.equals("give")) {
                if (args.length == 2) suggestions.addAll(storage.getTypeNames());
                if (args.length == 3 && !Set.of("list","browse","create").contains(root)) suggestions.addAll(storage.getIdsByType(args[1]));
                if (args.length == 4 && Set.of("save","delete").contains(root) && storage.getIdsByType(args[1]).stream().anyMatch(args[2]::equalsIgnoreCase)) suggestions.add("confirm");
                if (args.length == 4 && root.equals("create")) suggestions.addAll(MaterialNames.ITEMS);
                if (args.length == 4 && root.equals("give")) Bukkit.getOnlinePlayers().forEach(p -> suggestions.add(p.getName()));
                if ((args.length == 4 && root.equals("get")) || (args.length == 5 && root.equals("give"))) suggestions.addAll(COMMON_AMOUNTS);
            }
        }
        else if (args.length == 2) {
            String sub = args[0].toLowerCase();
            switch (sub) {
                case "craft" -> suggestions.addAll(Main.getInstance().journey().recipes.keySet());
                case "compare" -> suggestions.addAll(List.of("offhand","1","2","3","4","5","6","7","8","9"));
                case "set" -> { suggestions.add("none"); suggestions.addAll(Main.getInstance().config(org.ThienNguyen.core.config.PluginConfigs.Key.SETS).getKeys(false)); }
                case "template" -> org.ThienNguyen.feature.template.Templates.names().stream().map(id -> id.split("/")[0]).distinct().forEach(suggestions::add);
                case "roll" -> {
                    suggestions.add("all");
                    suggestions.add("claim");
                    for (int i=1;i<=Main.getInstance().rollRules().maxBatch();i++) suggestions.add(String.valueOf(i));
                }
                case "help" -> { for (int i=1;i<=CommandHelp.pages(sender);i++) suggestions.add(Integer.toString(i)); }
                case "owner-tag" -> suggestions.addAll(Bukkit.getOnlinePlayers().stream().map(Player::getName).collect(Collectors.toList()));
                case "del-tag" -> suggestions.addAll(getOwnerTagNames(sender));
                case "passive" -> suggestions.addAll(Arrays.asList("bind", "unbind"));
                case "evo" -> {
                    suggestions.add("ALL");
                    suggestions.add("mm_");
                    suggestions.add("mm_<id Mythicmob>");
                    suggestions.addAll(Arrays.asList("ZOMBIE", "SKELETON", "CREEPER", "SPIDER", "ENDERMAN"));
                }
                case "consume" -> suggestions.add("give");
                case "skill" -> suggestions.addAll(SKILL_TYPES);
                case "unskill" -> suggestions.addAll(getAllSkillNames());
                case "reload" -> { if (MyItemRouter.storageAccess(sender)) suggestions.add("storage"); }
                case "load" -> suggestions.addAll(getItemDatabaseIds());
                case "tooltip" -> suggestions.addAll(Arrays.asList("add", "undo"));
                case "particle" -> {
                    FileConfiguration pConfig = Main.getInstance().getParticleConfig();
                    if (pConfig != null && pConfig.contains("effects")) {
                        suggestions.addAll(pConfig.getConfigurationSection("effects").getKeys(false));
                    }
                }
                case "loreformat" -> {
                    FileConfiguration lfConfig = Main.getInstance().getLoreFormatConfig();
                    if (lfConfig != null) {
                        suggestions.addAll(lfConfig.getKeys(false));
                    }
                }
                case "shield" -> suggestions.addAll(Main.getInstance().elements().shields());
                case "elementdebug" -> {
                    suggestions.addAll(List.of("on", "off", "self", "target"));
                    Bukkit.getOnlinePlayers().forEach(p -> suggestions.add(p.getName()));
                }
                case "element" -> suggestions.addAll(ELEMENT_TYPES);
                case "material" -> {
                    String input = args[1].toLowerCase();
                    suggestions.addAll(Arrays.stream(Material.values())
                            .filter(m -> m.isItem() && m.name().toLowerCase().startsWith(input))
                            .map(Material::name).map(String::toLowerCase).limit(50).collect(Collectors.toList()));
                }
                case "enchant" -> suggestions.addAll(Arrays.stream(org.bukkit.enchantments.Enchantment.values())
                        .map(e -> e.getKey().getKey().toLowerCase()).collect(Collectors.toList()));
                case "stats" -> suggestions.addAll(org.ThienNguyen.feature.stats.StatEditor.TYPES);
                case "sync" -> suggestions.addAll(Arrays.asList("clear", "addcode", "update", "check"));
                case "ability" -> suggestions.addAll(org.ThienNguyen.feature.ability.AbilityManager.names());
                case "buff" -> suggestions.addAll(Arrays.asList(
                        "SPEED", "FAST_DIGGING", "INCREASE_DAMAGE", "JUMP", "REGENERATION", "DAMAGE_RESISTANCE",
                        "FIRE_RESISTANCE", "WATER_BREATHING", "HEALTH_BOOST", "ABSORPTION", "NIGHT_VISION", "LUCK"
                ));
                case "debuff" -> suggestions.addAll(Arrays.asList(
                        "SLOWNESS", "SLOWNESS_DIGGING", "NAUSEA", "BLINDNESS", "HUNGER", "WEAKNESS", "POISON",
                        "WITHER", "GLOWING", "LEVITATION", "UNLUCK", "DARKNESS"
                ));
                case "gemstone" -> suggestions.add("give");
                case "givegem" -> {
                    FileConfiguration gemConfig = Main.getInstance().getUpgradeGemConfig();
                    if (gemConfig != null) suggestions.addAll(gemConfig.getKeys(false));
                }
                case "giveamulet" -> suggestions.addAll(Bukkit.getOnlinePlayers().stream().map(Player::getName).collect(Collectors.toList()));
            }
        }
        else if (args.length == 3) {
            String sub = args[0].toLowerCase();
            switch (sub) {
                case "template" -> org.ThienNguyen.feature.template.Templates.names().stream().filter(id -> id.startsWith(args[1] + "/")).map(id -> id.split("/")[1]).forEach(suggestions::add);
                case "shield" -> {
                    suggestions.addAll(List.of("self", "target"));
                    Bukkit.getOnlinePlayers().forEach(p -> suggestions.add(p.getName()));
                }
                case "passive" -> PassiveManager.getInstance().getAllDefs().forEach(def -> suggestions.add(def.getId()));
                case "consume" -> {
                    FileConfiguration consumeConfig = Main.getInstance().getConsumeConfig();
                    if (consumeConfig != null) suggestions.addAll(consumeConfig.getKeys(false));
                }
                case "evo" -> suggestions.addAll(Arrays.asList("10", "50", "100", "500", "1000"));
                case "tooltip" -> {
                    if (args[1].equalsIgnoreCase("add")) {
                        FileConfiguration tConfig = Main.getInstance().getTooltipConfig();
                        if (tConfig != null && tConfig.contains("types")) {
                            suggestions.addAll(tConfig.getConfigurationSection("types").getKeys(false));
                        }
                    }
                }
                case "gemstone" -> suggestions.addAll(Arrays.asList("Gem", "Drill", "Remover", "Socket_Remover"));
                case "element" -> {
                    FileConfiguration eConfig = Main.getInstance().getElementConfig();
                    if (eConfig != null) suggestions.addAll(eConfig.getKeys(false));
                }
                case "enchant" -> suggestions.addAll(COMMON_LEVEL);
                case "skill" -> suggestions.addAll(SkillManager.getSkillNamesByType(args[1]));
                case "ability" -> suggestions.addAll(COMMON_LEVEL);
                case "stats" -> {
                    suggestions.addAll(COMMON_LEVEL);
                    for (String mask : List.of("?","??","???")) if (org.ThienNguyen.feature.stats.StatRange.validInput(args[1].toLowerCase(Locale.ROOT),mask)) suggestions.add(mask);
                    if (org.ThienNguyen.feature.stats.StatRange.SUPPORTED.contains(args[1].toLowerCase(Locale.ROOT))) suggestions.add("50-55");
                }
                case "buff", "debuff" -> suggestions.addAll(COMMON_AMPLIFIER);
                case "load", "givegem" -> suggestions.addAll(Bukkit.getOnlinePlayers().stream().map(Player::getName).collect(Collectors.toList()));
                case "giveamulet" -> suggestions.addAll(COMMON_AMOUNTS);
            }
        }
        else if (args.length == 4) {
            String sub = args[0].toLowerCase();
            switch (sub) {
                case "evo" -> {
                    var storage = Main.getInstance().getItemStorageManager();
                    for (String type : storage.getTypeNames()) for (String id : storage.getIdsByType(type)) suggestions.add(type + "/" + id);
                    suggestions.addAll(getItemDatabaseIds());
                }
                case "consume" -> suggestions.addAll(COMMON_AMOUNTS);
                case "stats" -> suggestions.addAll(COMMON_SLOTS);
                case "gemstone" -> {
                    String type = args[2].toLowerCase();
                    if (type.equals("gem")) {
                        FileConfiguration config = Main.getInstance().getGemConfig();
                        if (config != null) suggestions.addAll(config.getKeys(false));
                    } else if (type.equals("drill")) {
                        suggestions.addAll(GemType.getAllDrillIds());
                    }
                    else if (type.equals("remover")) {
                        FileConfiguration config = Main.getInstance().getGemToolsConfig();
                        if (config != null) suggestions.addAll(config.getKeys(false));
                    }
                    else if (type.equals("socket_remover")) {
                        FileConfiguration config = Main.getInstance().getGemToolsConfig();
                        if (config != null) suggestions.addAll(config.getKeys(false));
                    }
                }
                case "element" -> suggestions.addAll(COMMON_LEVEL);
                case "skill" -> suggestions.addAll(TRIGGERS);
                case "ability" -> suggestions.addAll(COMMON_CENT);

                case "givegem" -> suggestions.addAll(COMMON_AMOUNTS);
            }
        }
        else if (args.length == 5) {
            String sub = args[0].toLowerCase();
            if (sub.equals("consume")) {
                suggestions.addAll(Bukkit.getOnlinePlayers().stream().map(Player::getName).collect(Collectors.toList()));
            }
            else if (sub.equals("skill")) suggestions.addAll(COMMON_COOLDOWN);
            else if (sub.equals("gemstone")) suggestions.addAll(Bukkit.getOnlinePlayers().stream().map(Player::getName).collect(Collectors.toList()));
        }
        else if (args.length == 6) {
            String sub = args[0].toLowerCase();
            if (sub.equals("skill")) suggestions.addAll(COMMON_LEVEL);
            else if (sub.equals("gemstone")) suggestions.addAll(COMMON_AMOUNTS);
        }
        String currentArg = args[args.length - 1].toLowerCase();
        return suggestions.stream().distinct()
                .filter(s -> s.toLowerCase().startsWith(currentArg))
                .sorted(String.CASE_INSENSITIVE_ORDER)
                .collect(Collectors.toList());
    }
    private static final class MaterialNames {
        static final List<String> ITEMS = Arrays.stream(Material.values())
                .filter(mat -> !mat.name().startsWith("LEGACY_") && mat.isItem() && !mat.isAir())
                .map(Material::name).toList();
    }
    private List<String> getAllSkillNames() {
        List<String> allSkills = new ArrayList<>();
        allSkills.addAll(SkillManager.getSkillNamesByType("Script"));
        allSkills.addAll(SkillManager.getSkillNamesByType("Weapon"));
        allSkills.addAll(SkillManager.getSkillNamesByType("Command"));
        allSkills.addAll(SkillManager.getSkillNamesByType("Mythicmob"));
        return allSkills;
    }
    private List<String> getOwnerTagNames(CommandSender sender) {
        if (!(sender instanceof Player player)) return Collections.emptyList();
        ItemStack item = player.getInventory().getItemInMainHand();
        if (item == null || item.getType().isAir() || !item.hasItemMeta()) return Collections.emptyList();
        ItemMeta meta = item.getItemMeta();
        NamespacedKey ownerKey = new NamespacedKey(Main.getInstance(), "owner_tag");
        String owners = meta.getPersistentDataContainer().get(ownerKey, PersistentDataType.STRING);
        if (owners == null || owners.isEmpty()) return Collections.emptyList();
        List<String> names = new ArrayList<>();
        for (String owner : owners.split(",")) {
            String trimmed = owner.trim();
            if (!trimmed.isEmpty()) names.add(trimmed);
        }
        return names;
    }
    private List<String> getItemDatabaseIds() {
        if (Main.getInstance().getItemDatabase() != null) {
            return Main.getInstance().getItemDatabase().getAllIds();
        }
        return Collections.emptyList();
    }
}
