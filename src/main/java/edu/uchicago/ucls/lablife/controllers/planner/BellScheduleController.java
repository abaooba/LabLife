package edu.uchicago.ucls.lablife.controllers.planner;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import edu.uchicago.ucls.lablife.controllers.SharedSettingsDialog;
import edu.uchicago.ucls.lablife.controllers.SharedUiSettings;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.util.Duration;

import java.io.IOException;
import java.lang.reflect.Type;
import java.net.URL;
import java.nio.file.Files;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.ResourceBundle;

public class BellScheduleController implements Initializable {

    @FXML private BorderPane rootPane;
    @FXML private HBox topHeaderBar;
    @FXML private Button btnSettings;
    @FXML private Label lblClock;
    @FXML private Label lblTodayDate;
    @FXML private VBox  nowCard;
    @FXML private VBox  nextCard;
    @FXML private VBox  scheduleList;

    private Timeline ticker;
    private Runnable onBack;
    private int textSize = 12;
    private String accentColor = "#800000";
    public void setOnBack(Runnable cb) { this.onBack = cb; }

    private static final DateTimeFormatter CLOCK_FMT   = DateTimeFormatter.ofPattern("h:mm a");
    private static final DateTimeFormatter DATE_FMT    = DateTimeFormatter.ofPattern("EEEE, MMMM d");
    private static final DateTimeFormatter STORAGE_FMT = DateTimeFormatter.ofPattern("HH:mm");

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        textSize = SharedUiSettings.getFontSize(textSize);
        accentColor = SharedUiSettings.getAccentColor(accentColor);
        applyTheme();
        refresh();
        ticker = new Timeline(new KeyFrame(Duration.seconds(1), e -> refresh()));
        ticker.setCycleCount(Timeline.INDEFINITE);
        ticker.play();
    }

    @FXML
    private void onBack() {
        if (ticker != null) ticker.stop();
        if (onBack != null) onBack.run();
    }

    @FXML
    private void onSettings() {
        SharedSettingsDialog.show("Bell Schedule Settings - LabLife", "Customize LabLife", textSize, accentColor)
                .ifPresent(settings -> {
                    textSize = settings.fontSize();
                    accentColor = settings.accentColor();
                    SharedUiSettings.setFontSize(textSize);
                    SharedUiSettings.setAccentColor(accentColor);
                    applyTheme();
                    refresh();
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
                    + "-fx-padding: 6 14; -fx-background-radius: 4;"
                    + "-fx-border-color: " + accentColor + "; -fx-border-radius: 4;"
                    + "-fx-cursor: hand; -fx-font-size: " + textSize + "; -fx-font-weight: bold;");
        }
    }

    // ── Render ────────────────────────────────────────────────────────────────

    private void refresh() {
        LocalTime now = LocalTime.now();
        LocalDate today = LocalDate.now();

        lblClock.setText(now.format(CLOCK_FMT));
        lblTodayDate.setText(today.format(DATE_FMT));

        List<RecurringScheduleBlock> todayBlocks = blocksForToday();

        renderNow(now, todayBlocks);
        renderNext(now, todayBlocks);
        renderList(now, todayBlocks);
    }

    private void renderNow(LocalTime now, List<RecurringScheduleBlock> todayBlocks) {
        nowCard.getChildren().clear();
        Optional<RecurringScheduleBlock> active = todayBlocks.stream()
                .filter(b -> contains(now, b))
                .findFirst();

        if (active.isPresent()) {
            RecurringScheduleBlock b = active.get();
            String accent = colorOf(b);
            LocalTime end = parse(b.endTime);

            nowCard.setStyle(
                "-fx-background-color: " + accent + ";"
                + "-fx-padding: 22 26; -fx-background-radius: 6;");

            Label tag = labelStyled("● Right now", "-fx-font-size: 11; -fx-text-fill: #ffe5ea; -fx-font-weight: bold;");
            Label title = labelStyled(safe(b.title, "Untitled"),
                "-fx-font-size: 26; -fx-font-weight: bold; -fx-text-fill: white;");
            title.setWrapText(true);

            HBox metaRow = new HBox(8);
            Label time = labelStyled(displayRange(b),
                "-fx-font-size: 13; -fx-text-fill: rgba(255,255,255,0.9);");
            Label sep  = labelStyled("·", "-fx-font-size: 13; -fx-text-fill: rgba(255,255,255,0.6);");
            Label rem  = labelStyled("Ends in " + humanDuration(now, end),
                "-fx-font-size: 13; -fx-text-fill: white; -fx-font-weight: bold;");
            metaRow.getChildren().addAll(time, sep, rem);

            nowCard.getChildren().addAll(tag, title, metaRow);

            if (b.subject != null && !b.subject.isBlank()) {
                Label subj = labelStyled(b.subject,
                    "-fx-font-size: 12; -fx-text-fill: rgba(255,255,255,0.85); -fx-padding: 2 0 0 0;");
                nowCard.getChildren().add(subj);
            }
            return;
        }

        // Not in any block — between, before, or after the day
        nowCard.setStyle(
            "-fx-background-color: white;"
            + "-fx-padding: 22 26; -fx-background-radius: 6;"
            + "-fx-border-color: #e0e0e0 #e0e0e0 #e0e0e0 " + accentColor + ";"
            + "-fx-border-width: 1 1 1 4;");

        Label tag = labelStyled("Right now", "-fx-font-size: 11; -fx-text-fill: " + accentColor + "; -fx-font-weight: bold;");
        nowCard.getChildren().add(tag);

        if (todayBlocks.isEmpty()) {
            nowCard.getChildren().add(labelStyled("No classes scheduled today.",
                "-fx-font-size: 22; -fx-font-weight: bold; -fx-text-fill: #222222;"));
            nowCard.getChildren().add(labelStyled("Open the Schedule editor to add your classes.",
                "-fx-font-size: 12; -fx-text-fill: #888888;"));
            return;
        }

        Optional<RecurringScheduleBlock> next = nextBlock(now, todayBlocks);
        Optional<RecurringScheduleBlock> prev = previousBlock(now, todayBlocks);

        if (next.isEmpty()) {
            nowCard.getChildren().add(labelStyled("Classes are done for today.",
                "-fx-font-size: 22; -fx-font-weight: bold; -fx-text-fill: #222222;"));
            prev.ifPresent(b -> nowCard.getChildren().add(labelStyled(
                "Last block was " + safe(b.title, "Untitled") + " · ended " + fmt(parse(b.endTime)),
                "-fx-font-size: 12; -fx-text-fill: #888888;")));
            return;
        }

        RecurringScheduleBlock n = next.get();
        LocalTime start = parse(n.startTime);
        String passingLabel = prev.isPresent() ? "Between classes" : "Before first class";
        nowCard.getChildren().add(labelStyled(passingLabel,
            "-fx-font-size: 22; -fx-font-weight: bold; -fx-text-fill: #222222;"));
        nowCard.getChildren().add(labelStyled(
            safe(n.title, "Untitled") + " starts in " + humanDuration(now, start),
            "-fx-font-size: 13; -fx-text-fill: #666666;"));
    }

    private void renderNext(LocalTime now, List<RecurringScheduleBlock> todayBlocks) {
        nextCard.getChildren().clear();
        Optional<RecurringScheduleBlock> active = todayBlocks.stream()
                .filter(b -> contains(now, b))
                .findFirst();

        Optional<RecurringScheduleBlock> upcoming;
        if (active.isPresent()) {
            LocalTime activeEnd = parse(active.get().endTime);
            upcoming = todayBlocks.stream()
                    .filter(b -> !parse(b.startTime).isBefore(activeEnd))
                    .findFirst();
        } else {
            upcoming = nextBlock(now, todayBlocks);
        }

        if (upcoming.isEmpty()) {
            return; // Hide the "up next" section entirely
        }

        nextCard.setVisible(true);
        nextCard.setManaged(true);

        RecurringScheduleBlock b = upcoming.get();
        String accent = colorOf(b);
        LocalTime start = parse(b.startTime);

        nextCard.setStyle(
            "-fx-background-color: white;"
            + "-fx-padding: 16 20; -fx-background-radius: 6;"
            + "-fx-border-color: #e0e0e0 #e0e0e0 #e0e0e0 " + accent + ";"
            + "-fx-border-width: 1 1 1 4;");

        Label tag = labelStyled("Up next", "-fx-font-size: 11; -fx-text-fill: " + accent + "; -fx-font-weight: bold;");
        Label title = labelStyled(safe(b.title, "Untitled"),
            "-fx-font-size: 18; -fx-font-weight: bold; -fx-text-fill: #222222;");
        title.setWrapText(true);

        Label meta = labelStyled(displayRange(b) + "  ·  starts in " + humanDuration(now, start),
            "-fx-font-size: 12; -fx-text-fill: #666666;");

        nextCard.getChildren().addAll(tag, title, meta);
    }

    private void renderList(LocalTime now, List<RecurringScheduleBlock> todayBlocks) {
        scheduleList.getChildren().clear();

        if (todayBlocks.isEmpty()) {
            Label empty = labelStyled(
                "No blocks set for " + LocalDate.now().getDayOfWeek().name().toLowerCase() + ". "
                + "Add classes from the Schedule editor.",
                "-fx-font-size: 12; -fx-text-fill: #999999; -fx-font-style: italic;");
            scheduleList.getChildren().add(empty);
            return;
        }

        for (RecurringScheduleBlock b : todayBlocks) {
            scheduleList.getChildren().add(buildRow(b, now));
        }
    }

    private HBox buildRow(RecurringScheduleBlock b, LocalTime now) {
        boolean active = contains(now, b);
        boolean past   = parse(b.endTime).isBefore(now) || parse(b.endTime).equals(now);
        String accent  = colorOf(b);

        HBox row = new HBox(14);
        row.setPadding(new Insets(10, 14, 10, 14));
        row.setStyle(
            "-fx-background-color: " + (active ? "#fff5f5" : "white") + ";"
            + "-fx-border-color: #e0e0e0 #e0e0e0 #e0e0e0 " + accent + ";"
            + "-fx-border-width: 1 1 1 4;"
            + "-fx-background-radius: 3;");

        Label time = labelStyled(fmt(parse(b.startTime)) + " – " + fmt(parse(b.endTime)),
            "-fx-font-size: 12; -fx-min-width: 150;"
            + "-fx-text-fill: " + (past ? "#aaaaaa" : "#555555") + ";");

        VBox text = new VBox(2);
        HBox.setHgrow(text, Priority.ALWAYS);
        Label title = labelStyled(safe(b.title, "Untitled"),
            "-fx-font-size: 13; -fx-font-weight: bold;"
            + "-fx-text-fill: " + (past ? "#aaaaaa" : "#222222") + ";");
        title.setWrapText(true);
        text.getChildren().add(title);
        if (b.subject != null && !b.subject.isBlank()) {
            text.getChildren().add(labelStyled(b.subject,
                "-fx-font-size: 11; -fx-text-fill: " + (past ? "#bbbbbb" : "#666666") + ";"));
        }

        row.getChildren().addAll(time, text);

        if (active) {
            Label tag = labelStyled("Now", "-fx-font-size: 10; -fx-font-weight: bold;"
                + "-fx-text-fill: white; -fx-padding: 3 8; -fx-background-radius: 3;"
                + "-fx-background-color: " + accent + ";");
            row.getChildren().add(tag);
        }
        return row;
    }

    // ── Data ──────────────────────────────────────────────────────────────────

    private List<RecurringScheduleBlock> blocksForToday() {
        List<RecurringScheduleBlock> all = loadAll();
        String today = LocalDate.now().getDayOfWeek().name();
        List<RecurringScheduleBlock> mine = new ArrayList<>();
        for (RecurringScheduleBlock b : all) {
            if (b.days != null && b.days.contains(today)
                    && b.startTime != null && b.endTime != null) {
                mine.add(b);
            }
        }
        mine.sort(Comparator.comparing(b -> safeParse(b.startTime)));
        return mine;
    }

    private List<RecurringScheduleBlock> loadAll() {
        if (!Files.exists(RecurringScheduleController.SAVE_FILE)) return List.of();
        try {
            String json = Files.readString(RecurringScheduleController.SAVE_FILE);
            Type type = new TypeToken<List<RecurringScheduleBlock>>(){}.getType();
            List<RecurringScheduleBlock> loaded = new Gson().fromJson(json, type);
            return loaded != null ? loaded : List.of();
        } catch (IOException e) {
            return List.of();
        }
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private boolean contains(LocalTime now, RecurringScheduleBlock b) {
        LocalTime s = parse(b.startTime);
        LocalTime e = parse(b.endTime);
        return !now.isBefore(s) && now.isBefore(e);
    }

    private Optional<RecurringScheduleBlock> nextBlock(LocalTime now, List<RecurringScheduleBlock> blocks) {
        return blocks.stream()
                .filter(b -> parse(b.startTime).isAfter(now))
                .findFirst();
    }

    private Optional<RecurringScheduleBlock> previousBlock(LocalTime now, List<RecurringScheduleBlock> blocks) {
        RecurringScheduleBlock last = null;
        for (RecurringScheduleBlock b : blocks) {
            if (!parse(b.endTime).isAfter(now)) last = b;
        }
        return Optional.ofNullable(last);
    }

    private LocalTime parse(String s)      { return LocalTime.parse(s, STORAGE_FMT); }
    private LocalTime safeParse(String s)  { try { return parse(s); } catch (Exception e) { return LocalTime.MIDNIGHT; } }
    private String    fmt(LocalTime t)     { return t.format(CLOCK_FMT); }
    private String    displayRange(RecurringScheduleBlock b) { return fmt(parse(b.startTime)) + " – " + fmt(parse(b.endTime)); }
    private String    safe(String s, String fallback) { return (s == null || s.isBlank()) ? fallback : s; }
    private String    colorOf(RecurringScheduleBlock b) {
        return (b.color == null || b.color.isBlank()) ? "#800000" : b.color;
    }

    private String humanDuration(LocalTime from, LocalTime to) {
        long minutes = java.time.Duration.between(from, to).toMinutes();
        if (minutes <= 0) return "now";
        if (minutes < 60) return minutes + " min";
        long h = minutes / 60;
        long m = minutes % 60;
        return m == 0 ? h + "h" : h + "h " + m + "m";
    }

    private Label labelStyled(String text, String style) {
        Label l = new Label(text);
        l.setStyle(style);
        return l;
    }
}
