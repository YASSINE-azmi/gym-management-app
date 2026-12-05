package com.gym.controller;

import com.gym.dao.PlanDao;
import com.gym.dao.SubscriptionDao;
import com.gym.model.MemberOverview;
import com.gym.model.Plan;
import com.gym.model.Subscription;
import com.gym.util.Dialogs;
import com.gym.util.Forms;
import com.gym.util.SubscriptionRules;
import java.sql.SQLException;
import java.time.LocalDate;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.util.StringConverter;

/** New subscription or renewal, with an optional first payment. */
public class SubscribeController {

    @FXML private Label memberLabel;
    @FXML private ComboBox<Plan> planCombo;
    @FXML private DatePicker startPicker;
    @FXML private Label endLabel;
    @FXML private TextField amountField;
    @FXML private ComboBox<String> methodCombo;
    @FXML private Label errorLabel;

    private final SubscriptionDao subscriptionDao = new SubscriptionDao();
    private int memberId;
    private LocalDate latestEnd;

    @FXML
    private void initialize() {
        planCombo.setConverter(new StringConverter<>() {
            @Override
            public String toString(Plan p) {
                return p == null ? "" : p.name() + " (" + p.durationDays() + " days, " + Forms.money(p.price()) + ")";
            }

            @Override
            public Plan fromString(String s) {
                return null; // not editable
            }
        });
        try {
            planCombo.getItems().setAll(new PlanDao().findAll());
        } catch (SQLException e) {
            errorLabel.setText("Database error: " + e.getMessage());
        }
        if (planCombo.getItems().isEmpty()) {
            errorLabel.setText("No plans yet: create one on the Plans screen first.");
        }
        methodCombo.getItems().setAll("CASH", "CARD");
        methodCombo.setValue("CASH");

        planCombo.valueProperty().addListener((obs, old, plan) -> {
            amountField.setText(plan == null ? "" : Forms.money(plan.price()).replace(',', '.'));
            updateEnd();
        });
        startPicker.valueProperty().addListener((obs, old, d) -> updateEnd());
    }

    public void setMember(MemberOverview member) {
        memberId = member.member().id();
        latestEnd = member.endDate();
        memberLabel.setText(member.member().fullName());
        startPicker.setValue(SubscriptionRules.renewStart(member.endDate(), LocalDate.now()));
        if (!planCombo.getItems().isEmpty()) {
            planCombo.setValue(planCombo.getItems().get(0));
        }
    }

    public boolean save() {
        Plan plan = planCombo.getValue();
        LocalDate start;
        try {
            start = Forms.date(startPicker);
        } catch (IllegalArgumentException e) {
            return error(e.getMessage());
        }
        Double amount = amountField.getText().isBlank() ? Double.valueOf(0) : Forms.parseMoney(amountField.getText());

        if (plan == null) {
            return error("Choose a plan.");
        }
        if (start == null) {
            return error("Start date is required.");
        }
        if (amount == null || amount < 0 || amount > plan.price()) {
            return error("Paid now must be between 0 and " + Forms.money(plan.price()) + ".");
        }
        if (latestEnd != null && !start.isAfter(latestEnd)
                && !Dialogs.confirm("The current subscription runs until " + latestEnd
                        + ".\nThe new one starts on " + start + ", so both overlap and the member pays twice for those days."
                        + "\nSave anyway?")) {
            return error("Choose a start date after " + latestEnd + ", or confirm the overlap.");
        }
        try {
            subscriptionDao.create(new Subscription(null, memberId, plan.id(), start,
                    SubscriptionRules.endDate(start, plan.durationDays()), plan.price()), amount, methodCombo.getValue());
            return true;
        } catch (SQLException e) {
            return error("Database error: " + e.getMessage());
        }
    }

    private void updateEnd() {
        Plan plan = planCombo.getValue();
        LocalDate start = startPicker.getValue();
        endLabel.setText(plan == null || start == null ? "" : SubscriptionRules.endDate(start, plan.durationDays()).toString());
    }

    private boolean error(String message) {
        errorLabel.setText(message);
        return false;
    }
}
