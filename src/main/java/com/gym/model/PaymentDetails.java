package com.gym.model;

import java.time.LocalDateTime;

/** A payment with who paid and for which plan. */
public record PaymentDetails(int id, LocalDateTime paidAt, double amount, String method,
                             String memberName, String planName) {
}
