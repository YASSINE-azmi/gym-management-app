package com.gym.dao;

import com.gym.model.Payment;
import com.gym.model.PaymentDetails;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class PaymentDao {

    private static final String SELECT_DETAILS = "SELECT pay.id, pay.paid_at, pay.amount, pay.method,"
            + " m.first_name || ' ' || m.last_name AS member_name, p.name AS plan_name,"
            + " m.id AS member_id, m.phone, s.start_date, s.end_date, s.price AS sub_price,"
            // paid on the subscription up to and including this payment (not later ones): reprints stay correct
            + " (SELECT ROUND(SUM(p2.amount), 2) FROM payment p2 WHERE p2.subscription_id = pay.subscription_id"
            + "   AND (p2.paid_at < pay.paid_at OR (p2.paid_at = pay.paid_at AND p2.id <= pay.id))) AS paid_to_date"
            + " FROM payment pay"
            + " JOIN subscription s ON s.id = pay.subscription_id"
            + " JOIN member m ON m.id = s.member_id"
            + " JOIN plan p ON p.id = s.plan_id ";

    /** All payments of one member, newest first. */
    public List<PaymentDetails> findByMember(int memberId) throws SQLException {
        return query(SELECT_DETAILS + "WHERE s.member_id = ? ORDER BY pay.paid_at DESC, pay.id DESC",
                ps -> ps.setInt(1, memberId));
    }

    /** All payments from {@code from} to {@code to} (both days included), newest first. */
    public List<PaymentDetails> findBetween(LocalDate from, LocalDate to) throws SQLException {
        return query(SELECT_DETAILS + "WHERE pay.paid_at >= ? AND pay.paid_at < ? ORDER BY pay.paid_at DESC, pay.id DESC",
                ps -> {
                    ps.setString(1, from.toString());
                    ps.setString(2, to.plusDays(1).toString());
                });
    }

    private interface Binder {
        void bind(PreparedStatement ps) throws SQLException;
    }

    private static List<PaymentDetails> query(String sql, Binder binder) throws SQLException {
        try (Connection c = Database.connect(); PreparedStatement ps = c.prepareStatement(sql)) {
            binder.bind(ps);
            try (ResultSet rs = ps.executeQuery()) {
                List<PaymentDetails> list = new ArrayList<>();
                while (rs.next()) {
                    list.add(new PaymentDetails(rs.getInt("id"), LocalDateTime.parse(rs.getString("paid_at")),
                            rs.getDouble("amount"), rs.getString("method"), rs.getString("member_name"),
                            rs.getString("plan_name"), rs.getInt("member_id"), rs.getString("phone"),
                            LocalDate.parse(rs.getString("start_date")), LocalDate.parse(rs.getString("end_date")),
                            rs.getDouble("sub_price"), rs.getDouble("paid_to_date")));
                }
                return list;
            }
        }
    }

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
