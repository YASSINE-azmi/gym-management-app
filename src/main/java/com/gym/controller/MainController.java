package com.gym.controller;

import com.gym.App;
import com.gym.util.I18n;
import java.io.IOException;
import java.net.URL;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.BorderPane;
import javafx.stage.Stage;

/** Sidebar navigation: each button loads view/&lt;userData&gt;.fxml into the center. */
public class MainController {

    @FXML private BorderPane root;
    @FXML private ToggleButton dashboardButton;
    @FXML private ToggleGroup nav;

    @FXML
    private void initialize() {
        dashboardButton.setSelected(true);
        show("dashboard");
    }

    @FXML
    private void onNavigate(ActionEvent event) {
        ToggleButton button = (ToggleButton) event.getSource();
        button.setSelected(true); // clicking the active button would otherwise un-select it
        show((String) button.getUserData());
    }

    /** Selects the sidebar button of {@code view} and shows that screen. */
    public void open(String view) {
        nav.getToggles().stream().filter(t -> view.equals(t.getUserData())).findFirst().ifPresent(t -> t.setSelected(true));
        show(view);
    }

    @FXML
    private void onLogout() {
        App.showLogin((Stage) root.getScene().getWindow());
    }

    private void show(String view) {
        URL url = App.class.getResource("view/" + view + ".fxml");
        try {
            // screens not built yet (later milestones) show a placeholder instead of failing
            root.setCenter(url == null ? new Label(I18n.t("main.comingSoon")) : App.loader(view).load());
        } catch (IOException e) {
            root.setCenter(new Label(I18n.t("main.cannotOpen", e.getMessage())));
        }
    }
}
