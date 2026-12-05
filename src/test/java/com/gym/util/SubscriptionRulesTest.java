package com.gym.util;

import static com.gym.model.MemberStatus.ACTIVE;
import static com.gym.model.MemberStatus.EXPIRED;
import static com.gym.model.MemberStatus.EXPIRING_SOON;
import static com.gym.model.MemberStatus.NONE;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class SubscriptionRulesTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 5);

    @Test
    void endDateIsInclusive() {
        assertEquals(LocalDate.of(2026, 12, 30), SubscriptionRules.endDate(LocalDate.of(2026, 12, 1), 30));
        assertEquals(LocalDate.of(2026, 12, 1), SubscriptionRules.endDate(LocalDate.of(2026, 12, 1), 1));
        assertEquals(LocalDate.of(2027, 12, 4), SubscriptionRules.endDate(TODAY, 365));
    }

    @Test
    void renewContinuesAfterCurrentEndOrStartsToday() {
        assertEquals(TODAY, SubscriptionRules.renewStart(null, TODAY));
        assertEquals(TODAY, SubscriptionRules.renewStart(TODAY.minusDays(1), TODAY));
        assertEquals(TODAY.plusDays(1), SubscriptionRules.renewStart(TODAY, TODAY));
        assertEquals(TODAY.plusDays(11), SubscriptionRules.renewStart(TODAY.plusDays(10), TODAY));
    }

    @Test
    void discountAsAmountOrPercentage() {
        assertEquals(0.0, SubscriptionRules.discount("", 250));
        assertEquals(0.0, SubscriptionRules.discount(null, 250));
        assertEquals(50.0, SubscriptionRules.discount("50", 250));
        assertEquals(12.5, SubscriptionRules.discount("12,5", 250));      // French comma
        assertEquals(25.0, SubscriptionRules.discount("10%", 250));
        assertEquals(25.0, SubscriptionRules.discount(" 10 % ", 250));
        assertEquals(33.33, SubscriptionRules.discount("33,333%", 100)); // rounded to cents
        assertEquals(250.0, SubscriptionRules.discount("100%", 250));    // free is allowed
        assertEquals(250.0, SubscriptionRules.discount("250", 250));
    }

    @Test
    void invalidDiscountsAreRejected() {
        assertNull(SubscriptionRules.discount("abc", 250));
        assertNull(SubscriptionRules.discount("-5", 250));
        assertNull(SubscriptionRules.discount("251", 250));               // more than the price
        assertNull(SubscriptionRules.discount("101%", 250));
        assertNull(SubscriptionRules.discount("%", 250));
    }

    @Test
    void finalPriceIsRoundedToCents() {
        assertEquals(200.0, SubscriptionRules.finalPrice(250, 50));
        assertEquals(66.67, SubscriptionRules.finalPrice(100, 33.33));
        assertEquals(0.0, SubscriptionRules.finalPrice(250, 250));
    }

    @Test
    void statusAtEachBoundary() {
        assertEquals(NONE, SubscriptionRules.status(null, TODAY));
        assertEquals(EXPIRED, SubscriptionRules.status(TODAY.minusDays(1), TODAY));
        assertEquals(EXPIRING_SOON, SubscriptionRules.status(TODAY, TODAY)); // last day still counts
        assertEquals(EXPIRING_SOON, SubscriptionRules.status(TODAY.plusDays(7), TODAY));
        assertEquals(ACTIVE, SubscriptionRules.status(TODAY.plusDays(8), TODAY));
    }
}
