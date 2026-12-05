package com.gym.model;

import java.time.LocalDate;

/** A subscription with its plan name and how much has been paid on it. */
public record SubscriptionSummary(int id, String planName, LocalDate startDate, LocalDate endDate,
                                  double price, double paid) {

    public double remaining() {
        return Math.round((price - paid) * 100) / 100.0;
    }
}
