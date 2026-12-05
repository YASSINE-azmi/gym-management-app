package com.gym.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

class WhatsAppTest {

    @Test
    void localNumbersGetTheCountryCode() {
        assertEquals("212612345678", WhatsApp.internationalNumber("0612345678", "212"));
        assertEquals("212612345678", WhatsApp.internationalNumber("06 12 34 56 78", "212"));
        assertEquals("212612345678", WhatsApp.internationalNumber("612345678", "212"));      // without the leading 0
        assertEquals("212612345678", WhatsApp.internationalNumber("212612345678", "212"));   // already international
    }

    @Test
    void numbersWithTheirOwnCountryCodeAreKept() {
        assertEquals("33612345678", WhatsApp.internationalNumber("+33 6 12 34 56 78", "212"));
        assertEquals("33612345678", WhatsApp.internationalNumber("0033612345678", "212"));
        assertEquals("212612345678", WhatsApp.internationalNumber("+212 612-345-678", "212"));
    }

    @Test
    void noDigitsMeansNoNumber() {
        assertNull(WhatsApp.internationalNumber(null, "212"));
        assertNull(WhatsApp.internationalNumber(" + ", "212"));
    }

    @Test
    void linkEncodesTheMessage() {
        assertEquals("https://wa.me/212612345678?text=Bonjour%20Sara%2C%20%C3%A0%20bient%C3%B4t%20%21%0Amerci",
                WhatsApp.link("212612345678", "Bonjour Sara, à bientôt !\nmerci"));
    }
}
