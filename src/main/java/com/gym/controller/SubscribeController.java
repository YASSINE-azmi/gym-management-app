package com.gym.controller;

import com.gym.util.I18n;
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
    @FXML private TextField discountField;
    @FXML private Label finalLabel;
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
                return p == null ? "" : I18n.t("subscribe.planOption", p.name(), p.durationDays(), Forms.money(p.price()));
            }

            @Override
            public Plan fromString(String s) {
                return null; // not editable
            }
        });
        try {
            planCombo.getItems().setAll(new PlanDao().findAll());
        } catch (SQLException e) {
            errorLabel.setText(I18n.t("error.db", e.getMessage()));
        }
        if (planCombo.getItems().isEmpty()) {
            errorLabel.setText(I18n.t("subscribe.noPlans"));
        }
        methodCombo.getItems().setAll("CASH", "CARD");
        methodCombo.setConverter(Forms.methodConverter());
        methodCombo.setValue("CASH");

        planCombo.valueProperty().addListener((obs, old, plan) -> {
            updatePrice();
            updateEnd();
        });
        discountField.textProperty().addListener((obs, old, text) -> updatePrice());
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
            return error(I18n.t("subscribe.choosePlan"));
        }
        Double discount = SubscriptionRules.discount(discountField.getText(), plan.price());
        if (discount == null) {
            return error(I18n.t("subscribe.discountInvalid", Forms.money(plan.price())));
        }
        double finalPrice = SubscriptionRules.finalPrice(plan.price(), discount);
        if (start == null) {
            return error(I18n.t("subscribe.startRequired"));
        }
        if (amount == null || amount < 0 || amount > finalPrice + 0.001) {
            return error(I18n.t("subscribe.paidInvalid", Forms.money(finalPrice)));
        }
        if (latestEnd != null && !start.isAfter(latestEnd)
                && !Dialogs.confirm(I18n.t("subscribe.overlapConfirm", latestEnd, start))) {
            return error(I18n.t("subscribe.overlapError", latestEnd));
        }
        try {
            subscriptionDao.create(new Subscription(null, memberId, plan.id(), start,
                    SubscriptionRules.endDate(start, plan.durationDays()), finalPrice, discount), amount, methodCombo.getValue());
            return true;
        } catch (SQLException e) {
            return error(I18n.t("error.db", e.getMessage()));
        }
    }

    /** Shows the final price live and pre-fills "Paid now" with it. */
    private void updatePrice() {
        Plan plan = planCombo.getValue();
        if (plan == null) {
            finalLabel.setText("");
            amountField.setText("");
            return;
        }
        Double discount = SubscriptionRules.discount(discountField.getText(), plan.price());
        if (discount == null) {
            finalLabel.setText(I18n.t("subscribe.discountInvalidShort"));
            return;
        }
        double finalPrice = SubscriptionRules.finalPrice(plan.price(), discount);
        finalLabel.setText(discount > 0
                ? I18n.t("subscribe.finalWithDiscount", Forms.money(finalPrice), Forms.money(plan.price()), Forms.money(discount))
                : Forms.money(finalPrice));
        amountField.setText(Forms.money(finalPrice).replace(',', '.'));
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
