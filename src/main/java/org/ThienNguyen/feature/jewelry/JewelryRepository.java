package org.ThienNguyen.feature.jewelry;

import java.io.*;
import java.sql.*;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.IntPredicate;
import org.ThienNguyen.Main;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.io.BukkitObjectInputStream;
import org.bukkit.util.io.BukkitObjectOutputStream;

/** SQLite persistence only. GUI placeholders and the player cache belong to the caller. */
final class JewelryRepository {
    private final File database;

    JewelryRepository(Main plugin) {
        this(new File(plugin.getDataFolder(),"jewelry.db"));
    }
    JewelryRepository(File database) {
        this.database = database;
    }

    private Connection getConnection() throws SQLException {
        Connection connection = DriverManager.getConnection("jdbc:sqlite:" + database);
        try (Statement stmt = connection.createStatement()) {
            stmt.execute("""
                CREATE TABLE IF NOT EXISTS jewelry (
                    uuid TEXT NOT NULL,
                    slot_key TEXT NOT NULL,
                    item_data TEXT NOT NULL,
                    PRIMARY KEY (uuid, slot_key)
                )
                """);
            return connection;
        } catch (SQLException failure) {
            connection.close();
            throw failure;
        }
    }

    Map<Integer, ItemStack> load(UUID uuid, IntPredicate validSlot) throws SQLException {
        Map<Integer, ItemStack> loaded = new HashMap<>();
        String sql = "SELECT slot_key, item_data FROM jewelry WHERE uuid = ?";
        try (Connection connection = getConnection(); PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, uuid.toString());
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    int slot;
                    try {
                        slot = Integer.parseInt(rows.getString("slot_key"));
                    } catch (NumberFormatException invalidSlot) {
                        continue;
                    }
                    if (validSlot.test(slot)) loaded.put(slot, deserializeItem(rows.getString("item_data")));
                }
            }
        }
        return loaded;
    }

    void save(UUID uuid, Map<Integer, ItemStack> items, java.util.Set<Integer> managed) throws SQLException {
        try (Connection connection = getConnection()) {
            if (!managed.containsAll(items.keySet())) throw new SQLException("Unexpected jewelry slot");
            connection.setAutoCommit(false);
            try (PreparedStatement delete = connection.prepareStatement("DELETE FROM jewelry WHERE uuid = ? AND slot_key = ?");
                 PreparedStatement insert = connection.prepareStatement(
                         "INSERT INTO jewelry (uuid, slot_key, item_data) VALUES (?, ?, ?)")) {
                delete.setString(1, uuid.toString());
                for (int slot : managed) {
                    delete.setString(2, Integer.toString(slot));
                    delete.addBatch();
                }
                delete.executeBatch();
                for (var entry : items.entrySet()) {
                    insert.setString(1, uuid.toString());
                    insert.setString(2, entry.getKey().toString());
                    insert.setString(3, serializeItem(entry.getValue()));
                    insert.addBatch();
                }
                insert.executeBatch();
                connection.commit();
            } catch (SQLException | RuntimeException failure) {
                connection.rollback();
                throw failure;
            }
        }
    }

    private static String serializeItem(ItemStack item) throws SQLException {
        if (item == null || item.getType().isAir()) return "";
        try (ByteArrayOutputStream baos = new ByteArrayOutputStream();
             BukkitObjectOutputStream oos = new BukkitObjectOutputStream(baos)) {
            oos.writeObject(item);
            return Base64.getEncoder().encodeToString(baos.toByteArray());
        } catch (IOException e) {
            throw new SQLException("Could not serialize jewelry item", e);
        }
    }
    private static ItemStack deserializeItem(String base64) throws SQLException {
        if (base64 == null || base64.isEmpty()) throw new SQLException("Empty jewelry record");
        try (ByteArrayInputStream bais = new ByteArrayInputStream(Base64.getDecoder().decode(base64));
             BukkitObjectInputStream ois = new BukkitObjectInputStream(bais)) {
            var decoded = (ItemStack) ois.readObject();
            if (decoded == null || decoded.getType().isAir()) throw new IOException("Invalid item");
            return decoded;
        } catch (Exception e) {
            throw new SQLException("Corrupt jewelry data; refusing to overwrite", e);
        }
    }
}
