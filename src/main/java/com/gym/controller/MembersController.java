package com.gym.controller;

import com.gym.dao.MemberDao;
import com.gym.dao.SubscriptionDao;
import com.gym.model.MemberOverview;
import com.gym.model.UnpaidSubscription;
import com.gym.util.Dialogs;
import com.gym.util.Forms;
import com.gym.util.SubscriptionRules;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.Optional;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.stage.Window;

public class MembersController {

    @FXML private TextField searchField;
    @FXML private Button detailsButton;
    @FXML private Button editButton;
    @FXML private Button deleteButton;
    @FXML private Button subscribeButton;
    @FXML private Button payButton;
    @FXML private Label errorLabel;
    @FXML private TableView<MemberOverview> table;
    @FXML private TableColumn<MemberOverview, String> nameColumn;
    @FXML private TableColumn<MemberOverview, String> phoneColumn;
    @FXML private TableColumn<MemberOverview, String> planColumn;
    @FXML private TableColumn<MemberOverview, String> endColumn;
    @FXML private TableColumn<MemberOverview, String> statusColumn;
    @FXML private TableColumn<MemberOverview, String> dueColumn;

    private final MemberDao memberDao = new MemberDao();
    private final SubscriptionDao subscriptionDao = new SubscriptionDao();
    private final ObservableList<MemberOverview> all = FXCollections.observableArrayList();
    private final FilteredList<MemberOverview> rows = new FilteredList<>(all);

    @FXML
    private void initialize() {
        nameColumn.setCellValueFactory(c -> text(c.getValue().member().lastName() + " " + c.getValue().member().firstName()));
        phoneColumn.setCellValueFactory(c -> text(c.getValue().member().phone()));
        planColumn.setCellValueFactory(c -> text(c.getValue().planName()));
        endColumn.setCellValueFactory(c -> text(c.getValue().endDate()));
        statusColumn.setCellValueFactory(c -> text(SubscriptionRules.status(c.getValue().endDate(), LocalDate.now())));
        dueColumn.setCellValueFactory(c -> text(Forms.money(c.getValue().balanceDue())));

        // shortcut: search filters in memory, fine for a few thousand members; move to SQL LIKE if it gets slow
        searchField.textProperty().addListener((obs, old, query) -> rows.setPredicate(r -> r.matches(query)));
        table.setItems(rows);
        table.setRowFactory(tv -> {
            TableRow<MemberOverview> row = new TableRow<>();
            row.setOnMouseClicked(e -> {
                if (e.getClickCount() == 2 && !row.isEmpty()) {
                    onDetails();
                }
            });
            return row;
        });
        var noSelection = table.getSelectionModel().selectedItemProperty().isNull();
        detailsButton.disableProperty().bind(noSelection);
        editButton.disableProperty().bind(noSelection);
        deleteButton.disableProperty().bind(noSelection);
        subscribeButton.disableProperty().bind(noSelection);
        payButton.disableProperty().bind(noSelection);
        reload();
    }

    @FXML
    private void onAdd() {
        if (Dialogs.<MemberFormController>show(window(), "Add member", "member-form", f -> f.setMember(null),
                MemberFormController::save)) {
            reload();
        }
    }

    @FXML
    private void onDetails() {
        MemberOverview selected = table.getSelectionModel().getSelectedItem();
        if (selected != null) {
            Dialogs.<MemberDetailsController>view(window(), "Member details", "member-details", d -> d.setMember(selected));
        }
    }

    @FXML
    private void onEdit() {
        MemberOverview selected = table.getSelectionModel().getSelectedItem();
        if (selected != null && Dialogs.<MemberFormController>show(window(), "Edit member", "member-form",
                f -> f.setMember(selected.member()), MemberFormController::save)) {
            reload();
        }
    }

    @FXML
    private void onDelete() {
        MemberOverview selected = table.getSelectionModel().getSelectedItem();
        if (selected == null || !Dialogs.confirm("Delete " + selected.member().fullName()
                + "?\nTheir subscriptions, payments and visits will also be deleted. This cannot be undone.")) {
            return;
        }
        try {
            memberDao.delete(selected.member().id());
            reload();
        } catch (SQLException e) {
            errorLabel.setText("Database error: " + e.getMessage());
        }
    }

    @FXML
    private void onSubscribe() {
        MemberOverview selected = table.getSelectionModel().getSelectedItem();
        if (selected != null && Dialogs.<SubscribeController>show(window(), "Subscribe / Renew", "subscribe",
                s -> s.setMember(selected), SubscribeController::save)) {
            reload();
        }
    }

    @FXML
    private void onPay() {
        MemberOverview selected = table.getSelectionModel().getSelectedItem();
        if (selected == null) {
            return;
        }
        Optional<UnpaidSubscription> unpaid;
        try {
            unpaid = subscriptionDao.findOldestUnpaid(selected.member().id());
        } catch (SQLException e) {
            errorLabel.setText("Database error: " + e.getMessage());
            return;
        }
        if (unpaid.isEmpty()) {
            Dialogs.info(selected.member().fullName() + " has nothing left to pay.");
        } else if (Dialogs.<PaymentController>show(window(), "Add payment", "payment",
                p -> p.setSubscription(selected.member().fullName(), unpaid.get()), PaymentController::save)) {
            reload();
        }
    }

    private void reload() {
        try {
            all.setAll(memberDao.findOverview());
            errorLabel.setText("");
        } catch (SQLException e) {
            errorLabel.setText("Database error: " + e.getMessage());
        }
    }

    private Window window() {
        return table.getScene().getWindow();
    }

    private static SimpleStringProperty text(Object value) {
        return new SimpleStringProperty(value == null ? "" : value.toString());
    }
}
