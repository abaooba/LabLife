package edu.uchicago.ucls.lablife;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;

public class App extends Application {

    @Override
    public void start(Stage stage) throws IOException {
        FXMLLoader loader = new FXMLLoader(
        App.class.getResource("fxml/planner/today-dashboard.fxml"));
        Scene scene = new Scene(loader.load(), 900, 640);
        stage.setTitle("LabLife — Today's Overview");
        stage.setScene(scene);
        stage.setMinWidth(800);
        stage.setMinHeight(600);
        stage.show();
    }

    public static void main(String[] args) {
        launch();
    }
}
