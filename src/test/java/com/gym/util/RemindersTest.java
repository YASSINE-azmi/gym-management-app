package com.gym.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gym.model.Member;
import com.gym.model.MemberOverview;
import java.time.LocalDate;
import java.time.LocalDateTime;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class RemindersTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 5);

    @BeforeEach
    void english() {
        I18n.setLanguage("en");
    }

    @AfterEach
    void reset() {
        I18n.setLanguage("en");
    }

    private static MemberOverview row(LocalDate end, double due) {
        return new MemberOverview(new Member(1, "Sara", "Alami", "0611111111", null, null, null, TODAY, null), "Monthly", end, due);
    }

    @Test
    void whoNeedsAReminder() {
        assertTrue(Reminders.needed(row(TODAY.plusDays(3), 0), TODAY));      // expiring soon
        assertTrue(Reminders.needed(row(TODAY.plusDays(7), 0), TODAY));      // last day of the window
        assertTrue(Reminders.needed(row(TODAY.minusDays(1), 0), TODAY));     // just expired
        assertTrue(Reminders.needed(row(TODAY.minusDays(7), 0), TODAY));     // expired a week ago
        assertTrue(Reminders.needed(row(TODAY.plusDays(30), 50), TODAY));    // active but owes money
        assertTrue(Reminders.needed(row(TODAY.minusDays(90), 50), TODAY));   // long gone but still owes

        assertFalse(Reminders.needed(row(TODAY.plusDays(8), 0), TODAY));     // active, nothing due
        assertFalse(Reminders.needed(row(TODAY.minusDays(8), 0), TODAY));    // expired too long ago
        assertFalse(Reminders.needed(row(null, 0), TODAY));                  // never subscribed
    }

    @Test
    void messagesAndReasons() {
        assertEquals("Ends on 2026-12-08 · Owes 50.00", Reminders.reason(row(LocalDate.of(2026, 12, 8), 50), TODAY));
        assertEquals("Owes 50.00", Reminders.reason(row(TODAY.plusDays(30), 50), TODAY));

        String expiring = Reminders.message(row(LocalDate.of(2026, 12, 8), 50), TODAY);
        assertTrue(expiring.startsWith("Hello Sara, your gym subscription ends on 2026-12-08."), expiring);
        assertTrue(expiring.contains("You also have 50.00 left to pay."), expiring);
        assertTrue(expiring.endsWith("\nGym Management"), expiring);

        String dueOnly = Reminders.message(row(TODAY.plusDays(30), 50), TODAY);
        assertTrue(dueOnly.startsWith("Hello Sara, you have 50.00 left to pay"), dueOnly);
        assertFalse(dueOnly.contains("also"), dueOnly);                      // the amount is not said twice

        I18n.setLanguage("fr");
        assertTrue(Reminders.message(row(TODAY.minusDays(2), 0), TODAY).startsWith("Bonjour Sara"));
    }

    @Test
    void lastRemindedInWords() {
        assertEquals("never", Reminders.lastReminded(null, TODAY));
        assertEquals("today", Reminders.lastReminded(TODAY.atTime(9, 0), TODAY));
        assertEquals("yesterday", Reminders.lastReminded(LocalDateTime.of(2026, 12, 4, 23, 59), TODAY));
        assertEquals("3 days ago", Reminders.lastReminded(LocalDateTime.of(2026, 12, 2, 8, 0), TODAY));
    }
}
