package com.gym.model;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * A payment with who paid, for which subscription, and the subscription's totals <b>as of this payment</b>
 * ({@code paidToDate} counts this payment and the earlier ones only), so a reprinted receipt stays correct.
 */
public record PaymentDetails(int id, LocalDateTime paidAt, double amount, String method,
                             String memberName, String planName,
                             int memberId, String memberPhone, LocalDate startDate, LocalDate endDate,
                             double subscriptionPrice, double paidToDate) {

    /** What was still owed on the subscription right after this payment. */
    public double remainingAfter() {
        return Math.max(0, Math.round((subscriptionPrice - paidToDate) * 100) / 100.0);
    }
}
