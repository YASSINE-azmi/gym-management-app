package com.gym.util;

import com.gym.App;
import java.util.ArrayList;
import java.util.List;
import javafx.scene.Scene;
import javafx.scene.control.Label;

/** Light / dark theme: style.css always, plus dark.css (which only overrides color variables) in dark mode. */
public final class Theme {

    public static final String LIGHT = "light";
    public static final String DARK = "dark";

    private static String current = LIGHT;

    private Theme() {
    }

    public static void set(String name) {
        current = DARK.equals(name) ? DARK : LIGHT;
    }

    public static String current() {
        return current;
    }

    public static List<String> stylesheets() {
        List<String> sheets = new ArrayList<>();
        sheets.add(App.class.getResource("style.css").toExternalForm());
        if (DARK.equals(current)) {
            sheets.add(App.class.getResource("dark.css").toExternalForm());
        }
        return sheets;
    }

    /** Applies the current theme to a window; takes effect immediately. */
    public static void apply(Scene scene) {
        scene.getStylesheets().setAll(stylesheets());
    }

    /** Colors a message label red (error) or green (success) using the theme's colors. */
    public static void mark(Label label, boolean error) {
        label.getStyleClass().removeAll("error-text", "success-text");
        label.getStyleClass().add(error ? "error-text" : "success-text");
    }
}
