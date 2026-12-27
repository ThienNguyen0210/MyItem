package org.ThienNguyen.feature.storage;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.function.Function;

/** Install bundled examples only once. A pre-existing category belongs to the server. */
final class StorageSamples {
    static final List<String> TYPES = List.of(
            "AXE", "BOOTS", "BOW", "BRACELET", "CHESTPLATE",
            "CROSSBOW", "DAGGER", "HELMET", "LEGGINGS", "MACE",
            "MATERIAL", "MYSTERY", "NECKLACE", "RING", "SHIELD",
            "STAFF", "SWORD", "TOOL", "TRIDENT");

    private StorageSamples() {}

    static void install(Path folder, Function<String,InputStream> resources) throws IOException {
        Path marker = folder.resolve(".samples-v1");
        if (Files.exists(marker)) return;
        var existing = new StorageFiles(folder).index();
        for (String type : TYPES) {
            if (existing.containsKey(type)) continue;
            String name = type + ".yml";
            try (var in = resources.apply("items/" + name)) {
                if (in == null) throw new IOException("Missing items/" + name);
                // Validate the complete copy before publishing. Never replace a server file.
                Path temp = Files.createTempFile(folder, ".sample-", ".tmp");
                try {
                    Files.write(temp, in.readAllBytes());
                    StorageFiles.load(temp);
                    Files.move(temp, folder.resolve(name));
                } finally {
                    Files.deleteIfExists(temp);
                }
            }
        }
        Files.createFile(marker);
    }
}
