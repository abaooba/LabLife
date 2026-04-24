package edu.uchicago.ucls.lablife.controllers;

import edu.uchicago.ucls.lablife.App;
import edu.uchicago.ucls.lablife.controllers.planner.HomeworkEntryController;
import edu.uchicago.ucls.lablife.model.Assignment;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.io.IOException;
import java.net.URL;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.ResourceBundle;

public class PlannerController implements Initializable {

    @FXML private Label     lblMonthYear;
    @FXML private GridPane  calendarGrid;

    private YearMonth currentMonth;
    private LocalDate today;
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

        int startCol    = currentMonth.atDay(1).getDayOfWeek().getValue() % 7;
        int daysInMonth = currentMonth.lengthOfMonth();

        int day = 1;
        for (int row = 0; row < 6; row++) {
            for (int col = 0; col < 7; col++) {
                int cellIndex = row * 7 + col;
                boolean isActive = cellIndex >= startCol && day <= daysInMonth;
                VBox cell = buildCell(isActive ? currentMonth.atDay(day) : null);
                calendarGrid.add(cell, col, row);
                if (isActive) day++;
            }
        }
    }

    private VBox buildCell(LocalDate date) {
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

            for (Assignment a : assignments) {
                if (date.equals(a.dueDate)) {
                    cell.getChildren().add(buildChip(a));
                }
            }
        }

        return cell;
    }

    private Label buildChip(Assignment a) {
        String label = a.subject.isEmpty() ? a.title : a.subject + ": " + a.title;
        Label chip = new Label(label);
        chip.setMaxWidth(Double.MAX_VALUE);
        chip.setStyle(
            "-fx-background-color: " + chipColor(a.type) + ";"
            + "-fx-text-fill: white; -fx-font-size: 10;"
            + "-fx-padding: 2 5; -fx-background-radius: 3;"
        );
        return chip;
    }

    private String chipColor(String type) {
        if (type == null)            return "#888888";
        if (type.equals("Test"))     return "#c0392b";
        if (type.equals("Quiz"))     return "#e67e22";
        if (type.equals("Project"))  return "#27ae60";
        if (type.equals("Other"))    return "#8e44ad";
        return "#2980b9";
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

    @FXML private void onAssignmentCompletion() { openFeature("Completion Tracker"); }
    @FXML private void onAssessmentCalendar()   { openFeature("Assessment Calendar"); }
    @FXML private void onDueDateReminders()     { openFeature("Due Date Reminders"); }
    @FXML private void onColorPlanner()         { openFeature("Color-Coded Planner"); }
    @FXML private void onRecurringSchedule()    { openFeature("Recurring Schedule"); }
    @FXML private void onAssignmentNotes()      { openFeature("Assignment Notes"); }

    private void openFeature(String name) {
        System.out.println("[LabLife] Opening feature: " + name);
    }
}
