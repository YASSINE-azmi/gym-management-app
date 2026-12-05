package com.gym.model;

import java.time.LocalDate;

/** {@code endDate} is the last day the member may train (inclusive). {@code price} is copied from the plan. */
public record Subscription(Integer id, int memberId, int planId, LocalDate startDate, LocalDate endDate, double price) {
}
