package org.ThienNguyen.command;

import java.util.*;

/** Expand grouped verbs before both permission checks and tab completion. */
final class CommandSyntax {
    private CommandSyntax() {}
    static final Map<String,String> BASIC = Map.of(
            "name","setname", "lore","setlore", "model","setmodel", "material","material",
            "attribute","attribute", "flag","itemflag", "unbreakable","unbreaking");
    static final Map<String,Map<String,String>> GROUPS = Map.of(
            "owner", Map.of("add","owner-tag", "remove","del-tag"),
            "skill", Map.of("add","skill", "remove","unskill"),
            "particle", Map.of("add","particle", "remove","unparticle"),
            "effect", Map.of("buff","buff", "debuff","debuff"),
            "upgrade", Map.of("transfer","trans", "gem","givegem", "amulet","giveamulet"));
    static String[] expand(String[] args) {
        if (args.length < 2) return args;
        String root = args[0].toLowerCase(Locale.ROOT);
        if (root.equals("reload") && args.length == 2 && args[1].equalsIgnoreCase("storage"))
            return new String[]{"storage","reload"};
        if (root.equals("storage")) {
            String action = args[1].toLowerCase(Locale.ROOT);
            if (Set.of("save","load","delete","browse","edit","get","give","list","create").contains(action)) {
                String[] out = Arrays.copyOfRange(args,1,args.length);
                out[0] = action.equals("load") ? "get" : action;
                return out;
            }
        }
        var group = GROUPS.get(root);
        if (group == null) return args;
        var route = group.get(args[1].toLowerCase(Locale.ROOT));
        if (route == null) return args;
        var out = Arrays.copyOfRange(args,1,args.length);
        out[0] = route;
        return out;
    }
    static boolean legacy(String[] args) {
        if (args.length < 2) return false;
        return switch (args[0].toLowerCase(Locale.ROOT)) {
            case "load" -> true;
            case "save", "delete" -> args.length == 2;
            default -> false;
        };
    }
}
