package com.gym.controller;

import com.gym.util.I18n;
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
            showError(I18n.t("error.db", e.getMessage()));
            submitButton.setDisable(true);
            return;
        }
        confirmField.setVisible(firstRun);
        confirmField.setManaged(firstRun);
        infoLabel.setText(I18n.t(firstRun ? "login.firstRun" : "login.enter"));
        submitButton.setText(I18n.t(firstRun ? "login.create" : "login.login"));
    }

    @FXML
    private void onSubmit() {
        String password = passwordField.getText();
        try {
            if (firstRun) {
                if (password.length() < PasswordHasher.MIN_LENGTH) {
                    showError(I18n.t("password.tooShort", PasswordHasher.MIN_LENGTH));
                    return;
                }
                if (!password.equals(confirmField.getText())) {
                    showError(I18n.t("password.mismatch"));
                    return;
                }
                adminDao.setPassword(password);
            } else if (!adminDao.checkPassword(password)) {
                showError(I18n.t("login.wrong"));
                passwordField.clear();
                return;
            }
            App.showMain((Stage) submitButton.getScene().getWindow());
        } catch (SQLException e) {
            showError(I18n.t("error.db", e.getMessage()));
        }
    }

    private void showError(String message) {
        errorLabel.setText(message);
    }
}
