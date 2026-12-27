package org.ThienNguyen.feature.storage;

import java.nio.file.*;
import java.sql.*;

/** Run separately with the SQLite JDBC driver used by Paper. No live player data. */
public final class SQLiteChecks {
    public static void main(String[] args) throws Exception {
        var file = Files.createTempFile("myitem-sqlite-", ".db");
        var db = new ItemDatabase(file.toString());
        try (var check = DriverManager.getConnection("jdbc:sqlite:"+file); var sql = check.createStatement()) {
            sql.executeUpdate("INSERT INTO saved_items VALUES ('old','original')");
            if (!db.getAllIds().contains("old")) throw new AssertionError("missing original");
            try { db.saveItem("old",null); throw new AssertionError("accepted null item"); }
            catch (SQLException expected) { /* must reject before replacing a good row */ }
            if (db.deleteItem("missing")) throw new AssertionError("false positive");
            sql.execute("CREATE TRIGGER protect BEFORE DELETE ON saved_items BEGIN SELECT RAISE(ABORT,'locked'); END");
            try { db.deleteItem("old"); throw new AssertionError("swallowed SQL error"); }
            catch (SQLException expected) { /* rejected by SQLite */ }
            try (var result = sql.executeQuery("SELECT data FROM saved_items WHERE id='old'")) {
                if (!result.next() || !"original".equals(result.getString(1))) throw new AssertionError("data lost");
            }
            sql.execute("DROP TRIGGER protect");
            if (!db.deleteItem("old") || !db.getAllIds().isEmpty()) throw new AssertionError("stale ID cache");
        } finally { db.closeConnection(); Files.deleteIfExists(file); }
        System.out.println("SQLite checks passed: missing ID, rejected save and DELETE, preserved data and cache invalidation");
    }
}
