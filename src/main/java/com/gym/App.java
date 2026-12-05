package com.gym;

import com.gym.dao.Database;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.stage.Stage;

public class App extends Application {

    @Override
    public void init() throws Exception {
        Database.init("jdbc:sqlite:gym.db");
    }

    @Override
    public void start(Stage stage) throws Exception {
        stage.setTitle("Gym Management");
        stage.setScene(new Scene(FXMLLoader.load(App.class.getResource("view/login.fxml")), 900, 600));
        stage.show();
    }

    /** Called after a successful login. */
    public static void showMain(Stage stage) {
        // shortcut: placeholder screen, replaced by main.fxml in milestone 3
        stage.getScene().setRoot(new Label("Welcome, admin"));
    }

    public static void main(String[] args) {
        launch(args);
    }
}
