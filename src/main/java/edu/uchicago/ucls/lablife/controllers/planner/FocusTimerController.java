package edu.uchicago.ucls.lablife.controllers.planner;
 
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Separator;
import javafx.scene.control.Spinner;
import javafx.scene.control.SpinnerValueFactory;
import javafx.scene.control.ToggleButton;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Arc;
import javafx.util.Duration;
 
import java.net.URL;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.ResourceBundle;
 
public class FocusTimerController implements Initializable {
 
    private static final int    TICK_MS       = 16;
    private static final long   CLOCK_STEP_MS = 100;
    private static final String FOCUS_COLOR   = "#800000";
    private static final String BREAK_COLOR   = "#2e7d32";
    private static final String NEUTRAL_COLOR = "#1e1e1e";
    private static final String TRACK_COLOR   = "#ececec";
 
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("h:mm a");
 
    private enum Phase { FOCUS, BREAK }
 
    // — mode tabs —
    @FXML private ToggleButton btnPomodoro;
    @FXML private ToggleButton btnStopwatch;
 
    // — pomodoro settings —
    @FXML private VBox             pomodoroSettings;
    @FXML private Spinner<Integer> spinFocus;
    @FXML private Spinner<Integer> spinBreak;
    @FXML private Spinner<Integer> spinRounds;
 
    // — ring —
    @FXML private Arc arcTrack;
    @FXML private Arc arcProgress;
 
    // — main display —
    @FXML private Label lblPhase;
    @FXML private Label lblClock;
    @FXML private Label lblRound;
    @FXML private Label lblStatus;
 
    // — buttons —
    @FXML private Button btnStartPause;
    @FXML private Button btnReset;
    @FXML private Button btnSkip;
 
    // — lap panel (stopwatch only) —
    @FXML private VBox       lapsBox;
    @FXML private Label      lblCurrentLapNum;
    @FXML private Label      lblCurrentLapTime;
    @FXML private ScrollPane lapScrollPane;
    @FXML private VBox       lapRows;
 
    // — session history panel —
    @FXML private VBox       sessionHistoryBox;
    @FXML private VBox       sessionHistoryRows;
    @FXML private ScrollPane sessionHistoryScroll;
    @FXML private Label      lblSessionCount;
 
    private Runnable onBack;
    private Timeline timeline;
    private boolean  running      = false;
    private boolean  pomodoroMode = true;
 
    // pomodoro state
    private Phase phase        = Phase.FOCUS;
    private int   currentRound = 1;
    private int   totalRounds  = 4;
    private int   focusMinutes = 25;
    private int   breakMinutes = 5;
    private int   phaseTotalMs    = 25 * 60 * 1000;
    private int   phaseRemainingMs = 25 * 60 * 1000;
 
    // stopwatch state
    private long stopwatchMs  = 0;
    private long lapStartMs   = 0;
    private int  lapCount     = 1;
    private long lastClockMs  = -CLOCK_STEP_MS;
    private final List<Long> lapSplits = new ArrayList<>();
 
    // session history state
    private int completedSessions = 0;
 
    @Override
    public void initialize(URL url, ResourceBundle rb) {
        spinFocus.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(1, 180, 25));
        spinBreak.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(1, 60, 5));
        spinRounds.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(1, 12, 4));
        spinFocus.setEditable(true);
        spinBreak.setEditable(true);
        spinRounds.setEditable(true);
 
        spinFocus.valueProperty().addListener((o, ov, nv) -> {
            if (nv == null) return;
            focusMinutes = nv;
            if (!running && phase == Phase.FOCUS) resetCurrentPhase();
        });
        spinBreak.valueProperty().addListener((o, ov, nv) -> {
            if (nv == null) return;
            breakMinutes = nv;
            if (!running && phase == Phase.BREAK) resetCurrentPhase();
        });
        spinRounds.valueProperty().addListener((o, ov, nv) -> {
            if (nv == null) return;
            totalRounds = nv;
            if (currentRound > totalRounds) currentRound = totalRounds;
            updateRound();
        });
 
        timeline = new Timeline(new KeyFrame(Duration.millis(TICK_MS), e -> onTick()));
        timeline.setCycleCount(Timeline.INDEFINITE);
 
        applyModeStyles();
        resetCurrentPhase();
        updateAll();
        updateSessionHistoryVisibility();
    }
 
    public void setOnBack(Runnable onBack) { this.onBack = onBack; }
 
    @FXML private void onBack() {
        if (timeline != null) timeline.stop();
        if (onBack != null) onBack.run();
    }
 
    @FXML private void onPomodoroMode() {
        if (pomodoroMode) { btnPomodoro.setSelected(true); return; }
        pomodoroMode = true;
        running = false;
        timeline.stop();
        phase = Phase.FOCUS;
        currentRound = 1;
        resetCurrentPhase();
        applyModeStyles();
        updateAll();
        updateSessionHistoryVisibility();
    }
 
    @FXML private void onStopwatchMode() {
        if (!pomodoroMode) { btnStopwatch.setSelected(true); return; }
        pomodoroMode = false;
        running = false;
        timeline.stop();
        stopwatchMs = 0;
        clearLaps();
        applyModeStyles();
        updateAll();
        updateSessionHistoryVisibility();
    }
 
    @FXML private void onStartPause() {
        running = !running;
        if (running) timeline.play();
        else timeline.stop();
        updateStatus();
        updateStartPauseLabel();
    }
 
    @FXML private void onReset() {
        running = false;
        timeline.stop();
        if (pomodoroMode) {
            phase = Phase.FOCUS;
            currentRound = 1;
            resetCurrentPhase();
        } else {
            stopwatchMs = 0;
            clearLaps();
        }
        lastClockMs = -CLOCK_STEP_MS;
        updateAll();
    }
 
    @FXML private void onSkip() {
        if (!pomodoroMode) {
            recordLap();
        } else {
            advancePhase();
            updateAll();
        }
    }
 
    // ── tick ──────────────────────────────────────────────────────────
 
    private void onTick() {
        if (pomodoroMode) {
            phaseRemainingMs -= TICK_MS;
            if (phaseRemainingMs <= 0) {
                phaseRemainingMs = 0;
                advancePhase();
            }
            updatePomodoroClock();
        } else {
            stopwatchMs += TICK_MS;
            if (stopwatchMs - lastClockMs >= CLOCK_STEP_MS) {
                lastClockMs = stopwatchMs;
                updateStopwatchClock();
                updateCurrentLapDisplay();
            }
        }
        updateProgress();
    }
 
    // ── pomodoro helpers ──────────────────────────────────────────────
 
    private void advancePhase() {
        if (phase == Phase.FOCUS) {
            // A focus session just completed — log it
            recordSessionHistory(focusMinutes, currentRound);
            phase = Phase.BREAK;
            resetCurrentPhase();
            updatePhaseLabel();
            updateRound();
        } else {
            if (currentRound >= totalRounds) {
                running = false;
                timeline.stop();
                phase = Phase.FOCUS;
                currentRound = 1;
                resetCurrentPhase();
                lblStatus.setText("All rounds complete. Nice work!");
                updateStartPauseLabel();
                updatePhaseLabel();
                updateRound();
                return;
            }
            currentRound++;
            phase = Phase.FOCUS;
            resetCurrentPhase();
            updatePhaseLabel();
            updateRound();
        }
        updateStatus();
    }
 
    private void resetCurrentPhase() {
        int minutes = (phase == Phase.FOCUS) ? focusMinutes : breakMinutes;
        phaseTotalMs    = minutes * 60 * 1000;
        phaseRemainingMs = phaseTotalMs;
    }
 
    // ── session history helpers ───────────────────────────────────────
 
    private void recordSessionHistory(int minutes, int round) {
        if (sessionHistoryRows == null) return;
        completedSessions++;
 
        String timeLabel = LocalTime.now().format(TIME_FMT);
        String roundLabel = "Round " + round + " of " + totalRounds;
        String durationLabel = minutes + " min focus";
 
        HBox row = buildSessionRow(completedSessions, timeLabel, durationLabel, roundLabel);
        sessionHistoryRows.getChildren().add(0, row);
 
        if (sessionHistoryScroll != null) sessionHistoryScroll.setVvalue(0);
        int streak  = StudyStreakTracker.checkIn();
        int weekly  = WeeklyStudyGoal.recordSession();
        int weekGoal = WeeklyStudyGoal.getGoal();
        if (lblSessionCount != null) {
            lblSessionCount.setText(completedSessions + " session" + (completedSessions == 1 ? "" : "s") + " today"
                    + "  🔥 " + streak + "-day streak"
                    + "  · " + weekly + "/" + weekGoal + " this week");
        }
 
        updateSessionHistoryVisibility();
    }
 
    private HBox buildSessionRow(int num, String time, String duration, String round) {
        Label numLbl = new Label("#" + num);
        numLbl.setStyle("-fx-font-size: 12; -fx-text-fill: #800000; -fx-font-weight: bold; -fx-min-width: 28;");
 
        Label durationLbl = new Label(duration);
        durationLbl.setStyle("-fx-font-size: 12; -fx-text-fill: #222222;");
 
        Label roundLbl = new Label(round);
        roundLbl.setStyle("-fx-font-size: 11; -fx-text-fill: #888888;");
 
        VBox left = new VBox(2, durationLbl, roundLbl);
 
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
 
        Label timeLbl = new Label(time);
        timeLbl.setStyle("-fx-font-size: 11; -fx-text-fill: #999999; -fx-font-family: 'Menlo','Consolas','Courier New',monospace;");
 
        HBox row = new HBox(10, numLbl, left, spacer, timeLbl);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setStyle("-fx-padding: 8 14; -fx-background-color: " +
                (completedSessions % 2 == 0 ? "#f9f9f9" : "white") +
                "; -fx-border-color: #eeeeee; -fx-border-width: 0 0 1 0;");
        return row;
    }
 
    private void updateSessionHistoryVisibility() {
        if (sessionHistoryBox == null) return;
        boolean show = pomodoroMode && completedSessions > 0;
        sessionHistoryBox.setVisible(show);
        sessionHistoryBox.setManaged(show);
    }
 
    // ── lap helpers ───────────────────────────────────────────────────
 
    private void recordLap() {
        long split = stopwatchMs - lapStartMs;
        lapSplits.add(split);
        lapStartMs = stopwatchMs;
 
        int n = lapSplits.size();
        addLapRow(n, split);
        recolorRows();
 
        lapCount = n + 1;
        lblCurrentLapNum.setText("Lap " + lapCount);
        lblCurrentLapTime.setText(formatMs(0));
    }
 
    private void clearLaps() {
        lapSplits.clear();
        lapRows.getChildren().clear();
        lapStartMs = 0;
        lapCount   = 1;
        lastClockMs = -CLOCK_STEP_MS;
        if (lblCurrentLapNum  != null) lblCurrentLapNum.setText("Lap 1");
        if (lblCurrentLapTime != null) lblCurrentLapTime.setText(formatMs(0));
    }
 
    private void addLapRow(int n, long splitMs) {
        HBox row = buildLapRow("Lap " + n, formatMs(splitMs), "#f9f9f9");
        row.setUserData(splitMs);
        lapRows.getChildren().add(0, row);
        lapScrollPane.setVvalue(0);
    }
 
    private HBox buildLapRow(String lapLabel, String timeLabel, String bgColor) {
        Label left = new Label(lapLabel);
        left.setStyle("-fx-font-size: 13; -fx-text-fill: #333333;");
 
        Label right = new Label(timeLabel);
        right.setStyle("-fx-font-size: 13; -fx-font-weight: bold; "
                + "-fx-text-fill: #1e1e1e; "
                + "-fx-font-family: 'Menlo','Consolas','Courier New',monospace;");
 
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
 
        HBox row = new HBox(left, spacer, right);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setStyle("-fx-padding: 9 14; -fx-background-color: " + bgColor + "; -fx-border-color: #eeeeee; -fx-border-width: 0 0 1 0;");
        return row;
    }
 
    private void recolorRows() {
        if (lapSplits.size() < 2) return;
        long best  = lapSplits.stream().mapToLong(Long::longValue).min().orElse(0);
        long worst = lapSplits.stream().mapToLong(Long::longValue).max().orElse(0);
 
        List<javafx.scene.Node> rows = lapRows.getChildren();
        for (int i = 0; i < rows.size(); i++) {
            HBox row = (HBox) rows.get(i);
            long split = (long) row.getUserData();
            String color;
            if (split == best)  color = "#e8f5e9";
            else if (split == worst) color = "#fce4ec";
            else color = "#f9f9f9";
 
            Label left  = (Label) row.getChildren().get(0);
            Label right = (Label) row.getChildren().get(2);
            String textColor = split == best ? "#2e7d32" : split == worst ? "#c62828" : "#333333";
            left.setStyle("-fx-font-size: 13; -fx-text-fill: " + textColor + ";");
            right.setStyle("-fx-font-size: 13; -fx-font-weight: bold; -fx-text-fill: " + textColor + "; "
                    + "-fx-font-family: 'Menlo','Consolas','Courier New',monospace;");
            row.setStyle("-fx-padding: 9 14; -fx-background-color: " + color
                    + "; -fx-border-color: #eeeeee; -fx-border-width: 0 0 1 0;");
        }
    }
 
    private void updateCurrentLapDisplay() {
        if (lblCurrentLapTime != null)
            lblCurrentLapTime.setText(formatMs(stopwatchMs - lapStartMs));
    }
 
    // ── display helpers ───────────────────────────────────────────────
 
    private void updateAll() {
        updatePomodoroClock();
        updateStopwatchClock();
        updateProgress();
        updatePhaseLabel();
        updateRound();
        updateStatus();
        updateStartPauseLabel();
        updateCurrentLapDisplay();
        if (lblCurrentLapNum != null) lblCurrentLapNum.setText("Lap " + lapCount);
    }
 
    private void updatePomodoroClock() {
        if (!pomodoroMode) return;
        int totalSecs = (phaseRemainingMs + 999) / 1000;
        int mins = totalSecs / 60;
        int secs = totalSecs % 60;
        lblClock.setText(String.format("%02d:%02d", mins, secs));
    }
 
    private void updateStopwatchClock() {
        if (pomodoroMode) return;
        lblClock.setText(formatMs(stopwatchMs));
    }
 
    private String formatMs(long ms) {
        int decis     = (int) ((ms / 100) % 10);
        int totalSecs = (int) (ms / 1000);
        int hrs  = totalSecs / 3600;
        int mins = (totalSecs % 3600) / 60;
        int secs = totalSecs % 60;
        if (hrs > 0) return String.format("%02d:%02d:%02d.%d", hrs, mins, secs, decis);
        return String.format("%02d:%02d.%d", mins, secs, decis);
    }
 
    private void updateProgress() {
        if (!pomodoroMode) {
            arcProgress.setVisible(false);
            arcProgress.setManaged(false);
            arcTrack.setVisible(false);
            arcTrack.setManaged(false);
            return;
        }
        arcProgress.setVisible(true);
        arcProgress.setManaged(true);
        arcTrack.setVisible(true);
        arcTrack.setManaged(true);
 
        double frac = phaseTotalMs == 0 ? 0
                : 1.0 - ((double) phaseRemainingMs / phaseTotalMs);
        frac = Math.max(0, Math.min(1, frac));
        arcProgress.setLength(-360.0 * frac);
        arcProgress.setStroke(Color.web(phase == Phase.FOCUS ? FOCUS_COLOR : BREAK_COLOR));
        arcTrack.setStroke(Color.web(TRACK_COLOR));
    }
 
    private void updatePhaseLabel() {
        if (!pomodoroMode) {
            lblPhase.setText("STOPWATCH");
            lblPhase.setStyle("-fx-text-fill: " + NEUTRAL_COLOR + "; -fx-font-size: 13; -fx-font-weight: bold;");
            lblClock.setStyle("-fx-font-size: 48; -fx-font-weight: bold; -fx-text-fill: #1e1e1e; "
                    + "-fx-font-family: 'Menlo','Consolas','Courier New',monospace;");
            return;
        }
        if (phase == Phase.FOCUS) {
            lblPhase.setText("FOCUS");
            lblPhase.setStyle("-fx-text-fill: " + FOCUS_COLOR + "; -fx-font-size: 13; -fx-font-weight: bold;");
        } else {
            lblPhase.setText("BREAK");
            lblPhase.setStyle("-fx-text-fill: " + BREAK_COLOR + "; -fx-font-size: 13; -fx-font-weight: bold;");
        }
        lblClock.setStyle("-fx-font-size: 52; -fx-font-weight: bold; -fx-text-fill: #1e1e1e; "
                + "-fx-font-family: 'Menlo','Consolas','Courier New',monospace;");
    }
 
    private void updateRound() {
        lblRound.setText(pomodoroMode ? "Round " + currentRound + " of " + totalRounds : "");
    }
 
    private void updateStatus() {
        if (!pomodoroMode) {
            lblStatus.setText(running ? "Stopwatch running..." : "Stopwatch ready.");
            return;
        }
        String name = phase == Phase.FOCUS ? "Focus" : "Break";
        lblStatus.setText(running ? name + " in progress..." : name + " paused.");
    }
 
    private void updateStartPauseLabel() {
        btnStartPause.setText(running ? "Pause" : "Start");
    }
 
    private void applyModeStyles() {
        btnPomodoro.setSelected(pomodoroMode);
        btnStopwatch.setSelected(!pomodoroMode);
        pomodoroSettings.setVisible(pomodoroMode);
        pomodoroSettings.setManaged(pomodoroMode);
        lapsBox.setVisible(!pomodoroMode);
        lapsBox.setManaged(!pomodoroMode);
        btnSkip.setText(pomodoroMode ? "Skip Phase" : "Lap");
 
        if (pomodoroMode) {
            btnPomodoro.setStyle("-fx-background-color: #800000; -fx-text-fill: white; -fx-font-weight: bold; -fx-background-radius: 4; -fx-padding: 6 18; -fx-cursor: hand;");
            btnStopwatch.setStyle("-fx-background-color: #e0e0e0; -fx-text-fill: #333333; -fx-background-radius: 4; -fx-padding: 6 18; -fx-cursor: hand;");
        } else {
            btnPomodoro.setStyle("-fx-background-color: #e0e0e0; -fx-text-fill: #333333; -fx-background-radius: 4; -fx-padding: 6 18; -fx-cursor: hand;");
            btnStopwatch.setStyle("-fx-background-color: #1e1e1e; -fx-text-fill: white; -fx-font-weight: bold; -fx-background-radius: 4; -fx-padding: 6 18; -fx-cursor: hand;");
        }
    }
 
    @FXML private void onQuickSet5() {
        spinFocus.getValueFactory().setValue(5);
    }
 
    @FXML private void onQuickSet10() {
        spinFocus.getValueFactory().setValue(10);
    }
 
    @FXML private void onQuickSet15() {
        spinFocus.getValueFactory().setValue(15);
    }
}
 