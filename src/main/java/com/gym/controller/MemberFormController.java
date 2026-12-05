package com.gym.controller;

import com.gym.dao.MemberDao;
import com.gym.model.Member;
import com.gym.util.Forms;
import java.sql.SQLException;
import java.time.LocalDate;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;

/** Add / edit member dialog content. */
public class MemberFormController {

    @FXML private TextField firstNameField;
    @FXML private TextField lastNameField;
    @FXML private TextField phoneField;
    @FXML private TextField emailField;
    @FXML private DatePicker birthDatePicker;
    @FXML private ComboBox<String> genderCombo;
    @FXML private DatePicker joinDatePicker;
    @FXML private TextArea notesArea;
    @FXML private Label errorLabel;

    private final MemberDao memberDao = new MemberDao();
    private Integer memberId;

    @FXML
    private void initialize() {
        genderCombo.getItems().setAll("M", "F");
    }

    /** {@code null} means a new member. */
    public void setMember(Member m) {
        memberId = m == null ? null : m.id();
        joinDatePicker.setValue(m == null ? LocalDate.now() : m.joinDate());
        if (m != null) {
            firstNameField.setText(m.firstName());
            lastNameField.setText(m.lastName());
            phoneField.setText(m.phone());
            emailField.setText(m.email());
            birthDatePicker.setValue(m.birthDate());
            genderCombo.setValue(m.gender());
            notesArea.setText(m.notes());
        }
    }

    /** Validates and saves. Returns false (and shows why) if something is wrong. */
    public boolean save() {
        String first = firstNameField.getText().trim();
        String last = lastNameField.getText().trim();
        String phone = phoneField.getText().trim();
        String email = blankToNull(emailField.getText());
        LocalDate birth;
        LocalDate join;
        try {
            birth = Forms.date(birthDatePicker);
            join = Forms.date(joinDatePicker);
        } catch (IllegalArgumentException e) {
            return error(e.getMessage());
        }

        if (first.isEmpty() || last.isEmpty()) {
            return error("First and last name are required.");
        }
        if (first.length() > 50 || last.length() > 50) {
            return error("Names must be 50 characters or less.");
        }
        if (!phone.matches("\\+?[0-9 ]{6,20}")) {
            return error("Phone must contain 6 to 20 digits (spaces and a leading + allowed).");
        }
        if (email != null && !email.matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+")) {
            return error("Email is not valid.");
        }
        if (birth != null && !birth.isBefore(LocalDate.now())) {
            return error("Birth date must be in the past.");
        }
        if (join == null) {
            return error("Join date is required.");
        }

        Member m = new Member(memberId, first, last, phone, email, birth, genderCombo.getValue(), join,
                blankToNull(notesArea.getText()));
        try {
            if (memberId == null) {
                memberDao.insert(m);
            } else {
                memberDao.update(m);
            }
            return true;
        } catch (SQLException e) {
            return error(e.getMessage().contains("UNIQUE")
                    ? "Another member already uses the phone " + phone + "."
                    : "Database error: " + e.getMessage());
        }
    }

    private boolean error(String message) {
        errorLabel.setText(message);
        return false;
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
