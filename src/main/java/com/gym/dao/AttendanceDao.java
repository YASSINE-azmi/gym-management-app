package com.gym.dao;

import com.gym.model.Attendance;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class AttendanceDao {

    private static final String SELECT = "SELECT a.member_id, m.first_name || ' ' || m.last_name AS name, a.checked_in_at "
            + "FROM attendance a JOIN member m ON m.id = a.member_id ";

    public void checkIn(int memberId, LocalDateTime at) throws SQLException {
        try (Connection c = Database.connect();
             PreparedStatement ps = c.prepareStatement("INSERT INTO attendance(member_id, checked_in_at) VALUES (?, ?)")) {
            ps.setInt(1, memberId);
            ps.setString(2, at.withNano(0).toString());
            ps.executeUpdate();
        }
    }

    /** All visits of one member, newest first. */
    public List<Attendance> findByMember(int memberId) throws SQLException {
        return query(SELECT + "WHERE a.member_id = ? ORDER BY a.checked_in_at DESC", ps -> ps.setInt(1, memberId));
    }

    /** All visits on one day, newest first. */
    public List<Attendance> findOn(LocalDate day) throws SQLException {
        // ISO text compares like dates: '2026-12-05T10:00' >= '2026-12-05' and < '2026-12-06'
        return query(SELECT + "WHERE a.checked_in_at >= ? AND a.checked_in_at < ? ORDER BY a.checked_in_at DESC", ps -> {
            ps.setString(1, day.toString());
            ps.setString(2, day.plusDays(1).toString());
        });
    }

    /** The member's latest check-in on {@code day}, if any (to warn before checking them in twice). */
    public Optional<LocalDateTime> lastOn(int memberId, LocalDate day) throws SQLException {
        return query(SELECT + "WHERE a.member_id = ? AND a.checked_in_at >= ? AND a.checked_in_at < ?"
                + " ORDER BY a.checked_in_at DESC LIMIT 1", ps -> {
                    ps.setInt(1, memberId);
                    ps.setString(2, day.toString());
                    ps.setString(3, day.plusDays(1).toString());
                }).stream().findFirst().map(Attendance::checkedInAt);
    }

    private interface Binder {
        void bind(PreparedStatement ps) throws SQLException;
    }

    private static List<Attendance> query(String sql, Binder binder) throws SQLException {
        try (Connection c = Database.connect(); PreparedStatement ps = c.prepareStatement(sql)) {
            binder.bind(ps);
            try (ResultSet rs = ps.executeQuery()) {
                List<Attendance> visits = new ArrayList<>();
                while (rs.next()) {
                    visits.add(new Attendance(rs.getInt("member_id"), rs.getString("name"),
                            LocalDateTime.parse(rs.getString("checked_in_at"))));
                }
                return visits;
            }
        }
    }
}
