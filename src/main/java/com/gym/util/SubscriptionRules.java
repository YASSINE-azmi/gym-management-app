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

    /**
     * The discount in money for what the admin typed: "50" is an amount, "10%" a percentage of {@code price}
     * (commas accepted, e.g. "12,5%"). Blank means no discount. Returns null if invalid: not a number,
     * negative, above 100%, or more than the price. Rounded to cents.
     */
    public static Double discount(String input, double price) {
        String text = input == null ? "" : input.trim();
        if (text.isEmpty()) {
            return 0.0;
        }
        boolean percent = text.endsWith("%");
        Double value = Forms.parseMoney(percent ? text.substring(0, text.length() - 1) : text);
        if (value == null || value < 0 || (percent && value > 100)) {
            return null;
        }
        double amount = round(percent ? price * value / 100 : value);
        return amount > price ? null : amount;
    }

    /** Price after discount, rounded to cents. */
    public static double finalPrice(double price, double discount) {
        return round(price - discount);
    }

    private static double round(double money) {
        return Math.round(money * 100) / 100.0;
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
