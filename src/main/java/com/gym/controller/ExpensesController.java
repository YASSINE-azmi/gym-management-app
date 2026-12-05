package com.gym.controller;

import com.gym.dao.ExpenseDao;
import com.gym.model.Expense;
import com.gym.util.Dialogs;
import com.gym.util.Forms;
import com.gym.util.I18n;
import com.gym.util.Theme;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.stage.Window;

/** Expenses in a date range, with total; add / edit / delete through a dialog. */
public class ExpensesController {

    @FXML private DatePicker fromPicker;
    @FXML private DatePicker toPicker;
    @FXML private Button editButton;
    @FXML private Button deleteButton;
    @FXML private Label messageLabel;
    @FXML private TableView<Expense> table;
    @FXML private TableColumn<Expense, String> dateColumn;
    @FXML private TableColumn<Expense, String> categoryColumn;
    @FXML private TableColumn<Expense, String> amountColumn;
    @FXML private TableColumn<Expense, String> noteColumn;
    @FXML private Label totalLabel;

    private final ExpenseDao expenseDao = new ExpenseDao();

    @FXML
    private void initialize() {
        dateColumn.setCellValueFactory(c -> text(c.getValue().spentOn().toString()));
        categoryColumn.setCellValueFactory(c -> text(I18n.t("expense." + c.getValue().category())));
        amountColumn.setCellValueFactory(c -> text(Forms.money(c.getValue().amount())));
        noteColumn.setCellValueFactory(c -> text(c.getValue().note()));
        table.setRowFactory(tv -> {
            TableRow<Expense> row = new TableRow<>();
            row.setOnMouseClicked(e -> {
                if (e.getClickCount() == 2 && !row.isEmpty()) {
                    onEdit();
                }
            });
            return row;
        });
        var noSelection = table.getSelectionModel().selectedItemProperty().isNull();
        editButton.disableProperty().bind(noSelection);
        deleteButton.disableProperty().bind(noSelection);

        LocalDate today = LocalDate.now();
        fromPicker.setValue(today.withDayOfMonth(1)); // default: this month
        toPicker.setValue(today);
        fromPicker.valueProperty().addListener((obs, old, d) -> reload());
        toPicker.valueProperty().addListener((obs, old, d) -> reload());
        reload();
    }

    @FXML
    private void onAdd() {
        if (Dialogs.<ExpenseFormController>show(window(), I18n.t("expenses.add"), "expense-form", f -> f.setExpense(null),
                ExpenseFormController::save)) {
            reload();
        }
    }

    @FXML
    private void onEdit() {
        Expense selected = table.getSelectionModel().getSelectedItem();
        if (selected != null && Dialogs.<ExpenseFormController>show(window(), I18n.t("expenses.edit"), "expense-form",
                f -> f.setExpense(selected), ExpenseFormController::save)) {
            reload();
        }
    }

    @FXML
    private void onDelete() {
        Expense selected = table.getSelectionModel().getSelectedItem();
        if (selected == null || !Dialogs.confirm(I18n.t("expenses.confirmDelete",
                I18n.t("expense." + selected.category()), Forms.money(selected.amount()), selected.spentOn()))) {
            return;
        }
        try {
            expenseDao.delete(selected.id());
            reload();
        } catch (SQLException e) {
            showMessage(I18n.t("error.db", e.getMessage()), true);
        }
    }

    private void reload() {
        LocalDate from = fromPicker.getValue();
        LocalDate to = toPicker.getValue();
        if (from == null || to == null || from.isAfter(to)) {
            table.getItems().clear();
            totalLabel.setText("");
            showMessage(I18n.t("payments.badPeriod"), true);
            return;
        }
        try {
            List<Expense> expenses = expenseDao.findBetween(from, to);
            table.setItems(FXCollections.observableArrayList(expenses));
            double total = expenses.stream().mapToDouble(Expense::amount).sum();
            totalLabel.setText(I18n.t("expenses.total", expenses.size(), Forms.money(total)));
            showMessage("", false);
        } catch (SQLException e) {
            showMessage(I18n.t("error.db", e.getMessage()), true);
        }
    }

    private void showMessage(String text, boolean error) {
        messageLabel.setText(text);
        Theme.mark(messageLabel, error);
    }

    private Window window() {
        return table.getScene().getWindow();
    }

    private static SimpleStringProperty text(String value) {
        return new SimpleStringProperty(value == null ? "" : value);
    }
}
