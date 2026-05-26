package edu.uchicago.ucls.lablife.controllers;

import edu.uchicago.ucls.lablife.App;
import javafx.concurrent.Worker;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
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
    @FXML private HBox topHeaderBar;
    @FXML private Button btnSettings;
    @FXML private Button btnRefresh;
    @FXML private Label lblLoading;
    @FXML private WebView webView;
    @FXML private TextField searchBar;
    @FXML private Label lblSearchCount;

    private WebEngine webEngine;
    private int textSize = 12;
    private String accentColor = "#800000";

    @Override
    public void initialize(URL url, ResourceBundle resourceBundle) {
        textSize = SharedUiSettings.getFontSize(textSize);
        accentColor = SharedUiSettings.getAccentColor(accentColor);
        applyTheme();
        VBox.setVgrow(webView, Priority.ALWAYS);
        webEngine = webView.getEngine();
        webEngine.getLoadWorker().stateProperty().addListener((obs, oldState, newState) -> {
            boolean loading = newState == Worker.State.SCHEDULED || newState == Worker.State.RUNNING;
            lblLoading.setVisible(loading);
            lblLoading.setManaged(loading);
        });
        webEngine.load(MENU_URL);

        searchBar.textProperty().addListener((obs, oldVal, newVal) -> {
            String q = newVal.trim();
            if (q.isEmpty()) {
                webEngine.executeScript("window.getSelection().removeAllRanges()");
                lblSearchCount.setText("");
            } else {
                boolean found = (boolean) webEngine.executeScript(
                    "window.find('" + escapeJs(q) + "', false, false, true)");
                lblSearchCount.setText(found ? "Found" : "No results");
            }
        });
    }

    private String escapeJs(String s) {
        return s.replace("\\", "\\\\").replace("'", "\\'");
    }

    @FXML
    private void onRefresh() {
        if (webEngine != null) {
            webEngine.reload();
        }
    }

    @FXML
    private void onSettings() {
        SharedSettingsDialog.show("Cafeteria Settings - LabLife", "Customize LabLife", textSize, accentColor)
                .ifPresent(settings -> {
                    textSize = settings.fontSize();
                    accentColor = settings.accentColor();
                    SharedUiSettings.setFontSize(textSize);
                    SharedUiSettings.setAccentColor(accentColor);
                    applyTheme();
                });
    }

    private void applyTheme() {
        if (rootPane != null) {
            rootPane.setStyle("-fx-background-color: #f4f4f4; -fx-font-size: " + textSize + ";");
        }
        if (topHeaderBar != null) {
            topHeaderBar.setStyle("-fx-background-color: " + accentColor + "; -fx-padding: 12 20;");
        }
        if (btnSettings != null) {
            btnSettings.setStyle("-fx-background-color: white; -fx-text-fill: " + accentColor + ";"
                    + "-fx-font-size: " + textSize + "; -fx-font-weight: bold;"
                    + "-fx-padding: 7 16; -fx-background-radius: 4; -fx-cursor: hand;"
                    + "-fx-border-color: " + accentColor + "; -fx-border-width: 1; -fx-border-radius: 4;");
        }
        if (btnRefresh != null) {
            btnRefresh.setStyle("-fx-background-color: white; -fx-text-fill: " + accentColor + ";"
                    + "-fx-font-size: " + textSize + "; -fx-font-weight: bold;"
                    + "-fx-padding: 7 16; -fx-background-radius: 4; -fx-cursor: hand;"
                    + "-fx-border-color: " + accentColor + "; -fx-border-width: 1; -fx-border-radius: 4;");
        }
        if (lblLoading != null) {
            lblLoading.setStyle("-fx-font-size: " + (textSize + 1) + "; -fx-font-weight: bold; -fx-text-fill: " + accentColor
                    + "; -fx-padding: 2 0 4 2;");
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
