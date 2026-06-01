package edu.uchicago.ucls.lablife.controllers.planner;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import edu.uchicago.ucls.lablife.schoology.SchoologyApiClient;
import edu.uchicago.ucls.lablife.schoology.SchoologyConfig;
import edu.uchicago.ucls.lablife.schoology.SchoologyMapper;
import edu.uchicago.ucls.lablife.schoology.dto.SchoologyCourse;
import edu.uchicago.ucls.lablife.schoology.dto.SchoologyGrade;
import javafx.animation.PauseTransition;
import javafx.application.Platform;
import javafx.beans.property.DoubleProperty;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.ComboBoxTableCell;
import javafx.scene.control.cell.TextFieldTableCell;
import javafx.util.Duration;
import javafx.util.StringConverter;

import java.io.IOException;
import java.lang.reflect.Type;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.ResourceBundle;
import java.util.Set;
import java.util.stream.Collectors;

public class GradeCalculatorController implements Initializable {

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path SAVE_FILE =
        Paths.get(System.getProperty("user.home"), ".lablife", "grade-courses.json");
    private static final List<String> GRADES =
        List.of("A", "A-", "B+", "B", "B-", "C+", "C", "D", "F");
    private static final String GPA_STYLE =
        "-fx-font-size: 24; -fx-font-weight: bold; -fx-text-fill: #800000;";

    @FXML private TextField txtCourseName;
    @FXML private TextField txtCredits;
    @FXML private ComboBox<String> cmbGrade;
    @FXML private TableView<CourseItem> courseTable;
    @FXML private TableColumn<CourseItem, String> colCourseName;
    @FXML private TableColumn<CourseItem, Number> colCredits;
    @FXML private TableColumn<CourseItem, String> colGrade;
    @FXML private TableColumn<CourseItem, String> colPoints;
    @FXML private Label lblGpa;
    @FXML private Label lblCredits;
    @FXML private Button btnImportSchoology;
    @FXML private Label lblSchoologyStatus;

    @FXML private TextField txtWhatIfName;
    @FXML private TextField txtWhatIfCredits;
    @FXML private ComboBox<String> cmbWhatIfGrade;
    @FXML private Label lblWhatIf;

    @FXML private TextField txtWhatIfTargetGpa;
    @FXML private Label lblMinGrade;

    @FXML private TextField txtAssignmentName;
    @FXML private TextField txtAssignmentScore;
    @FXML private TextField txtAssignmentWeight;
    @FXML private TableView<GradeItem> assignmentTable;
    @FXML private TableColumn<GradeItem, String> colAssignmentName;
    @FXML private TableColumn<GradeItem, Number> colAssignmentScore;
    @FXML private TableColumn<GradeItem, Number> colAssignmentWeight;
    @FXML private TableColumn<GradeItem, String> colAssignmentContribution;
    @FXML private Label lblWeightedGrade;
    @FXML private Label lblWeightUsed;
    @FXML private TextField txtTargetGrade;
    @FXML private Label lblNeededGrade;

    private final ObservableList<CourseItem> courses = FXCollections.observableArrayList();
    private final ObservableList<GradeItem> assignments = FXCollections.observableArrayList();
    private Runnable onBack;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        cmbGrade.getItems().setAll(GRADES);
        cmbWhatIfGrade.getItems().setAll(GRADES);

        colCourseName.setCellValueFactory(c -> c.getValue().nameProperty());
        colCredits.setCellValueFactory(c -> c.getValue().creditsProperty());
        colGrade.setCellValueFactory(c -> c.getValue().gradeProperty());
        colGrade.setCellFactory(ComboBoxTableCell.forTableColumn(
            FXCollections.observableArrayList(GRADES)));
        colGrade.setOnEditCommit(e -> {
            e.getRowValue().gradeProperty().set(e.getNewValue());
            updateGpa();
            updateWhatIf();
            saveCourses();
            courseTable.refresh();
        });
        colPoints.setCellValueFactory(c ->
            new ReadOnlyStringWrapper(format(gpaPoints(c.getValue().gradeProperty().get()))));
        courseTable.setEditable(true);
        courseTable.setItems(courses);
        makeCoursesEditable();

        colAssignmentName.setCellValueFactory(c -> c.getValue().nameProperty());
        colAssignmentScore.setCellValueFactory(c -> c.getValue().scoreProperty());
        colAssignmentWeight.setCellValueFactory(c -> c.getValue().weightProperty());
        colAssignmentContribution.setCellValueFactory(c ->
            new ReadOnlyStringWrapper(format(c.getValue().weightedContribution()) + "%"));
        assignmentTable.setItems(assignments);

        courses.addListener((javafx.collections.ListChangeListener<CourseItem>) change -> {
            updateGpa();
            updateWhatIf();
            saveCourses();
        });
        assignments.addListener((javafx.collections.ListChangeListener<GradeItem>) change -> updateWeightedGrade());

        txtWhatIfName.textProperty().addListener((obs, oldValue, newValue) -> updateWhatIf());
        txtWhatIfCredits.textProperty().addListener((obs, oldValue, newValue) -> updateWhatIf());
        cmbWhatIfGrade.valueProperty().addListener((obs, oldValue, newValue) -> updateWhatIf());
        txtTargetGrade.textProperty().addListener((obs, oldValue, newValue) -> updateWeightedGrade());

        loadCourses();
        updateGpa();
        updateWeightedGrade();
    }

    public void setOnBack(Runnable onBack) {
        this.onBack = onBack;
    }

    @FXML
    private void onBack() {
        if (onBack != null) onBack.run();
    }

    @FXML
    private void onAddCourse() {
        String name = txtCourseName.getText().trim();
        double credits = parsePositive(txtCredits.getText());
        String grade = cmbGrade.getValue();
        if (name.isEmpty() || credits <= 0 || grade == null) return;

        courses.add(new CourseItem(name, credits, grade));
        txtCourseName.clear();
        txtCredits.clear();
        cmbGrade.setValue(null);
    }

    @FXML
    private void onRemoveCourse() {
        CourseItem selected = courseTable.getSelectionModel().getSelectedItem();
        if (selected != null) courses.remove(selected);
    }

    /**
     * Pulls the student's current course grades from Schoology and drops them
     * into the GPA table, so the GPA and What-If projections run off real
     * grades instead of hand-entered ones. Each section counts as one credit.
     */
    @FXML
    private void onImportFromSchoology() {
        SchoologyConfig cfg = SchoologyConfig.load();
        if (!cfg.isSignedIn()) {
            alert(Alert.AlertType.WARNING,
                "Connect to Schoology first (Planner → Schoology Sync) so we can pull your grades.");
            return;
        }

        btnImportSchoology.setDisable(true);
        btnImportSchoology.setText("Importing…");
        if (lblSchoologyStatus != null) lblSchoologyStatus.setText("Fetching grades from Schoology…");

        final String key    = cfg.consumerKey;
        final String secret = cfg.consumerSecret;
        final String userId = cfg.userId;

        Task<List<CourseItem>> task = new Task<>() {
            @Override
            protected List<CourseItem> call() throws Exception {
                SchoologyApiClient api = new SchoologyApiClient(key, secret);
                Map<String, String> titles = new HashMap<>();
                for (SchoologyCourse c : api.getUserSections(userId)) {
                    titles.put(c.id, c.displayTitle());
                }
                List<CourseItem> imported = new ArrayList<>();
                for (SchoologyGrade g : api.getUserGrades(userId)) {
                    double pct = g.overallPercent();
                    if (pct < 0) continue; // no final grade posted yet
                    String name = titles.getOrDefault(g.sectionId, "Course " + g.sectionId);
                    imported.add(new CourseItem(name, 1.0, SchoologyMapper.percentToLetter(pct)));
                }
                return imported;
            }
        };

        task.setOnSucceeded(e -> Platform.runLater(() -> finishImport(task.getValue())));
        task.setOnFailed(e -> Platform.runLater(() -> {
            resetImportButton();
            Throwable ex = task.getException();
            String msg = ex != null && ex.getMessage() != null ? ex.getMessage() : "unknown error";
            if (lblSchoologyStatus != null) lblSchoologyStatus.setText("");
            alert(Alert.AlertType.ERROR, "Could not import grades from Schoology: " + msg);
        }));

        new Thread(task, "schoology-grades").start();
    }

    /** Merges imported Schoology courses into the table by name and refreshes. */
    private void finishImport(List<CourseItem> imported) {
        resetImportButton();
        if (imported == null || imported.isEmpty()) {
            if (lblSchoologyStatus != null) lblSchoologyStatus.setText("");
            alert(Alert.AlertType.INFORMATION, "No posted course grades found on Schoology yet.");
            return;
        }
        for (CourseItem incoming : imported) {
            Optional<CourseItem> match = courses.stream()
                .filter(c -> c.nameProperty().get().equalsIgnoreCase(incoming.nameProperty().get()))
                .findFirst();
            if (match.isPresent()) {
                match.get().gradeProperty().set(incoming.gradeProperty().get());
            } else {
                courses.add(incoming);
            }
        }
        courseTable.refresh();
        updateGpa();
        updateWhatIf();
        saveCourses();
        if (lblSchoologyStatus != null) {
            lblSchoologyStatus.setText("Imported " + imported.size()
                + " course grade" + (imported.size() == 1 ? "" : "s") + " from Schoology.");
        }
    }

    private void resetImportButton() {
        btnImportSchoology.setDisable(false);
        btnImportSchoology.setText("Import from Schoology");
    }

    private void alert(Alert.AlertType type, String message) {
        Alert a = new Alert(type, message, ButtonType.OK);
        a.setHeaderText(null);
        a.setTitle("LabLife");
        a.showAndWait();
    }

    @FXML
    private void onImportFromPlan() {
        Path planFile = FourYearPlanController.SAVE_FILE;
        if (!Files.exists(planFile)) {
            info("No Four Year Plan found yet. Add courses there first, then import.");
            return;
        }

        List<FourYearPlanController.PlannedCourse> planned;
        try {
            String json = Files.readString(planFile);
            Type type = new TypeToken<List<FourYearPlanController.PlannedCourse>>() {}.getType();
            planned = GSON.fromJson(json, type);
        } catch (IOException e) {
            info("Couldn't read your Four Year Plan.");
            return;
        }
        if (planned == null || planned.isEmpty()) {
            info("Your Four Year Plan is empty.");
            return;
        }

        Set<String> existing = courses.stream()
            .map(c -> c.nameProperty().get().toLowerCase().trim())
            .collect(Collectors.toSet());

        int added = 0;
        int completed = 0;
        for (FourYearPlanController.PlannedCourse p : planned) {
            if (!"Completed".equalsIgnoreCase(p.status)) continue;
            completed++;
            if (p.courseName == null || p.courseName.isBlank() || p.credits <= 0) continue;
            String key = p.courseName.toLowerCase().trim();
            if (existing.contains(key)) continue;
            courses.add(new CourseItem(p.courseName, p.credits, "A"));
            existing.add(key);
            added++;
        }

        if (completed == 0) {
            info("No courses are marked \"Completed\" in your Four Year Plan yet.");
        } else if (added == 0) {
            info("All completed courses are already in your calculator.");
        } else {
            info("Imported " + added + " course" + (added == 1 ? "" : "s")
               + " as grade A. Adjust each grade in the Grade column.");
        }
    }

    private void info(String msg) {
        Alert a = new Alert(Alert.AlertType.INFORMATION, msg, ButtonType.OK);
        a.setHeaderText(null);
        a.setTitle("LabLife");
        a.showAndWait();
    }

    @FXML
    private void onAddAssignment() {
        String name = txtAssignmentName.getText().trim();
        double score = parsePercent(txtAssignmentScore.getText());
        double weight = parsePercent(txtAssignmentWeight.getText());
        if (name.isEmpty() || score < 0 || weight <= 0) return;

        assignments.add(new GradeItem(name, score, weight));
        txtAssignmentName.clear();
        txtAssignmentScore.clear();
        txtAssignmentWeight.clear();
    }

    @FXML
    private void onRemoveAssignment() {
        GradeItem selected = assignmentTable.getSelectionModel().getSelectedItem();
        if (selected != null) assignments.remove(selected);
    }

    private void updateGpa() {
        double credits = totalCredits(courses);
        double gpa = gpaFor(courses);
        lblGpa.setText("GPA: " + format(gpa));
        lblGpa.setStyle(GPA_STYLE);
        lblCredits.setText("Credits: " + trim(credits));
    }

    /**
     * Turns the course table into a live "what-if" sandbox: double-click any
     * grade or credit cell to try a different value and the GPA recalculates
     * instantly, flashing how far the change nudged your average up or down.
     */
    private void makeCoursesEditable() {
        courseTable.setEditable(true);

        colGrade.setCellFactory(ComboBoxTableCell.forTableColumn(
            FXCollections.observableArrayList(GRADES)));
        colGrade.setOnEditCommit(e -> {
            if (e.getNewValue() == null) return;
            double before = gpaFor(courses);
            e.getRowValue().gradeProperty().set(e.getNewValue());
            afterCourseEdit(before);
        });

        colCredits.setCellFactory(TextFieldTableCell.forTableColumn(new StringConverter<>() {
            @Override public String toString(Number value) {
                return value == null ? "" : trim(value.doubleValue());
            }
            @Override public Number fromString(String text) {
                double value = parsePositive(text);
                return value > 0 ? value : null;
            }
        }));
        colCredits.setOnEditCommit(e -> {
            Number value = e.getNewValue();
            if (value == null || value.doubleValue() <= 0) {
                courseTable.refresh(); // reject blanks/zero, keep the old credits
                return;
            }
            double before = gpaFor(courses);
            e.getRowValue().creditsProperty().set(value.doubleValue());
            afterCourseEdit(before);
        });
    }

    /** Recomputes everything after an inline edit and flashes the GPA change. */
    private void afterCourseEdit(double previousGpa) {
        double current = gpaFor(courses);
        updateGpa();
        updateWhatIf();
        saveCourses();
        courseTable.refresh(); // keep the Points column in sync with the new grade
        flashGpaDelta(current - previousGpa);
    }

    /** Briefly recolors the GPA label green/red with the +/- change, then resets. */
    private void flashGpaDelta(double delta) {
        if (Math.abs(delta) < 0.005) return;
        boolean up = delta > 0;
        lblGpa.setText("GPA: " + format(gpaFor(courses))
            + (up ? "   ▲ +" : "   ▼ −") + format(Math.abs(delta)));
        lblGpa.setStyle("-fx-font-size: 24; -fx-font-weight: bold; -fx-text-fill: "
            + (up ? "#2E7D32" : "#b00020") + ";");

        PauseTransition pause = new PauseTransition(Duration.seconds(2));
        pause.setOnFinished(e -> updateGpa());
        pause.play();
    }

    private void updateWhatIf() {
        double futureCredits = parsePositive(txtWhatIfCredits.getText());
        String futureGrade = cmbWhatIfGrade.getValue();
        if (futureCredits <= 0 || futureGrade == null) {
            lblWhatIf.setText("Add a future course to preview your GPA.");
            return;
        }

        double currentCredits = totalCredits(courses);
        double currentQuality = qualityPoints(courses);
        double projectedCredits = currentCredits + futureCredits;
        double projected = projectedCredits == 0
            ? 0
            : (currentQuality + futureCredits * gpaPoints(futureGrade)) / projectedCredits;

        String label = txtWhatIfName.getText().trim().isEmpty()
            ? "that course"
            : txtWhatIfName.getText().trim();
        lblWhatIf.setText("With " + label + ", your projected GPA would be " + format(projected) + ".");
    }

    /**
     * Works the What-If sandbox backwards: given the future course's credits and
     * a target overall GPA, finds the lowest letter grade in that course that
     * still lands you at or above the target.
     */
    @FXML
    private void onCalcMinGrade() {
        double futureCredits = parsePositive(txtWhatIfCredits.getText());
        if (futureCredits <= 0) {
            lblMinGrade.setText("Enter the future course's credits in the field above first.");
            return;
        }
        double targetGpa = parseGpa(txtWhatIfTargetGpa.getText());
        if (targetGpa < 0) {
            lblMinGrade.setText("Enter a target GPA between 0 and 4.0.");
            return;
        }

        double currentQuality   = qualityPoints(courses);
        double projectedCredits = totalCredits(courses) + futureCredits;
        double requiredPoints   = (targetGpa * projectedCredits - currentQuality) / futureCredits;

        String label = txtWhatIfName.getText().trim().isEmpty()
            ? "that course"
            : txtWhatIfName.getText().trim();

        if (requiredPoints <= 0) {
            lblMinGrade.setText("Even an F in " + label
                + " keeps your GPA at or above " + format(targetGpa) + ".");
            return;
        }

        String grade = minGradeForPoints(requiredPoints);
        if (grade == null) {
            double maxProjected = (currentQuality + futureCredits * 4.0) / projectedCredits;
            lblMinGrade.setText("A " + format(targetGpa) + " GPA isn't reachable — even an A in "
                + label + " only gets you to " + format(maxProjected) + ".");
            return;
        }
        lblMinGrade.setText("You need at least a " + grade + " in " + label
            + " to reach a " + format(targetGpa) + " GPA.");
    }

    /** Lowest letter grade whose GPA points clear {@code requiredPoints}, or null if even an A falls short. */
    private static String minGradeForPoints(double requiredPoints) {
        List<String> ascending = new ArrayList<>(GRADES);
        java.util.Collections.reverse(ascending); // F (0.0) → A (4.0)
        for (String grade : ascending) {
            if (gpaPoints(grade) >= requiredPoints - 1e-9) return grade;
        }
        return null;
    }

    private static double parseGpa(String text) {
        try {
            double value = Double.parseDouble(text.trim());
            return (value < 0 || value > 4.0) ? -1 : value;
        } catch (Exception e) {
            return -1;
        }
    }

    private void updateWeightedGrade() {
        double usedWeight = 0;
        double contribution = 0;
        for (GradeItem item : assignments) {
            usedWeight += item.weightProperty().get();
            contribution += item.weightedContribution();
        }

        double currentGrade = usedWeight == 0 ? 0 : contribution / usedWeight * 100;
        lblWeightedGrade.setText("Current weighted grade: " + format(currentGrade) + "%");
        lblWeightUsed.setText("Weight entered: " + trim(usedWeight) + "%");
        updateNeededGrade(contribution, usedWeight);
        assignmentTable.refresh();
    }

    private void updateNeededGrade(double contribution, double usedWeight) {
        double target = parsePercent(txtTargetGrade.getText());
        if (target < 0) {
            lblNeededGrade.setText("Enter a target to see what you need on remaining weight.");
            return;
        }

        double remaining = 100 - usedWeight;
        if (remaining <= 0) {
            lblNeededGrade.setText(contribution >= target
                ? "Target already met based on entered weights."
                : "No remaining weight is left to reach that target.");
            return;
        }

        double needed = (target - contribution) / remaining * 100;
        if (needed <= 0) {
            lblNeededGrade.setText("You can average 0% on the remaining " + trim(remaining) + "% and still hit " + trim(target) + "%.");
        } else if (needed > 100) {
            lblNeededGrade.setText("You would need " + format(needed) + "% on the remaining " + trim(remaining) + "%, which is above 100%.");
        } else {
            lblNeededGrade.setText("You need " + format(needed) + "% on the remaining " + trim(remaining) + "% to hit " + trim(target) + "%.");
        }
    }

    private void saveCourses() {
        try {
            Files.createDirectories(SAVE_FILE.getParent());
            List<CourseRecord> records = courses.stream()
                .map(item -> new CourseRecord(item.nameProperty().get(), item.creditsProperty().get(), item.gradeProperty().get()))
                .toList();
            Files.writeString(SAVE_FILE, GSON.toJson(records));
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private void loadCourses() {
        if (!Files.exists(SAVE_FILE)) return;
        try {
            String json = Files.readString(SAVE_FILE);
            Type type = new TypeToken<List<CourseRecord>>() {}.getType();
            List<CourseRecord> records = GSON.fromJson(json, type);
            if (records == null) return;
            for (CourseRecord record : records) {
                if (record.name != null && record.credits > 0 && record.grade != null) {
                    courses.add(new CourseItem(record.name, record.credits, record.grade));
                }
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private static double totalCredits(List<CourseItem> items) {
        return items.stream().mapToDouble(item -> item.creditsProperty().get()).sum();
    }

    private static double qualityPoints(List<CourseItem> items) {
        return items.stream()
            .mapToDouble(item -> item.creditsProperty().get() * gpaPoints(item.gradeProperty().get()))
            .sum();
    }

    private static double gpaFor(List<CourseItem> items) {
        double credits = totalCredits(items);
        return credits == 0 ? 0 : qualityPoints(items) / credits;
    }

    private static double gpaPoints(String grade) {
        return switch (grade) {
            case "A" -> 4.0;
            case "A-" -> 3.7;
            case "B+" -> 3.3;
            case "B" -> 3.0;
            case "B-" -> 2.7;
            case "C+" -> 2.3;
            case "C" -> 2.0;
            case "D" -> 1.0;
            default -> 0.0;
        };
    }

    private static double parsePositive(String text) {
        try {
            return Math.max(0, Double.parseDouble(text.trim()));
        } catch (Exception e) {
            return -1;
        }
    }

    private static double parsePercent(String text) {
        try {
            double value = Double.parseDouble(text.trim());
            return value < 0 ? -1 : value;
        } catch (Exception e) {
            return -1;
        }
    }

    private static String format(double value) {
        return String.format(Locale.US, "%.2f", value);
    }

    private static String trim(double value) {
        if (Math.abs(value - Math.rint(value)) < 0.0001) {
            return String.valueOf((int) Math.rint(value));
        }
        return format(value);
    }

    private record CourseRecord(String name, double credits, String grade) {}

    public static class CourseItem {
        private final StringProperty name = new SimpleStringProperty();
        private final DoubleProperty credits = new SimpleDoubleProperty();
        private final StringProperty grade = new SimpleStringProperty();

        CourseItem(String name, double credits, String grade) {
            this.name.set(name);
            this.credits.set(credits);
            this.grade.set(grade);
        }

        public StringProperty nameProperty() { return name; }
        public DoubleProperty creditsProperty() { return credits; }
        public StringProperty gradeProperty() { return grade; }
    }

    public static class GradeItem {
        private final StringProperty name = new SimpleStringProperty();
        private final DoubleProperty score = new SimpleDoubleProperty();
        private final DoubleProperty weight = new SimpleDoubleProperty();

        GradeItem(String name, double score, double weight) {
            this.name.set(name);
            this.score.set(score);
            this.weight.set(weight);
        }

        double weightedContribution() {
            return score.get() * weight.get() / 100;
        }

        public StringProperty nameProperty() { return name; }
        public DoubleProperty scoreProperty() { return score; }
        public DoubleProperty weightProperty() { return weight; }
    }
}
