package com.gym.controller;

import com.gym.util.I18n;
import com.gym.util.Theme;
import com.gym.dao.AttendanceDao;
import com.gym.dao.MemberDao;
import com.gym.model.Attendance;
import com.gym.model.MemberOverview;
import com.gym.model.MemberStatus;
import com.gym.util.Dialogs;
import com.gym.util.Forms;
import com.gym.util.MemberCode;
import com.gym.util.SubscriptionRules;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;
import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;

public class CheckInController {

    private static final DateTimeFormatter HOUR = DateTimeFormatter.ofPattern("HH:mm");

    @FXML private TextField searchField;
    @FXML private ListView<MemberOverview> memberList;
    @FXML private Label messageLabel;
    @FXML private Button checkInButton;
    @FXML private DatePicker dayPicker;
    @FXML private Label todayLabel;
    @FXML private TableView<Attendance> todayTable;
    @FXML private TableColumn<Attendance, String> timeColumn;
    @FXML private TableColumn<Attendance, String> nameColumn;

    private final MemberDao memberDao = new MemberDao();
    private final AttendanceDao attendanceDao = new AttendanceDao();
    private FilteredList<MemberOverview> members;

    @FXML
    private void initialize() {
        try {
            members = new FilteredList<>(FXCollections.observableArrayList(memberDao.findOverview()));
        } catch (SQLException e) {
            members = new FilteredList<>(FXCollections.observableArrayList());
            showMessage(I18n.t("error.db", e.getMessage()), true);
        }
        memberList.setItems(members);
        memberList.setCellFactory(lv -> new ListCell<>() {
            @Override
            protected void updateItem(MemberOverview r, boolean empty) {
                super.updateItem(r, empty);
                setText(empty || r == null ? null : MemberCode.of(r.member().id()) + "   "
                        + r.member().lastName() + " " + r.member().firstName()
                        + "   " + r.member().phone() + "   " + status(r));
            }
        });
        searchField.textProperty().addListener((obs, old, query) -> {
            members.setPredicate(r -> r.matches(query));
            // top match is pre-selected so Enter checks it in; empty search selects nobody,
            // so pressing Enter twice never checks in a random member
            if (query.isBlank() || members.isEmpty()) {
                memberList.getSelectionModel().clearSelection();
            } else {
                memberList.getSelectionModel().selectFirst();
            }
        });
        checkInButton.disableProperty().bind(memberList.getSelectionModel().selectedItemProperty().isNull());

        timeColumn.setCellValueFactory(c -> new SimpleStringProperty(Forms.dateTime(c.getValue().checkedInAt())));
        nameColumn.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().memberName()));
        dayPicker.valueProperty().addListener((obs, old, day) -> loadDay());
        dayPicker.setValue(LocalDate.now()); // triggers the first load
        Platform.runLater(searchField::requestFocus); // the field is not on screen yet during initialize
    }

    @FXML
    private void onCheckIn() {
        MemberOverview selected = memberList.getSelectionModel().getSelectedItem();
        if (selected == null) {
            return;
        }
        MemberStatus status = status(selected);
        String name = selected.member().fullName();
        if ((status == MemberStatus.EXPIRED || status == MemberStatus.NONE)
                && !Dialogs.confirm(I18n.t("checkin.confirmInactive", name, status))) {
            return;
        }
        try {
            // a second scan the same day is usually a double scan: ask instead of counting two visits
            Optional<LocalDateTime> already = attendanceDao.lastOn(selected.member().id(), LocalDate.now());
            if (already.isPresent()
                    && !Dialogs.confirm(I18n.t("checkin.alreadyIn", name, HOUR.format(already.get())))) {
                searchField.clear();
                searchField.requestFocus();
                return;
            }
            attendanceDao.checkIn(selected.member().id(), LocalDateTime.now());
        } catch (SQLException e) {
            showMessage(I18n.t("error.db", e.getMessage()), true);
            return;
        }
        boolean warn = status != MemberStatus.ACTIVE;
        showMessage(warn ? I18n.t("checkin.doneWarn", name, status) : I18n.t("checkin.done", name), warn);
        if (LocalDate.now().equals(dayPicker.getValue())) {
            loadDay();
        } else {
            dayPicker.setValue(LocalDate.now()); // jump back to today to show the new check-in
        }
        searchField.clear();
        searchField.requestFocus();
    }

    private void loadDay() {
        LocalDate day = dayPicker.getValue();
        if (day == null) {
            return;
        }
        try {
            List<Attendance> visits = attendanceDao.findOn(day);
            todayTable.setItems(FXCollections.observableArrayList(visits));
            todayLabel.setText(day.equals(LocalDate.now()) ? I18n.t("checkin.todayCount", visits.size()) : I18n.t("checkin.dayCount", day, visits.size()));
        } catch (SQLException e) {
            showMessage(I18n.t("error.db", e.getMessage()), true);
        }
    }

    private void showMessage(String text, boolean warning) {
        messageLabel.setText(text);
        Theme.mark(messageLabel, warning);
    }

    private static MemberStatus status(MemberOverview r) {
        return SubscriptionRules.status(r.endDate(), LocalDate.now());
    }
}
