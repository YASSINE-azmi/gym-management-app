package com.gym.model;

/**
 * A membership plan. {@code id} is null until saved.
 * shortcut: price is a double (SQLite REAL), fine for display and sums of whole amounts; switch to BigDecimal if cents rounding ever shows up.
 */
public record Plan(Integer id, String name, int durationDays, double price) {
}
