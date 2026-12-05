package com.gym;

import com.gym.dao.Database;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.stage.Stage;

public class App extends Application {

    @Override
    public void init() throws Exception {
        Database.init("jdbc:sqlite:gym.db");
    }

    @Override
    public void start(Stage stage) {
        stage.setTitle("Gym Management");
        stage.setScene(new Scene(new Label("Gym Management"), 900, 600));
        stage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
