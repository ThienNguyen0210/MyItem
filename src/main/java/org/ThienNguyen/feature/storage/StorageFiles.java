package org.ThienNguyen.feature.storage;

import java.io.IOException;
import java.nio.file.*;
import java.util.*;
import java.util.regex.Pattern;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;

/** A type maps to exactly one file, including on case-sensitive servers. */
final class StorageFiles {
    private static final Pattern TOKEN = Pattern.compile("[a-zA-Z0-9_-]{1,64}");
    private static final Pattern DEVICE = Pattern.compile("(?i)con|prn|aux|nul|com[1-9]|lpt[1-9]");
    private final Path root;
    StorageFiles(Path root) { this.root = root; }
    static void validate(String type, String id) {
        if (!TOKEN.matcher(type).matches() || DEVICE.matcher(type).matches() || !TOKEN.matcher(id).matches())
            throw new IllegalArgumentException("TYPE và ID: dùng 1–64 ký tự A-Z, a-z, 0-9, _ hoặc -.");
    }
    Map<String,Path> index() throws IOException {
        Files.createDirectories(root);
        var files = new TreeMap<String,Path>(String.CASE_INSENSITIVE_ORDER);
        try (var listing = Files.newDirectoryStream(root, "*.yml")) {
            for (Path file : listing) {
                if (!Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS)) continue;
                String name = file.getFileName().toString();
                String type = name.substring(0,name.length()-4);
                if (files.putIfAbsent(type,file) != null) throw new IOException("Trùng TYPE: " + type);
            }
        }
        return files;
    }
    Path resolve(String type) throws IOException {
        validate(type,"id");
        Path file = index().getOrDefault(type,root.resolve(type+".yml"));
        if (Files.isSymbolicLink(file)) throw new IOException("Không hỗ trợ liên kết: " + type);
        return file;
    }
    static YamlConfiguration load(Path file) throws IOException {
        var yaml = new YamlConfiguration();
        if (Files.exists(file)) {
            try { yaml.load(file.toFile()); }
            catch (InvalidConfigurationException e) { throw new IOException(file.getFileName()+": "+e.getMessage(),e); }
        } else {
            yaml.options().setHeader(List.of("MyItem • Mỗi khóa đầu dòng là một ID vật phẩm.",
                    "Sửa bằng /mi edit <type> <id>, sau đó /mi save <type> <id> confirm.",
                    "Sau khi chỉnh YAML, dùng /mi storage reload."));
        }
        var seen = new TreeSet<String>(String.CASE_INSENSITIVE_ORDER);
        for (String id : yaml.getKeys(false)) {
            if (!seen.add(id)) throw new IOException(file.getFileName()+": trùng ID " + id);
        }
        return yaml;
    }
    static String existing(YamlConfiguration yaml, String id) {
        for (String name : yaml.getKeys(false)) if (name.equalsIgnoreCase(id)) return name;
        return null;
    }
    static void commit(Path file, YamlConfiguration yaml) throws IOException {
        Path temp = Files.createTempFile(file.getParent(),".myitem-", ".tmp");
        try {
            yaml.save(temp.toFile());
            load(temp);
            try { Files.move(temp,file,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING); }
            catch (AtomicMoveNotSupportedException unsupported) { Files.move(temp,file,StandardCopyOption.REPLACE_EXISTING); }
        } finally { Files.deleteIfExists(temp); }
    }
}
