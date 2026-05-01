package edu.uchicago.ucls.lablife.controllers.planner;

import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ToggleButton;
import javafx.util.Duration;

import java.net.URL;
import java.util.ResourceBundle;

public class FocusTimerController implements Initializable {

    @FXML private ToggleButton btnPomodoro;
    @FXML private ToggleButton btnStopwatch;
    @FXML private Label        lblClock;
    @FXML private Label        lblStatus;
    @FXML private Button       btnStartPause;
    @FXML private Button       btnReset;
    @FXML private Button       btnPomodoroPreset;

    private Runnable onBack;
    private Timeline timeline;
    private boolean running = false;
    private boolean pomodoroMode = true;
    private int remainingSeconds = 25 * 60;
    private int elapsedSeconds = 0;

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        timeline = new Timeline(new KeyFrame(Duration.seconds(1), e -> onTick()));
        timeline.setCycleCount(Timeline.INDEFINITE);
        applyModeStyles();
        updateClock();
        updateStatus();
    }

    public void setOnBack(Runnable onBack) {
        this.onBack = onBack;
    }

    @FXML
    private void onBack() {
        if (timeline != null) timeline.stop();
        if (onBack != null) onBack.run();
    }

    @FXML
    private void onPomodoroMode() {
        pomodoroMode = true;
        running = false;
        timeline.stop();
        remainingSeconds = 25 * 60;
        applyModeStyles();
        updateClock();
        updateStatus();
    }

    @FXML
    private void onStopwatchMode() {
        pomodoroMode = false;
        running = false;
        timeline.stop();
        elapsedSeconds = 0;
        applyModeStyles();
        updateClock();
        updateStatus();
    }

    @FXML
    private void onStartPause() {
        running = !running;
        if (running) timeline.play();
        else timeline.stop();
        updateStatus();
    }

    @FXML
    private void onReset() {
        running = false;
        timeline.stop();
        if (pomodoroMode) remainingSeconds = 25 * 60;
        else elapsedSeconds = 0;
        updateClock();
        updateStatus();
    }

    @FXML
    private void onPomodoroPreset() {
        if (!pomodoroMode) return;
        remainingSeconds = 5 * 60;
        running = false;
        timeline.stop();
        updateClock();
        updateStatus();
    }

    private void onTick() {
        if (pomodoroMode) {
            if (remainingSeconds > 0) {
                remainingSeconds--;
            } else {
                running = false;
                timeline.stop();
                lblStatus.setText("Pomodoro complete.");
            }
        } else {
            elapsedSeconds++;
        }
        updateClock();
        if (running) updateStatus();
    }

    private void updateClock() {
        int total = pomodoroMode ? remainingSeconds : elapsedSeconds;
        int mins = total / 60;
        int secs = total % 60;
        lblClock.setText(String.format("%02d:%02d", mins, secs));
    }

    private void updateStatus() {
        if (!running) {
            lblStatus.setText(pomodoroMode ? "Pomodoro paused." : "Stopwatch paused.");
            btnStartPause.setText("Start");
            return;
        }
        lblStatus.setText(pomodoroMode ? "Pomodoro running..." : "Stopwatch running...");
        btnStartPause.setText("Pause");
    }

    private void applyModeStyles() {
        btnPomodoro.setSelected(pomodoroMode);
        btnStopwatch.setSelected(!pomodoroMode);
        btnPomodoroPreset.setDisable(!pomodoroMode);

        if (pomodoroMode) {
            btnPomodoro.setStyle("-fx-background-color: #800000; -fx-text-fill: white; -fx-font-weight: bold;");
            btnStopwatch.setStyle("-fx-background-color: #e0e0e0; -fx-text-fill: #333333;");
        } else {
            btnPomodoro.setStyle("-fx-background-color: #e0e0e0; -fx-text-fill: #333333;");
            btnStopwatch.setStyle("-fx-background-color: #800000; -fx-text-fill: white; -fx-font-weight: bold;");
        }
    }
}
