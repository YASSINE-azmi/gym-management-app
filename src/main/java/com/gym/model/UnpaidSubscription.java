package com.gym.model;

import java.time.LocalDate;

/** A subscription that is not fully paid yet, with the amount still owed on it. */
public record UnpaidSubscription(int subscriptionId, String planName, LocalDate startDate, LocalDate endDate,
                                 double remaining) {
}
