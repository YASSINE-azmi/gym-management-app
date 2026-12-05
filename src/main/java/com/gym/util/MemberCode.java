package com.gym.util;

import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Member codes printed on cards: "M" + member id on 6 digits, e.g. M000123. */
public final class MemberCode {

    /** At least 6 digits, as printed: a shorter "M0001" is someone typing part of a code, not a full code. */
    private static final Pattern CODE = Pattern.compile("M(\\d{6,9})");

    /**
     * A USB scanner set to a US keyboard, plugged into a Windows set to French AZERTY, types the characters
     * found at the same key positions: "M000123" arrives as "?ààà&é\"". These are turned back into the code.
     */
    private static final Map<Character, Character> AZERTY_TO_US = Map.ofEntries(
            Map.entry('&', '1'), Map.entry('é', '2'), Map.entry('"', '3'), Map.entry('\'', '4'), Map.entry('(', '5'),
            Map.entry('-', '6'), Map.entry('è', '7'), Map.entry('_', '8'), Map.entry('ç', '9'), Map.entry('à', '0'),
            Map.entry('?', 'M'), Map.entry(',', 'M'));

    private MemberCode() {
    }

    public static String of(int memberId) {
        return "M%06d".formatted(memberId);
    }

    /** The member id in a scanned or typed code, or null if the text is not a member code. */
    public static Integer parse(String text) {
        if (text == null) {
            return null;
        }
        StringBuilder sb = new StringBuilder();
        for (char ch : text.trim().toCharArray()) {
            sb.append(AZERTY_TO_US.getOrDefault(ch, Character.toUpperCase(ch)));
        }
        Matcher m = CODE.matcher(sb);
        return m.matches() ? Integer.valueOf(m.group(1)) : null;
    }
}
