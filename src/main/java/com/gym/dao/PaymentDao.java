package com.gym.dao;

import com.gym.model.Payment;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class PaymentDao {

    public int insert(Payment p) throws SQLException {
        try (Connection c = Database.connect()) {
            return insert(c, p);
        }
    }

    /** Uses the caller's connection so it can be part of a transaction. */
    static int insert(Connection c, Payment p) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "INSERT INTO payment(subscription_id, amount, paid_at, method) VALUES (?, ?, ?, ?)",
                PreparedStatement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, p.subscriptionId());
            ps.setDouble(2, p.amount());
            ps.setString(3, p.paidAt().withNano(0).toString());
            ps.setString(4, p.method());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                return keys.getInt(1);
            }
        }
    }
}
