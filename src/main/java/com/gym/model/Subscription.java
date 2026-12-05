package com.gym.model;

import java.time.LocalDate;

/**
 * {@code endDate} is the last day the member may train (inclusive).
 * {@code price} is what the member owes: the plan price at subscription time minus {@code discount}.
 */
public record Subscription(Integer id, int memberId, int planId, LocalDate startDate, LocalDate endDate,
                           double price, double discount) {

    /** Without discount. */
    public Subscription(Integer id, int memberId, int planId, LocalDate startDate, LocalDate endDate, double price) {
        this(id, memberId, planId, startDate, endDate, price, 0);
    }
}
