package org.ThienNguyen.feature.storage;

import java.io.IOException;
import java.nio.file.*;
import java.util.*;

public final class StorageChecks {
    static void check(boolean ok, String reason) { if (!ok) throw new AssertionError(reason); }
    private static void samples(Path root) throws Exception {
        var resources = StorageChecks.class.getClassLoader();
        StorageSamples.install(root, resources::getResourceAsStream);
        var files = new StorageFiles(root).index();
        var layout=StorageFiles.load(Path.of("src/main/resources/lore/storage.yml"));
        org.ThienNguyen.feature.lore.StorageCard.validate(layout);
        var names = new HashSet<String>();
        var stats = new HashSet<String>();
        // Storage contains the actual PDC names (e.g. critical_damage_reduction), not command aliases.
        for (var stat : org.ThienNguyen.feature.stats.StatEditor.TYPES)
            stats.add(org.ThienNguyen.feature.roll.RollRules.dataKey(stat));
        var jewelry = StorageFiles.load(Path.of("src/main/resources/config/items/jewelry.yml"));
        var tiers = new org.ThienNguyen.feature.tier.TierRules(StorageFiles.load(Path.of("src/main/resources/lore/tiers.yml")));
        var elements = StorageFiles.load(Path.of("src/main/resources/config/combat/elements.yml"));
        var roll = new org.ThienNguyen.feature.roll.RollRules(StorageFiles.load(Path.of("src/main/resources/config/items/roll.yml")));
        int count = 0, hidden = 0;
        for (String type : StorageSamples.TYPES) {
            var cfg = StorageFiles.load(files.get(type));
            for (String id : cfg.getKeys(false)) {
                StorageFiles.validate(type,id);
                String prefix = id + ".";
                check("storage_rpg".equals(cfg.getString(prefix+"lore-format")),id+" layout");
                var fields = new HashMap<String,String>();
                for (var key : List.of("accent","title","subtitle","seal","grade")) {
                    var text=cfg.getString(prefix+"card."+key,"");
                    check(!text.isBlank(),id+key);
                    fields.put(key,text);
                }
                var story=cfg.getStringList(prefix+"lore");
                var lines=org.ThienNguyen.feature.lore.StorageCard.render(layout,fields,token -> switch(token) {
                    case "lore" -> story;
                    case "stats" -> List.of("Damage: ??");
                    case "tier" -> List.of("REAL TIER");
                    default -> List.of();
                });
                check(lines.stream().filter(l -> l.contains("REAL TIER")).count()==1 && Collections.frequency(lines,"Damage: ??")==1,id+" live sections");
                check(lines.stream().noneMatch(l -> l.contains("{") || l.contains("Kỹ Năng")), id+" empty sections");
                String seal=fields.get("seal");
                check(lines.getLast().contains(seal.equalsIgnoreCase(fields.get("subtitle")) ? "Kết Thúc" : seal),id+" seal");
                var simple=org.ThienNguyen.feature.lore.StorageCard.render(layout,fields,token -> List.of());
                check(simple.stream().anyMatch(l -> l.contains(fields.get("grade").substring(2))),id+" fallback grade");
                check(simple.stream().noneMatch(l -> l.contains("Chỉ Số") || l.contains("{")), id+" material card");
                check(names.add(cfg.getString(prefix+"name")) && cfg.isList(prefix+"lore"),id);
                check(org.ThienNguyen.core.compat.PaperNames.material(cfg.getString(prefix+"material")) != null,id);
                var el = cfg.getConfigurationSection(prefix+"element");
                if (el != null) for (String key : el.getKeys(false))
                    check(elements.contains(key.replaceFirst("^def_", "").toUpperCase(Locale.ROOT)) && el.getInt(key)>0,id+key);
                var section = cfg.getConfigurationSection(prefix+"stats");
                if (section != null) {
                    check(cfg.getBoolean(prefix+"auto-lore"),id+" auto-lore");
                    for (String key : section.getKeys(false)) {
                        if (org.ThienNguyen.feature.roll.RollRules.mask(section.get(key))) continue;
                        if (key.startsWith("slot_")) check(section.contains(key.substring(5)),id+key);
                        else if (key.equals("jewelry_type")) check(jewelry.contains("jewelry.slots."+section.getString(key)),id+" jewelry slot");
                        else if (key.equals("item_tier_id")) {
                            var tier = tiers.require(section.getString(key));
                            check(tiers.decode(tier,section.getString("tier_affixes_v1")).size()==tier.count(),id+" tier");
                        } else if (!Set.of("tier_affixes_v1","item_set").contains(key))
                            check(stats.contains(key) && section.getDouble(key)>0,id+key);
                    }
                }
                if (type.equals("MYSTERY")) {
                    check(!roll.fromConfig(cfg.getConfigurationSection(id)).isEmpty(),id);
                    hidden++;
                }
                count++;
            }
        }
        check(files.size()==19 && count==160 && hidden==8,"sample pack count");
        Files.delete(files.get("SWORD"));
        StorageSamples.install(root,resources::getResourceAsStream);
        check(!Files.exists(files.get("SWORD")),"deleted samples must stay deleted");
        Files.delete(root.resolve(".samples-v1"));
        Files.writeString(root.resolve("sword.yml"),"CUSTOM:\n  material: STONE\n");
        StorageSamples.install(root,resources::getResourceAsStream);
        check(StorageFiles.load(root.resolve("sword.yml")).getKeys(false).equals(Set.of("CUSTOM")),"existing category overwritten");
        System.out.println("Storage samples passed: 160 IDs, 160 lore cards, 19 categories, 8 identification items, tiers, elements, install and preservation");
    }
    public static void main(String[] args) throws Exception {
        Path root = Files.createTempDirectory("myitem-check-");
        try {
            samples(root.resolve("samples"));
            var store = new StorageFiles(root);
            for (String bad : List.of("..","../item","sword/rare","A.B","a\\b","NUL","", "a".repeat(65))) {
                try { store.resolve(bad); throw new AssertionError(bad); }
                catch (IllegalArgumentException expected) { /* expected */ }
            }
            Path sword = store.resolve("SWORD");
            var yaml = StorageFiles.load(sword);
            yaml.set("EMBER.material","DIAMOND_SWORD");
            yaml.set("EMBER.stats.damage",52.5);
            yaml.set("EMBER.stats.range_damage","50:55:0");
            yaml.set("EMBER.stats.item_tier_id","epic");
            yaml.set("EMBER.enchants.minecraft:sharpness",4);
            yaml.set("EMBER.lore",List.of("&6Kiếm", "&7Sát thương: 50->55"));
            yaml.set("ICE.material","IRON_SWORD");
            StorageFiles.commit(sword,yaml);
            check(store.resolve("sword").equals(sword),"case preserved");
            var roundtrip = StorageFiles.load(sword);
            check(StorageFiles.existing(roundtrip,"ember").equals("EMBER"),"case insensitive ID");
            check(roundtrip.getDouble("EMBER.stats.damage")==52.5 && roundtrip.getString("EMBER.stats.range_damage").equals("50:55:0"),"range");
            check(roundtrip.getInt("EMBER.enchants.minecraft:sharpness")==4 && roundtrip.getStringList("EMBER.lore").size()==2,"enchant and lore");
            var other = store.resolve("AXE");
            var axe = StorageFiles.load(other);
            axe.set("EMBER.material","IRON_AXE");
            StorageFiles.commit(other,axe);
            check(store.index().size()==2,"independent types");
            roundtrip.set("EMBER",null);
            StorageFiles.commit(sword,roundtrip);
            check(!StorageFiles.load(sword).contains("EMBER") && StorageFiles.load(sword).contains("ICE") && StorageFiles.load(other).contains("EMBER"),"isolated deletion");
            var duplicate = StorageFiles.load(sword);
            duplicate.set("ice.material","STONE");
            try { StorageFiles.commit(sword,duplicate); throw new AssertionError("case collision"); }
            catch (IOException expected) { /* old file is preserved */ }
            check(StorageFiles.load(sword).getKeys(false).equals(Set.of("ICE")),"failed commit changed original");
            Files.writeString(other,"BROKEN: [");
            try { StorageFiles.load(other); throw new AssertionError("malformed config"); }
            catch (IOException expected) { /* expected */ }
            System.out.println("StorageChecks passed: YAML roundtrip, case, isolation, invalid names, rollback");
        } finally {
            try (var paths = Files.walk(root)) {
                for (Path p : paths.sorted(Comparator.reverseOrder()).toList()) Files.deleteIfExists(p);
            }
        }
    }
}
