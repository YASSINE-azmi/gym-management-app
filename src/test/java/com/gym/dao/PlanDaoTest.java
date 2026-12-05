package com.gym.dao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gym.model.Plan;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class PlanDaoTest {

    private final PlanDao dao = new PlanDao();

    @BeforeEach
    void setUp(@TempDir Path dir) throws Exception {
        Database.init("jdbc:sqlite:" + dir.resolve("test.db"));
    }

    @Test
    void insertUpdateDelete() throws Exception {
        int yearly = dao.insert(new Plan(null, "Yearly", 365, 2500));
        int monthly = dao.insert(new Plan(null, "Monthly", 30, 250.5));

        assertEquals(List.of(new Plan(monthly, "Monthly", 30, 250.5), new Plan(yearly, "Yearly", 365, 2500)),
                dao.findAll()); // sorted by duration

        dao.update(new Plan(monthly, "Monthly", 30, 300));
        assertEquals(300, dao.findAll().get(0).price());

        dao.delete(yearly);
        assertEquals(1, dao.findAll().size());
    }

    @Test
    void duplicateNameIsRejected() throws Exception {
        dao.insert(new Plan(null, "Monthly", 30, 250));
        SQLException e = assertThrows(SQLException.class, () -> dao.insert(new Plan(null, "Monthly", 60, 400)));
        assertTrue(e.getMessage().contains("UNIQUE"), e.getMessage());
    }

    @Test
    void planUsedBySubscriptionCannotBeDeleted() throws Exception {
        int planId = dao.insert(new Plan(null, "Monthly", 30, 250));
        try (Connection c = Database.connect(); Statement st = c.createStatement()) {
            st.execute("INSERT INTO member(id, first_name, last_name, phone, join_date) VALUES (1, 'A', 'B', '0600', '2026-12-05')");
            st.execute("INSERT INTO subscription(member_id, plan_id, start_date, end_date, price) "
                    + "VALUES (1, " + planId + ", '2026-12-05', '2027-01-04', 250)");
        }
        SQLException e = assertThrows(SQLException.class, () -> dao.delete(planId));
        assertTrue(e.getMessage().contains("FOREIGN KEY"), e.getMessage());
    }
}
