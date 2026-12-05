package com.gym.dao;

import com.gym.model.Expense;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class ExpenseDao {

    /** Expenses from {@code from} to {@code to} (both days included), newest first. */
    public List<Expense> findBetween(LocalDate from, LocalDate to) throws SQLException {
        try (Connection c = Database.connect();
             PreparedStatement ps = c.prepareStatement("SELECT id, spent_on, category, amount, note FROM expense"
                     + " WHERE spent_on >= ? AND spent_on <= ? ORDER BY spent_on DESC, id DESC")) {
            ps.setString(1, from.toString());
            ps.setString(2, to.toString());
            try (ResultSet rs = ps.executeQuery()) {
                List<Expense> list = new ArrayList<>();
                while (rs.next()) {
                    list.add(new Expense(rs.getInt("id"), LocalDate.parse(rs.getString("spent_on")),
                            rs.getString("category"), rs.getDouble("amount"), rs.getString("note")));
                }
                return list;
            }
        }
    }

    public int insert(Expense e) throws SQLException {
        try (Connection c = Database.connect();
             PreparedStatement ps = c.prepareStatement(
                     "INSERT INTO expense(spent_on, category, amount, note) VALUES (?, ?, ?, ?)",
                     PreparedStatement.RETURN_GENERATED_KEYS)) {
            bind(ps, e);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                return keys.getInt(1);
            }
        }
    }

    public void update(Expense e) throws SQLException {
        try (Connection c = Database.connect();
             PreparedStatement ps = c.prepareStatement(
                     "UPDATE expense SET spent_on = ?, category = ?, amount = ?, note = ? WHERE id = ?")) {
            bind(ps, e);
            ps.setInt(5, e.id());
            ps.executeUpdate();
        }
    }

    public void delete(int id) throws SQLException {
        try (Connection c = Database.connect();
             PreparedStatement ps = c.prepareStatement("DELETE FROM expense WHERE id = ?")) {
            ps.setInt(1, id);
            ps.executeUpdate();
        }
    }

    private static void bind(PreparedStatement ps, Expense e) throws SQLException {
        ps.setString(1, e.spentOn().toString());
        ps.setString(2, e.category());
        ps.setDouble(3, e.amount());
        ps.setString(4, e.note());
    }
}
