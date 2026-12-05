package com.gym.controller;

import com.gym.util.I18n;
import com.gym.dao.AttendanceDao;
import com.gym.dao.MemberDao;
import com.gym.dao.StatsDao;
import com.gym.model.MemberOverview;
import com.gym.model.MemberStatus;
import com.gym.util.Forms;
import com.gym.util.SubscriptionRules;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.PieChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;

public class DashboardController {

    @FXML private Label errorLabel;
    @FXML private Label activeLabel;
    @FXML private Label revenueLabel;
    @FXML private Label expiringLabel;
    @FXML private Label checkinsLabel;
    @FXML private BarChart<String, Number> revenueChart;
    @FXML private PieChart planChart;
    @FXML private TableView<MemberOverview> expiringTable;
    @FXML private TableColumn<MemberOverview, String> nameColumn;
    @FXML private TableColumn<MemberOverview, String> phoneColumn;
    @FXML private TableColumn<MemberOverview, String> planColumn;
    @FXML private TableColumn<MemberOverview, String> endColumn;
    @FXML private TableColumn<MemberOverview, String> daysColumn;

    @FXML
    private void initialize() {
        LocalDate today = LocalDate.now();
        nameColumn.setCellValueFactory(c -> text(c.getValue().member().fullName()));
        phoneColumn.setCellValueFactory(c -> text(c.getValue().member().phone()));
        planColumn.setCellValueFactory(c -> text(c.getValue().planName()));
        endColumn.setCellValueFactory(c -> text(c.getValue().endDate().toString()));
        daysColumn.setCellValueFactory(c -> text(String.valueOf(ChronoUnit.DAYS.between(today, c.getValue().endDate()))));

        try {
            List<MemberOverview> members = new MemberDao().findOverview();
            List<MemberOverview> active = members.stream()
                    .filter(m -> SubscriptionRules.status(m.endDate(), today) != MemberStatus.EXPIRED
                            && SubscriptionRules.status(m.endDate(), today) != MemberStatus.NONE)
                    .toList();
            List<MemberOverview> expiring = active.stream()
                    .filter(m -> SubscriptionRules.status(m.endDate(), today) == MemberStatus.EXPIRING_SOON)
                    .sorted(Comparator.comparing(MemberOverview::endDate))
                    .toList();
            YearMonth thisMonth = YearMonth.from(today);
            Map<YearMonth, Double> revenue = new StatsDao().revenueByMonth(thisMonth.minusMonths(11), thisMonth);

            activeLabel.setText(String.valueOf(active.size()));
            revenueLabel.setText(Forms.money(revenue.get(thisMonth)));
            expiringLabel.setText(String.valueOf(expiring.size()));
            checkinsLabel.setText(String.valueOf(new AttendanceDao().findOn(today).size()));

            XYChart.Series<String, Number> series = new XYChart.Series<>();
            revenue.forEach((month, total) -> series.getData().add(new XYChart.Data<>(month.toString(), total)));
            revenueChart.getData().add(series);

            Map<String, Long> perPlan = active.stream()
                    .collect(Collectors.groupingBy(MemberOverview::planName, TreeMap::new, Collectors.counting()));
            perPlan.forEach((plan, count) -> planChart.getData().add(new PieChart.Data(plan + " (" + count + ")", count)));
            if (perPlan.isEmpty()) {
                planChart.setTitle(I18n.t("dashboard.planChartEmpty"));
            }

            expiringTable.setItems(FXCollections.observableArrayList(expiring));
        } catch (SQLException e) {
            errorLabel.setText(I18n.t("error.db", e.getMessage()));
        }
    }

    private static SimpleStringProperty text(String value) {
        return new SimpleStringProperty(value == null ? "" : value);
    }
}
