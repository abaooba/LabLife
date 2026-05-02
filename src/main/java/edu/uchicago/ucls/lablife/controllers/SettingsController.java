package edu.uchicago.ucls.lablife.controllers;

import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.layout.BorderPane;

import java.io.IOException;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Comparator;
import java.util.ResourceBundle;
import java.util.stream.Stream;

public class SettingsController implements Initializable {

    private static final Path DATA_DIR =
            Paths.get(System.getProperty("user.home"), ".lablife");

    @FXML private BorderPane rootPane;
    @FXML private Button     btnReset;
    @FXML private Label      lblStatus;

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        lblStatus.setText("");
    }

    @FXML
    private void onResetToDefaults() {
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                "This will permanently delete all locally saved LabLife data "
                        + "(homework, schedules, etc.). Continue?",
                ButtonType.CANCEL, ButtonType.OK);
        confirm.setHeaderText("Reset to defaults?");
        confirm.setTitle("Reset LabLife");

        confirm.showAndWait().ifPresent(choice -> {
            if (choice == ButtonType.OK) {
                clearDataDirectory();
            }
        });
    }

    private void clearDataDirectory() {
        if (!Files.exists(DATA_DIR)) {
            showStatus("Already at defaults.", "#2e7d32");
            return;
        }
        try (Stream<Path> walk = Files.walk(DATA_DIR)) {
            walk.sorted(Comparator.reverseOrder())
                    .filter(p -> !p.equals(DATA_DIR))
                    .forEach(p -> {
                        try {
                            Files.deleteIfExists(p);
                        } catch (IOException ex) {
                            // Best-effort: a leftover file just means the next walk will catch it.
                        }
                    });
            showStatus("Reset complete.", "#2e7d32");
        } catch (IOException e) {
            showStatus("Reset failed: " + e.getMessage(), "#b00020");
        }
    }

    private void showStatus(String text, String color) {
        lblStatus.setText(text);
        lblStatus.setStyle("-fx-font-size: 12; -fx-text-fill: " + color + ";");
    }
}
