package edu.uchicago.ucls.lablife.controllers.planner;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import javafx.beans.property.DoubleProperty;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.ComboBoxTableCell;

import java.io.IOException;
import java.lang.reflect.Type;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Locale;
import java.util.ResourceBundle;
import java.util.Set;
import java.util.stream.Collectors;

public class GradeCalculatorController implements Initializable {

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path SAVE_FILE =
        Paths.get(System.getProperty("user.home"), ".lablife", "grade-courses.json");
    private static final List<String> GRADES =
        List.of("A", "A-", "B+", "B", "B-", "C+", "C", "D", "F");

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

    @FXML private TextField txtWhatIfName;
    @FXML private TextField txtWhatIfCredits;
    @FXML private ComboBox<String> cmbWhatIfGrade;
    @FXML private Label lblWhatIf;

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
        lblCredits.setText("Credits: " + trim(credits));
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
