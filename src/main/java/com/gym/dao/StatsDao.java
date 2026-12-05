package com.gym.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.YearMonth;
import java.util.LinkedHashMap;
import java.util.Map;

/** Aggregate queries for the dashboard. Member counts come from {@link MemberDao#findOverview()}. */
public class StatsDao {

    /** Total payments per month from {@code from} to {@code to} (both included), oldest first; months with no payment are 0. */
    public Map<YearMonth, Double> revenueByMonth(YearMonth from, YearMonth to) throws SQLException {
        Map<YearMonth, Double> result = new LinkedHashMap<>();
        for (YearMonth m = from; !m.isAfter(to); m = m.plusMonths(1)) {
            result.put(m, 0.0);
        }
        String sql = "SELECT substr(paid_at, 1, 7) AS month, ROUND(SUM(amount), 2) AS total FROM payment"
                + " WHERE paid_at >= ? AND paid_at < ? GROUP BY month";
        try (Connection c = Database.connect(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, from.atDay(1).toString());
            ps.setString(2, to.plusMonths(1).atDay(1).toString());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    result.put(YearMonth.parse(rs.getString("month")), rs.getDouble("total"));
                }
            }
        }
        return result;
    }
}
