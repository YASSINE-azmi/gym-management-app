package com.gym.dao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class DatabaseTest {

    @Test
    void freshDatabaseGetsAllTablesAtLatestVersion(@TempDir Path dir) throws Exception {
        String url = "jdbc:sqlite:" + dir.resolve("test.db");
        Database.init(url);
        Database.init(url); // second start must not fail or migrate again

        assertEquals(Database.LATEST_VERSION, Database.version());
        try (Connection c = Database.connect(); Statement st = c.createStatement()) {
            assertEquals(List.of("admin", "attendance", "expense", "member", "payment", "plan", "setting", "subscription"),
                    strings(st, "SELECT name FROM sqlite_master WHERE type='table' AND name NOT LIKE 'sqlite_%' ORDER BY name"));

            assertThrows(SQLException.class, () -> st.execute(
                    "INSERT INTO attendance(member_id, checked_in_at) VALUES (999, '2026-12-05T10:00:00')"));
        }
    }

    @Test
    void v1DatabaseIsUpgradedWithDataIntactAndBackedUpFirst(@TempDir Path dir) throws Exception {
        Path db = dir.resolve("gym.db");
        String url = "jdbc:sqlite:" + db;
        // build a database exactly like v1 created it: v1 tables, user_version 0, some data
        try (Connection c = DriverManager.getConnection(url); Statement st = c.createStatement()) {
            for (String sql : v1Schema().split(";")) {
                if (!sql.isBlank()) {
                    st.execute(sql);
                }
            }
            st.execute("INSERT INTO member(id, first_name, last_name, phone, join_date) VALUES (1, 'Sara', 'Alami', '0611111111', '2026-01-01')");
            st.execute("INSERT INTO plan(id, name, duration_days, price) VALUES (1, 'Monthly', 30, 250)");
            st.execute("INSERT INTO subscription(id, member_id, plan_id, start_date, end_date, price) VALUES (1, 1, 1, '2026-12-01', '2026-12-30', 250)");
            st.execute("INSERT INTO payment(subscription_id, amount, paid_at, method) VALUES (1, 100, '2026-12-01T10:00:00', 'CASH')");
        }

        Path backups = dir.resolve("backups");
        Database.init(url, backups);

        assertEquals(Database.LATEST_VERSION, Database.version());
        try (Connection c = Database.connect(); Statement st = c.createStatement()) {
            assertEquals(List.of("Sara"), strings(st, "SELECT first_name FROM member"));
            assertEquals(List.of("0.0"), strings(st, "SELECT discount FROM subscription"));
            assertEquals(List.of("100.0"), strings(st, "SELECT amount FROM payment"));
            st.execute("INSERT INTO expense(spent_on, category, amount) VALUES ('2026-12-05', 'Rent', 3000)");
        }

        // the backup was taken before migrating: it holds the data and is still a v1 database
        List<Path> files;
        try (var list = Files.list(backups)) {
            files = list.toList();
        }
        assertEquals(1, files.size());
        assertTrue(files.get(0).getFileName().toString().startsWith("gym-before-v" + Database.LATEST_VERSION + "-"));
        try (Connection c = DriverManager.getConnection("jdbc:sqlite:" + files.get(0)); Statement st = c.createStatement()) {
            assertEquals(List.of("Sara"), strings(st, "SELECT first_name FROM member"));
            assertEquals(List.of("0"), strings(st, "PRAGMA user_version"));
        }

        // starting again: nothing to migrate, so no new backup
        Database.init(url, backups);
        try (var list = Files.list(backups)) {
            assertEquals(1, list.count());
        }
    }

    @Test
    void settingsAreStoredAndReplaced(@TempDir Path dir) throws Exception {
        Database.init("jdbc:sqlite:" + dir.resolve("test.db"));
        SettingDao settings = new SettingDao();

        assertEquals("en", settings.get("language", "en"));
        settings.set("language", "fr");
        assertEquals("fr", settings.get("language", "en"));
        settings.set("language", "en");
        assertEquals("en", settings.get("language", "fr"));
    }

    private static String v1Schema() throws Exception {
        try (InputStream in = Database.class.getResourceAsStream("/com/gym/schema.sql")) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private static List<String> strings(Statement st, String sql) throws SQLException {
        List<String> out = new ArrayList<>();
        try (ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                out.add(rs.getString(1));
            }
        }
        return out;
    }
}
