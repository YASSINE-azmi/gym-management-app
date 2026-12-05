package com.gym.controller;

import com.gym.util.I18n;
import com.gym.dao.MemberDao;
import com.gym.dao.SubscriptionDao;
import com.gym.model.Member;
import com.gym.model.MemberOverview;
import com.gym.model.MemberStatus;
import com.gym.model.UnpaidSubscription;
import com.gym.util.CsvExporter;
import com.gym.util.Dialogs;
import com.gym.util.MemberCardPrinter;
import com.gym.util.MemberCode;
import com.gym.util.Forms;
import com.gym.util.SubscriptionRules;
import java.io.File;
import java.io.IOException;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.stage.FileChooser;
import javafx.stage.Window;

public class MembersController {

    @FXML private TextField searchField;
    @FXML private Button detailsButton;
    @FXML private Button editButton;
    @FXML private Button deleteButton;
    @FXML private Button subscribeButton;
    @FXML private Button payButton;
    @FXML private Button cardButton;
    @FXML private Label errorLabel;
    @FXML private TableView<MemberOverview> table;
    @FXML private TableColumn<MemberOverview, String> codeColumn;
    @FXML private TableColumn<MemberOverview, String> nameColumn;
    @FXML private TableColumn<MemberOverview, String> phoneColumn;
    @FXML private TableColumn<MemberOverview, String> planColumn;
    @FXML private TableColumn<MemberOverview, String> endColumn;
    @FXML private TableColumn<MemberOverview, MemberStatus> statusColumn;
    @FXML private TableColumn<MemberOverview, String> dueColumn;

    private final MemberDao memberDao = new MemberDao();
    private final SubscriptionDao subscriptionDao = new SubscriptionDao();
    private final ObservableList<MemberOverview> all = FXCollections.observableArrayList();
    private final FilteredList<MemberOverview> rows = new FilteredList<>(all);

    @FXML
    private void initialize() {
        nameColumn.setCellValueFactory(c -> text(c.getValue().member().lastName() + " " + c.getValue().member().firstName()));
        codeColumn.setCellValueFactory(c -> text(MemberCode.of(c.getValue().member().id())));
        phoneColumn.setCellValueFactory(c -> text(c.getValue().member().phone()));
        planColumn.setCellValueFactory(c -> text(c.getValue().planName()));
        endColumn.setCellValueFactory(c -> text(c.getValue().endDate()));
        statusColumn.setCellValueFactory(c -> new SimpleObjectProperty<>(SubscriptionRules.status(c.getValue().endDate(), LocalDate.now())));
        statusColumn.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(MemberStatus status, boolean empty) {
                super.updateItem(status, empty);
                getStyleClass().removeIf(c -> c.startsWith("status-")); // cells are reused between rows
                setText(empty || status == null ? null : status.toString());
                if (!empty && status != null) {
                    getStyleClass().add(status.cssClass());
                }
            }
        });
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
        cardButton.disableProperty().bind(noSelection);
        reload();
    }

    @FXML
    private void onAdd() {
        if (Dialogs.<MemberFormController>show(window(), I18n.t("members.addTitle"), "member-form", f -> f.setMember(null),
                MemberFormController::save)) {
            reload();
        }
    }

    @FXML
    private void onDetails() {
        MemberOverview selected = table.getSelectionModel().getSelectedItem();
        if (selected != null) {
            Dialogs.<MemberDetailsController>view(window(), I18n.t("members.detailsTitle"), "member-details", d -> d.setMember(selected));
        }
    }

    @FXML
    private void onEdit() {
        MemberOverview selected = table.getSelectionModel().getSelectedItem();
        if (selected != null && Dialogs.<MemberFormController>show(window(), I18n.t("members.editTitle"), "member-form",
                f -> f.setMember(selected.member()), MemberFormController::save)) {
            reload();
        }
    }

    @FXML
    private void onDelete() {
        MemberOverview selected = table.getSelectionModel().getSelectedItem();
        if (selected == null || !Dialogs.confirm(I18n.t("members.confirmDelete", selected.member().fullName()))) {
            return;
        }
        try {
            memberDao.delete(selected.member().id());
            reload();
        } catch (SQLException e) {
            errorLabel.setText(I18n.t("error.db", e.getMessage()));
        }
    }

    @FXML
    private void onSubscribe() {
        MemberOverview selected = table.getSelectionModel().getSelectedItem();
        if (selected != null && Dialogs.<SubscribeController>show(window(), I18n.t("members.subscribe"), "subscribe",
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
            errorLabel.setText(I18n.t("error.db", e.getMessage()));
            return;
        }
        if (unpaid.isEmpty()) {
            Dialogs.info(I18n.t("members.nothingToPay", selected.member().fullName()));
        } else if (Dialogs.<PaymentController>show(window(), I18n.t("members.addPayment"), "payment",
                p -> p.setSubscription(selected.member().fullName(), unpaid.get()), PaymentController::save)) {
            reload();
        }
    }

    @FXML
    private void onPrintCard() {
        MemberOverview selected = table.getSelectionModel().getSelectedItem();
        if (selected != null) {
            Dialogs.info(MemberCardPrinter.print(selected.member(), window()));
        }
    }

    /** Exports the rows currently shown (search filter applied). */
    @FXML
    private void onExport() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle(I18n.t("members.exportTitle"));
        chooser.setInitialFileName("members-" + LocalDate.now() + ".csv");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV file", "*.csv"));
        File file = chooser.showSaveDialog(window());
        if (file == null) {
            return;
        }
        LocalDate today = LocalDate.now();
        List<List<String>> lines = rows.stream().map(r -> {
            Member m = r.member();
            return Arrays.asList(MemberCode.of(m.id()), m.lastName(), m.firstName(), CsvExporter.asText(m.phone()), m.email(),
                    str(m.birthDate()), m.gender(), str(m.joinDate()), r.planName(), str(r.endDate()),
                    SubscriptionRules.status(r.endDate(), today).toString(),
                    String.format(Locale.ROOT, "%.2f", r.balanceDue()));
        }).toList();
        try {
            CsvExporter.write(file.toPath(), List.of(I18n.t("field.code"), I18n.t("csv.lastName"), I18n.t("csv.firstName"), I18n.t("field.phone"), I18n.t("field.email"), I18n.t("field.birthDate"),
                    I18n.t("field.gender"), I18n.t("csv.joinDate"), I18n.t("field.plan"), I18n.t("field.endsOn"), I18n.t("field.status"), I18n.t("field.balanceDue")), lines);
            Dialogs.info(I18n.t("members.exported", lines.size(), file));
        } catch (IOException e) {
            errorLabel.setText(I18n.t("error.file", e.getMessage()));
        }
    }

    private static String str(Object value) {
        return value == null ? null : value.toString();
    }

    private void reload() {
        try {
            all.setAll(memberDao.findOverview());
            errorLabel.setText("");
        } catch (SQLException e) {
            errorLabel.setText(I18n.t("error.db", e.getMessage()));
        }
    }

    private Window window() {
        return table.getScene().getWindow();
    }

    private static SimpleStringProperty text(Object value) {
        return new SimpleStringProperty(value == null ? "" : value.toString());
    }
}
