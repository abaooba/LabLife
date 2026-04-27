package edu.uchicago.ucls.lablife.controllers.planner;

import com.google.gson.reflect.TypeToken;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.io.IOException;
import java.lang.reflect.Type;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.ResourceBundle;

public class OverdueWorkController implements Initializable {

    @FXML private Label lblCount;
    @FXML private Label lblSubtitle;
    @FXML private VBox overdueList;

    private Runnable onBack;
    private List<HomeworkRecord> allHomework = new ArrayList<>();

    private static final Path SAVE_FILE = AssignmentCompletionController.SAVE_FILE;
    private static final DateTimeFormatter DISPLAY_FMT = DateTimeFormatter.ofPattern("MMM d, yyyy");

    private static final String CARD_STYLE =
            "-fx-background-color: white;"
          + "-fx-background-radius: 8;"
          + "-fx-border-color: #e1e1e1 #e1e1e1 #e1e1e1 #800000;"
          + "-fx-border-width: 1 1 1 4;"
          + "-fx-border-radius: 8;";

    private static final String EMPTY_STYLE =
            "-fx-background-color: white;"
          + "-fx-background-radius: 8;"
          + "-fx-border-color: #e1e1e1;"
          + "-fx-border-radius: 8;";

    private static final String BADGE_STYLE =
            "-fx-background-color: #800000;"
          + "-fx-background-radius: 999;"
          + "-fx-text-fill: white;"
          + "-fx-font-size: 11;"
          + "-fx-font-weight: bold;"
          + "-fx-padding: 4 10;";

    private static final String COMPLETE_STYLE =
            "-fx-background-color: #800000;"
          + "-fx-text-fill: white;"
          + "-fx-padding: 8 18;"
          + "-fx-background-radius: 4;"
          + "-fx-cursor: hand;"
          + "-fx-font-size: 13;"
          + "-fx-font-weight: bold;";

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        overdueList.setFillWidth(true);
        refreshData();
    }

    public void setOnBack(Runnable callback) {
        this.onBack = callback;
    }

    @FXML
    private void onBack() {
        if (onBack != null) onBack.run();
    }

    @FXML
    private void onRefresh() {
        refreshData();
    }

    private void refreshData() {
        LocalDate today = LocalDate.now();
        List<HomeworkRecord> loaded = loadAllHomework();
        List<HomeworkRecord> active = new ArrayList<>();
        List<HomeworkRecord> overdue = new ArrayList<>();
        boolean removedCompleted = false;

        for (HomeworkRecord record : loaded) {
            if (record == null) continue;

            if (record.done) {
                removedCompleted = true;
                continue;
            }

            active.add(record);
            LocalDate dueDate = parseDueDate(record);
            if (dueDate != null && dueDate.isBefore(today)) {
                overdue.add(record);
            }
        }

        overdue.sort(Comparator
                .comparing(this::parseDueDateOrMax)
                .thenComparing(this::sortLabel, String.CASE_INSENSITIVE_ORDER));

        allHomework = active;
        if (removedCompleted) {
            saveAllHomework(allHomework);
        }

        renderOverdueAssignments(overdue, today);
    }

    private void renderOverdueAssignments(List<HomeworkRecord> overdue, LocalDate today) {
        overdueList.getChildren().clear();
        lblCount.setText(formatCount(overdue.size()));
        lblSubtitle.setText("Assignments with due dates before today stay here until they are completed.");

        if (overdue.isEmpty()) {
            overdueList.getChildren().add(buildEmptyState());
            return;
        }

        for (HomeworkRecord record : overdue) {
            overdueList.getChildren().add(buildCard(record, today));
        }
    }

    private VBox buildEmptyState() {
        VBox empty = new VBox(6);
        empty.setPadding(new Insets(22));
        empty.setStyle(EMPTY_STYLE);

        Label title = new Label("No overdue assignments");
        title.setStyle("-fx-font-size: 16; -fx-font-weight: bold; -fx-text-fill: #222222;");

        Label message = new Label("You're all caught up. Any overdue work will appear here automatically.");
        message.setWrapText(true);
        message.setStyle("-fx-font-size: 12; -fx-text-fill: #666666;");

        empty.getChildren().addAll(title, message);
        return empty;
    }

    private VBox buildCard(HomeworkRecord record, LocalDate today) {
        VBox card = new VBox(10);
        card.setMaxWidth(Double.MAX_VALUE);
        card.setPadding(new Insets(16, 18, 16, 18));
        card.setStyle(CARD_STYLE);

        HBox topRow = new HBox(14);
        topRow.setAlignment(Pos.TOP_LEFT);

        VBox left = new VBox(4);
        left.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(left, Priority.ALWAYS);

        Label title = new Label(safeTitle(record));
        title.setWrapText(true);
        title.setMaxWidth(Double.MAX_VALUE);
        title.setStyle("-fx-font-size: 16; -fx-font-weight: bold; -fx-text-fill: #222222;");
        left.getChildren().add(title);

        String meta = buildMeta(record);
        if (!meta.isBlank()) {
            Label metaLabel = new Label(meta);
            metaLabel.setWrapText(true);
            metaLabel.setStyle("-fx-font-size: 12; -fx-text-fill: #6b6b6b;");
            left.getChildren().add(metaLabel);
        }

        VBox right = new VBox(4);
        right.setAlignment(Pos.TOP_RIGHT);

        LocalDate dueDate = parseDueDate(record);
        Label badge = new Label(formatDaysLate(dueDate, today));
        badge.setStyle(BADGE_STYLE);

        Label dueLabel = new Label("Due " + formatDueDate(record, dueDate));
        dueLabel.setStyle("-fx-font-size: 11; -fx-text-fill: #777777;");

        right.getChildren().addAll(badge, dueLabel);
        topRow.getChildren().addAll(left, right);
        card.getChildren().add(topRow);

        if (record.description != null && !record.description.isBlank()) {
            Label description = new Label(record.description);
            description.setWrapText(true);
            description.setStyle("-fx-font-size: 12; -fx-text-fill: #555555;");
            card.getChildren().add(description);
        }

        HBox actions = new HBox();
        actions.setAlignment(Pos.CENTER_RIGHT);

        Button completeBtn = new Button("Mark Complete");
        completeBtn.setStyle(COMPLETE_STYLE);
        completeBtn.setOnAction(e -> markComplete(record));
        actions.getChildren().add(completeBtn);

        card.getChildren().add(actions);
        return card;
    }

    private void markComplete(HomeworkRecord target) {
        allHomework.remove(target);
        saveAllHomework(allHomework);
        refreshData();
    }

    private List<HomeworkRecord> loadAllHomework() {
        if (!Files.exists(SAVE_FILE)) return new ArrayList<>();

        try {
            String json = Files.readString(SAVE_FILE);
            Type type = new TypeToken<List<HomeworkRecord>>() {}.getType();
            List<HomeworkRecord> records = AssignmentCompletionController.GSON.fromJson(json, type);
            return records != null ? new ArrayList<>(records) : new ArrayList<>();
        } catch (IOException e) {
            e.printStackTrace();
            return new ArrayList<>();
        }
    }

    private void saveAllHomework(List<HomeworkRecord> records) {
        try {
            Files.createDirectories(SAVE_FILE.getParent());
            Files.writeString(SAVE_FILE, AssignmentCompletionController.GSON.toJson(records));
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private LocalDate parseDueDate(HomeworkRecord record) {
        if (record.dueDate == null || record.dueDate.isBlank()) return null;

        try {
            return LocalDate.parse(record.dueDate);
        } catch (DateTimeParseException ex) {
            return null;
        }
    }

    private LocalDate parseDueDateOrMax(HomeworkRecord record) {
        LocalDate dueDate = parseDueDate(record);
        return dueDate != null ? dueDate : LocalDate.MAX;
    }

    private String formatDueDate(HomeworkRecord record, LocalDate dueDate) {
        if (record.dueDateDisplay != null && !record.dueDateDisplay.isBlank()) {
            return record.dueDateDisplay;
        }
        return dueDate != null ? dueDate.format(DISPLAY_FMT) : "No due date";
    }

    private String formatDaysLate(LocalDate dueDate, LocalDate today) {
        if (dueDate == null) {
            return "OVERDUE";
        }

        long daysLate = ChronoUnit.DAYS.between(dueDate, today);
        if (daysLate <= 0) {
            return "OVERDUE";
        }
        return daysLate == 1 ? "1 DAY LATE" : daysLate + " DAYS LATE";
    }

    private String buildMeta(HomeworkRecord record) {
        StringBuilder meta = new StringBuilder();
        if (record.type != null && !record.type.isBlank()) {
            meta.append(record.type.trim());
        }
        if (record.subject != null && !record.subject.isBlank()) {
            if (!meta.isEmpty()) meta.append(" · ");
            meta.append(record.subject.trim());
        }
        return meta.toString();
    }

    private String safeTitle(HomeworkRecord record) {
        if (record.task != null && !record.task.isBlank()) {
            return record.task.trim();
        }
        return "Untitled assignment";
    }

    private String sortLabel(HomeworkRecord record) {
        if (record.task != null && !record.task.isBlank()) return record.task.trim();
        if (record.subject != null && !record.subject.isBlank()) return record.subject.trim();
        return "Untitled assignment";
    }

    private String formatCount(int count) {
        return count == 1 ? "1 overdue assignment" : count + " overdue assignments";
    }
}
