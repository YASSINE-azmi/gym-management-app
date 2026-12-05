package com.gym.controller;

import com.gym.util.I18n;
import com.gym.dao.PaymentDao;
import com.gym.model.PaymentDetails;
import com.gym.util.Forms;
import com.gym.util.ReceiptPrinter;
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
import javafx.scene.control.TableView;

/** All payments in a date range, with total and receipt printing. */
public class PaymentsController {

    @FXML private DatePicker fromPicker;
    @FXML private DatePicker toPicker;
    @FXML private Button printButton;
    @FXML private Label messageLabel;
    @FXML private TableView<PaymentDetails> table;
    @FXML private TableColumn<PaymentDetails, String> idColumn;
    @FXML private TableColumn<PaymentDetails, String> dateColumn;
    @FXML private TableColumn<PaymentDetails, String> memberColumn;
    @FXML private TableColumn<PaymentDetails, String> planColumn;
    @FXML private TableColumn<PaymentDetails, String> amountColumn;
    @FXML private TableColumn<PaymentDetails, String> methodColumn;
    @FXML private Label totalLabel;

    private final PaymentDao paymentDao = new PaymentDao();

    @FXML
    private void initialize() {
        idColumn.setCellValueFactory(c -> text("#" + c.getValue().id()));
        dateColumn.setCellValueFactory(c -> text(Forms.dateTime(c.getValue().paidAt())));
        memberColumn.setCellValueFactory(c -> text(c.getValue().memberName()));
        planColumn.setCellValueFactory(c -> text(c.getValue().planName()));
        amountColumn.setCellValueFactory(c -> text(Forms.money(c.getValue().amount())));
        methodColumn.setCellValueFactory(c -> text(I18n.t("method." + c.getValue().method())));
        printButton.disableProperty().bind(table.getSelectionModel().selectedItemProperty().isNull());

        LocalDate today = LocalDate.now();
        fromPicker.setValue(today.withDayOfMonth(1)); // default: this month
        toPicker.setValue(today);
        fromPicker.valueProperty().addListener((obs, old, d) -> reload());
        toPicker.valueProperty().addListener((obs, old, d) -> reload());
        reload();
    }

    @FXML
    private void onPrint() {
        PaymentDetails selected = table.getSelectionModel().getSelectedItem();
        if (selected != null) {
            showMessage(ReceiptPrinter.print(selected, table.getScene().getWindow()), false);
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
            List<PaymentDetails> payments = paymentDao.findBetween(from, to);
            table.setItems(FXCollections.observableArrayList(payments));
            double total = payments.stream().mapToDouble(PaymentDetails::amount).sum();
            totalLabel.setText(I18n.t("payments.total", payments.size(), Forms.money(total)));
            showMessage("", false);
        } catch (SQLException e) {
            showMessage(I18n.t("error.db", e.getMessage()), true);
        }
    }

    private void showMessage(String text, boolean error) {
        messageLabel.setText(text);
        messageLabel.setStyle(error ? "-fx-text-fill: #c62828;" : "");
    }

    private static SimpleStringProperty text(String value) {
        return new SimpleStringProperty(value == null ? "" : value);
    }
}
