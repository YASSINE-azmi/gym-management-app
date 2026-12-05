package com.gym.util;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import javafx.scene.control.DatePicker;
import javafx.util.StringConverter;

/** Small helpers for reading form fields. */
public final class Forms {

    private Forms() {
    }

    /** Accepts "250", "250.5" and the French-style "250,5". Returns null if not a number. */
    public static Double parseMoney(String text) {
        try {
            double value = Double.parseDouble(text.trim().replace(',', '.'));
            return Double.isFinite(value) ? value : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    public static String money(double amount) {
        return "%.2f".formatted(amount);
    }

    /** Shows payment method codes (CASH, CARD) as translated labels in a ComboBox. */
    public static StringConverter<String> methodConverter() {
        return new StringConverter<>() {
            @Override
            public String toString(String code) {
                return code == null ? "" : I18n.t("method." + code);
            }

            @Override
            public String fromString(String text) {
                return null; // not editable
            }
        };
    }

    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    public static String dateTime(LocalDateTime value) {
        return DATE_TIME.format(value);
    }

    /**
     * Reads the date the user typed, even if they did not press Enter
     * (a DatePicker only updates its value on Enter or focus loss).
     * Returns null if empty; throws IllegalArgumentException if the text is not a valid date.
     */
    public static LocalDate date(DatePicker picker) {
        String text = picker.getEditor().getText().trim();
        if (text.isEmpty()) {
            return null;
        }
        try {
            return picker.getConverter().fromString(text);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException(I18n.t("form.invalidDate", text));
        }
    }
}
