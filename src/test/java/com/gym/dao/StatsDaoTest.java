package com.gym.dao;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.gym.model.Member;
import com.gym.model.Payment;
import com.gym.model.Plan;
import com.gym.model.Subscription;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class StatsDaoTest {

    @Test
    void revenueByMonthFillsEmptyMonthsAndRespectsBoundaries(@TempDir Path dir) throws Exception {
        Database.init("jdbc:sqlite:" + dir.resolve("test.db"));
        int plan = new PlanDao().insert(new Plan(null, "Yearly", 365, 5000));
        int member = new MemberDao().insert(new Member(null, "Sara", "Alami", "0611111111", null, null, null, LocalDate.of(2026, 1, 1), null));
        int sub = new SubscriptionDao().create(
                new Subscription(null, member, plan, LocalDate.of(2026, 9, 1), LocalDate.of(2027, 8, 31), 5000), 0, "CASH");

        PaymentDao payments = new PaymentDao();
        payments.insert(new Payment(null, sub, 100, LocalDateTime.of(2026, 8, 31, 23, 59, 59), "CASH"));  // before range
        payments.insert(new Payment(null, sub, 200, LocalDateTime.of(2026, 9, 1, 0, 0, 0), "CASH"));      // first second of range
        payments.insert(new Payment(null, sub, 50.5, LocalDateTime.of(2026, 9, 30, 23, 59, 59), "CARD"));
        payments.insert(new Payment(null, sub, 300, LocalDateTime.of(2026, 11, 15, 10, 0), "CASH"));
        payments.insert(new Payment(null, sub, 999, LocalDateTime.of(2026, 12, 1, 0, 0, 0), "CASH"));     // after range

        Map<YearMonth, Double> expected = new LinkedHashMap<>();
        expected.put(YearMonth.of(2026, 9), 250.5);
        expected.put(YearMonth.of(2026, 10), 0.0);
        expected.put(YearMonth.of(2026, 11), 300.0);

        assertEquals(expected, new StatsDao().revenueByMonth(YearMonth.of(2026, 9), YearMonth.of(2026, 11)));
    }
}
