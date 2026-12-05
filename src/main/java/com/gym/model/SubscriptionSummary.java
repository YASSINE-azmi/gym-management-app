package com.gym.model;

import java.time.LocalDate;

/** A subscription with its plan name and how much has been paid on it. {@code price} is after {@code discount}. */
public record SubscriptionSummary(int id, String planName, LocalDate startDate, LocalDate endDate,
                                  double price, double discount, double paid) {

    public double remaining() {
        return Math.round((price - paid) * 100) / 100.0;
    }
}
