package com.gym;

import com.gym.dao.Database;
import java.io.IOException;
import java.io.UncheckedIOException;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

public class App extends Application {

    @Override
    public void init() throws Exception {
        Database.init("jdbc:sqlite:gym.db");
    }

    @Override
    public void start(Stage stage) {
        Scene scene = new Scene(load("login"), 1000, 650);
        scene.getStylesheets().add(App.class.getResource("style.css").toExternalForm());
        stage.setTitle("Gym Management");
        stage.setScene(scene);
        stage.show();
    }

    /** Called after a successful login. */
    public static void showMain(Stage stage) {
        stage.getScene().setRoot(load("main"));
    }

    /** Called on log out. */
    public static void showLogin(Stage stage) {
        stage.getScene().setRoot(load("login"));
    }

    private static Parent load(String view) {
        try {
            return FXMLLoader.load(App.class.getResource("view/" + view + ".fxml"));
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot load view " + view, e);
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}
