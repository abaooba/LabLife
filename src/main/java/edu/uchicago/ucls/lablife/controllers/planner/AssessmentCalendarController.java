package edu.uchicago.ucls.lablife.controllers.planner;

import com.google.gson.reflect.TypeToken;
import edu.uchicago.ucls.lablife.model.Assignment;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.io.IOException;
import java.lang.reflect.Type;
import java.net.URL;
import java.nio.file.Files;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.ResourceBundle;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

public class AssessmentCalendarController implements Initializable {

    @FXML private Label lblCount;
    @FXML private VBox  listBox;

    private Runnable onBack;
    private Runnable onAddAssessment;

    public void setOnBack(Runnable callback)          { this.onBack = callback; }
    public void setOnAddAssessment(Runnable callback) { this.onAddAssessment = callback; }

    private static final Set<String>        ASSESSMENT_TYPES = Set.of("Test", "Quiz", "Project");
    private static final DateTimeFormatter  DISPLAY_FMT      =
            DateTimeFormatter.ofPattern("MMM d, yyyy");

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        refresh();
    }

    public void refresh() {
        listBox.getChildren().clear();
        List<HomeworkRecord> assessments = loadAssessments();

        if (assessments.isEmpty()) {
            Label empty = new Label(
                "No assessments scheduled yet. Click \"+ Add Assessment\" to get started.");
            empty.setStyle("-fx-font-size: 13; -fx-text-fill: #999999;"
                    + "-fx-wrap-text: true; -fx-padding: 40 0;");
            empty.setMaxWidth(Double.MAX_VALUE);
            listBox.getChildren().add(empty);
        } else {
            for (HomeworkRecord r : assessments) listBox.getChildren().add(buildCard(r));
        }

        int  total    = assessments.size();
        long upcoming = assessments.stream()
                .filter(r -> r.dueDate != null
                        && !LocalDate.parse(r.dueDate).isBefore(LocalDate.now()))
                .count();
        lblCount.setText(total + " assessment" + (total == 1 ? "" : "s")
                + "  ·  " + upcoming + " upcoming");
    }

    // ── Data ──────────────────────────────────────────────────────────────────

    private List<HomeworkRecord> loadAssessments() {
        return loadAll().stream()
                .filter(r -> ASSESSMENT_TYPES.contains(r.type))
                .sorted(Comparator.comparing(r -> (r.dueDate != null ? r.dueDate : "9999-99-99")))
                .collect(Collectors.toList());
    }

    private List<HomeworkRecord> loadAll() {
        if (!Files.exists(AssignmentCompletionController.SAVE_FILE)) return new ArrayList<>();
        try {
            String json = Files.readString(AssignmentCompletionController.SAVE_FILE);
            Type type = new TypeToken<List<HomeworkRecord>>(){}.getType();
            List<HomeworkRecord> records =
                    AssignmentCompletionController.GSON.fromJson(json, type);
            return records != null ? records : new ArrayList<>();
        } catch (IOException e) {
            return new ArrayList<>();
        }
    }

    private void saveAssignment(Assignment a) {
        List<HomeworkRecord> records = loadAll();
        HomeworkRecord r = null;
        if (a.id != null)
            for (HomeworkRecord existing : records)
                if (a.id.equals(existing.id)) { r = existing; break; }
        if (r == null) {
            r = new HomeworkRecord();
            r.id   = (a.id != null) ? a.id : UUID.randomUUID().toString();
            r.done = false;
            records.add(r);
        }
        r.subject = a.subject;   r.task = a.title;
        r.type    = a.type;      r.description = a.description;
        r.color   = a.color;
        if (a.dueDate != null) {
            r.dueDate        = a.dueDate.toString();
            r.dueDateDisplay = a.dueDate.format(DISPLAY_FMT);
        } else {
            r.dueDate = null; r.dueDateDisplay = "—";
        }
        try {
            Files.createDirectories(AssignmentCompletionController.SAVE_FILE.getParent());
            Files.writeString(AssignmentCompletionController.SAVE_FILE,
                    AssignmentCompletionController.GSON.toJson(records));
        } catch (IOException e) { e.printStackTrace(); }
    }

    // ── Card builder ──────────────────────────────────────────────────────────

    private VBox buildCard(HomeworkRecord r) {
        String color = (r.color != null && !r.color.isBlank()) ? r.color : "#800000";
        VBox card = new VBox(6);
        card.setPadding(new Insets(12, 16, 12, 16));
        card.setStyle("-fx-background-color: white;"
                + "-fx-border-color: #e0e0e0 #e0e0e0 #e0e0e0 " + color + ";"
                + "-fx-border-width: 1 1 1 4; -fx-background-radius: 3;");

        Label title = new Label(r.task != null ? r.task : "Untitled");
        title.setStyle("-fx-font-size: 14; -fx-font-weight: bold; -fx-wrap-text: true;"
                + (r.done ? "-fx-text-fill: #999999; -fx-strikethrough: true;"
                          : "-fx-text-fill: #222222;"));
        title.setMaxWidth(Double.MAX_VALUE);

        HBox meta = new HBox(10);
        meta.setAlignment(Pos.CENTER_LEFT);
        if (r.type != null && !r.type.isBlank()) {
            Label badge = new Label(r.type);
            badge.setStyle("-fx-background-color: " + color + "; -fx-text-fill: white;"
                    + "-fx-font-size: 10; -fx-padding: 2 7; -fx-background-radius: 10;");
            meta.getChildren().add(badge);
        }
        if (r.subject != null && !r.subject.isBlank()) {
            Label subj = new Label(r.subject);
            subj.setStyle("-fx-font-size: 12; -fx-text-fill: #555555;");
            meta.getChildren().add(subj);
        }
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        meta.getChildren().add(spacer);

        boolean isPast = r.dueDate != null && LocalDate.parse(r.dueDate).isBefore(LocalDate.now());
        String dueText = (r.dueDateDisplay != null && !r.dueDateDisplay.equals("—"))
                ? "Due " + r.dueDateDisplay : "No due date";
        Label due = new Label(dueText);
        due.setStyle("-fx-font-size: 11; -fx-text-fill: "
                + (isPast && !r.done ? "#c0392b" : "#777777") + ";"
                + (isPast && !r.done ? "-fx-font-weight: bold;" : ""));
        meta.getChildren().add(due);

        card.getChildren().addAll(title, meta);
        if (r.description != null && !r.description.isBlank()) {
            Label desc = new Label(r.description);
            desc.setStyle("-fx-font-size: 12; -fx-text-fill: #666666; -fx-wrap-text: true;");
            desc.setMaxWidth(Double.MAX_VALUE);
            card.getChildren().add(desc);
        }
        if (!r.done) {
            Button studyBtn = new Button("Generate Study Plan");
            studyBtn.setMaxWidth(Double.MAX_VALUE);
            studyBtn.setStyle("-fx-background-color: #f4f4f4; -fx-text-fill: #800000;"
                    + "-fx-border-color: #800000; -fx-border-width: 1; -fx-border-radius: 4;"
                    + "-fx-background-radius: 4; -fx-padding: 5 12; -fx-cursor: hand;"
                    + "-fx-font-size: 11; -fx-font-weight: bold;");
            LocalDate dueLocal = (r.dueDate != null && !r.dueDate.isBlank())
                    ? LocalDate.parse(r.dueDate) : null;
            studyBtn.setOnAction(e -> openStudyPlanner(r.task, dueLocal));
            card.getChildren().add(studyBtn);
        }
        return card;
    }

    // ── Handlers ──────────────────────────────────────────────────────────────

    private void openStudyPlanner(String name, LocalDate dueDate) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource(
                "/edu/uchicago/ucls/lablife/fxml/planner/study-planner.fxml"));
            Parent root = loader.load();
            StudyPlannerController ctrl = loader.getController();
            ctrl.prefill(name, dueDate);
            Stage dialog = new Stage();
            dialog.setTitle("Study Planner — LabLife");
            dialog.initModality(Modality.APPLICATION_MODAL);
            dialog.setScene(new Scene(root));
            dialog.setResizable(false);
            dialog.showAndWait();
        } catch (IOException e) { e.printStackTrace(); }
    }

    @FXML private void onBack() { if (onBack != null) onBack.run(); }

    @FXML
    private void onAddAssessment() {
        if (onAddAssessment != null) {
            onAddAssessment.run();
            return;
        }
        // Standalone fallback: open homework-entry directly
        try {
            FXMLLoader loader = new FXMLLoader(
                getClass().getResource(
                    "/edu/uchicago/ucls/lablife/fxml/planner/homework-entry.fxml"));
            Parent root = loader.load();
            HomeworkEntryController ctrl = loader.getController();
            ctrl.setOnSaveCallback(a -> { saveAssignment(a); refresh(); });
            Stage dialog = new Stage();
            dialog.setTitle("New Assessment — LabLife");
            dialog.initModality(Modality.APPLICATION_MODAL);
            dialog.setScene(new Scene(root));
            dialog.setResizable(false);
            dialog.showAndWait();
        } catch (IOException e) { e.printStackTrace(); }
    }
}
