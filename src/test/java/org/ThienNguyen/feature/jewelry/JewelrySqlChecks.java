package org.ThienNguyen.feature.jewelry;

import java.nio.file.Files;
import java.sql.*;
import java.util.*;

/** Run with sqlite-jdbc on a disposable database; no live server or player files. */
public final class JewelrySqlChecks {
    public static void main(String[] args) throws Exception {
        var path = Files.createTempFile("jewelry-check-", ".db");
        var uuid = UUID.randomUUID();
        var repository = new JewelryRepository(path.toFile());
        try (var db = DriverManager.getConnection("jdbc:sqlite:" + path); var sql = db.createStatement()) {
            repository.load(uuid,slot -> true);
            sql.executeUpdate("INSERT INTO jewelry VALUES ('"+uuid+"','10','bad'),('"+uuid+"','19','hidden')");
            try { repository.load(uuid,slot -> slot==10); throw new AssertionError("accepted corrupt row"); }
            catch (SQLException expected) { /* leave row intact */ }
            sql.execute("CREATE TRIGGER blocked BEFORE DELETE ON jewelry BEGIN SELECT RAISE(ABORT,'blocked'); END");
            try { repository.save(uuid,Map.of(),Set.of(10)); throw new AssertionError("missing rollback"); }
            catch (SQLException expected) { /* rollback */ }
            try (var result = sql.executeQuery("SELECT count(*) FROM jewelry")) {
                if (!result.next() || result.getInt(1)!=2) throw new AssertionError("rolled back rows changed");
            }
            sql.execute("DROP TRIGGER blocked");
            repository.save(uuid,Map.of(),Set.of(10));
            try (var result = sql.executeQuery("SELECT slot_key,item_data FROM jewelry")) {
                if (!result.next() || !result.getString(1).equals("19") || !result.getString(2).equals("hidden") || result.next())
                    throw new AssertionError("unrelated slot modified");
            }
        } finally { Files.deleteIfExists(path); }
        System.out.println("Jewelry SQL checks passed: corrupt record rejected, rollback, other slot preserved");
    }
}
