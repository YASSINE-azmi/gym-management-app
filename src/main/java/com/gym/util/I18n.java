package com.gym.util;

import java.util.Locale;
import java.util.ResourceBundle;

/** Translated texts from com/gym/messages_xx.properties. Language codes: "en", "fr". */
public final class I18n {

    public static final String DEFAULT_LANGUAGE = "en";

    private static String language = DEFAULT_LANGUAGE;
    private static ResourceBundle bundle = load(DEFAULT_LANGUAGE);

    private I18n() {
    }

    /** Switches the language for texts loaded from now on. Also sets the default locale (number format, date pickers). */
    public static void setLanguage(String code) {
        language = "fr".equals(code) ? "fr" : DEFAULT_LANGUAGE;
        bundle = load(language);
        Locale.setDefault(Locale.forLanguageTag(language));
    }

    public static String language() {
        return language;
    }

    /** For FXMLLoader, so FXML can use text="%key". */
    public static ResourceBundle bundle() {
        return bundle;
    }

    /**
     * The text for {@code key}, with {0}, {1}, ... replaced by {@code args}.
     * Plain replacement on purpose: MessageFormat would treat the apostrophes of French text as quotes.
     */
    public static String t(String key, Object... args) {
        String text = bundle.getString(key);
        for (int i = 0; i < args.length; i++) {
            text = text.replace("{" + i + "}", String.valueOf(args[i]));
        }
        return text;
    }

    private static ResourceBundle load(String code) {
        // each language has its own file, so lookup never falls back to the Windows language
        return ResourceBundle.getBundle("com.gym.messages", Locale.forLanguageTag(code));
    }
}
