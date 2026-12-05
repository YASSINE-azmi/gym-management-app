package com.gym.controller;

import com.gym.util.I18n;
import com.gym.dao.AttendanceDao;
import com.gym.dao.PaymentDao;
import com.gym.dao.SubscriptionDao;
import com.gym.model.Attendance;
import com.gym.model.Member;
import com.gym.model.MemberOverview;
import com.gym.model.MemberStatus;
import com.gym.model.PaymentDetails;
import com.gym.model.SubscriptionSummary;
import com.gym.util.Forms;
import com.gym.util.MemberCode;
import com.gym.util.SubscriptionRules;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.Tab;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;

/** Read-only view of one member: info, subscriptions, payments and visits. */
public class MemberDetailsController {

    @FXML private Label nameLabel;
    @FXML private Label phoneLabel;
    @FXML private Label emailLabel;
    @FXML private Label birthLabel;
    @FXML private Label genderLabel;
    @FXML private Label statusLabel;
    @FXML private Label balanceLabel;
    @FXML private Label joinLabel;
    @FXML private Label notesLabel;
    @FXML private Label errorLabel;

    @FXML private Tab subscriptionsTab;
    @FXML private Tab paymentsTab;
    @FXML private Tab visitsTab;

    @FXML private TableView<SubscriptionSummary> subscriptionsTable;
    @FXML private TableColumn<SubscriptionSummary, String> subPlanColumn;
    @FXML private TableColumn<SubscriptionSummary, String> subStartColumn;
    @FXML private TableColumn<SubscriptionSummary, String> subEndColumn;
    @FXML private TableColumn<SubscriptionSummary, String> subPriceColumn;
    @FXML private TableColumn<SubscriptionSummary, String> subPaidColumn;
    @FXML private TableColumn<SubscriptionSummary, String> subRemainingColumn;

    @FXML private TableView<PaymentDetails> paymentsTable;
    @FXML private TableColumn<PaymentDetails, String> payDateColumn;
    @FXML private TableColumn<PaymentDetails, String> payAmountColumn;
    @FXML private TableColumn<PaymentDetails, String> payMethodColumn;
    @FXML private TableColumn<PaymentDetails, String> payPlanColumn;

    @FXML private TableView<Attendance> visitsTable;
    @FXML private TableColumn<Attendance, String> visitDateColumn;

    @FXML
    private void initialize() {
        subPlanColumn.setCellValueFactory(c -> text(c.getValue().planName()));
        subStartColumn.setCellValueFactory(c -> text(c.getValue().startDate()));
        subEndColumn.setCellValueFactory(c -> text(c.getValue().endDate()));
        subPriceColumn.setCellValueFactory(c -> text(c.getValue().discount() > 0
                ? I18n.t("details.priceWithDiscount", Forms.money(c.getValue().price()), Forms.money(c.getValue().discount()))
                : Forms.money(c.getValue().price())));
        subPaidColumn.setCellValueFactory(c -> text(Forms.money(c.getValue().paid())));
        subRemainingColumn.setCellValueFactory(c -> text(Forms.money(c.getValue().remaining())));

        payDateColumn.setCellValueFactory(c -> text(Forms.dateTime(c.getValue().paidAt())));
        payAmountColumn.setCellValueFactory(c -> text(Forms.money(c.getValue().amount())));
        payMethodColumn.setCellValueFactory(c -> text(I18n.t("method." + c.getValue().method())));
        payPlanColumn.setCellValueFactory(c -> text(c.getValue().planName()));

        visitDateColumn.setCellValueFactory(c -> text(Forms.dateTime(c.getValue().checkedInAt())));
    }

    public void setMember(MemberOverview overview) {
        Member m = overview.member();
        nameLabel.setText(m.fullName() + "   " + MemberCode.of(m.id()));
        phoneLabel.setText(m.phone());
        emailLabel.setText(orDash(m.email()));
        birthLabel.setText(orDash(m.birthDate()));
        genderLabel.setText(orDash(m.gender()));
        joinLabel.setText(m.joinDate().toString());
        notesLabel.setText(orDash(m.notes()));
        MemberStatus status = SubscriptionRules.status(overview.endDate(), LocalDate.now());
        statusLabel.setText(status.toString());
        statusLabel.getStyleClass().add(status.cssClass());
        balanceLabel.setText(Forms.money(overview.balanceDue()));

        try {
            List<SubscriptionSummary> subs = new SubscriptionDao().findByMember(m.id());
            List<PaymentDetails> payments = new PaymentDao().findByMember(m.id());
            List<Attendance> visits = new AttendanceDao().findByMember(m.id());
            subscriptionsTable.setItems(FXCollections.observableArrayList(subs));
            paymentsTable.setItems(FXCollections.observableArrayList(payments));
            visitsTable.setItems(FXCollections.observableArrayList(visits));
            subscriptionsTab.setText(I18n.t("details.subscriptions") + " (" + subs.size() + ")");
            paymentsTab.setText(I18n.t("nav.payments") + " (" + payments.size() + ")");
            visitsTab.setText(I18n.t("details.visits") + " (" + visits.size() + ")");
        } catch (SQLException e) {
            errorLabel.setText(I18n.t("error.db", e.getMessage()));
        }
    }

    private static String orDash(Object value) {
        return value == null ? "-" : value.toString();
    }

    private static SimpleStringProperty text(Object value) {
        return new SimpleStringProperty(value == null ? "" : value.toString());
    }
}
