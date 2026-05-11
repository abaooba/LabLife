package edu.uchicago.ucls.lablife.controllers;

import edu.uchicago.ucls.lablife.App;
import javafx.concurrent.Worker;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.scene.web.WebEngine;
import javafx.scene.web.WebView;
import javafx.stage.Stage;

import java.io.IOException;
import java.net.URL;
import java.util.ResourceBundle;

public class CafeteriaMenuController implements Initializable {

    private static final String MENU_URL = "https://menu.sc-ucls.org/";

    @FXML private BorderPane rootPane;
    @FXML private Label lblLoading;
    @FXML private WebView webView;

    private WebEngine webEngine;

    @Override
    public void initialize(URL url, ResourceBundle resourceBundle) {
        VBox.setVgrow(webView, Priority.ALWAYS);
        webEngine = webView.getEngine();
        webEngine.getLoadWorker().stateProperty().addListener((obs, oldState, newState) -> {
            boolean loading = newState == Worker.State.SCHEDULED || newState == Worker.State.RUNNING;
            lblLoading.setVisible(loading);
            lblLoading.setManaged(loading);
        });
        webEngine.load(MENU_URL);
    }

    @FXML
    private void onRefresh() {
        if (webEngine != null) {
            webEngine.reload();
        }
    }

    @FXML
    private void onBack() {
        try {
            FXMLLoader loader = new FXMLLoader(App.class.getResource("fxml/planner/today-dashboard.fxml"));
            Parent root = loader.load();
            Stage stage = (Stage) rootPane.getScene().getWindow();
            stage.setScene(new Scene(root, 900, 640));
            stage.setTitle("LabLife - Today's Overview");
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
