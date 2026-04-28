package edu.uchicago.ucls.lablife.controllers.planner;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.Window;
import javafx.stage.WindowEvent;

import java.io.IOException;
import java.lang.reflect.Type;
import java.nio.file.Files;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Pops up a single reminder window when the dashboard is shown, listing
 * overdue / due-today / due-tomorrow assignments and classes starting soon.
 */
public final class NotificationService {

    // Show class reminders this many minutes before they start.
    private static final long MINUTES_BEFORE_CLASS = 30;

    private static final DateTimeFormatter TIME_FMT     = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter DISPLAY_TIME = DateTimeFormatter.ofPattern("h:mm a");
    private static final DateTimeFormatter DISPLAY_DATE = DateTimeFormatter.ofPattern("MMM d");

    // One popup per app launch is enough; the dashboard re-runs initialize
    // whenever the user navigates back to it.
    private static boolean shownThisSession = false;

    private static final Gson GSON = new Gson();

    private NotificationService() {}

    /**
     * Attaches a one-shot listener so the reminder popup fires once the
     * dashboard's window is actually on-screen. Safe to call from
     * {@code initialize()} before the scene/window are set.
     */
    public static void scheduleOnShown(Region rootPane) {
        rootPane.sceneProperty().addListener((sObs, oldS, scene) -> {
            if (scene == null) return;
            scene.windowProperty().addListener((wObs, oldW, w) -> {
                if (w == null) return;
                Runnable trigger = () -> showRemindersIfAny(w);
                if (w.isShowing()) Platform.runLater(trigger);
                else w.addEventHandler(WindowEvent.WINDOW_SHOWN, ev -> trigger.run());
            });
        });
    }

    public static void showRemindersIfAny(Window owner) {
        if (shownThisSession) return;

        List<HomeworkRecord>         hw     = loadHomework();
        List<RecurringScheduleBlock> blocks = loadBlocks();

        LocalDate today     = LocalDate.now();
        LocalDate tomorrow  = today.plusDays(1);
        LocalTime now       = LocalTime.now();
        String    todayName = today.getDayOfWeek().name();

        List<HomeworkRecord> overdue  = new ArrayList<>();
        List<HomeworkRecord> dueToday = new ArrayList<>();
        List<HomeworkRecord> dueTomor = new ArrayList<>();

        for (HomeworkRecord r : hw) {
            if (r.done || r.dueDate == null || r.dueDate.isBlank()) continue;
            try {
                LocalDate due = LocalDate.parse(r.dueDate);
                if      (due.isBefore(today))  overdue.add(r);
                else if (due.equals(today))    dueToday.add(r);
                else if (due.equals(tomorrow)) dueTomor.add(r);
            } catch (Exception ignored) { /* malformed date — skip */ }
        }

        List<RecurringScheduleBlock> upcoming = new ArrayList<>();
        for (RecurringScheduleBlock b : blocks) {
            if (b.days == null || !b.days.contains(todayName) || b.startTime == null) continue;
            try {
                LocalTime start = LocalTime.parse(b.startTime, TIME_FMT);
                if (start.isAfter(now)
                        && Duration.between(now, start).toMinutes() <= MINUTES_BEFORE_CLASS) {
                    upcoming.add(b);
                }
            } catch (Exception ignored) { /* malformed time — skip */ }
        }
        upcoming.sort(Comparator.comparing(b -> {
            try { return LocalTime.parse(b.startTime, TIME_FMT); }
            catch (Exception e) { return LocalTime.MIDNIGHT; }
        }));

        if (overdue.isEmpty() && dueToday.isEmpty() && dueTomor.isEmpty() && upcoming.isEmpty()) return;

        shownThisSession = true;
        showPopup(owner, overdue, dueToday, dueTomor, upcoming, now);
    }

    // ── UI ─────────────────────────────────────────────────────────────────

    private static void showPopup(Window owner,
                                  List<HomeworkRecord> overdue,
                                  List<HomeworkRecord> dueToday,
                                  List<HomeworkRecord> dueTomor,
                                  List<RecurringScheduleBlock> upcoming,
                                  LocalTime now) {
        Stage popup = new Stage();
        if (owner != null) popup.initOwner(owner);
        popup.initModality(Modality.APPLICATION_MODAL);
        popup.setTitle("LabLife — Reminders");

        VBox content = new VBox(14);
        content.setPadding(new Insets(20, 24, 16, 24));
        content.setStyle("-fx-background-color: white;");

        Label header = new Label("Heads up!");
        header.setStyle("-fx-font-size: 22; -fx-font-weight: bold; -fx-text-fill: #800000;");
        Label sub = new Label(buildSubtitle(overdue, dueToday, dueTomor, upcoming));
        sub.setWrapText(true);
        sub.setStyle("-fx-font-size: 12; -fx-text-fill: #777777;");
        content.getChildren().addAll(header, sub);

        if (!overdue.isEmpty()) {
            content.getChildren().add(buildSection("Overdue", "#b71c1c", overdueItems(overdue)));
        }
        if (!upcoming.isEmpty()) {
            content.getChildren().add(buildSection("Class starting soon", "#0d47a1", classItems(upcoming, now)));
        }
        if (!dueToday.isEmpty()) {
            content.getChildren().add(buildSection("Due Today", "#800000", assignmentItems(dueToday)));
        }
        if (!dueTomor.isEmpty()) {
            content.getChildren().add(buildSection("Due Tomorrow", "#444444", assignmentItems(dueTomor)));
        }

        ScrollPane scroll = new ScrollPane(content);
        scroll.setFitToWidth(true);
        scroll.setStyle("-fx-background-color: white; -fx-background: white; -fx-border-color: transparent;");

        Button ok = new Button("Got it");
        ok.setStyle("-fx-background-color: #800000; -fx-text-fill: white; -fx-font-size: 13; "
                + "-fx-font-weight: bold; -fx-padding: 8 24; -fx-background-radius: 4; -fx-cursor: hand;");
        ok.setOnAction(e -> popup.close());
        ok.setDefaultButton(true);

        HBox footer = new HBox(ok);
        footer.setAlignment(Pos.CENTER_RIGHT);
        footer.setPadding(new Insets(12, 20, 16, 20));
        footer.setStyle("-fx-background-color: #f4f4f4; -fx-border-color: #e0e0e0; -fx-border-width: 1 0 0 0;");

        BorderPane root = new BorderPane();
        root.setCenter(scroll);
        root.setBottom(footer);

        Scene scene = new Scene(root, 460, 460);
        popup.setScene(scene);
        popup.setMinWidth(420);
        popup.setMinHeight(320);
        popup.show();
    }

    private static String buildSubtitle(List<HomeworkRecord> overdue,
                                        List<HomeworkRecord> dueToday,
                                        List<HomeworkRecord> dueTomor,
                                        List<RecurringScheduleBlock> upcoming) {
        List<String> parts = new ArrayList<>();
        if (!overdue.isEmpty())  parts.add(plural(overdue.size(),  "overdue item",   "overdue items"));
        if (!dueToday.isEmpty()) parts.add(plural(dueToday.size(), "item due today", "items due today"));
        if (!dueTomor.isEmpty()) parts.add(plural(dueTomor.size(), "item due tomorrow", "items due tomorrow"));
        if (!upcoming.isEmpty()) parts.add(plural(upcoming.size(), "class starting soon", "classes starting soon"));
        return "You have " + joinWithAnd(parts) + ".";
    }

    private static String plural(int n, String singular, String plural) {
        return n + " " + (n == 1 ? singular : plural);
    }

    private static String joinWithAnd(List<String> parts) {
        if (parts.isEmpty()) return "";
        if (parts.size() == 1) return parts.get(0);
        if (parts.size() == 2) return parts.get(0) + " and " + parts.get(1);
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < parts.size() - 1; i++) {
            if (i > 0) sb.append(", ");
            sb.append(parts.get(i));
        }
        sb.append(", and ").append(parts.get(parts.size() - 1));
        return sb.toString();
    }

    private static VBox buildSection(String title, String accent, List<String> lines) {
        VBox box = new VBox(6);
        Label hdr = new Label(title);
        hdr.setStyle("-fx-font-size: 13; -fx-font-weight: bold; -fx-text-fill: " + accent + ";"
                + " -fx-padding: 0 0 2 0;");
        box.getChildren().add(hdr);
        for (String line : lines) {
            Label item = new Label("• " + line);
            item.setWrapText(true);
            item.setStyle("-fx-font-size: 12; -fx-text-fill: #222222;");
            box.getChildren().add(item);
        }
        return box;
    }

    private static List<String> overdueItems(List<HomeworkRecord> list) {
        List<String> out = new ArrayList<>();
        for (HomeworkRecord r : list) {
            String when = "";
            try { when = " — was due " + LocalDate.parse(r.dueDate).format(DISPLAY_DATE); }
            catch (Exception ignored) {}
            out.add(label(r) + when);
        }
        return out;
    }

    private static List<String> assignmentItems(List<HomeworkRecord> list) {
        List<String> out = new ArrayList<>();
        for (HomeworkRecord r : list) out.add(label(r));
        return out;
    }

    private static List<String> classItems(List<RecurringScheduleBlock> list, LocalTime now) {
        List<String> out = new ArrayList<>();
        for (RecurringScheduleBlock b : list) {
            try {
                LocalTime start = LocalTime.parse(b.startTime, TIME_FMT);
                long mins = Duration.between(now, start).toMinutes();
                String title = (b.title != null && !b.title.isBlank()) ? b.title : "Untitled";
                String suffix = mins <= 0 ? "starting now" : "in " + mins + " min" + (mins == 1 ? "" : "s");
                out.add(title + " — " + start.format(DISPLAY_TIME) + " (" + suffix + ")");
            } catch (Exception ignored) {}
        }
        return out;
    }

    private static String label(HomeworkRecord r) {
        StringBuilder sb = new StringBuilder();
        if (r.subject != null && !r.subject.isBlank()) sb.append(r.subject).append(": ");
        sb.append(r.task != null && !r.task.isBlank() ? r.task : "Untitled");
        if (r.type != null && !r.type.isBlank()) sb.append(" (").append(r.type).append(")");
        return sb.toString();
    }

    // ── Persistence ────────────────────────────────────────────────────────

    private static List<HomeworkRecord> loadHomework() {
        if (!Files.exists(AssignmentCompletionController.SAVE_FILE)) return List.of();
        try {
            String json = Files.readString(AssignmentCompletionController.SAVE_FILE);
            Type type = new TypeToken<List<HomeworkRecord>>(){}.getType();
            List<HomeworkRecord> records = GSON.fromJson(json, type);
            return records != null ? records : List.of();
        } catch (IOException e) {
            return List.of();
        }
    }

    private static List<RecurringScheduleBlock> loadBlocks() {
        if (!Files.exists(RecurringScheduleController.SAVE_FILE)) return List.of();
        try {
            String json = Files.readString(RecurringScheduleController.SAVE_FILE);
            Type type = new TypeToken<List<RecurringScheduleBlock>>(){}.getType();
            List<RecurringScheduleBlock> blocks = GSON.fromJson(json, type);
            return blocks != null ? blocks : List.of();
        } catch (IOException e) {
            return List.of();
        }
    }
}
