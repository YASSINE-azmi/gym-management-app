package com.gym.controller;

import com.gym.App;
import java.io.IOException;
import java.net.URL;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.control.Label;
import javafx.scene.control.ToggleButton;
import javafx.scene.layout.BorderPane;
import javafx.stage.Stage;

/** Sidebar navigation: each button loads view/&lt;userData&gt;.fxml into the center. */
public class MainController {

    @FXML private BorderPane root;
    @FXML private ToggleButton dashboardButton;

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

    @FXML
    private void onLogout() {
        App.showLogin((Stage) root.getScene().getWindow());
    }

    private void show(String view) {
        URL url = App.class.getResource("view/" + view + ".fxml");
        try {
            // screens not built yet (later milestones) show a placeholder instead of failing
            root.setCenter(url == null ? new Label("Coming soon") : FXMLLoader.load(url));
        } catch (IOException e) {
            root.setCenter(new Label("Could not open this screen: " + e.getMessage()));
        }
    }
}
