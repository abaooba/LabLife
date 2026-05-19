package edu.uchicago.ucls.lablife.controllers;

import edu.uchicago.ucls.lablife.App;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.layout.GridPane;
import javafx.geometry.Insets;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.stage.Stage;

import java.io.IOException;

public class MapController {

    @FXML private BorderPane rootPane;
    @FXML private HBox topHeaderBar;
    @FXML private Label lblTitle;
    @FXML private Label lblSubTitle;
    @FXML private Button btnSettings;

    //private int textSize = 14;
    //private String accentColor = "#800000";
    private int textSize = SharedUiSettings.getFontSize(14);
    private String accentColor = SharedUiSettings.getAccentColor("#800000");

    @FXML
    private void initialize() {
        applyStyles();
    }

    @FXML
    private void onBack() {
        try {
            FXMLLoader loader = new FXMLLoader(App.class.getResource("fxml/planner/today-dashboard.fxml"));
            Parent root = loader.load();
            Stage stage = (Stage) rootPane.getScene().getWindow();
            stage.setScene(new Scene(root, 900, 640));
            stage.setTitle("LabLife — Today's Overview");
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    @FXML
    private void onSettings() {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Map Settings - LabLife");
        dialog.setHeaderText("Customize Map View");
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        ComboBox<Integer> fontBox = new ComboBox<>();
        fontBox.getItems().addAll(12, 14, 16, 18, 20);
        fontBox.setValue(textSize);

        ComboBox<String> colorBox = new ComboBox<>();
        colorBox.getItems().addAll(
                "Classic Maroon", "Royal Blue", "Teal", "Forest Green", "Orange", "Crimson", "Black"
        );
        colorBox.setValue(colorNameFromHex(accentColor));

        GridPane grid = new GridPane();
        grid.setHgap(12);
        grid.setVgap(12);
        grid.setPadding(new Insets(12));
        grid.add(new Label("Text size"), 0, 0);
        grid.add(fontBox, 1, 0);
        grid.add(new Label("Accent color"), 0, 1);
        grid.add(colorBox, 1, 1);

        dialog.getDialogPane().setContent(grid);
        Button okButton = (Button) dialog.getDialogPane().lookupButton(ButtonType.OK);
        okButton.setStyle("-fx-background-color: " + accentColor + "; -fx-text-fill: white; -fx-font-weight: bold;");

        dialog.showAndWait().ifPresent(result -> {
            if (result == ButtonType.OK) {
                //textSize = fontBox.getValue();
                //accentColor = colorHexFromName(colorBox.getValue());
                //applyStyles();
                textSize = fontBox.getValue();
                accentColor = colorHexFromName(colorBox.getValue());
                SharedUiSettings.setFontSize(textSize);
                SharedUiSettings.setAccentColor(accentColor);
                applyStyles();
            }
        });
    }

    private void applyStyles() {
        if (topHeaderBar != null) {
            topHeaderBar.setStyle("-fx-background-color: " + accentColor + "; -fx-padding: 12 20;");
        }
        if (lblTitle != null) {
            lblTitle.setStyle("-fx-text-fill: white; -fx-font-size: " + (textSize + 6) + "; -fx-font-weight: bold;");
        }
        if (lblSubTitle != null) {
            lblSubTitle.setStyle("-fx-text-fill: #ffcccc; -fx-font-size: " + textSize + ";");
        }
        if (btnSettings != null) {
            btnSettings.setStyle("-fx-background-color: white; -fx-text-fill: " + accentColor + ";"
                    + "-fx-padding: 6 12; -fx-background-radius: 4; -fx-border-color: " + accentColor + ";"
                    + "-fx-border-radius: 4; -fx-cursor: hand; -fx-font-weight: bold;");
        }
    }

    private String colorHexFromName(String name) {
        return switch (name) {
            case "Royal Blue" -> "#1f4ea8";
            case "Teal" -> "#006d77";
            case "Forest Green" -> "#2e7d32";
            case "Orange" -> "#d97a00";
            case "Crimson" -> "#b71c1c";
            case "Black" -> "#222222";
            default -> "#800000";
        };
    }

    private String colorNameFromHex(String hex) {
        return switch (hex) {
            case "#1f4ea8" -> "Royal Blue";
            case "#006d77" -> "Teal";
            case "#2e7d32" -> "Forest Green";
            case "#d97a00" -> "Orange";
            case "#b71c1c" -> "Crimson";
            case "#222222" -> "Black";
            default -> "Classic Maroon";
        };
    }
}
