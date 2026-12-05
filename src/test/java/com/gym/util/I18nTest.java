package com.gym.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gym.model.MemberStatus;
import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class I18nTest {

    private static final Path RESOURCES = Path.of("src/main/resources/com/gym");

    @AfterEach
    void backToEnglish() {
        I18n.setLanguage("en");
    }

    @Test
    void englishAndFrenchHaveExactlyTheSameKeys() throws IOException {
        Set<String> en = keys("messages_en.properties");
        Set<String> fr = keys("messages_fr.properties");
        Set<String> onlyEn = new TreeSet<>(en);
        onlyEn.removeAll(fr);
        Set<String> onlyFr = new TreeSet<>(fr);
        onlyFr.removeAll(en);
        assertEquals(Set.of(), onlyEn, "missing in French");
        assertEquals(Set.of(), onlyFr, "missing in English");
    }

    @Test
    void everyKeyUsedInFxmlAndCodeExists() throws IOException {
        Set<String> used = new TreeSet<>();
        // FXML: text="%key"
        scan(RESOURCES.resolve("view"), ".fxml", Pattern.compile("\"%([\\w.]+)\""), used);
        // Java: string literals that look like keys inside I18n.t(...), including both sides of a ?: choice
        Pattern call = Pattern.compile("I18n\\.t\\(([^;]*)");
        Pattern literal = Pattern.compile("\"([a-z]+\\.[\\w.]*\\w)\"");
        try (Stream<Path> files = Files.walk(Path.of("src/main/java"))) {
            for (Path f : files.filter(p -> p.toString().endsWith(".java")).toList()) {
                Matcher c = call.matcher(Files.readString(f));
                while (c.find()) {
                    Matcher l = literal.matcher(c.group(1));
                    while (l.find()) {
                        used.add(l.group(1));
                    }
                }
            }
        }
        // keys built at runtime: "status." + enum name, "method." + payment method
        for (MemberStatus s : MemberStatus.values()) {
            used.add("status." + s.name());
        }
        used.add("method.CASH");
        used.add("method.CARD");
        used.add("theme." + Theme.LIGHT);
        used.add("theme." + Theme.DARK);
        for (String category : com.gym.model.Expense.CATEGORIES) {
            used.add("expense." + category);
        }

        Set<String> missing = new TreeSet<>(used);
        missing.removeAll(keys("messages_en.properties"));
        assertTrue(used.size() > 150, "scan found too few keys: " + used.size());
        assertEquals(Set.of(), missing, "keys used but not defined");
    }

    @Test
    void placeholdersAreReplacedAndApostrophesKept() {
        I18n.setLanguage("fr");
        assertEquals("fr", I18n.language());
        assertEquals("Entrée de Sara Alami enregistrée.", I18n.t("checkin.done", "Sara Alami"));
        assertEquals("Impossible d'ouvrir cet écran : boom", I18n.t("main.cannotOpen", "boom"));
        assertEquals("Expiré", MemberStatus.EXPIRED.toString());

        I18n.setLanguage("en");
        assertEquals("Sara Alami checked in. Subscription: Expired.",
                I18n.t("checkin.doneWarn", "Sara Alami", MemberStatus.EXPIRED));
    }

    @Test
    void unknownLanguageFallsBackToEnglish() {
        I18n.setLanguage("de");
        assertEquals("en", I18n.language());
        assertEquals("Members", I18n.t("nav.members"));
    }

    private static Set<String> keys(String file) throws IOException {
        Properties p = new Properties();
        try (Reader r = Files.newBufferedReader(RESOURCES.resolve(file), StandardCharsets.UTF_8)) {
            p.load(r);
        }
        return new TreeSet<>(p.stringPropertyNames());
    }

    private static void scan(Path dir, String ext, Pattern pattern, Set<String> into) throws IOException {
        try (Stream<Path> files = Files.list(dir)) {
            for (Path f : files.filter(p -> p.toString().endsWith(ext)).toList()) {
                Matcher m = pattern.matcher(Files.readString(f));
                while (m.find()) {
                    into.add(m.group(1));
                }
            }
        }
    }
}
