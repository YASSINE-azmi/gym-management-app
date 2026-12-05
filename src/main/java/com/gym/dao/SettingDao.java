package com.gym.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

/** Key/value app settings (language, theme, backup folder, ...). */
public class SettingDao {

    /** The stored value, or {@code defaultValue} if the key was never set. */
    public String get(String key, String defaultValue) throws SQLException {
        try (Connection c = Database.connect();
             PreparedStatement ps = c.prepareStatement("SELECT value FROM setting WHERE key = ?")) {
            ps.setString(1, key);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getString(1) : defaultValue;
            }
        }
    }

    public void set(String key, String value) throws SQLException {
        try (Connection c = Database.connect();
             PreparedStatement ps = c.prepareStatement("INSERT OR REPLACE INTO setting(key, value) VALUES (?, ?)")) {
            ps.setString(1, key);
            ps.setString(2, value);
            ps.executeUpdate();
        }
    }
}
