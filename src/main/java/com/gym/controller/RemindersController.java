package com.gym.controller;

import com.gym.App;
import com.gym.dao.MemberDao;
import com.gym.dao.SettingDao;
import com.gym.model.MemberOverview;
import com.gym.util.I18n;
import com.gym.util.Reminders;
import com.gym.util.Theme;
import com.gym.util.WhatsApp;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;

/** Members to remind (expiring, recently expired, owing money); one click opens WhatsApp with the message. */
public class RemindersController {

    @FXML private Button sendButton;
    @FXML private Label messageLabel;
    @FXML private TableView<MemberOverview> table;
    @FXML private TableColumn<MemberOverview, String> nameColumn;
    @FXML private TableColumn<MemberOverview, String> phoneColumn;
    @FXML private TableColumn<MemberOverview, String> whyColumn;
    @FXML private TableColumn<MemberOverview, String> lastColumn;

    private final MemberDao memberDao = new MemberDao();
    private final LocalDate today = LocalDate.now();

    @FXML
    private void initialize() {
        nameColumn.setCellValueFactory(c -> text(c.getValue().member().fullName()));
        phoneColumn.setCellValueFactory(c -> text(c.getValue().member().phone()));
        whyColumn.setCellValueFactory(c -> text(Reminders.reason(c.getValue(), today)));
        lastColumn.setCellValueFactory(c -> text(Reminders.lastReminded(c.getValue().lastRemindedAt(), today)));
        table.setRowFactory(tv -> {
            TableRow<MemberOverview> row = new TableRow<>();
            row.setOnMouseClicked(e -> {
                if (e.getClickCount() == 2 && !row.isEmpty()) {
                    onSend();
                }
            });
            return row;
        });
        sendButton.disableProperty().bind(table.getSelectionModel().selectedItemProperty().isNull());
        reload();
    }

    @FXML
    private void onSend() {
        MemberOverview selected = table.getSelectionModel().getSelectedItem();
        if (selected == null) {
            return;
        }
        try {
            String countryCode = new SettingDao().get("country_code", WhatsApp.DEFAULT_COUNTRY_CODE);
            String number = WhatsApp.internationalNumber(selected.member().phone(), countryCode);
            if (number == null) {
                showMessage(I18n.t("reminders.noPhone", selected.member().fullName()), true);
                return;
            }
            App.openLink(WhatsApp.link(number, Reminders.message(selected, today)));
            memberDao.markReminded(selected.member().id(), LocalDateTime.now());
            reload();
            showMessage(I18n.t("reminders.opened", selected.member().fullName()), false);
        } catch (SQLException e) {
            showMessage(I18n.t("error.db", e.getMessage()), true);
        }
    }

    private void reload() {
        try {
            List<MemberOverview> due = memberDao.findOverview().stream()
                    .filter(m -> Reminders.needed(m, today))
                    // soonest / most recently ended first; members who only owe money (no end in the window) last
                    .sorted(Comparator.comparing(MemberOverview::endDate, Comparator.nullsLast(Comparator.naturalOrder())))
                    .toList();
            table.setItems(FXCollections.observableArrayList(due));
        } catch (SQLException e) {
            showMessage(I18n.t("error.db", e.getMessage()), true);
        }
    }

    private void showMessage(String text, boolean error) {
        messageLabel.setText(text);
        Theme.mark(messageLabel, error);
    }

    private static SimpleStringProperty text(String value) {
        return new SimpleStringProperty(value == null ? "" : value);
    }
}
