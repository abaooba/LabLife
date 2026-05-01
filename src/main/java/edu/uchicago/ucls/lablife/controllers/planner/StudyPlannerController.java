package edu.uchicago.ucls.lablife.controllers.planner;

import com.google.gson.reflect.TypeToken;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;

import java.io.IOException;
import java.lang.reflect.Type;
import java.net.URL;
import java.nio.file.Files;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;

public class StudyPlannerController implements Initializable {

    @FXML private TextField        txtName;
    @FXML private DatePicker       dpDue;
    @FXML private DatePicker       dpStart;
    @FXML private Slider           sliderPrep;
    @FXML private Label            lblPrepDesc;
    @FXML private ComboBox<String> cmbSession;
    @FXML private VBox             scheduleBox;

    private static final String[] PREP_LABELS = {
        "", "Not prepared at all", "Not very prepared",
        "Somewhat prepared", "Mostly prepared", "Very prepared"
    };

    private static final DateTimeFormatter DAY_FMT =
            DateTimeFormatter.ofPattern("EEEE, MMM d");

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        dpStart.setValue(LocalDate.now());
        cmbSession.getItems().addAll(
            "30 minutes", "1 hour", "1.5 hours", "2 hours", "2.5 hours", "3 hours");
        cmbSession.setValue("1 hour");
        sliderPrep.setValue(3);
        lblPrepDesc.setText(PREP_LABELS[3]);
        sliderPrep.valueProperty().addListener((obs, o, n) ->
            lblPrepDesc.setText(PREP_LABELS[(int) Math.round(n.doubleValue())]));
    }

    /** Pre-fills the form when opened from the Assessment Calendar. */
    public void prefill(String name, LocalDate dueDate) {
        txtName.setText(name != null ? name : "");
        if (dueDate != null) dpDue.setValue(dueDate);
    }

    @FXML
    private void onGenerate() {
        String name = txtName.getText().trim();
        if (name.isEmpty()) { warn("Please enter the name of what you're studying for."); return; }

        LocalDate due   = dpDue.getValue();
        LocalDate start = dpStart.getValue() != null ? dpStart.getValue() : LocalDate.now();
        if (due == null)           { warn("Please select the test or due date."); return; }
        if (!start.isBefore(due)) { warn("Start date must be before the due date."); return; }

        int    prep       = (int) Math.round(sliderPrep.getValue());
        double sessionHrs = sessionHours();

        List<LocalDate> days = new ArrayList<>();
        for (LocalDate d = start; d.isBefore(due); d = d.plusDays(1)) days.add(d);

        Map<String, Integer> dayLoad = loadDayLoad();
        double totalHrs = hoursForPreparedness(prep, days.size());

        // Weight each day by busyness (inverse) and recency (closer to test = more study)
        double[] weights = new double[days.size()];
        double   totalW  = 0;
        for (int i = 0; i < days.size(); i++) {
            int count = dayLoad.getOrDefault(days.get(i).toString(), 0);
            double busyFactor    = Math.max(0.3, 2.5 - count * 0.5);
            double recencyFactor = 1.0 + (double) i / Math.max(1, days.size() - 1) * 0.4;
            weights[i] = busyFactor * recencyFactor;
            totalW += weights[i];
        }

        // Cap each day at 3 hrs or 4 sessions, whichever is smaller; drop days under 0.5 hr
        double maxDaily = Math.min(3.0, sessionHrs * 4);
        double[] hrs = new double[days.size()];
        for (int i = 0; i < days.size(); i++) {
            double raw = weights[i] / totalW * totalHrs;
            double capped = Math.min(raw, maxDaily);
            hrs[i] = capped < 0.5 ? 0.0 : Math.round(capped * 2.0) / 2.0;
        }

        renderSchedule(name, days, hrs, sessionHrs, dayLoad, prep);
    }

    // ── Rendering ─────────────────────────────────────────────────────────────

    private static final String[] ADVICE = {
        "",
        "You have a lot of ground to cover — consistent daily sessions are key.",
        "Focus on areas you're least confident about first.",
        "You're in decent shape — target weak spots and review your notes.",
        "A few focused review sessions should do it.",
        "Just do a light review — you've got this!"
    };

    private void renderSchedule(String name, List<LocalDate> days,
                                double[] hrs, double sessionHrs,
                                Map<String, Integer> dayLoad, int prep) {
        scheduleBox.getChildren().clear();

        Label header = new Label("Study Schedule  —  " + name);
        header.setStyle("-fx-font-size: 15; -fx-font-weight: bold; -fx-text-fill: #222222;"
                + "-fx-padding: 8 0 4 0;");
        scheduleBox.getChildren().add(header);

        if (prep >= 1 && prep < ADVICE.length) {
            Label advice = new Label(ADVICE[prep]);
            advice.setStyle("-fx-font-size: 12; -fx-text-fill: #555555;"
                    + "-fx-font-style: italic; -fx-wrap-text: true;");
            advice.setMaxWidth(Double.MAX_VALUE);
            scheduleBox.getChildren().add(advice);
        }

        double totalAllocated = 0;
        int    studyDays      = 0;
        for (int i = 0; i < days.size(); i++) {
            if (hrs[i] <= 0) continue;
            totalAllocated += hrs[i];
            studyDays++;
            scheduleBox.getChildren().add(buildCard(days.get(i), hrs[i], sessionHrs, dayLoad));
        }

        Label summary = new Label(String.format(
            "Total: %.1f hours across %d day%s",
            totalAllocated, studyDays, studyDays == 1 ? "" : "s"));
        summary.setStyle("-fx-font-size: 12; -fx-text-fill: #666666;"
                + "-fx-padding: 4 0 0 0; -fx-font-style: italic;");

        // Save to calendar button
        Button saveBtn = new Button("Save Study Sessions to Calendar");
        final List<LocalDate> fDays = days;
        final double[] fHrs = hrs;
        final String fName = name;
        final double fSession = sessionHrs;
        saveBtn.setMaxWidth(Double.MAX_VALUE);
        saveBtn.setStyle("-fx-background-color: #1565C0; -fx-text-fill: white;"
                + "-fx-padding: 9 20; -fx-background-radius: 4;"
                + "-fx-cursor: hand; -fx-font-size: 13; -fx-font-weight: bold;");
        saveBtn.setOnAction(e -> {
            saveToCalendar(fDays, fHrs, fName, fSession);
            saveBtn.setDisable(true);
            saveBtn.setText("✓  Saved to Calendar");
        });

        scheduleBox.getChildren().addAll(summary, saveBtn);
    }

    private VBox buildCard(LocalDate date, double hrs, double sessionHrs,
                           Map<String, Integer> dayLoad) {
        String borderColor;
        if      (hrs < 1.5) borderColor = "#27ae60";
        else if (hrs < 2.5) borderColor = "#e67e22";
        else                borderColor = "#c0392b";

        VBox card = new VBox(4);
        card.setPadding(new Insets(10, 14, 10, 14));
        card.setStyle("-fx-background-color: white;"
                + "-fx-border-color: #e0e0e0 #e0e0e0 #e0e0e0 " + borderColor + ";"
                + "-fx-border-width: 1 1 1 4; -fx-background-radius: 3;");

        Label dateLabel = new Label(date.format(DAY_FMT));
        dateLabel.setStyle("-fx-font-size: 13; -fx-font-weight: bold; -fx-text-fill: #222222;");

        int    sessions = (int) Math.max(1, Math.ceil(hrs / sessionHrs));
        String hrsStr   = (hrs == Math.floor(hrs))
                ? String.valueOf((int) hrs) : String.valueOf(hrs);
        Label hrsLabel = new Label(hrsStr + " hr  ·  "
                + sessions + " session" + (sessions == 1 ? "" : "s")
                + " × " + formatSession(sessionHrs));
        hrsLabel.setStyle("-fx-font-size: 12; -fx-text-fill: #555555;");

        card.getChildren().addAll(dateLabel, hrsLabel);

        int otherCount = dayLoad.getOrDefault(date.toString(), 0);
        if (otherCount > 0) {
            Label caution = new Label("⚠  " + otherCount + " other assignment"
                    + (otherCount == 1 ? "" : "s") + " due this day");
            caution.setStyle("-fx-font-size: 11; -fx-text-fill: #e67e22;");
            card.getChildren().add(caution);
        }
        return card;
    }

    // ── Persist sessions to calendar ──────────────────────────────────────────

    private void saveToCalendar(List<LocalDate> days, double[] hrs,
                                String name, double sessionHrs) {
        List<HomeworkRecord> records = loadAllRecords();
        DateTimeFormatter displayFmt = DateTimeFormatter.ofPattern("MMM d, yyyy");
        int saved = 0;
        for (int i = 0; i < days.size(); i++) {
            if (hrs[i] <= 0) continue;
            int    sessions = (int) Math.max(1, Math.ceil(hrs[i] / sessionHrs));
            String hrsStr   = (hrs[i] == Math.floor(hrs[i]))
                    ? String.valueOf((int) hrs[i]) : String.valueOf(hrs[i]);
            HomeworkRecord r = new HomeworkRecord();
            r.id             = UUID.randomUUID().toString();
            r.task           = "Study: " + name;
            r.subject        = name;
            r.type           = "Study";
            r.done           = false;
            r.color          = "#1565C0";
            r.dueDate        = days.get(i).toString();
            r.dueDateDisplay = days.get(i).format(displayFmt);
            r.description    = hrsStr + " hr  ·  " + sessions
                    + " session" + (sessions == 1 ? "" : "s")
                    + " × " + formatSession(sessionHrs);
            records.add(r);
            saved++;
        }
        try {
            Files.createDirectories(AssignmentCompletionController.SAVE_FILE.getParent());
            Files.writeString(AssignmentCompletionController.SAVE_FILE,
                    AssignmentCompletionController.GSON.toJson(records));
            Alert ok = new Alert(Alert.AlertType.INFORMATION,
                saved + " study session" + (saved == 1 ? "" : "s") + " added to your calendar.",
                ButtonType.OK);
            ok.setHeaderText(null);
            ok.setTitle("LabLife");
            ok.showAndWait();
        } catch (IOException e) { e.printStackTrace(); }
    }

    private List<HomeworkRecord> loadAllRecords() {
        if (!Files.exists(AssignmentCompletionController.SAVE_FILE)) return new ArrayList<>();
        try {
            String json = Files.readString(AssignmentCompletionController.SAVE_FILE);
            Type type = new TypeToken<List<HomeworkRecord>>(){}.getType();
            List<HomeworkRecord> records =
                    AssignmentCompletionController.GSON.fromJson(json, type);
            return records != null ? new ArrayList<>(records) : new ArrayList<>();
        } catch (IOException e) { return new ArrayList<>(); }
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private double hoursForPreparedness(int level, int daysAvailable) {
        // Recommended hours per study day based on preparedness
        double dailyTarget = switch (level) {
            case 1 -> 2.5;
            case 2 -> 2.0;
            case 3 -> 1.5;
            case 4 -> 1.0;
            case 5 -> 0.5;
            default -> 1.5;
        };
        // Cap effective days at 7 — studying beyond a week for one test has diminishing returns
        int effectiveDays = Math.max(1, Math.min(daysAvailable, 7));
        return dailyTarget * effectiveDays;
    }

    private double sessionHours() {
        return switch (cmbSession.getValue()) {
            case "30 minutes" -> 0.5;
            case "1.5 hours"  -> 1.5;
            case "2 hours"    -> 2.0;
            case "2.5 hours"  -> 2.5;
            case "3 hours"    -> 3.0;
            default           -> 1.0;
        };
    }

    private String formatSession(double hrs) {
        if (hrs == 0.5) return "30 min";
        int h = (int) hrs;
        int m = (int) ((hrs - h) * 60);
        return m == 0 ? h + " hr" : h + "h " + m + "min";
    }

    private Map<String, Integer> loadDayLoad() {
        Map<String, Integer> map = new HashMap<>();
        if (!Files.exists(AssignmentCompletionController.SAVE_FILE)) return map;
        try {
            String json = Files.readString(AssignmentCompletionController.SAVE_FILE);
            Type type = new TypeToken<List<HomeworkRecord>>(){}.getType();
            List<HomeworkRecord> records =
                    AssignmentCompletionController.GSON.fromJson(json, type);
            if (records != null)
                for (HomeworkRecord r : records)
                    if (r.dueDate != null && !r.done)
                        map.merge(r.dueDate, 1, Integer::sum);
        } catch (IOException e) { /* return empty */ }
        return map;
    }

    private void warn(String message) {
        Alert alert = new Alert(Alert.AlertType.WARNING, message, ButtonType.OK);
        alert.setHeaderText(null);
        alert.setTitle("LabLife");
        alert.showAndWait();
    }
}
