package com.gym.dao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gym.model.Plan;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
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
    void activeMembersCountOnlyTheLatestSubscriptionWhileNotEnded() throws Exception {
        int monthly = dao.insert(new Plan(null, "Monthly", 30, 250));
        int yearly = dao.insert(new Plan(null, "Yearly", 365, 2500));
        int unused = dao.insert(new Plan(null, "Unused", 7, 70));
        LocalDate today = LocalDate.of(2026, 12, 5);
        try (Connection c = Database.connect(); Statement st = c.createStatement()) {
            for (int m = 1; m <= 4; m++) {
                st.execute("INSERT INTO member(id, first_name, last_name, phone, join_date) VALUES (" + m + ", 'M', 'N', '06000000" + m + "', '2026-01-01')");
            }
            String sub = "INSERT INTO subscription(member_id, plan_id, start_date, end_date, price) VALUES (%d, %d, '%s', '%s', 0)";
            st.execute(sub.formatted(1, monthly, "2026-11-20", "2026-12-19"));      // active on Monthly
            st.execute(sub.formatted(2, monthly, "2025-12-01", "2025-12-30"));      // used Monthly before...
            st.execute(sub.formatted(2, yearly, "2026-01-01", "2026-12-31"));       // ...now on Yearly: counts once, for Yearly
            st.execute(sub.formatted(3, monthly, "2026-11-01", "2026-11-30"));      // expired: not counted
            st.execute(sub.formatted(4, yearly, "2025-12-06", "2026-12-05"));       // last day is today: still counted
        }
        Map<Integer, Integer> counts = dao.activeMembersByPlan(today);
        assertEquals(1, counts.get(monthly));
        assertEquals(2, counts.get(yearly));
        assertEquals(null, counts.get(unused));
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
