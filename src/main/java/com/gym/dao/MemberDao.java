package com.gym.dao;

import com.gym.model.Member;
import com.gym.model.MemberOverview;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class MemberDao {

    private static final String COLUMNS =
            "m.id, m.first_name, m.last_name, m.phone, m.email, m.birth_date, m.gender, m.join_date, m.notes";

    /** All members with their latest subscription and total balance due, sorted by name. */
    public List<MemberOverview> findOverview() throws SQLException {
        String sql = "SELECT " + COLUMNS + ", m.last_reminded_at, p.name AS plan_name, s.end_date, "
                + "ROUND(COALESCE((SELECT SUM(price) FROM subscription WHERE member_id = m.id), 0) "
                + "  - COALESCE((SELECT SUM(pay.amount) FROM payment pay "
                + "              JOIN subscription s2 ON s2.id = pay.subscription_id WHERE s2.member_id = m.id), 0), 2) "
                + "  AS balance_due "
                + "FROM member m "
                + "LEFT JOIN subscription s ON s.id = (SELECT id FROM subscription WHERE member_id = m.id "
                + "                                    ORDER BY end_date DESC, id DESC LIMIT 1) "
                + "LEFT JOIN plan p ON p.id = s.plan_id "
                + "ORDER BY m.last_name, m.first_name";
        try (Connection c = Database.connect();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            List<MemberOverview> rows = new ArrayList<>();
            while (rs.next()) {
                rows.add(new MemberOverview(readMember(rs), rs.getString("plan_name"),
                        date(rs.getString("end_date")), rs.getDouble("balance_due"),
                        rs.getString("last_reminded_at") == null ? null : LocalDateTime.parse(rs.getString("last_reminded_at"))));
            }
            return rows;
        }
    }

    /** Records that a reminder was just sent to the member, so the list can show "reminded 2 days ago". */
    public void markReminded(int id, LocalDateTime at) throws SQLException {
        try (Connection c = Database.connect();
             PreparedStatement ps = c.prepareStatement("UPDATE member SET last_reminded_at = ? WHERE id = ?")) {
            ps.setString(1, at.withNano(0).toString());
            ps.setInt(2, id);
            ps.executeUpdate();
        }
    }

    /** Inserts the member and returns the new id. Fails with a UNIQUE error if the phone is already used. */
    public int insert(Member m) throws SQLException {
        try (Connection c = Database.connect();
             PreparedStatement ps = c.prepareStatement(
                     "INSERT INTO member(first_name, last_name, phone, email, birth_date, gender, join_date, notes) "
                             + "VALUES (?, ?, ?, ?, ?, ?, ?, ?)",
                     PreparedStatement.RETURN_GENERATED_KEYS)) {
            bind(ps, m);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                return keys.getInt(1);
            }
        }
    }

    public void update(Member m) throws SQLException {
        try (Connection c = Database.connect();
             PreparedStatement ps = c.prepareStatement(
                     "UPDATE member SET first_name = ?, last_name = ?, phone = ?, email = ?, birth_date = ?, "
                             + "gender = ?, join_date = ?, notes = ? WHERE id = ?")) {
            bind(ps, m);
            ps.setInt(9, m.id());
            ps.executeUpdate();
        }
    }

    /** Also deletes the member's subscriptions, payments and visits (ON DELETE CASCADE). */
    public void delete(int id) throws SQLException {
        try (Connection c = Database.connect();
             PreparedStatement ps = c.prepareStatement("DELETE FROM member WHERE id = ?")) {
            ps.setInt(1, id);
            ps.executeUpdate();
        }
    }

    private static void bind(PreparedStatement ps, Member m) throws SQLException {
        ps.setString(1, m.firstName());
        ps.setString(2, m.lastName());
        ps.setString(3, m.phone());
        ps.setString(4, m.email());
        ps.setString(5, m.birthDate() == null ? null : m.birthDate().toString());
        ps.setString(6, m.gender());
        ps.setString(7, m.joinDate().toString());
        ps.setString(8, m.notes());
    }

    private static Member readMember(ResultSet rs) throws SQLException {
        return new Member(rs.getInt("id"), rs.getString("first_name"), rs.getString("last_name"),
                rs.getString("phone"), rs.getString("email"), date(rs.getString("birth_date")),
                rs.getString("gender"), date(rs.getString("join_date")), rs.getString("notes"));
    }

    static LocalDate date(String iso) {
        return iso == null ? null : LocalDate.parse(iso);
    }
}
