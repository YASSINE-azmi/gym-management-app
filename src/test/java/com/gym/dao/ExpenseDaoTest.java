package com.gym.dao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.gym.model.Expense;
import java.nio.file.Path;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ExpenseDaoTest {

    private final ExpenseDao dao = new ExpenseDao();

    @BeforeEach
    void setUp(@TempDir Path dir) throws Exception {
        Database.init("jdbc:sqlite:" + dir.resolve("test.db"));
    }

    @Test
    void insertUpdateDeleteAndFindBetweenIncludesBothDays() throws Exception {
        dao.insert(new Expense(null, LocalDate.of(2026, 11, 30), "RENT", 3000, null));          // day before
        int first = dao.insert(new Expense(null, LocalDate.of(2026, 12, 1), "SALARIES", 4000, "Coach"));
        int last = dao.insert(new Expense(null, LocalDate.of(2026, 12, 5), "UTILITIES", 450.5, null));
        dao.insert(new Expense(null, LocalDate.of(2026, 12, 6), "OTHER", 99, null));            // day after

        List<Expense> found = dao.findBetween(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 5));
        assertEquals(List.of(last, first), found.stream().map(Expense::id).toList()); // newest first
        assertEquals("Coach", found.get(1).note());

        dao.update(new Expense(last, LocalDate.of(2026, 12, 5), "EQUIPMENT", 500, "Dumbbells"));
        Expense updated = dao.findBetween(LocalDate.of(2026, 12, 5), LocalDate.of(2026, 12, 5)).get(0);
        assertEquals(new Expense(last, LocalDate.of(2026, 12, 5), "EQUIPMENT", 500, "Dumbbells"), updated);

        dao.delete(first);
        assertEquals(1, dao.findBetween(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 5)).size());
    }

    @Test
    void zeroOrNegativeAmountIsRejected() {
        assertThrows(SQLException.class, () -> dao.insert(new Expense(null, LocalDate.of(2026, 12, 1), "RENT", 0, null)));
    }

    @Test
    void expensesByMonthFillsEmptyMonths() throws Exception {
        dao.insert(new Expense(null, LocalDate.of(2026, 9, 30), "RENT", 3000, null));
        dao.insert(new Expense(null, LocalDate.of(2026, 11, 1), "RENT", 3000, null));
        dao.insert(new Expense(null, LocalDate.of(2026, 11, 30), "OTHER", 0.5, null));
        dao.insert(new Expense(null, LocalDate.of(2026, 12, 1), "RENT", 3000, null));          // after range

        Map<YearMonth, Double> expected = new LinkedHashMap<>();
        expected.put(YearMonth.of(2026, 9), 3000.0);
        expected.put(YearMonth.of(2026, 10), 0.0);
        expected.put(YearMonth.of(2026, 11), 3000.5);
        assertEquals(expected, new StatsDao().expensesByMonth(YearMonth.of(2026, 9), YearMonth.of(2026, 11)));
    }
}
