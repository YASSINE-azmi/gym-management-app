package com.gym.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class ThemeTest {

    private static final Path CSS = Path.of("src/main/resources/com/gym");

    @AfterEach
    void backToLight() {
        Theme.set(Theme.LIGHT);
    }

    @Test
    void darkAddsOneStylesheetAndUnknownMeansLight() {
        Theme.set(Theme.LIGHT);
        assertEquals(1, Theme.stylesheets().size());
        assertTrue(Theme.stylesheets().get(0).endsWith("style.css"));

        Theme.set(Theme.DARK);
        assertEquals(2, Theme.stylesheets().size());
        assertTrue(Theme.stylesheets().get(1).endsWith("dark.css"));

        Theme.set("purple");
        assertEquals(Theme.LIGHT, Theme.current());
    }

    /** dark.css must only override variables that style.css defines, otherwise a typo silently does nothing. */
    @Test
    void darkThemeOverridesExactlyTheLightVariables() throws Exception {
        assertEquals(variables("style.css"), variables("dark.css"));
    }

    private static Set<String> variables(String file) throws Exception {
        String css = Files.readString(CSS.resolve(file));
        Matcher root = Pattern.compile("\\.root\\s*\\{([^}]*)}").matcher(css);
        assertTrue(root.find(), "no .root block in " + file);
        Set<String> names = new TreeSet<>();
        Matcher var = Pattern.compile("(-gym-[\\w-]+|-fx-base|-fx-background|-fx-control-inner-background|-fx-accent|-fx-focus-color)\\s*:").matcher(root.group(1));
        while (var.find()) {
            names.add(var.group(1));
        }
        return names;
    }
}
