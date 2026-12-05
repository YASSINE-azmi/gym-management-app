package com.gym.dao;

import com.gym.model.Payment;
import com.gym.model.Subscription;
import com.gym.model.SubscriptionSummary;
import com.gym.model.UnpaidSubscription;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class SubscriptionDao {

    /**
     * Saves the subscription and, if {@code firstPayment} is greater than 0, its first payment,
     * in one transaction: either both are saved or neither.
     */
    public int create(Subscription s, double firstPayment, String method) throws SQLException {
        try (Connection c = Database.connect()) {
            c.setAutoCommit(false);
            try {
                int id;
                try (PreparedStatement ps = c.prepareStatement(
                        "INSERT INTO subscription(member_id, plan_id, start_date, end_date, price, discount) VALUES (?, ?, ?, ?, ?, ?)",
                        PreparedStatement.RETURN_GENERATED_KEYS)) {
                    ps.setInt(1, s.memberId());
                    ps.setInt(2, s.planId());
                    ps.setString(3, s.startDate().toString());
                    ps.setString(4, s.endDate().toString());
                    ps.setDouble(5, s.price());
                    ps.setDouble(6, s.discount());
                    ps.executeUpdate();
                    try (ResultSet keys = ps.getGeneratedKeys()) {
                        keys.next();
                        id = keys.getInt(1);
                    }
                }
                if (firstPayment > 0) {
                    PaymentDao.insert(c, new Payment(null, id, firstPayment, LocalDateTime.now(), method));
                }
                c.commit();
                return id;
            } catch (SQLException e) {
                c.rollback();
                throw e;
            }
        }
    }

    /** All subscriptions of one member with the amount paid on each, newest first. */
    public List<SubscriptionSummary> findByMember(int memberId) throws SQLException {
        String sql = "SELECT s.id, p.name, s.start_date, s.end_date, s.price, s.discount,"
                + " COALESCE((SELECT SUM(amount) FROM payment WHERE subscription_id = s.id), 0) AS paid"
                + " FROM subscription s JOIN plan p ON p.id = s.plan_id"
                + " WHERE s.member_id = ? ORDER BY s.start_date DESC, s.id DESC";
        try (Connection c = Database.connect(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, memberId);
            try (ResultSet rs = ps.executeQuery()) {
                List<SubscriptionSummary> list = new ArrayList<>();
                while (rs.next()) {
                    list.add(new SubscriptionSummary(rs.getInt("id"), rs.getString("name"),
                            MemberDao.date(rs.getString("start_date")), MemberDao.date(rs.getString("end_date")),
                            rs.getDouble("price"), rs.getDouble("discount"), rs.getDouble("paid")));
                }
                return list;
            }
        }
    }

    /** The member's oldest subscription that still has something to pay, if any. Payments go there first. */
    public Optional<UnpaidSubscription> findOldestUnpaid(int memberId) throws SQLException {
        String sql = "SELECT * FROM ("
                + " SELECT s.id, p.name, s.start_date, s.end_date,"
                + "  ROUND(s.price - COALESCE((SELECT SUM(amount) FROM payment WHERE subscription_id = s.id), 0), 2)"
                + "   AS remaining"
                + " FROM subscription s JOIN plan p ON p.id = s.plan_id"
                + " WHERE s.member_id = ?)"
                + " WHERE remaining > 0 ORDER BY start_date, id LIMIT 1";
        try (Connection c = Database.connect(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, memberId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return Optional.empty();
                }
                return Optional.of(new UnpaidSubscription(rs.getInt("id"), rs.getString("name"),
                        MemberDao.date(rs.getString("start_date")), MemberDao.date(rs.getString("end_date")),
                        rs.getDouble("remaining")));
            }
        }
    }
}
