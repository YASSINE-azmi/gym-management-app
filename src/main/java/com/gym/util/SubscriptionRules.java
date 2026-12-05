package com.gym.util;

import com.gym.model.MemberStatus;
import java.time.LocalDate;

/** Date rules for subscriptions. Pure functions: easy to unit-test. */
public final class SubscriptionRules {

    public static final int EXPIRING_SOON_DAYS = 7;

    private SubscriptionRules() {
    }

    /** Last valid day (inclusive): a 30-day plan starting Dec 1 ends Dec 30. */
    public static LocalDate endDate(LocalDate start, int durationDays) {
        return start.plusDays(durationDays - 1L);
    }

    /** Renewals continue right after the current subscription; if it already expired, they start today. */
    public static LocalDate renewStart(LocalDate latestEnd, LocalDate today) {
        return latestEnd == null || latestEnd.isBefore(today) ? today : latestEnd.plusDays(1);
    }

    public static MemberStatus status(LocalDate latestEnd, LocalDate today) {
        if (latestEnd == null) {
            return MemberStatus.NONE;
        }
        if (latestEnd.isBefore(today)) {
            return MemberStatus.EXPIRED;
        }
        return latestEnd.isAfter(today.plusDays(EXPIRING_SOON_DAYS)) ? MemberStatus.ACTIVE : MemberStatus.EXPIRING_SOON;
    }
}
