package com.gym.dao;

import com.gym.model.Plan;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class PlanDao {

    public List<Plan> findAll() throws SQLException {
        try (Connection c = Database.connect();
             PreparedStatement ps = c.prepareStatement(
                     "SELECT id, name, duration_days, price FROM plan ORDER BY duration_days, name");
             ResultSet rs = ps.executeQuery()) {
            List<Plan> plans = new ArrayList<>();
            while (rs.next()) {
                plans.add(new Plan(rs.getInt("id"), rs.getString("name"), rs.getInt("duration_days"), rs.getDouble("price")));
            }
            return plans;
        }
    }

    /** Inserts the plan and returns its new id. */
    public int insert(Plan plan) throws SQLException {
        try (Connection c = Database.connect();
             PreparedStatement ps = c.prepareStatement(
                     "INSERT INTO plan(name, duration_days, price) VALUES (?, ?, ?)",
                     PreparedStatement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, plan.name());
            ps.setInt(2, plan.durationDays());
            ps.setDouble(3, plan.price());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                return keys.getInt(1);
            }
        }
    }

    public void update(Plan plan) throws SQLException {
        try (Connection c = Database.connect();
             PreparedStatement ps = c.prepareStatement(
                     "UPDATE plan SET name = ?, duration_days = ?, price = ? WHERE id = ?")) {
            ps.setString(1, plan.name());
            ps.setInt(2, plan.durationDays());
            ps.setDouble(3, plan.price());
            ps.setInt(4, plan.id());
            ps.executeUpdate();
        }
    }

    /** Fails with a FOREIGN KEY error if a subscription uses this plan. */
    public void delete(int id) throws SQLException {
        try (Connection c = Database.connect();
             PreparedStatement ps = c.prepareStatement("DELETE FROM plan WHERE id = ?")) {
            ps.setInt(1, id);
            ps.executeUpdate();
        }
    }
}
