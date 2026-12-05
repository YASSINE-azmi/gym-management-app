package com.gym.dao;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Properties;

public final class Database {

    /**
     * Schema changes after v1. Entry i upgrades the database from version i to i + 1
     * (version = PRAGMA user_version; a v1 database is version 0). Never edit an entry once released: add a new one.
     */
    private static final List<List<String>> MIGRATIONS = List.of(
            // 1: v2 (discounts, reminders, expenses, settings)
            List.of(
                    "ALTER TABLE subscription ADD COLUMN discount REAL NOT NULL DEFAULT 0",
                    "ALTER TABLE member ADD COLUMN last_reminded_at TEXT",
                    "CREATE TABLE expense ("
                            + " id INTEGER PRIMARY KEY AUTOINCREMENT,"
                            + " spent_on TEXT NOT NULL,"
                            + " category TEXT NOT NULL,"
                            + " amount REAL NOT NULL CHECK (amount > 0),"
                            + " note TEXT)",
                    "CREATE INDEX idx_expense_date ON expense(spent_on)",
                    "CREATE TABLE setting (key TEXT PRIMARY KEY, value TEXT NOT NULL)"));

    public static final int LATEST_VERSION = MIGRATIONS.size();

    private static String url;

    private Database() {
    }

    /** Same as {@link #init(String, Path)} without a backup before migrating (tests, fresh databases). */
    public static void init(String jdbcUrl) throws SQLException, IOException {
        init(jdbcUrl, null);
    }

    /**
     * Remembers the database URL, creates the v1 tables if missing, then applies pending migrations.
     * If any migration is pending and {@code backupDir} is not null, the database is first copied there.
     */
    public static void init(String jdbcUrl, Path backupDir) throws SQLException, IOException {
        url = jdbcUrl;
        String schema;
        try (InputStream in = Database.class.getResourceAsStream("/com/gym/schema.sql")) {
            schema = new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
        try (Connection c = connect(); Statement st = c.createStatement()) {
            // shortcut: splits on ';', so schema.sql must not contain ';' inside strings or comments
            for (String sql : schema.split(";")) {
                if (!sql.isBlank()) {
                    st.execute(sql);
                }
            }
        }

        int version = version();
        if (version < LATEST_VERSION && backupDir != null) {
            String stamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss"));
            backupTo(backupDir.resolve("gym-before-v" + LATEST_VERSION + "-" + stamp + ".db"));
        }
        for (int v = version; v < LATEST_VERSION; v++) {
            migrate(v);
        }
    }

    /** Opens a new connection with foreign keys enforced. Caller must close it. */
    public static Connection connect() throws SQLException {
        Properties props = new Properties();
        props.setProperty("foreign_keys", "true"); // SQLite turns them off per connection by default
        return DriverManager.getConnection(url, props);
    }

    /** Current schema version (PRAGMA user_version). */
    public static int version() throws SQLException {
        try (Connection c = connect(); Statement st = c.createStatement();
             ResultSet rs = st.executeQuery("PRAGMA user_version")) {
            return rs.getInt(1);
        }
    }

    /** Writes a consistent copy of the database to {@code target} (which must not exist), even while it is in use. */
    public static void backupTo(Path target) throws SQLException, IOException {
        Files.createDirectories(target.toAbsolutePath().getParent());
        try (Connection c = connect(); PreparedStatement ps = c.prepareStatement("VACUUM INTO ?")) {
            ps.setString(1, target.toAbsolutePath().toString());
            ps.execute();
        }
    }

    /** Applies migration {@code from} -> {@code from + 1} in one transaction: all of it or nothing. */
    private static void migrate(int from) throws SQLException {
        try (Connection c = connect()) {
            c.setAutoCommit(false);
            try (Statement st = c.createStatement()) {
                for (String sql : MIGRATIONS.get(from)) {
                    st.execute(sql);
                }
                st.execute("PRAGMA user_version = " + (from + 1));
                c.commit();
            } catch (SQLException e) {
                c.rollback();
                throw new SQLException("Database upgrade to version " + (from + 1) + " failed: " + e.getMessage(), e);
            }
        }
    }
}
