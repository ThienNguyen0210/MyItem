package org.ThienNguyen.command;

import java.util.Objects;
import org.ThienNguyen.Main;
import org.ThienNguyen.feature.itemedit.AttributeCommand;
import org.ThienNguyen.feature.itemedit.BasicItemCommands;
import org.ThienNguyen.feature.itemedit.ItemFlagCommand;
import org.ThienNguyen.feature.itemedit.ModelMaterialCommands;
import org.ThienNguyen.feature.jewelry.JewelryCommand;
import org.ThienNguyen.feature.passive.editor.PassiveEditorCommand;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.PluginCommand;
import org.bukkit.command.TabCompleter;

public final class CommandRegistry {
    private final Main plugin;

    public CommandRegistry(Main plugin) {
        this.plugin = plugin;
    }

    public void registerAll() {
        MyItemRouter root = new MyItemRouter(plugin);
        register("myitem", root).setTabCompleter(new MyItemTabCompleter(root.names()));
        register("elements", new org.ThienNguyen.feature.element.engine.ElementTools(plugin));
        register("rpginv", new JewelryCommand(plugin));
        register("passiveeditor", new PassiveEditorCommand());

        BasicItemCommands essentials = new BasicItemCommands();
        register("setname", essentials);
        register("setlore", essentials);
        register("unbreaking", essentials);

        ModelMaterialCommands model = new ModelMaterialCommands();
        register("setmodel", model);
        register("material", model);
        register("attribute", new AttributeCommand());
        register("itemflag", new ItemFlagCommand());
    }

    private PluginCommand register(String name, CommandExecutor handler) {
        PluginCommand command = Objects.requireNonNull(plugin.getCommand(name), "Missing command in plugin.yml: " + name);
        if (java.util.Set.of("setname", "setlore", "unbreaking", "setmodel", "material", "attribute", "itemflag", "rpginv").contains(name)) {
            command.setExecutor((sender, cmd, label, args) -> {
                if (!(sender instanceof org.bukkit.entity.Player player)) return handler.onCommand(sender, cmd, label, args);
                var before = player.getInventory().getItemInMainHand().clone();
                boolean handled = handler.onCommand(sender, cmd, label, args);
                org.ThienNguyen.feature.history.ItemHistory.changed(player, before, "/" + name);
                return handled;
            });
        } else command.setExecutor(handler);
        if (handler instanceof TabCompleter completer) command.setTabCompleter(completer);
        return command;
    }
}
