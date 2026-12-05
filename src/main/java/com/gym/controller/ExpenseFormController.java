package com.gym.controller;

import com.gym.dao.ExpenseDao;
import com.gym.model.Expense;
import com.gym.util.Forms;
import com.gym.util.I18n;
import java.sql.SQLException;
import java.time.LocalDate;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.util.StringConverter;

/** Add / edit expense dialog content. */
public class ExpenseFormController {

    private static final int MAX_NOTE = 200;

    @FXML private DatePicker datePicker;
    @FXML private ComboBox<String> categoryCombo;
    @FXML private TextField amountField;
    @FXML private TextArea noteArea;
    @FXML private Label errorLabel;

    private final ExpenseDao expenseDao = new ExpenseDao();
    private Integer expenseId;

    @FXML
    private void initialize() {
        categoryCombo.getItems().setAll(Expense.CATEGORIES);
        categoryCombo.setConverter(new StringConverter<>() {
            @Override
            public String toString(String code) {
                return code == null ? "" : I18n.t("expense." + code);
            }

            @Override
            public String fromString(String text) {
                return null; // not editable
            }
        });
    }

    /** {@code null} means a new expense, dated today. */
    public void setExpense(Expense e) {
        expenseId = e == null ? null : e.id();
        datePicker.setValue(e == null ? LocalDate.now() : e.spentOn());
        if (e != null) {
            categoryCombo.setValue(e.category());
            amountField.setText(Forms.money(e.amount()).replace(',', '.'));
            noteArea.setText(e.note());
        }
    }

    /** Validates and saves. Returns false (and shows why) if something is wrong. */
    public boolean save() {
        LocalDate date;
        try {
            date = Forms.date(datePicker);
        } catch (IllegalArgumentException ex) {
            return error(ex.getMessage());
        }
        Double amount = Forms.parseMoney(amountField.getText());
        String note = noteArea.getText() == null || noteArea.getText().isBlank() ? null : noteArea.getText().trim();

        if (date == null) {
            return error(I18n.t("expenses.dateRequired"));
        }
        if (categoryCombo.getValue() == null) {
            return error(I18n.t("expenses.categoryRequired"));
        }
        if (amount == null || amount <= 0) {
            return error(I18n.t("expenses.amountInvalid"));
        }
        if (note != null && note.length() > MAX_NOTE) {
            return error(I18n.t("expenses.noteTooLong", MAX_NOTE));
        }
        try {
            Expense e = new Expense(expenseId, date, categoryCombo.getValue(), amount, note);
            if (expenseId == null) {
                expenseDao.insert(e);
            } else {
                expenseDao.update(e);
            }
            return true;
        } catch (SQLException ex) {
            return error(I18n.t("error.db", ex.getMessage()));
        }
    }

    private boolean error(String message) {
        errorLabel.setText(message);
        return false;
    }
}
