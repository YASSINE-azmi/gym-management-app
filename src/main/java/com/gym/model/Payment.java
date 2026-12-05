package com.gym.model;

import java.time.LocalDateTime;

/** {@code method} is "CASH" or "CARD". */
public record Payment(Integer id, int subscriptionId, double amount, LocalDateTime paidAt, String method) {
}
