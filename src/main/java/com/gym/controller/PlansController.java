package com.gym.controller;

import com.gym.dao.PlanDao;
import com.gym.model.Plan;
import java.sql.SQLException;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;

public class PlansController {

    @FXML private TableView<Plan> table;
    @FXML private TableColumn<Plan, String> nameColumn;
    @FXML private TableColumn<Plan, Integer> durationColumn;
    @FXML private TableColumn<Plan, String> priceColumn;
    @FXML private Label formTitle;
    @FXML private TextField nameField;
    @FXML private TextField durationField;
    @FXML private TextField priceField;
    @FXML private Label errorLabel;
    @FXML private Button deleteButton;

    private final PlanDao planDao = new PlanDao();

    @FXML
    private void initialize() {
        nameColumn.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().name()));
        durationColumn.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().durationDays()));
        priceColumn.setCellValueFactory(c -> new SimpleStringProperty("%.2f".formatted(c.getValue().price())));
        table.getSelectionModel().selectedItemProperty().addListener((obs, old, plan) -> fillForm(plan));
        reload();
        fillForm(null);
    }

    @FXML
    private void onSave() {
        Plan selected = table.getSelectionModel().getSelectedItem();
        String name = nameField.getText().trim();
        Integer duration = parseInt(durationField.getText());
        Double price = parsePrice(priceField.getText());

        if (name.isEmpty() || name.length() > 50) {
            showError("Name is required (max 50 characters).");
        } else if (duration == null || duration <= 0) {
            showError("Duration must be a whole number of days greater than 0.");
        } else if (price == null || price < 0) {
            showError("Price must be a number of 0 or more.");
        } else {
            try {
                Plan plan = new Plan(selected == null ? null : selected.id(), name, duration, price);
                if (selected == null) {
                    planDao.insert(plan);
                } else {
                    planDao.update(plan);
                }
                reload();
                fillForm(null);
            } catch (SQLException e) {
                showError(e.getMessage().contains("UNIQUE")
                        ? "A plan named \"" + name + "\" already exists."
                        : "Database error: " + e.getMessage());
            }
        }
    }

    @FXML
    private void onNew() {
        table.getSelectionModel().clearSelection();
        fillForm(null);
        nameField.requestFocus();
    }

    @FXML
    private void onDelete() {
        Plan selected = table.getSelectionModel().getSelectedItem();
        if (selected == null) {
            return;
        }
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                "Delete the plan \"" + selected.name() + "\"?", ButtonType.YES, ButtonType.NO);
        confirm.setHeaderText(null);
        if (confirm.showAndWait().orElse(ButtonType.NO) != ButtonType.YES) {
            return;
        }
        try {
            planDao.delete(selected.id());
            reload();
            fillForm(null);
        } catch (SQLException e) {
            showError(e.getMessage().contains("FOREIGN KEY")
                    ? "This plan is used by subscriptions, so it cannot be deleted."
                    : "Database error: " + e.getMessage());
        }
    }

    private void reload() {
        try {
            table.setItems(FXCollections.observableArrayList(planDao.findAll()));
        } catch (SQLException e) {
            showError("Database error: " + e.getMessage());
        }
    }

    private void fillForm(Plan plan) {
        formTitle.setText(plan == null ? "New plan" : "Edit plan");
        nameField.setText(plan == null ? "" : plan.name());
        durationField.setText(plan == null ? "" : String.valueOf(plan.durationDays()));
        priceField.setText(plan == null ? "" : "%.2f".formatted(plan.price()).replace(',', '.'));
        deleteButton.setDisable(plan == null);
        errorLabel.setText("");
    }

    private void showError(String message) {
        errorLabel.setText(message);
    }

    private static Integer parseInt(String text) {
        try {
            return Integer.parseInt(text.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /** Accepts "250", "250.5" and the French-style "250,5". */
    private static Double parsePrice(String text) {
        try {
            double value = Double.parseDouble(text.trim().replace(',', '.'));
            return Double.isFinite(value) ? value : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
