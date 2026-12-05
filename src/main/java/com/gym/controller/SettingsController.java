package com.gym.controller;

import com.gym.util.I18n;
import com.gym.util.Theme;
import com.gym.App;
import com.gym.dao.AdminDao;
import com.gym.dao.SettingDao;
import com.gym.util.PasswordHasher;
import com.gym.util.WhatsApp;
import java.sql.SQLException;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.stage.Stage;
import javafx.util.StringConverter;

public class SettingsController {

    @FXML private PasswordField currentField;
    @FXML private PasswordField newField;
    @FXML private PasswordField confirmField;
    @FXML private Label messageLabel;
    @FXML private Label dataFileLabel;
    @FXML private ComboBox<String> languageCombo;
    @FXML private ComboBox<String> themeCombo;
    @FXML private TextField countryCodeField;
    @FXML private Label countryCodeMessage;

    private final AdminDao adminDao = new AdminDao();

    @FXML
    private void initialize() {
        dataFileLabel.setText(App.DATA_FILE.toString());

        languageCombo.getItems().setAll("en", "fr");
        languageCombo.setConverter(new StringConverter<>() {
            @Override
            public String toString(String code) {
                return "fr".equals(code) ? "Français" : "English"; // each language in its own name, so it can always be found
            }

            @Override
            public String fromString(String text) {
                return null; // not editable
            }
        });
        languageCombo.setValue(I18n.language());
        languageCombo.valueProperty().addListener((obs, old, code) -> changeLanguage(code));

        themeCombo.getItems().setAll(Theme.LIGHT, Theme.DARK);
        themeCombo.setConverter(new StringConverter<>() {
            @Override
            public String toString(String name) {
                return name == null ? "" : I18n.t("theme." + name);
            }

            @Override
            public String fromString(String text) {
                return null; // not editable
            }
        });
        themeCombo.setValue(Theme.current());
        themeCombo.valueProperty().addListener((obs, old, name) -> changeTheme(name));

        try {
            countryCodeField.setText(new SettingDao().get("country_code", WhatsApp.DEFAULT_COUNTRY_CODE));
        } catch (SQLException e) {
            show(I18n.t("error.db", e.getMessage()), true);
        }
        countryCodeField.textProperty().addListener((obs, old, code) -> changeCountryCode(code.trim()));
    }

    /** Saved as soon as it is valid, so there is no Save button to forget. */
    private void changeCountryCode(String code) {
        if (!code.matches("\\d{1,3}")) {
            countryCodeMessage.setText(I18n.t("settings.countryCodeInvalid"));
            Theme.mark(countryCodeMessage, true);
            return;
        }
        try {
            new SettingDao().set("country_code", code);
            countryCodeMessage.setText(I18n.t("settings.countryCodeSaved"));
            Theme.mark(countryCodeMessage, false);
        } catch (SQLException e) {
            countryCodeMessage.setText(I18n.t("error.db", e.getMessage()));
            Theme.mark(countryCodeMessage, true);
        }
    }

    private void changeTheme(String name) {
        try {
            new SettingDao().set("theme", name);
        } catch (SQLException e) {
            show(I18n.t("error.db", e.getMessage()), true);
            return;
        }
        Theme.set(name);
        Theme.apply(themeCombo.getScene()); // restyles the whole window at once, no reload needed
    }

    private void changeLanguage(String code) {
        try {
            new SettingDao().set("language", code);
        } catch (SQLException e) {
            show(I18n.t("error.db", e.getMessage()), true);
            return;
        }
        I18n.setLanguage(code);
        App.showMain((Stage) languageCombo.getScene().getWindow(), "settings"); // rebuild every screen in the new language
    }

    @FXML
    private void onChangePassword() {
        String current = currentField.getText();
        String next = newField.getText();
        try {
            if (!adminDao.checkPassword(current)) {
                show(I18n.t("settings.wrongCurrent"), true);
                currentField.clear();
                return;
            }
            if (next.length() < PasswordHasher.MIN_LENGTH) {
                show(I18n.t("password.tooShort", PasswordHasher.MIN_LENGTH), true);
                return;
            }
            if (!next.equals(confirmField.getText())) {
                show(I18n.t("password.mismatch"), true);
                return;
            }
            adminDao.setPassword(next);
            currentField.clear();
            newField.clear();
            confirmField.clear();
            show(I18n.t("settings.changed"), false);
        } catch (SQLException e) {
            show(I18n.t("error.db", e.getMessage()), true);
        }
    }

    private void show(String text, boolean error) {
        messageLabel.setText(text);
        Theme.mark(messageLabel, error);
    }
}
