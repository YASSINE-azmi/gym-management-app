package com.gym.controller;

import com.gym.App;
import com.gym.dao.AdminDao;
import com.gym.util.PasswordHasher;
import java.sql.SQLException;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;

public class SettingsController {

    @FXML private PasswordField currentField;
    @FXML private PasswordField newField;
    @FXML private PasswordField confirmField;
    @FXML private Label messageLabel;
    @FXML private Label dataFileLabel;

    private final AdminDao adminDao = new AdminDao();

    @FXML
    private void initialize() {
        dataFileLabel.setText(App.DATA_FILE.toString());
    }

    @FXML
    private void onChangePassword() {
        String current = currentField.getText();
        String next = newField.getText();
        try {
            if (!adminDao.checkPassword(current)) {
                show("Current password is wrong.", true);
                currentField.clear();
                return;
            }
            if (next.length() < PasswordHasher.MIN_LENGTH) {
                show("New password must be at least " + PasswordHasher.MIN_LENGTH + " characters.", true);
                return;
            }
            if (!next.equals(confirmField.getText())) {
                show("New passwords do not match.", true);
                return;
            }
            adminDao.setPassword(next);
            currentField.clear();
            newField.clear();
            confirmField.clear();
            show("Password changed. Use the new password next time you log in.", false);
        } catch (SQLException e) {
            show("Database error: " + e.getMessage(), true);
        }
    }

    private void show(String text, boolean error) {
        messageLabel.setText(text);
        messageLabel.setStyle(error ? "-fx-text-fill: #c62828;" : "-fx-text-fill: #2e7d32;");
    }
}
