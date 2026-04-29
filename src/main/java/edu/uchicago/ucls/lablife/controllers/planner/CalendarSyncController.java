package edu.uchicago.ucls.lablife.controllers.planner;

import com.google.gson.reflect.TypeToken;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Label;

import java.io.IOException;
import java.lang.reflect.Type;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.attribute.FileTime;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.ResourceBundle;
import java.util.Set;

public class CalendarSyncController implements Initializable {

    @FXML private Label lblSyncStatus;
    @FXML private Label lblLastUpdated;
    @FXML private Label lblTotal;
    @FXML private Label lblPending;
    @FXML private Label lblCompleted;
    @FXML private Label lblOverdue;
    @FXML private Label lblDueThisWeek;
    @FXML private Label lblAssessments;

    private Runnable onBack;
    public void setOnBack(Runnable callback) { this.onBack = callback; }

    private static final Set<String> ASSESSMENT_TYPES = Set.of("Test", "Quiz", "Project");
    private static final DateTimeFormatter TIME_FMT =
            DateTimeFormatter.ofPattern("MMM d, yyyy  h:mm a");

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        refresh();
    }

    public void refresh() {
        if (!Files.exists(AssignmentCompletionController.SAVE_FILE)) {
            lblSyncStatus.setText("No data file found — add an assignment to get started.");
            lblLastUpdated.setText("");
            setAllCounts(0, 0, 0, 0, 0, 0);
            return;
        }

        // Last modified timestamp
        try {
            FileTime ft = Files.getLastModifiedTime(AssignmentCompletionController.SAVE_FILE);
            String ts = ft.toInstant()
                    .atZone(ZoneId.systemDefault())
                    .toLocalDateTime()
                    .format(TIME_FMT);
            lblLastUpdated.setText("Last saved: " + ts);
        } catch (IOException e) {
            lblLastUpdated.setText("");
        }

        // Load and compute stats
        List<HomeworkRecord> records = loadAll();
        if (records.isEmpty()) {
            lblSyncStatus.setText("Calendar is synced — no assignments yet.");
            setAllCounts(0, 0, 0, 0, 0, 0);
            return;
        }

        LocalDate today    = LocalDate.now();
        LocalDate weekEnd  = today.plusDays(6);

        int total       = records.size();
        int completed   = 0;
        int overdue     = 0;
        int dueThisWeek = 0;
        int assessments = 0;

        for (HomeworkRecord r : records) {
            if (r.done) {
                completed++;
                continue;
            }
            if (r.dueDate != null && !r.dueDate.isBlank()) {
                LocalDate due = LocalDate.parse(r.dueDate);
                if (due.isBefore(today))            overdue++;
                if (!due.isBefore(today) && !due.isAfter(weekEnd)) dueThisWeek++;
            }
            if (ASSESSMENT_TYPES.contains(r.type))  assessments++;
        }

        int pending = total - completed;
        setAllCounts(total, pending, completed, overdue, dueThisWeek, assessments);

        if (overdue > 0) {
            lblSyncStatus.setText("⚠  " + overdue + " overdue assignment"
                    + (overdue == 1 ? "" : "s") + " — calendar is up to date.");
        } else {
            lblSyncStatus.setText("✓  Calendar is synced — all data is current.");
        }
    }

    private void setAllCounts(int total, int pending, int completed,
                               int overdue, int week, int assessments) {
        lblTotal.setText(String.valueOf(total));
        lblPending.setText(String.valueOf(pending));
        lblCompleted.setText(String.valueOf(completed));
        lblOverdue.setText(String.valueOf(overdue));
        lblDueThisWeek.setText(String.valueOf(week));
        lblAssessments.setText(String.valueOf(assessments));
    }

    private List<HomeworkRecord> loadAll() {
        try {
            String json = Files.readString(AssignmentCompletionController.SAVE_FILE);
            Type type = new TypeToken<List<HomeworkRecord>>(){}.getType();
            List<HomeworkRecord> records =
                    AssignmentCompletionController.GSON.fromJson(json, type);
            return records != null ? records : List.of();
        } catch (IOException e) {
            return List.of();
        }
    }

    @FXML private void onBack()        { if (onBack != null) onBack.run(); }
    @FXML private void onSyncAndBack() { if (onBack != null) onBack.run(); }
}
