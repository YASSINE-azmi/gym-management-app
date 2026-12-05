package com.gym.dao;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Properties;

public final class Database {

    private static String url;

    private Database() {
    }

    /** Remembers the database URL and creates the tables if they don't exist yet. */
    public static void init(String jdbcUrl) throws SQLException, IOException {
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
    }

    /** Opens a new connection with foreign keys enforced. Caller must close it. */
    public static Connection connect() throws SQLException {
        Properties props = new Properties();
        props.setProperty("foreign_keys", "true"); // SQLite turns them off per connection by default
        return DriverManager.getConnection(url, props);
    }
}
