package edu.uchicago.ucls.lablife.controllers;

import com.google.gson.reflect.TypeToken;
import edu.uchicago.ucls.lablife.App;
import edu.uchicago.ucls.lablife.controllers.planner.AssignmentCompletionController;
import edu.uchicago.ucls.lablife.controllers.planner.HomeworkEntryController;
import edu.uchicago.ucls.lablife.controllers.planner.HomeworkRecord;
import edu.uchicago.ucls.lablife.model.Assignment;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.io.IOException;
import java.lang.reflect.Type;
import java.net.URL;
import java.nio.file.Files;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.ResourceBundle;
import java.util.stream.Collectors;

public class PlannerController implements Initializable {

    @FXML private BorderPane rootPane;
    @FXML private Label      lblMonthYear;
    @FXML private GridPane   calendarGrid;

    private YearMonth              currentMonth;
    private LocalDate              today;
    private Node                   calendarCenter;
    private final List<Assignment> assignments = new ArrayList<>();

    private static final DateTimeFormatter MONTH_FMT =
            DateTimeFormatter.ofPattern("MMMM yyyy");

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        today        = LocalDate.now();
        currentMonth = YearMonth.now();
        renderCalendar();
    }

    // ── Rendering ─────────────────────────────────────────────────────────────

    private void renderCalendar() {
        lblMonthYear.setText(currentMonth.format(MONTH_FMT));
        calendarGrid.getChildren().clear();

        List<HomeworkRecord> homework = loadHomework();

        int startCol    = currentMonth.atDay(1).getDayOfWeek().getValue() % 7;
        int daysInMonth = currentMonth.lengthOfMonth();

        int day = 1;
        for (int row = 0; row < 6; row++) {
            for (int col = 0; col < 7; col++) {
                int cellIndex = row * 7 + col;
                boolean isActive = cellIndex >= startCol && day <= daysInMonth;
                VBox cell = buildCell(isActive ? currentMonth.atDay(day) : null, homework);
                calendarGrid.add(cell, col, row);
                if (isActive) day++;
            }
        }
    }

    private VBox buildCell(LocalDate date, List<HomeworkRecord> homework) {
        VBox cell = new VBox(4);
        cell.setPadding(new Insets(6));
        cell.setAlignment(Pos.TOP_LEFT);

        String bg = date != null ? "white" : "#fafafa";
        cell.setStyle("-fx-background-color: " + bg + ";"
                + "-fx-border-color: #e8e8e8; -fx-border-width: 0.5;");

        if (date != null) {
            Label dayNum = new Label(String.valueOf(date.getDayOfMonth()));
            if (date.equals(today)) {
                dayNum.setStyle("-fx-text-fill: white; -fx-font-weight: bold; -fx-font-size: 12;");
                StackPane badge = new StackPane(dayNum);
                badge.setStyle("-fx-background-color: #800000; -fx-background-radius: 50%;"
                        + "-fx-min-width: 24; -fx-min-height: 24;"
                        + "-fx-max-width: 24; -fx-max-height: 24;");
                cell.getChildren().add(badge);
            } else {
                dayNum.setStyle("-fx-font-size: 12; -fx-font-weight: bold; -fx-text-fill: #333333;");
                cell.getChildren().add(dayNum);
            }

            VBox entryArea = new VBox(2);
            int chipCount = 0;

            // Chips from the to-do list (persisted homework records)
            String isoDate = date.toString();
            List<HomeworkRecord> dayRecords = homework.stream()
                    .filter(r -> isoDate.equals(r.dueDate))
                    .collect(Collectors.toList());
            for (HomeworkRecord r : dayRecords) {
                if (chipCount >= 3) break;
                String raw   = (r.subject != null && !r.subject.isBlank()) ? r.subject : r.task;
                String text  = raw.length() > 13 ? raw.substring(0, 12) + "…" : raw;
                String color = r.done ? "#aaaaaa" : "#800000";
                entryArea.getChildren().add(makeChip(text, color));
                chipCount++;
            }

            // Chips from the add-assignment modal (in-memory)
            for (Assignment a : assignments) {
                if (chipCount >= 3) break;
                if (date.equals(a.dueDate)) {
                    entryArea.getChildren().add(buildAssignmentChip(a));
                    chipCount++;
                }
            }

            long totalForDay = dayRecords.size()
                    + assignments.stream().filter(a -> date.equals(a.dueDate)).count();
            int overflow = (int) totalForDay - chipCount;
            if (overflow > 0) {
                Label more = new Label("+" + overflow + " more");
                more.setStyle("-fx-font-size: 9; -fx-text-fill: #888888; -fx-padding: 1 2;");
                entryArea.getChildren().add(more);
            }

            cell.getChildren().add(entryArea);
        }

        return cell;
    }

    private Label makeChip(String text, String color) {
        Label chip = new Label(text);
        chip.setMaxWidth(Double.MAX_VALUE);
        chip.setStyle("-fx-background-color: " + color + "; -fx-text-fill: white;"
                + "-fx-font-size: 9; -fx-padding: 1 4; -fx-background-radius: 3;");
        return chip;
    }

    private Label buildAssignmentChip(Assignment a) {
        String label = a.subject.isEmpty() ? a.title : a.subject + ": " + a.title;
        if (label.length() > 13) label = label.substring(0, 12) + "…";
        return makeChip(label, chipColor(a.type));
    }

    private String chipColor(String type) {
        if (type == null) return "#888888";
        return switch (type) {
            case "Test"    -> "#c0392b";
            case "Quiz"    -> "#e67e22";
            case "Project" -> "#27ae60";
            case "Other"   -> "#8e44ad";
            default        -> "#2980b9";
        };
    }

    // ── Homework persistence (to-do list) ─────────────────────────────────────

    private List<HomeworkRecord> loadHomework() {
        if (!Files.exists(AssignmentCompletionController.SAVE_FILE)) return List.of();
        try {
            String json = Files.readString(AssignmentCompletionController.SAVE_FILE);
            Type type = new TypeToken<List<HomeworkRecord>>(){}.getType();
            List<HomeworkRecord> records = AssignmentCompletionController.GSON.fromJson(json, type);
            return records != null ? records : List.of();
        } catch (IOException e) {
            return List.of();
        }
    }

    // ── Navigation handlers ───────────────────────────────────────────────────

    @FXML private void onPrevMonth() {
        currentMonth = currentMonth.minusMonths(1);
        renderCalendar();
    }

    @FXML private void onNextMonth() {
        currentMonth = currentMonth.plusMonths(1);
        renderCalendar();
    }

    @FXML private void onToday() {
        currentMonth = YearMonth.now();
        renderCalendar();
    }

    // ── Feature sidebar handlers ──────────────────────────────────────────────

    @FXML private void onHomeworkEntry() {
        try {
            FXMLLoader loader = new FXMLLoader(
                App.class.getResource("fxml/planner/homework-entry.fxml"));
            Parent root = loader.load();

            HomeworkEntryController ctrl = loader.getController();
            ctrl.setOnSaveCallback(a -> {
                assignments.add(a);
                renderCalendar();
            });

            Stage dialog = new Stage();
            dialog.setTitle("New Assignment — LabLife");
            dialog.initModality(Modality.APPLICATION_MODAL);
            dialog.setScene(new Scene(root));
            dialog.setResizable(false);
            dialog.showAndWait();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    @FXML private void onAssignmentCompletion() { loadFeatureView("planner/assignment-completion.fxml"); }
    @FXML private void onAssessmentCalendar()   { System.out.println("[LabLife] Opening feature: Assessment Calendar"); }
    @FXML private void onDueDateReminders()     { System.out.println("[LabLife] Opening feature: Due Date Reminders"); }
    @FXML private void onColorPlanner()         { System.out.println("[LabLife] Opening feature: Color-Coded Planner"); }
    @FXML private void onRecurringSchedule()    { System.out.println("[LabLife] Opening feature: Recurring Schedule"); }
    @FXML private void onAssignmentNotes()      { System.out.println("[LabLife] Opening feature: Assignment Notes"); }

    private void loadFeatureView(String fxmlName) {
        if (calendarCenter == null) {
            calendarCenter = rootPane.getCenter();
        }
        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/edu/uchicago/ucls/lablife/fxml/" + fxmlName));
            Node view = loader.load();

            Object ctrl = loader.getController();
            if (ctrl instanceof AssignmentCompletionController) {
                ((AssignmentCompletionController) ctrl).setOnBack(() -> {
                    renderCalendar();
                    rootPane.setCenter(calendarCenter);
                });
            }

            rootPane.setCenter(view);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
