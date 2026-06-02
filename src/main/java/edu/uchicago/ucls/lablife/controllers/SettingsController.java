package edu.uchicago.ucls.lablife.controllers;

import edu.uchicago.ucls.lablife.App;
import edu.uchicago.ucls.lablife.auth.AuthSession;
import edu.uchicago.ucls.lablife.auth.FirebaseUser;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.layout.BorderPane;
import javafx.stage.Stage;

import java.io.IOException;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Comparator;
import java.util.List;
import java.util.ResourceBundle;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public class SettingsController implements Initializable {

    private static final Path DATA_DIR =
            Paths.get(System.getProperty("user.home"), ".lablife");

    /** Machine/auth files that "Reset to defaults" must never delete. */
    private static final Set<String> PRESERVE =
            Set.of("firebase.properties", "session.json", "users", ".active-user");

    @FXML private BorderPane rootPane;
    @FXML private Button     btnReset;
    @FXML private Button     btnLogout;
    @FXML private Label      lblAccount;
    @FXML private Label      lblStatus;

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        lblStatus.setText("");
        FirebaseUser user = AuthSession.currentUser();
        lblAccount.setText(user != null
                ? "Signed in as " + user.email + ". Logging out returns to the sign-in screen; "
                  + "your data is kept and restored when you sign back in."
                : "Not signed in.");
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
            showStatus("Couldn't go back: " + e.getMessage(), "#b00020");
        }
    }

    @FXML
    private void onLogout() {
        AuthSession.signOut();
        try {
            Stage stage = (Stage) rootPane.getScene().getWindow();
            App.showLogin(stage);
        } catch (IOException e) {
            showStatus("Couldn't return to sign-in: " + e.getMessage(), "#b00020");
        }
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
        // Only clear the current user's live data — keep the API key, the
        // session, and other accounts' parked profiles intact.
        try {
            List<Path> topLevel;
            try (Stream<Path> children = Files.list(DATA_DIR)) {
                topLevel = children
                        .filter(p -> !PRESERVE.contains(p.getFileName().toString()))
                        .collect(Collectors.toList());
            }
            for (Path entry : topLevel) {
                deleteRecursively(entry);
            }
            showStatus("Reset complete.", "#2e7d32");
        } catch (IOException e) {
            showStatus("Reset failed: " + e.getMessage(), "#b00020");
        }
    }

    private static void deleteRecursively(Path path) throws IOException {
        try (Stream<Path> walk = Files.walk(path)) {
            for (Path p : walk.sorted(Comparator.reverseOrder()).collect(Collectors.toList())) {
                Files.deleteIfExists(p);
            }
        }
    }

    private void showStatus(String text, String color) {
        lblStatus.setText(text);
        lblStatus.setStyle("-fx-font-size: 12; -fx-text-fill: " + color + ";");
    }
}
