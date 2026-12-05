package com.gym.controller;

import com.gym.dao.PlanDao;
import com.gym.model.Plan;
import com.gym.util.Dialogs;
import com.gym.util.Forms;
import com.gym.util.I18n;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.text.Text;
import javafx.stage.Window;

/** Plans shown as cards: name, duration, price, members on it, with Edit / Delete. */
public class PlansController {

    @FXML private Label errorLabel;
    @FXML private Label emptyLabel;
    @FXML private FlowPane cards;

    private final PlanDao planDao = new PlanDao();

    @FXML
    private void initialize() {
        reload();
    }

    @FXML
    private void onAdd() {
        if (Dialogs.<PlanFormController>show(window(), I18n.t("plans.new"), "plan-form", f -> f.setPlan(null),
                PlanFormController::save)) {
            reload();
        }
    }

    private void onEdit(Plan plan) {
        if (Dialogs.<PlanFormController>show(window(), I18n.t("plans.edit"), "plan-form", f -> f.setPlan(plan),
                PlanFormController::save)) {
            reload();
        }
    }

    private void onDelete(Plan plan) {
        if (!Dialogs.confirm(I18n.t("plans.confirmDelete", plan.name()))) {
            return;
        }
        try {
            planDao.delete(plan.id());
            reload();
        } catch (SQLException e) {
            errorLabel.setText(e.getMessage().contains("FOREIGN KEY")
                    ? I18n.t("plans.inUse")
                    : I18n.t("error.db", e.getMessage()));
        }
    }

    private void reload() {
        errorLabel.setText("");
        try {
            List<Plan> plans = planDao.findAll();
            Map<Integer, Integer> active = planDao.activeMembersByPlan(LocalDate.now());
            cards.getChildren().setAll(plans.stream().map(p -> card(p, active.getOrDefault(p.id(), 0))).toList());
            emptyLabel.setVisible(plans.isEmpty());
            emptyLabel.setManaged(plans.isEmpty());
        } catch (SQLException e) {
            errorLabel.setText(I18n.t("error.db", e.getMessage()));
        }
    }

    private VBox card(Plan plan, int activeMembers) {
        // a Text (not a Label) so long names wrap onto as many lines as needed: a wrapping Label in a card
        // only gets one line of height and is cut with "…"
        Text name = new Text(plan.name());
        name.getStyleClass().add("plan-name");
        name.setWrappingWidth(198);

        Label price = new Label(Forms.money(plan.price()));
        price.getStyleClass().add("card-value");

        Label duration = new Label(I18n.t("plans.days", plan.durationDays()));
        Label members = new Label(I18n.t("plans.activeMembers", activeMembers));
        members.getStyleClass().add("muted-text");

        Button edit = new Button(I18n.t("action.edit"));
        edit.setOnAction(e -> onEdit(plan));
        Button delete = new Button(I18n.t("action.delete"));
        delete.setOnAction(e -> onDelete(plan)); // a plan with any subscription (even expired) is refused with a message

        VBox card = new VBox(6, name, price, duration, members, new HBox(8, edit, delete));
        card.getStyleClass().addAll("card", "plan-card");
        card.setAccessibleText(plan.name());
        return card;
    }

    private Window window() {
        return cards.getScene().getWindow();
    }
}
