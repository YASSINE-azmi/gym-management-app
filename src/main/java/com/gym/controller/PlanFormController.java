package com.gym.controller;

import com.gym.dao.PlanDao;
import com.gym.model.Plan;
import com.gym.util.Forms;
import com.gym.util.I18n;
import java.sql.SQLException;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;

/** Add / edit plan dialog content. */
public class PlanFormController {

    @FXML private TextField nameField;
    @FXML private TextField durationField;
    @FXML private TextField priceField;
    @FXML private Label errorLabel;

    private final PlanDao planDao = new PlanDao();
    private Integer planId;

    /** {@code null} means a new plan. */
    public void setPlan(Plan plan) {
        planId = plan == null ? null : plan.id();
        if (plan != null) {
            nameField.setText(plan.name());
            durationField.setText(String.valueOf(plan.durationDays()));
            priceField.setText(Forms.money(plan.price()).replace(',', '.'));
        }
    }

    /** Validates and saves. Returns false (and shows why) if something is wrong. */
    public boolean save() {
        String name = nameField.getText().trim();
        Integer duration = parseInt(durationField.getText());
        Double price = Forms.parseMoney(priceField.getText());

        if (name.isEmpty() || name.length() > 50) {
            return error(I18n.t("plans.nameInvalid"));
        }
        if (duration == null || duration <= 0) {
            return error(I18n.t("plans.durationInvalid"));
        }
        if (price == null || price < 0) {
            return error(I18n.t("plans.priceInvalid"));
        }
        try {
            Plan plan = new Plan(planId, name, duration, price);
            if (planId == null) {
                planDao.insert(plan);
            } else {
                planDao.update(plan);
            }
            return true;
        } catch (SQLException e) {
            return error(e.getMessage().contains("UNIQUE")
                    ? I18n.t("plans.nameTaken", name)
                    : I18n.t("error.db", e.getMessage()));
        }
    }

    private boolean error(String message) {
        errorLabel.setText(message);
        return false;
    }

    private static Integer parseInt(String text) {
        try {
            return Integer.parseInt(text.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
