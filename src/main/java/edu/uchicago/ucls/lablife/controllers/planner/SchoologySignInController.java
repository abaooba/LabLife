package edu.uchicago.ucls.lablife.controllers.planner;

import edu.uchicago.ucls.lablife.schoology.SchoogySyncService;
import edu.uchicago.ucls.lablife.schoology.SchoologyConfig;
import javafx.application.Platform;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;

import java.io.IOException;
import java.net.URL;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ResourceBundle;

public class SchoologySignInController implements Initializable {

    @FXML private TextField     tfConsumerKey;
    @FXML private PasswordField pfConsumerSecret;
    @FXML private TextField     tfUserId;
    @FXML private CheckBox      cbAutoStudyPlan;
    @FXML private Button        btnSave;
    @FXML private Button        btnSync;
    @FXML private Button        btnSignOut;
    @FXML private Label         lblStatus;
    @FXML private Label         lblLastSync;
    @FXML private VBox          resultBox;
    @FXML private Label         lblHomeworkCount;
    @FXML private Label         lblTestsCount;
    @FXML private Label         lblProjectsCount;
    @FXML private Label         lblStudyCount;

    private static final DateTimeFormatter STAMP_FMT = DateTimeFormatter.ofPattern("MMM d, yyyy 'at' h:mm a");

    private SchoologyConfig config;
    private Runnable        onBack;

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        config = SchoologyConfig.load();
        if (config.consumerKey    != null) tfConsumerKey.setText(config.consumerKey);
        if (config.consumerSecret != null) pfConsumerSecret.setText(config.consumerSecret);
        if (config.userId         != null) tfUserId.setText(config.userId);
        cbAutoStudyPlan.setSelected(config.autoStudyPlanForTests);

        cbAutoStudyPlan.selectedProperty().addListener((obs, o, n) -> {
            config.autoStudyPlanForTests = n;
            saveQuiet();
        });

        updateLastSyncLabel();
    }

    public void setOnBack(Runnable callback) { this.onBack = callback; }

    @FXML private void onBack() { if (onBack != null) onBack.run(); }

    @FXML
    private void onSave() {
        config.consumerKey    = tfConsumerKey.getText().trim();
        config.consumerSecret = pfConsumerSecret.getText().trim();
        config.userId         = tfUserId.getText().trim();
        config.autoStudyPlanForTests = cbAutoStudyPlan.isSelected();
        try {
            config.save();
            info("Credentials saved.");
        } catch (IOException e) {
            warn("Could not save credentials: " + e.getMessage());
        }
    }

    @FXML
    private void onSignOut() {
        config = new SchoologyConfig();
        try { config.save(); } catch (IOException ignored) { /* best effort */ }
        tfConsumerKey.clear();
        pfConsumerSecret.clear();
        tfUserId.clear();
        cbAutoStudyPlan.setSelected(false);
        resultBox.setVisible(false);
        resultBox.setManaged(false);
        updateLastSyncLabel();
        info("Signed out. Your credentials have been cleared from this device.");
    }

    @FXML
    private void onSync() {
        // Persist whatever's in the form before syncing.
        onSave();
        if (!config.isSignedIn()) {
            warn("Please enter your consumer key, secret, and user ID first.");
            return;
        }

        btnSync.setDisable(true);
        btnSync.setText("Syncing…");

        final String key    = config.consumerKey;
        final String secret = config.consumerSecret;
        final String userId = config.userId;
        final boolean auto  = config.autoStudyPlanForTests;

        Task<SchoogySyncService.SyncResult> task = new Task<>() {
            @Override
            protected SchoogySyncService.SyncResult call() throws Exception {
                return new SchoogySyncService(key, secret).sync(userId, auto);
            }
        };
        task.setOnSucceeded(e -> Platform.runLater(() -> {
            SchoogySyncService.SyncResult r = task.getValue();
            showResult(r);
            config.lastSyncedAt = LocalDateTime.now().toString();
            saveQuiet();
            updateLastSyncLabel();
            btnSync.setDisable(false);
            btnSync.setText("Sync Now");
        }));
        task.setOnFailed(e -> Platform.runLater(() -> {
            Throwable ex = task.getException();
            warn("Sync failed: " + (ex != null ? ex.getMessage() : "unknown error"));
            btnSync.setDisable(false);
            btnSync.setText("Sync Now");
        }));
        new Thread(task, "schoology-sync").start();
    }

    private void showResult(SchoogySyncService.SyncResult r) {
        resultBox.setVisible(true);
        resultBox.setManaged(true);
        lblHomeworkCount.setText("• " + r.homeworkAdded + " new assignments");
        lblTestsCount.setText("• " + r.testsAdded + " new tests");
        lblProjectsCount.setText("• " + r.projectsAdded + " new projects");
        lblStudyCount.setText(r.studySessionsAdded > 0
                ? "• " + r.studySessionsAdded + " study sessions auto-scheduled"
                : "• No study sessions generated");
        if (r.totalAssignments() == 0) {
            info("Already up to date — no new items found on Schoology.");
        }
    }

    private void updateLastSyncLabel() {
        if (config.lastSyncedAt == null) {
            lblLastSync.setText("Never synced.");
            return;
        }
        try {
            LocalDateTime t = LocalDateTime.parse(config.lastSyncedAt);
            lblLastSync.setText("Last synced: " + t.format(STAMP_FMT));
        } catch (Exception e) {
            lblLastSync.setText("Last synced: " + config.lastSyncedAt);
        }
    }

    private void saveQuiet() {
        try { config.save(); } catch (IOException ignored) { /* best effort */ }
    }

    private void info(String message) {
        Alert a = new Alert(Alert.AlertType.INFORMATION, message, ButtonType.OK);
        a.setHeaderText(null);
        a.setTitle("LabLife");
        a.showAndWait();
    }

    private void warn(String message) {
        Alert a = new Alert(Alert.AlertType.WARNING, message, ButtonType.OK);
        a.setHeaderText(null);
        a.setTitle("LabLife");
        a.showAndWait();
    }
}
