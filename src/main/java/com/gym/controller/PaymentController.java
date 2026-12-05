package com.gym.controller;

import com.gym.dao.PaymentDao;
import com.gym.model.Payment;
import com.gym.model.UnpaidSubscription;
import com.gym.util.Forms;
import java.sql.SQLException;
import java.time.LocalDateTime;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;

/** Pays (part of) the member's oldest unpaid subscription. */
public class PaymentController {

    @FXML private Label memberLabel;
    @FXML private Label subscriptionLabel;
    @FXML private Label remainingLabel;
    @FXML private TextField amountField;
    @FXML private ComboBox<String> methodCombo;
    @FXML private Label errorLabel;

    private final PaymentDao paymentDao = new PaymentDao();
    private UnpaidSubscription unpaid;

    @FXML
    private void initialize() {
        methodCombo.getItems().setAll("CASH", "CARD");
        methodCombo.setValue("CASH");
    }

    public void setSubscription(String memberName, UnpaidSubscription u) {
        unpaid = u;
        memberLabel.setText(memberName);
        subscriptionLabel.setText(u.planName() + ", " + u.startDate() + " to " + u.endDate());
        remainingLabel.setText(Forms.money(u.remaining()));
        amountField.setText(Forms.money(u.remaining()).replace(',', '.'));
    }

    public boolean save() {
        Double amount = Forms.parseMoney(amountField.getText());
        if (amount == null || amount <= 0 || amount > unpaid.remaining() + 0.001) {
            errorLabel.setText("Amount must be more than 0 and at most " + Forms.money(unpaid.remaining()) + ".");
            return false;
        }
        try {
            paymentDao.insert(new Payment(null, unpaid.subscriptionId(), amount, LocalDateTime.now(), methodCombo.getValue()));
            return true;
        } catch (SQLException e) {
            errorLabel.setText("Database error: " + e.getMessage());
            return false;
        }
    }
}
