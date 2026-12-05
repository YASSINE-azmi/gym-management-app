package com.gym.dao;

import com.gym.util.PasswordHasher;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

/** The single admin account (row id = 1). */
public class AdminDao {

    public boolean exists() throws SQLException {
        try (Connection c = Database.connect();
             PreparedStatement ps = c.prepareStatement("SELECT 1 FROM admin WHERE id = 1");
             ResultSet rs = ps.executeQuery()) {
            return rs.next();
        }
    }

    /** Creates the admin password, or replaces it (change password). */
    public void setPassword(String password) throws SQLException {
        String salt = PasswordHasher.newSalt();
        try (Connection c = Database.connect();
             PreparedStatement ps = c.prepareStatement(
                     "INSERT OR REPLACE INTO admin(id, password_hash, salt) VALUES (1, ?, ?)")) {
            ps.setString(1, PasswordHasher.hash(password, salt));
            ps.setString(2, salt);
            ps.executeUpdate();
        }
    }

    public boolean checkPassword(String password) throws SQLException {
        try (Connection c = Database.connect();
             PreparedStatement ps = c.prepareStatement("SELECT password_hash, salt FROM admin WHERE id = 1");
             ResultSet rs = ps.executeQuery()) {
            return rs.next() && PasswordHasher.matches(password, rs.getString("salt"), rs.getString("password_hash"));
        }
    }
}
