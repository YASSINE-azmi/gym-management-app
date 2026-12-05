package com.gym.controller;

import com.gym.App;
import com.gym.dao.AdminDao;
import com.gym.util.PasswordHasher;
import java.sql.SQLException;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.stage.Stage;

public class LoginController {

    @FXML private Label infoLabel;
    @FXML private PasswordField passwordField;
    @FXML private PasswordField confirmField;
    @FXML private Label errorLabel;
    @FXML private Button submitButton;

    private final AdminDao adminDao = new AdminDao();
    private boolean firstRun;

    @FXML
    private void initialize() {
        try {
            firstRun = !adminDao.exists();
        } catch (SQLException e) {
            showError("Database error: " + e.getMessage());
            submitButton.setDisable(true);
            return;
        }
        confirmField.setVisible(firstRun);
        confirmField.setManaged(firstRun);
        infoLabel.setText(firstRun ? "First launch: create the admin password." : "Enter the admin password.");
        submitButton.setText(firstRun ? "Create password" : "Log in");
    }

    @FXML
    private void onSubmit() {
        String password = passwordField.getText();
        try {
            if (firstRun) {
                if (password.length() < PasswordHasher.MIN_LENGTH) {
                    showError("Password must be at least " + PasswordHasher.MIN_LENGTH + " characters.");
                    return;
                }
                if (!password.equals(confirmField.getText())) {
                    showError("Passwords do not match.");
                    return;
                }
                adminDao.setPassword(password);
            } else if (!adminDao.checkPassword(password)) {
                showError("Wrong password.");
                passwordField.clear();
                return;
            }
            App.showMain((Stage) submitButton.getScene().getWindow());
        } catch (SQLException e) {
            showError("Database error: " + e.getMessage());
        }
    }

    private void showError(String message) {
        errorLabel.setText(message);
    }
}
