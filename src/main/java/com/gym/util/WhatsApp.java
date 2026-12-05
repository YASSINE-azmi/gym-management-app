package com.gym.util;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

/**
 * "Click to chat" links: https://wa.me/&lt;number&gt;?text=&lt;message&gt; opens WhatsApp (Desktop or Web)
 * with the message already written. Nothing is sent until the admin presses Send. No account or API key.
 */
public final class WhatsApp {

    public static final String DEFAULT_COUNTRY_CODE = "212"; // Morocco

    private WhatsApp() {
    }

    /**
     * The international number WhatsApp expects (digits only, no + or 00), or null if there are no digits.
     * "0612 34 56 78" with country code 212 gives "212612345678"; "+33 6 12..." and "0033 6 12..." keep their own code.
     */
    public static String internationalNumber(String phone, String countryCode) {
        if (phone == null) {
            return null;
        }
        boolean hasPlus = phone.trim().startsWith("+");
        String digits = phone.replaceAll("\\D", "");
        if (digits.isEmpty()) {
            return null;
        }
        if (hasPlus) {
            return digits;
        }
        if (digits.startsWith("00")) {
            return digits.substring(2);
        }
        if (digits.startsWith("0")) {
            return countryCode + digits.substring(1);
        }
        return digits.startsWith(countryCode) ? digits : countryCode + digits;
    }

    public static String link(String internationalNumber, String message) {
        // URLEncoder writes spaces as "+", which WhatsApp shows literally: use %20
        return "https://wa.me/" + internationalNumber + "?text="
                + URLEncoder.encode(message, StandardCharsets.UTF_8).replace("+", "%20");
    }
}
