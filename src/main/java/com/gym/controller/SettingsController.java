package com.gym.controller;

import com.gym.util.I18n;
import com.gym.App;
import com.gym.dao.AdminDao;
import com.gym.dao.SettingDao;
import com.gym.util.PasswordHasher;
import java.sql.SQLException;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.stage.Stage;
import javafx.util.StringConverter;

public class SettingsController {

    @FXML private PasswordField currentField;
    @FXML private PasswordField newField;
    @FXML private PasswordField confirmField;
    @FXML private Label messageLabel;
    @FXML private Label dataFileLabel;
    @FXML private ComboBox<String> languageCombo;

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
        messageLabel.setStyle(error ? "-fx-text-fill: #c62828;" : "-fx-text-fill: #2e7d32;");
    }
}
