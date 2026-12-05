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
        return sumByMonth("payment", "paid_at", from, to);
    }

    /** Total expenses per month, same shape as {@link #revenueByMonth}. */
    public Map<YearMonth, Double> expensesByMonth(YearMonth from, YearMonth to) throws SQLException {
        return sumByMonth("expense", "spent_on", from, to);
    }

    /** {@code table} and {@code dateColumn} are fixed names from this class, never user input. */
    private static Map<YearMonth, Double> sumByMonth(String table, String dateColumn, YearMonth from, YearMonth to)
            throws SQLException {
        Map<YearMonth, Double> result = new LinkedHashMap<>();
        for (YearMonth m = from; !m.isAfter(to); m = m.plusMonths(1)) {
            result.put(m, 0.0);
        }
        String sql = "SELECT substr(" + dateColumn + ", 1, 7) AS month, ROUND(SUM(amount), 2) AS total FROM " + table
                + " WHERE " + dateColumn + " >= ? AND " + dateColumn + " < ? GROUP BY month";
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
