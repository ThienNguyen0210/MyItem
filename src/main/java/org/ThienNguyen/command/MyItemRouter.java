package org.ThienNguyen.command;

import org.ThienNguyen.feature.history.ItemHistory;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.BiConsumer;
import org.ThienNguyen.Main;
import org.ThienNguyen.feature.ability.AbilityCommands;
import org.ThienNguyen.feature.combo.ComboCommands;
import org.ThienNguyen.feature.consumable.ConsumableCommands;
import org.ThienNguyen.feature.effect.EffectCommands;
import org.ThienNguyen.feature.element.ElementCommands;
import org.ThienNguyen.feature.enchant.EnchantCommands;
import org.ThienNguyen.feature.evolution.EvolutionCommands;
import org.ThienNguyen.feature.expiration.ExpirationCommands;
import org.ThienNguyen.feature.gem.GemCommands;
import org.ThienNguyen.feature.itemedit.InspectionCommands;
import org.ThienNguyen.feature.itemedit.OwnershipCommands;
import org.ThienNguyen.feature.lore.LoreCommands;
import org.ThienNguyen.feature.particle.ParticleCommands;
import org.ThienNguyen.feature.passive.PassiveCommands;
import org.ThienNguyen.feature.skill.SkillCommands;
import org.ThienNguyen.feature.station.StationCommand;
import org.ThienNguyen.feature.stats.StatsCommands;
import org.ThienNguyen.feature.storage.DatabaseCommands;
import org.ThienNguyen.feature.storage.StorageCommands;
import org.ThienNguyen.feature.tooltip.TooltipCommands;
import org.ThienNguyen.feature.upgrade.UpgradeCommands;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.jetbrains.annotations.NotNull;

/** Routes /mi and /myitem. Feature handlers own argument validation and execution. */
public final class MyItemRouter implements CommandExecutor {
    private static final Set<String> TRACKED = Set.of("set", "stats", "element", "ability", "buff", "debuff", "skill", "unskill",
            "loreformat", "tiers", "ic", "owner-tag", "del-tag", "dye-color", "evo", "enchant", "expire", "particle", "unparticle", "tooltip", "passive", "sync");
    private final DatabaseCommands databaseCommands;
    private final Map<String, CommandExecutor> routes = new LinkedHashMap<>();

    public MyItemRouter(Main plugin) {
        GeneralCommands generalCommands = new GeneralCommands(plugin);
        bind("help", generalCommands::help);
        bind("reload", generalCommands::reload);

        LoreCommands loreCommands = new LoreCommands(plugin);
        bind("loreformat", loreCommands::applyFormat);
        bind("tiers", loreCommands::tiers);

        ComboCommands comboCommands = new ComboCommands(plugin);
        bind("ic", comboCommands::combo);

        databaseCommands = new DatabaseCommands(plugin);
        bind("load", databaseCommands::load);
        bind("legacy", (sender,args) -> {
            if (args.length==4 && args[1].equalsIgnoreCase("delete") && allowed(sender,"delete"))
                databaseCommands.delete(sender,java.util.Arrays.copyOfRange(args,1,args.length));
            else sender.sendMessage("§e/mi legacy delete ID confirm");
        });

        StorageCommands storageCommands = new StorageCommands(plugin);
        for (String verb : Set.of("storage","create","save","get","give","browse","list","edit","delete"))
            bind(verb,storageCommands::storage);
        for (var basic : CommandSyntax.BASIC.entrySet()) {
            bind(basic.getKey(), (sender,args) -> {
                var cmd = plugin.getCommand(basic.getValue());
                if (cmd != null) cmd.getExecutor().onCommand(sender,cmd,basic.getValue(),java.util.Arrays.copyOfRange(args,1,args.length));
            });
        }
        for (String group : CommandSyntax.GROUPS.keySet()) {
            if (group.equals("owner") || group.equals("effect")) bind(group,(sender,args) ->
                    sender.sendMessage("§e/mi " + group + " <" + String.join("|",CommandSyntax.GROUPS.get(group).keySet()) + ">"));
        }

        ElementCommands elementCommands = new ElementCommands(plugin);
        bind("element", elementCommands::element);

        StatsCommands statsCommands = new StatsCommands(plugin);
        bind("stats", statsCommands::stats);

        OwnershipCommands ownershipCommands = new OwnershipCommands(plugin);
        bind("owner-tag", ownershipCommands::addOwner);
        bind("del-tag", ownershipCommands::removeOwner);

        InspectionCommands inspectionCommands = new InspectionCommands(plugin);
        bind("checkitem", inspectionCommands::inspect);
        bind("dye-color", inspectionCommands::dyeColor);

        EvolutionCommands evolutionCommands = new EvolutionCommands(plugin);
        bind("evo", evolutionCommands::evolve);

        AbilityCommands abilityCommands = new AbilityCommands(plugin);
        bind("ability", abilityCommands::ability);

        EffectCommands effectCommands = new EffectCommands(plugin);
        bind("buff", effectCommands::applyEffect);
        bind("debuff", effectCommands::applyEffect);

        SkillCommands skillCommands = new SkillCommands(plugin);
        bind("skill", skillCommands::skill);
        bind("unskill", skillCommands::removeSkill);

        UpgradeCommands upgradeCommands = new UpgradeCommands(plugin);
        bind("upgrade", upgradeCommands::upgrade);
        bind("givegem", upgradeCommands::giveGem);
        bind("giveamulet", upgradeCommands::giveAmulet);
        bind("trans", upgradeCommands::transfer);

        EnchantCommands enchantCommands = new EnchantCommands(plugin);
        bind("enchant", enchantCommands::enchant);

        GemCommands gemCommands = new GemCommands(plugin);
        bind("gemstone", gemCommands::gemstone);

        ExpirationCommands expirationCommands = new ExpirationCommands(plugin);
        bind("expire", expirationCommands::expire);

        ConsumableCommands consumableCommands = new ConsumableCommands(plugin);
        bind("consume", consumableCommands::consume);

        ParticleCommands particleCommands = new ParticleCommands(plugin);
        bind("particle", particleCommands::particle);
        bind("unparticle", particleCommands::removeParticle);

        TooltipCommands tooltipCommands = new TooltipCommands(plugin);
        bind("tooltip", tooltipCommands::tooltip);

        PassiveCommands passiveCommands = new PassiveCommands(plugin);
        bind("passive", passiveCommands::passive);

        var templates = new org.ThienNguyen.feature.template.TemplateCommands(plugin);
        bind("template", templates::create);
        var journey = new org.ThienNguyen.feature.journey.JourneyCommands(plugin);
        for (String verb : org.ThienNguyen.feature.journey.JourneyCommands.VERBS) bind(verb,journey::run);
        bind("roll", new org.ThienNguyen.feature.roll.Identification(plugin)::command);
        bind("reforge", templates::reforge);
        bind("set", templates::set);
        bind("history", ItemHistory::show);
        bind("socket", org.ThienNguyen.feature.gem.SocketMenu::open);
        var elementTools = new org.ThienNguyen.feature.element.engine.ElementTools(plugin);
        bind("elements", elementTools::show);
        bind("codex", elementTools::show);
        bind("shield", elementTools::shield);
        bind("elementdebug", elementTools::debug);
        bind("validate", org.ThienNguyen.core.config.ConfigValidator::run);
        routes.put("sync", new StationCommand(plugin, plugin.getStationDatabase()));
    }

    private void bind(String name, BiConsumer<CommandSender, String[]> action) {
        CommandExecutor handler = (sender, command, label, args) -> {
            action.accept(sender, args);
            return true;
        };
        if (routes.putIfAbsent(name, handler) != null) {
            throw new IllegalArgumentException("Duplicate MyItem subcommand: " + name);
        }
    }

    static boolean allowed(CommandSender sender, String name) {
        if (sender.hasPermission("myitem.admin")) return true;
        if (name.equals("help")) return true;
        if (name.equals("legacy")) return sender.hasPermission("myitem.delete");
        if (CommandSyntax.BASIC.containsKey(name)) return sender.hasPermission("myitem." + CommandSyntax.BASIC.get(name));
        if (name.equals("owner") || name.equals("effect"))
            return CommandSyntax.GROUPS.get(name).values().stream().anyMatch(verb -> allowed(sender,verb));
        if (Set.of("storage","create","list","browse","get").contains(name)) return sender.hasPermission("myitem.storage");
        if (name.equals("give")) return sender.hasPermission("myitem.give") || sender.hasPermission("myitem.storage");
        String permission = switch (name) {
            case "trans" -> "transfer";
            case "codex" -> "elements";
            default -> name;
        };
        return sender.hasPermission("myitem." + permission);
    }

    static boolean tierAllowed(CommandSender sender,String action) {
        return tierAllowed(action,sender::hasPermission);
    }
    static boolean tierAllowed(String action,java.util.function.Predicate<String> has) {
        if (has.test("myitem.admin") || has.test("myitem.tiers.admin") || has.test("myitem.tiers")) return true;
        String permission = switch (action.toLowerCase(Locale.ROOT)) {
            case "info", "list", "reroll" -> action.toLowerCase(Locale.ROOT);
            default -> "set";
        };
        return has.test("myitem.tiers."+permission);
    }
    static boolean permitted(CommandSender sender,String[] args,boolean viaStorage) {
        String name = args.length == 0 ? "help" : args[0].toLowerCase(Locale.ROOT);
        if (viaStorage && !storageAccess(sender)) return false;
        if (name.equals("tiers")) return tierAllowed(sender,args.length>1 ? args[1] : "list");
        if (viaStorage && name.equals("edit") && args.length==1) return false;
        if ((name.equals("save") || name.equals("delete")) && (viaStorage || !CommandSyntax.legacy(args))) return storageAccess(sender);
        if (name.equals("edit") && args.length>1 && !storageAccess(sender)) return false;
        if (name.equals("storage") && args.length>1 && args[1].equalsIgnoreCase("import") && !allowed(sender,"load")) return false;
        return allowed(sender,name);
    }
    static boolean storageAccess(CommandSender sender) {
        return sender.hasPermission("myitem.admin") || sender.hasPermission("myitem.storage");
    }
    static boolean visible(CommandSender sender, String verb) {
        if (verb.equals("tiers")) return java.util.List.of("info","list","set","reroll").stream().anyMatch(a -> tierAllowed(sender,a));
        return allowed(sender,verb) || (Set.of("save","delete").contains(verb) && storageAccess(sender))
                || (CommandSyntax.GROUPS.containsKey(verb) && CommandSyntax.GROUPS.get(verb).values().stream().anyMatch(v -> allowed(sender,v)));
    }
    Set<String> names() {
        return Collections.unmodifiableSet(routes.keySet());
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, @NotNull String[] args) {
        boolean viaStorage = args.length > 0 && args[0].equalsIgnoreCase("storage");
        args = CommandSyntax.expand(args);
        String name = args.length == 0 ? "help" : args[0].toLowerCase(Locale.ROOT);
        boolean legacy = !viaStorage && CommandSyntax.legacy(args);
        if (!permitted(sender,args,viaStorage)) { sender.sendMessage("§cBạn không có quyền dùng lệnh này."); return true; }
        if (legacy && !name.equals("load")) {
            if (name.equals("save")) databaseCommands.save(sender,args);
            else databaseCommands.delete(sender,args);
            return true;
        }
        CommandExecutor handler = routes.get(name);
        if (handler == null) {
            CommandHelp.send(sender, 1);
            return true;
        }
        if (sender instanceof org.bukkit.entity.Player player && TRACKED.contains(name)) {
            var before = player.getInventory().getItemInMainHand().clone();
            boolean handled = handler.onCommand(sender, command, label, args);
            String details = String.join(" ", args);
            ItemHistory.changed(player, before, "/mi " + details.substring(0, Math.min(96, details.length())));
            return handled;
        }
        return handler.onCommand(sender, command, label, args);
    }
}
