package org.example;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;

public class Main extends Application {

    @Override
    public void start(Stage stage) throws Exception {

        FXMLLoader loader = new FXMLLoader(
                getClass().getResource("/MusicPlayer.fxml")
        );

        Scene scene = new Scene(loader.load());

        scene.getStylesheets().add(
                getClass().getResource("/styles.css").toExternalForm()
        );

        stage.setTitle("Echo Tunes");
        stage.setScene(scene);

        // Allow normal window controls and resizing
        stage.setResizable(true);

        // Minimum window size
        stage.setMinWidth(1000);
        stage.setMinHeight(600);

        // Start maximized, but allow minimizing and restoring
        stage.setMaximized(true);

        stage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}