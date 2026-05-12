package edu.uchicago.ucls.lablife;

import edu.uchicago.ucls.lablife.controllers.UiMotionEnhancer;
import edu.uchicago.ucls.lablife.controllers.planner.ScheduleSetupController;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;
import java.nio.file.Files;

public class App extends Application {

    @Override
    public void start(Stage stage) throws IOException {
        stage.sceneProperty().addListener((obs, oldScene, newScene) -> UiMotionEnhancer.enhanceScene(newScene));
        stage.setMinWidth(800);
        stage.setMinHeight(600);

        if (!Files.exists(ScheduleSetupController.SETUP_MARKER)) {
            showSetup(stage);
        } else {
            showDashboard(stage);
        }

        stage.show();
    }

    private void showSetup(Stage stage) throws IOException {
        FXMLLoader loader = new FXMLLoader(App.class.getResource("fxml/planner/schedule-setup.fxml"));
        Parent root = loader.load();
        ScheduleSetupController ctrl = loader.getController();
        ctrl.setOnContinue(() -> {
            try { showDashboard(stage); }
            catch (IOException ex) { ex.printStackTrace(); }
        });
        Scene scene = new Scene(root, 1000, 700);
        UiMotionEnhancer.enhanceScene(scene);
        stage.setTitle("LabLife — Welcome! Set up your schedule");
        stage.setScene(scene);
    }

    private void showDashboard(Stage stage) throws IOException {
        FXMLLoader loader = new FXMLLoader(App.class.getResource("fxml/planner/today-dashboard.fxml"));
        Scene scene = new Scene(loader.load(), 900, 640);
        UiMotionEnhancer.enhanceScene(scene);
        stage.setTitle("LabLife — Today's Overview");
        stage.setScene(scene);
    }

    public static void main(String[] args) {
        launch();
    }
}
