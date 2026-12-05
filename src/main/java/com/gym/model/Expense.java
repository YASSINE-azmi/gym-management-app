package com.gym.model;

import java.time.LocalDate;
import java.util.List;

/** Money spent by the gym. {@code category} is one of {@link #CATEGORIES}; {@code note} is optional. */
public record Expense(Integer id, LocalDate spentOn, String category, double amount, String note) {

    /** Stored codes; shown translated via the keys "expense.&lt;CODE&gt;". */
    public static final List<String> CATEGORIES = List.of("RENT", "SALARIES", "EQUIPMENT", "UTILITIES", "OTHER");
}
