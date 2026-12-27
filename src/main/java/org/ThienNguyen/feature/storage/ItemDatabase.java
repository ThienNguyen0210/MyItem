package org.ThienNguyen.feature.storage;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.io.BukkitObjectInputStream;
import org.bukkit.util.io.BukkitObjectOutputStream;
import org.yaml.snakeyaml.external.biz.base64Coder.Base64Coder;

public class ItemDatabase {
    private Connection connection;
    private List<String> knownIds;
    // Bounded cache used by loot only; never share a mutable ItemStack with the recipient.
    private final java.util.Map<String,java.util.Optional<ItemStack>> loot = new java.util.LinkedHashMap<>(128,0.75f,true) {
        @Override protected boolean removeEldestEntry(java.util.Map.Entry<String,java.util.Optional<ItemStack>> eldest) {
            return size() > 512;
        }
    };
    public ItemStack lootItem(String id) {
        if (connection == null) return null;
        return loot.computeIfAbsent(id, key -> java.util.Optional.ofNullable(loadItem(key)))
                .map(ItemStack::clone).orElse(null);
    }
    public void prepareLoot(java.util.Set<String> ids) {
        knownIds = null;
        loot.clear();
        if (connection == null || ids.isEmpty()) return;
        // Preload only referenced items. Larger lists fall back to the bounded on-demand cache.
        for (String id : ids) {
            if (loot.size() >= 512) break;
            loot.put(id,java.util.Optional.ofNullable(loadItem(id)));
        }
    }
    public ItemDatabase(String path) {
        try {
            connection = DriverManager.getConnection("jdbc:sqlite:" + path);
            createTable();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }
    private void createTable() {
        String sql = "CREATE TABLE IF NOT EXISTS saved_items (id TEXT PRIMARY KEY, data TEXT);";
        try (Statement stmt = connection.createStatement()) {
            stmt.execute(sql);
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }
    public boolean saveItem(String id, ItemStack item) throws SQLException {
        if (item == null || item.getType().isAir()) throw new SQLException("No item supplied");
        String encodedItem = itemStackToBase64(item);
        if (connection == null || encodedItem.isBlank()) throw new SQLException("Cannot serialize or connect to saved_items");
        String sql = "INSERT OR REPLACE INTO saved_items(id, data) VALUES(?, ?);";
        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setString(1, id);
            pstmt.setString(2, encodedItem);
            if (pstmt.executeUpdate()!=1) return false;
            loot.remove(id);
            knownIds = null;
            return true;
        }
    }
    public ItemStack loadItem(String id) {
        if (connection == null) return null;
        String sql = "SELECT data FROM saved_items WHERE id = ?;";
        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setString(1, id);
            ResultSet rs = pstmt.executeQuery();
            if (rs.next()) {
                return itemStackFromBase64(rs.getString("data"));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }
    /**
     * Phương thức xóa vật phẩm (Khắc phục lỗi cannot find symbol deleteItem)
     */
    public boolean deleteItem(String id) throws SQLException {
        if (connection == null) throw new SQLException("Database unavailable");
        String sql = "DELETE FROM saved_items WHERE id = ?;";
        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setString(1, id);
            if (pstmt.executeUpdate()!=1) return false;
            loot.remove(id);
            knownIds = null;
            return true;
        }
    }
    public List<String> getAllIds() {
        if (knownIds != null) return knownIds;
        if (connection == null) return List.of();
        List<String> ids = new ArrayList<>();
        String sql = "SELECT id FROM saved_items;";
        try (Statement stmt = connection.createStatement(); ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) ids.add(rs.getString("id"));
        } catch (SQLException e) {
            e.printStackTrace();
        }
        knownIds = List.copyOf(ids);
        return knownIds;
    }
    /**
     * Phương thức đóng kết nối (Khắc phục lỗi liên quan đến biến connection trong Main)
     */
    public void closeConnection() {
        try {
            if (connection != null && !connection.isClosed()) {
                connection.close();
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }
    private String itemStackToBase64(ItemStack item) {
        try (ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
             BukkitObjectOutputStream dataOutput = new BukkitObjectOutputStream(outputStream)) {
            dataOutput.writeObject(item);
            dataOutput.flush();
            return Base64Coder.encodeLines(outputStream.toByteArray());
        } catch (Exception e) {
            return "";
        }
    }
    private ItemStack itemStackFromBase64(String data) {
        try (ByteArrayInputStream inputStream = new ByteArrayInputStream(Base64Coder.decodeLines(data));
             BukkitObjectInputStream dataInput = new BukkitObjectInputStream(inputStream)) {
            return (ItemStack) dataInput.readObject();
        } catch (Exception e) {
            return null;
        }
    }
}
