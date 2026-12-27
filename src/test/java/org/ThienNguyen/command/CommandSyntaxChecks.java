package org.ThienNguyen.command;

import java.util.Arrays;
import org.ThienNguyen.feature.lore.LoreCommands;

public final class CommandSyntaxChecks {
    private static void check(String input, String expected) {
        var args = input.split(" ");
        if (!Arrays.equals(CommandSyntax.expand(args),expected.split(" "))) throw new AssertionError(input);
    }
    public static void main(String[] args) {
        var reader = java.util.Set.of("myitem.tiers.info","myitem.tiers.list");
        for (var action : java.util.List.of("list","info","add","none","refresh","random","reroll")) {
            boolean allowed = MyItemRouter.tierAllowed(action,reader::contains);
            if (allowed != reader.contains("myitem.tiers."+action)) throw new AssertionError("tier permission "+action);
            if (!MyItemRouter.tierAllowed(action,"myitem.tiers.admin"::equals)) throw new AssertionError("tier admin");
        }
        if (MyItemRouter.tierAllowed("reroll","myitem.tiers.set"::equals) || MyItemRouter.tierAllowed("legend","myitem.tiers.reroll"::equals))
            throw new AssertionError("tier roles overlap");
        if (!MyItemRouter.tierAllowed("add","myitem.tiers.set"::equals)
                || MyItemRouter.tierAllowed("add","myitem.tiers.reroll"::equals)) throw new AssertionError("tiers add permission");
        for (String input : new String[]{"tiers add legend", "tiers ADD Custom_1", "tiers info", "tiers refresh",
                "tiers reroll", "tiers none", "tiers random", "tiers list", "tiers"}) {
            if (!LoreCommands.validTierArgs(CommandSyntax.expand(input.split(" ")))) throw new AssertionError(input);
        }
        for (String input : new String[]{"tiers legend", "tiers add", "tiers add legend extra", "tiers reroll legend", "tiers none legend"}) {
            if (LoreCommands.validTierArgs(CommandSyntax.expand(input.split(" ")))) throw new AssertionError(input);
        }
        check("owner add Alex","owner-tag Alex");
        check("OWNER REMOVE Steve","del-tag Steve");
        check("effect debuff poison 2","debuff poison 2");
        check("skill add Script TEST RIGHT_CLICK 5 2","skill Script TEST RIGHT_CLICK 5 2");
        check("skill remove TEST","unskill TEST");
        check("particle remove","unparticle");
        check("upgrade transfer","trans");
        check("upgrade gem 1 Alex 3","givegem 1 Alex 3");
        check("storage load SWORD EMBER","get SWORD EMBER");
        check("storage save SWORD EMBER confirm","save SWORD EMBER confirm");
        check("storage import SWORD EMBER","storage import SWORD EMBER");
        check("reload storage","storage reload");
        check("give SWORD EMBER Alex 3","give SWORD EMBER Alex 3");
        for (String input : new String[]{"save old","delete old","load old Alex"})
            if (!CommandSyntax.legacy(input.split(" "))) throw new AssertionError(input);
        for (String input : new String[]{"save SWORD EMBER","delete SWORD EMBER confirm","get SWORD EMBER"})
            if (CommandSyntax.legacy(input.split(" "))) throw new AssertionError(input);
        System.out.println("CommandSyntaxChecks passed: grouped verbs, arguments, storage and legacy routing");
    }
}
