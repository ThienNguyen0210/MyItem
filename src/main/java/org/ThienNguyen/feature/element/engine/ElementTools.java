package org.ThienNguyen.feature.element.engine;

import java.util.*;
import org.ThienNguyen.Main;
import org.ThienNguyen.core.config.PluginConfigs.Key;
import org.bukkit.Bukkit;
import org.bukkit.command.*;
import org.bukkit.entity.*;

public final class ElementTools implements TabExecutor {
    private final Main plugin;
    public ElementTools(Main plugin) { this.plugin=plugin; }
    public void show(CommandSender sender,String[] args) {
        if (!(sender instanceof Player player)) { sender.sendMessage("Players only"); return; }
        try { new ElementMenus(plugin,player).open(args[0].equalsIgnoreCase("codex"),0); }
        catch (IllegalArgumentException ex) { player.sendMessage("§celements/gui.yml: "+ex.getMessage()); }
    }
    @Override public boolean onCommand(CommandSender sender,Command command,String label,String[] args) {
        if (args.length>0 && !args[0].equalsIgnoreCase("codex")) return false;
        show(sender,args.length==0?new String[]{"elements"}:args);
        return true;
    }
    @Override public List<String> onTabComplete(CommandSender sender,Command command,String label,String[] args) {
        return args.length==1 && "codex".startsWith(args[0].toLowerCase(Locale.ROOT))?List.of("codex"):List.of();
    }
    private LivingEntity target(CommandSender sender,String id) {
        if (id.equalsIgnoreCase("self")) return sender instanceof Player p?p:null;
        if (id.equalsIgnoreCase("target") && sender instanceof Player player) {
            int range=Math.clamp(plugin.config(Key.ELEMENT_GUI).getInt("debug.range",24),1,64);
            return player.getTargetEntity(range) instanceof LivingEntity entity?entity:null;
        }
        return Bukkit.getPlayerExact(id);
    }
    public void shield(CommandSender sender,String[] args) {
        if (args.length<2 || !plugin.elements().shields().contains(args[1])) {
            sender.sendMessage("/mi shield <id> [self|target|player] "+plugin.elements().shields()); return;
        }
        var entity=target(sender,args.length>2?args[2]:"self");
        if (entity==null || !plugin.elements().grantShield(entity,args[1])) { sender.sendMessage("§cKhông thể cấp khiên.");return; }
        sender.sendMessage("§a"+entity.getName()+" • "+args[1]+" • "+plugin.elements().snapshot(entity).shieldHp());
    }
    public void debug(CommandSender sender,String[] args) {
        String id=args.length>1?args[1]:"self";
        if (sender instanceof Player player && (id.equalsIgnoreCase("on")||id.equalsIgnoreCase("off"))) {
            plugin.elements().debug(player,id.equalsIgnoreCase("on"));
            sender.sendMessage("§6MyItem • trace: "+id);return;
        }
        var entity=target(sender,id);
        if (entity==null) {sender.sendMessage("/mi elementdebug [on|off|self|target|player]");return;}
        var data=plugin.elements().snapshot(entity);
        sender.sendMessage("§6"+entity.getName()+" §7• aura="+data.auras()+" status="+data.statuses());
        sender.sendMessage("§7buildup="+data.buildup()+" shield="+data.shield()+" "+data.shieldHp());
        sender.sendMessage("§7points="+data.resonancePoints()+" tiers="+data.activeTiers());
    }
}
