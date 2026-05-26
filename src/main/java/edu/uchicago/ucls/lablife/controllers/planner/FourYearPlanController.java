package edu.uchicago.ucls.lablife.controllers.planner;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import edu.uchicago.ucls.lablife.model.Course;
import edu.uchicago.ucls.lablife.model.CourseDataLoader;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.TabPane;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.io.IOException;
import java.lang.reflect.Type;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.ResourceBundle;
import java.util.UUID;
import java.util.stream.Collectors;

public class FourYearPlanController implements Initializable {

    public static class PlannedCourse {
        public String id;
        public int    year;        // 1=Freshman, 2=Sophomore, 3=Junior, 4=Senior
        public String term;        // "Fall", "Winter", "Spring", or "Full Year"
        public String subject;     // English, Math, Science, etc.
        public String courseName;
        public double credits;
        public String status;      // "Considering", "Planned", "In Progress", "Completed"
        public String notes;
        public String catalogCode; // optional: links to a Course in the catalog
    }

    @FXML private VBox       col1, col2, col3, col4;
    @FXML private Label      lblYear1Credits, lblYear2Credits, lblYear3Credits, lblYear4Credits;
    @FXML private Label      lblTotalCredits;
    @FXML private Label      lblFormHeading;
    @FXML private TabPane    addTabs;
    @FXML private ComboBox<String> cbYear;
    @FXML private ComboBox<String> cbTerm;
    @FXML private ComboBox<String> cbSubject;
    @FXML private TextField        tfCourseName;
    @FXML private TextField        tfCredits;
    @FXML private ComboBox<String> cbStatus;
    @FXML private TextArea         taNotes;
    @FXML private VBox             requirementsBox;
    @FXML private TextField        tfCatalogSearch;
    @FXML private ComboBox<String> cbCatalogYear;
    @FXML private VBox             catalogResults;

    private final List<PlannedCourse> courses = new ArrayList<>();
    private PlannedCourse selected;
    private Runnable onBack;
    private Map<String, Course> courseDatabase = new HashMap<>();

    private static final String DEFAULT_COLOR = "#800000";
    private static final Gson   GSON          = new GsonBuilder().setPrettyPrinting().create();
    public  static final Path   SAVE_FILE     =
        Paths.get(System.getProperty("user.home"), ".lablife", "four-year-plan.json");

    private static final String[] YEAR_NAMES = { "Freshman", "Sophomore", "Junior", "Senior" };
    private static final String[] TERMS      = { "Full Year", "Fall", "Winter", "Spring" };
    private static final String[] STATUSES   = { "Considering", "Planned", "In Progress", "Completed" };

    /** Lab Schools graduation requirements (credits per subject area). */
    private static final Map<String, Double> REQUIREMENTS = buildRequirements();

    private static Map<String, Double> buildRequirements() {
        Map<String, Double> m = new LinkedHashMap<>();
        m.put("English",          4.0);
        m.put("History",          3.0);
        m.put("Math",             3.0);
        m.put("Science",          3.0);
        m.put("Language",         2.0);
        m.put("Computer Science", 0.5);
        m.put("Art",              1.0);
        m.put("Music",            1.0);
        m.put("Phys Ed",          3.0);
        m.put("Journalism",       0.0);
        m.put("Elective",         1.0);
        return m;
    }

    public void setOnBack(Runnable cb) { this.onBack = cb; }

    @FXML
    private void onBack() {
        if (onBack != null) onBack.run();
    }

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        cbYear.getItems().addAll(YEAR_NAMES);
        cbTerm.getItems().addAll(TERMS);
        cbSubject.getItems().addAll(REQUIREMENTS.keySet());
        cbStatus.getItems().addAll(STATUSES);
        cbStatus.setValue("Considering");
        cbTerm.setValue("Full Year");

        cbCatalogYear.getItems().addAll(YEAR_NAMES);
        cbCatalogYear.setValue(YEAR_NAMES[0]);

        try {
            courseDatabase = CourseDataLoader.loadCourses();
        } catch (IOException e) {
            courseDatabase = new HashMap<>();
        }

        tfCatalogSearch.textProperty().addListener((obs, oldV, newV) -> renderCatalog());

        loadFromDisk();
        renderAll();
        renderCatalog();
    }

    // ── Rendering ─────────────────────────────────────────────────────────────

    private void renderAll() {
        renderYear(col1, 1, lblYear1Credits);
        renderYear(col2, 2, lblYear2Credits);
        renderYear(col3, 3, lblYear3Credits);
        renderYear(col4, 4, lblYear4Credits);
        renderRequirements();
        lblTotalCredits.setText(String.format(
            "%.1f credits planned  ·  %s",
            totalCredits(), graduationProgressSummary()));
    }

    private String graduationProgressSummary() {
        double required = totalRequiredCredits();
        if (required <= 0) return "no requirements configured";

        double earned = 0;
        for (Map.Entry<String, Double> req : REQUIREMENTS.entrySet()) {
            if (req.getValue() <= 0) continue;
            earned += Math.min(creditsForSubject(req.getKey()), req.getValue());
        }
        int percent = (int) Math.round(100.0 * earned / required);
        return String.format("graduation: %d%% (%.1f/%.1f req. credits)",
                             percent, earned, required);
    }

    private double totalRequiredCredits() {
        return REQUIREMENTS.values().stream()
            .mapToDouble(Double::doubleValue)
            .sum();
    }

    private void renderYear(VBox col, int year, Label creditsLabel) {
        col.getChildren().clear();

        List<PlannedCourse> yearCourses = courses.stream()
            .filter(c -> c.year == year)
            .sorted(Comparator.comparing((PlannedCourse c) -> termOrder(c.term))
                              .thenComparing(c -> c.subject == null ? "" : c.subject))
            .toList();

        double credits = 0;
        if (yearCourses.isEmpty()) {
            Label empty = new Label("No courses planned yet.\nUse the form to add one →");
            empty.setStyle("-fx-text-fill: #aaaaaa; -fx-font-style: italic; -fx-font-size: 11; -fx-wrap-text: true;");
            empty.setMaxWidth(Double.MAX_VALUE);
            col.getChildren().add(empty);
        } else {
            String currentTerm = null;
            for (PlannedCourse c : yearCourses) {
                String termLabel = c.term == null ? "Full Year" : c.term;
                if (!termLabel.equals(currentTerm)) {
                    Label divider = new Label(termLabel.toUpperCase());
                    divider.setStyle("-fx-font-size: 9; -fx-font-weight: bold; -fx-text-fill: #888888; "
                                   + "-fx-padding: 6 0 2 2;");
                    col.getChildren().add(divider);
                    currentTerm = termLabel;
                }
                col.getChildren().add(buildCourseCard(c));
                credits += c.credits;
            }
        }
        creditsLabel.setText(String.format("%.1f credits", credits));
    }

    private VBox buildCourseCard(PlannedCourse c) {
        String accent  = subjectColor(c.subject);
        boolean isSel  = (selected != null && selected.id != null && selected.id.equals(c.id));
        String borderL = isSel ? "3 3 3 6" : "1 1 1 4";
        String borderC = isSel ? accent + " " + accent + " " + accent + " " + accent
                               : "#e5e5e5 #e5e5e5 #e5e5e5 " + accent;

        VBox card = new VBox(3);
        card.setPadding(new Insets(8, 10, 8, 10));
        card.setStyle(
            "-fx-background-color: white;"
          + "-fx-border-color: " + borderC + ";"
          + "-fx-border-width: " + borderL + ";"
          + "-fx-background-radius: 4; -fx-border-radius: 4; -fx-cursor: hand;"
        );

        Label name = new Label(c.courseName != null && !c.courseName.isBlank() ? c.courseName : "Untitled course");
        name.setStyle("-fx-font-size: 12; -fx-font-weight: bold; -fx-text-fill: #222222; -fx-wrap-text: true;");
        name.setMaxWidth(Double.MAX_VALUE);

        Label meta = new Label(
            (c.subject == null ? "—" : c.subject)
          + "  ·  " + String.format("%.1f cr", c.credits)
        );
        meta.setStyle("-fx-font-size: 10; -fx-text-fill: #666666;");

        Label status = new Label(c.status != null ? c.status : "Considering");
        status.setStyle("-fx-font-size: 9; -fx-text-fill: " + statusColor(c.status) + "; -fx-font-weight: bold;");

        card.getChildren().addAll(name, meta, status);

        card.setOnMouseClicked(e -> {
            selected = c;
            populateForm(c);
            if (addTabs != null) addTabs.getSelectionModel().select(1);
            renderAll();
        });
        return card;
    }

    private void renderRequirements() {
        requirementsBox.getChildren().clear();
        for (Map.Entry<String, Double> req : REQUIREMENTS.entrySet()) {
            String subject  = req.getKey();
            double required = req.getValue();
            double earned   = creditsForSubject(subject);

            VBox row = new VBox(3);
            row.setPadding(new Insets(4, 0, 4, 0));

            HBox headerRow = new HBox(8);
            headerRow.setAlignment(Pos.CENTER_LEFT);

            Label subjLbl = new Label(subject);
            subjLbl.setStyle("-fx-font-size: 11; -fx-font-weight: bold; -fx-text-fill: #333333;");
            HBox.setHgrow(subjLbl, Priority.ALWAYS);
            subjLbl.setMaxWidth(Double.MAX_VALUE);

            String summary = required == 0
                ? String.format("%.1f planned", earned)
                : String.format("%.1f / %.1f", earned, required);
            Label valLbl = new Label(summary);
            String valColor = required == 0
                ? "#666666"
                : (earned >= required ? "#3a8a4a" : "#a04040");
            valLbl.setStyle("-fx-font-size: 11; -fx-text-fill: " + valColor + "; -fx-font-weight: bold;");

            headerRow.getChildren().addAll(subjLbl, valLbl);

            ProgressBar bar = new ProgressBar();
            bar.setMaxWidth(Double.MAX_VALUE);
            bar.setPrefHeight(6);
            if (required == 0) {
                bar.setProgress(earned > 0 ? 1.0 : 0.0);
                bar.setStyle("-fx-accent: #b8b8b8;");
            } else {
                bar.setProgress(Math.min(1.0, earned / required));
                bar.setStyle("-fx-accent: " + (earned >= required ? "#3a8a4a" : DEFAULT_COLOR) + ";");
            }
            row.getChildren().addAll(headerRow, bar);
            requirementsBox.getChildren().add(row);
        }
    }

    // ── Catalog browsing ──────────────────────────────────────────────────────

    private void renderCatalog() {
        catalogResults.getChildren().clear();
        if (courseDatabase.isEmpty()) {
            Label none = new Label("No catalog data available.");
            none.setStyle("-fx-text-fill: #888888; -fx-font-style: italic; -fx-font-size: 11;");
            catalogResults.getChildren().add(none);
            return;
        }

        String q = tfCatalogSearch.getText() == null ? "" : tfCatalogSearch.getText().toLowerCase().trim();

        List<Course> filtered = courseDatabase.values().stream()
            .filter(c -> q.isEmpty()
                      || c.name.toLowerCase().contains(q)
                      || c.code.toLowerCase().contains(q)
                      || (c.department != null && c.department.toLowerCase().contains(q)))
            .sorted(Comparator.comparing((Course c) -> c.department == null ? "" : c.department)
                              .thenComparing(c -> c.name))
            .limit(200)
            .toList();

        if (filtered.isEmpty()) {
            Label none = new Label("No matching courses.");
            none.setStyle("-fx-text-fill: #888888; -fx-font-style: italic; -fx-font-size: 11;");
            catalogResults.getChildren().add(none);
            return;
        }

        Map<String, List<Course>> byDept = filtered.stream()
            .collect(Collectors.groupingBy(
                c -> c.department == null ? "Other" : c.department,
                LinkedHashMap::new,
                Collectors.toList()));

        for (Map.Entry<String, List<Course>> entry : byDept.entrySet()) {
            Label header = new Label(entry.getKey().toUpperCase());
            header.setStyle("-fx-font-size: 9; -fx-font-weight: bold; -fx-text-fill: #800000; -fx-padding: 6 0 2 2;");
            catalogResults.getChildren().add(header);
            for (Course c : entry.getValue()) {
                catalogResults.getChildren().add(buildCatalogRow(c));
            }
        }
    }

    private VBox buildCatalogRow(Course c) {
        VBox row = new VBox(2);
        row.setPadding(new Insets(6, 8, 6, 8));
        row.setStyle(
            "-fx-background-color: #fafafa; -fx-border-color: #e5e5e5;"
          + "-fx-border-width: 1; -fx-border-radius: 4; -fx-background-radius: 4;"
          + "-fx-cursor: hand;"
        );

        Label name = new Label(c.code + " — " + c.name);
        name.setStyle("-fx-font-size: 11; -fx-font-weight: bold; -fx-text-fill: #222222;");
        name.setWrapText(true);
        name.setMaxWidth(Double.MAX_VALUE);

        String semStr = (c.offeringSemesters == null || c.offeringSemesters.isEmpty())
                       ? "" : c.offeringSemesters.get(0);
        Label meta = new Label(String.format("%.1f cr  ·  %s",
                                              c.credits,
                                              semStr));
        meta.setStyle("-fx-font-size: 9; -fx-text-fill: #666666;");

        row.getChildren().addAll(name, meta);

        row.setOnMouseClicked(e -> addCatalogCourseToPlan(c));
        row.setOnMouseEntered(e -> row.setStyle(
            "-fx-background-color: #fff5f5; -fx-border-color: #800000;"
          + "-fx-border-width: 1; -fx-border-radius: 4; -fx-background-radius: 4;"
          + "-fx-cursor: hand;"));
        row.setOnMouseExited(e -> row.setStyle(
            "-fx-background-color: #fafafa; -fx-border-color: #e5e5e5;"
          + "-fx-border-width: 1; -fx-border-radius: 4; -fx-background-radius: 4;"
          + "-fx-cursor: hand;"));
        return row;
    }

    private void addCatalogCourseToPlan(Course c) {
        String yearName = cbCatalogYear.getValue();
        if (yearName == null) {
            showAlert("Pick a year first.");
            return;
        }
        PlannedCourse p = new PlannedCourse();
        p.id          = UUID.randomUUID().toString();
        p.year        = yearIndexFor(yearName);
        p.term        = (c.offeringSemesters != null && !c.offeringSemesters.isEmpty())
                          ? normalizeTerm(c.offeringSemesters.get(0)) : "Full Year";
        p.subject     = mapDeptToSubject(c.department);
        p.courseName  = c.name;
        p.credits     = c.credits;
        p.status      = "Planned";
        p.notes       = "";
        p.catalogCode = c.code;
        courses.add(p);
        selected = null;
        saveToDisk();
        clearForm();
        renderAll();
    }

    private static String normalizeTerm(String semester) {
        if (semester == null) return "Full Year";
        String s = semester.toLowerCase();
        if (s.contains("yearlong") || s.contains("full")) return "Full Year";
        if (s.contains("fall"))   return "Fall";
        if (s.contains("winter")) return "Winter";
        if (s.contains("spring")) return "Spring";
        return "Full Year";
    }

    private static String mapDeptToSubject(String dept) {
        if (dept == null) return "Elective";
        String d = dept.toLowerCase();
        if (d.contains("english")) return "English";
        if (d.contains("history") || d.contains("social")) return "History";
        if (d.contains("math")) return "Math";
        if (d.contains("science")) return "Science";
        if (d.contains("language") || d.contains("world")) return "Language";
        if (d.contains("computer")) return "Computer Science";
        if (d.contains("art")) return "Art";
        if (d.contains("music")) return "Music";
        if (d.contains("phys") || d.contains("pe")) return "Phys Ed";
        if (d.contains("journal")) return "Journalism";
        return "Elective";
    }

    // ── Form handlers ─────────────────────────────────────────────────────────

    @FXML
    private void onSave() {
        PlannedCourse built = buildFromForm();
        if (built == null) return;

        if (selected != null) {
            selected.year       = built.year;
            selected.term       = built.term;
            selected.subject    = built.subject;
            selected.courseName = built.courseName;
            selected.credits    = built.credits;
            selected.status     = built.status;
            selected.notes      = built.notes;
        } else {
            built.id = UUID.randomUUID().toString();
            courses.add(built);
        }
        selected = null;
        saveToDisk();
        clearForm();
        renderAll();
    }

    @FXML
    private void onDelete() {
        if (selected == null) return;
        courses.remove(selected);
        selected = null;
        saveToDisk();
        clearForm();
        renderAll();
    }

    @FXML
    private void onClear() {
        selected = null;
        clearForm();
        renderAll();
    }

    @FXML
    private void onClearPlan() {
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
            "Remove every course from your plan? This can't be undone.",
            ButtonType.OK, ButtonType.CANCEL);
        confirm.setHeaderText("Clear entire plan?");
        confirm.setTitle("LabLife");
        confirm.showAndWait().ifPresent(b -> {
            if (b == ButtonType.OK) {
                courses.clear();
                selected = null;
                saveToDisk();
                clearForm();
                renderAll();
            }
        });
    }

    @FXML
    private void onExport() {
        StringBuilder sb = new StringBuilder();
        sb.append("=== FOUR YEAR PLAN ===\n\n");
        for (int y = 1; y <= 4; y++) {
            final int year = y;
            List<PlannedCourse> yearCourses = courses.stream()
                .filter(c -> c.year == year)
                .sorted(Comparator.comparing((PlannedCourse c) -> termOrder(c.term))
                                  .thenComparing(c -> c.subject == null ? "" : c.subject))
                .toList();
            double yc = yearCourses.stream().mapToDouble(c -> c.credits).sum();
            sb.append(String.format("%s (Year %d) — %.1f credits%n", yearNameFor(year), year, yc));
            sb.append("---\n");
            if (yearCourses.isEmpty()) {
                sb.append("  (none)\n");
            } else {
                for (PlannedCourse c : yearCourses) {
                    sb.append(String.format("  • %s [%s, %s, %.1f cr, %s]%n",
                        c.courseName == null ? "Untitled" : c.courseName,
                        c.subject == null ? "—" : c.subject,
                        c.term == null ? "Full Year" : c.term,
                        c.credits,
                        c.status == null ? "Considering" : c.status));
                }
            }
            sb.append("\n");
        }
        sb.append(String.format("TOTAL: %.1f credits%n", totalCredits()));
        sb.append(graduationProgressSummary()).append("\n");

        Dialog<Void> dlg = new Dialog<>();
        dlg.setTitle("Export Plan");
        dlg.setHeaderText("Your Four Year Plan");
        TextArea ta = new TextArea(sb.toString());
        ta.setEditable(false);
        ta.setWrapText(true);
        ta.setStyle("-fx-font-family: 'Courier New'; -fx-font-size: 11;");
        ta.setPrefSize(560, 480);
        dlg.getDialogPane().setContent(ta);
        dlg.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
        dlg.showAndWait();
    }

    private PlannedCourse buildFromForm() {
        String courseName = tfCourseName.getText() == null ? "" : tfCourseName.getText().trim();
        if (courseName.isEmpty()) { showAlert("Please enter a course name."); return null; }

        String yearName = cbYear.getValue();
        if (yearName == null) { showAlert("Please pick a year."); return null; }

        String subject = cbSubject.getValue();
        if (subject == null || subject.isBlank()) { showAlert("Please pick a subject area."); return null; }

        double credits;
        try {
            credits = Double.parseDouble(tfCredits.getText().trim());
        } catch (NumberFormatException e) {
            showAlert("Credits must be a number, e.g. 1 or 0.5.");
            return null;
        }
        if (credits < 0) { showAlert("Credits cannot be negative."); return null; }

        PlannedCourse c = new PlannedCourse();
        c.year       = yearIndexFor(yearName);
        c.term       = cbTerm.getValue() != null ? cbTerm.getValue() : "Full Year";
        c.subject    = subject;
        c.courseName = courseName;
        c.credits    = credits;
        c.status     = cbStatus.getValue() != null ? cbStatus.getValue() : "Considering";
        c.notes      = taNotes.getText() == null ? "" : taNotes.getText().trim();
        return c;
    }

    private void populateForm(PlannedCourse c) {
        cbYear.setValue(yearNameFor(c.year));
        cbTerm.setValue(c.term != null ? c.term : "Full Year");
        cbSubject.setValue(c.subject);
        tfCourseName.setText(c.courseName != null ? c.courseName : "");
        tfCredits.setText(String.valueOf(c.credits));
        cbStatus.setValue(c.status != null ? c.status : "Considering");
        taNotes.setText(c.notes != null ? c.notes : "");
        if (lblFormHeading != null) lblFormHeading.setText("Editing course");
    }

    private void clearForm() {
        cbYear.setValue(null);
        cbTerm.setValue("Full Year");
        cbSubject.setValue(null);
        tfCourseName.clear();
        tfCredits.clear();
        cbStatus.setValue("Considering");
        taNotes.clear();
        if (lblFormHeading != null) lblFormHeading.setText("Add a course");
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private double totalCredits() {
        return courses.stream().mapToDouble(c -> c.credits).sum();
    }

    private double creditsForSubject(String subject) {
        return courses.stream()
            .filter(c -> subject.equals(c.subject))
            .mapToDouble(c -> c.credits)
            .sum();
    }

    private static int yearIndexFor(String name) {
        for (int i = 0; i < YEAR_NAMES.length; i++) {
            if (YEAR_NAMES[i].equals(name)) return i + 1;
        }
        return 1;
    }

    private static String yearNameFor(int idx) {
        if (idx < 1 || idx > YEAR_NAMES.length) return YEAR_NAMES[0];
        return YEAR_NAMES[idx - 1];
    }

    private static int termOrder(String term) {
        if (term == null) return 0;
        return switch (term) {
            case "Full Year" -> 0;
            case "Fall"      -> 1;
            case "Winter"    -> 2;
            case "Spring"    -> 3;
            default          -> 4;
        };
    }

    private static String subjectColor(String subject) {
        if (subject == null) return DEFAULT_COLOR;
        return switch (subject) {
            case "English"          -> "#800000";
            case "History"          -> "#b06030";
            case "Math"             -> "#3a6ea5";
            case "Science"          -> "#2e8b57";
            case "Language"         -> "#7b3f9c";
            case "Computer Science" -> "#2f8f8f";
            case "Art"              -> "#c97ab2";
            case "Music"            -> "#d65a9a";
            case "Phys Ed"          -> "#d68a30";
            case "Journalism"       -> "#5a7a8a";
            case "Elective"         -> "#666666";
            default                 -> DEFAULT_COLOR;
        };
    }

    private static String statusColor(String status) {
        if (status == null) return "#888888";
        return switch (status) {
            case "Completed"   -> "#3a8a4a";
            case "In Progress" -> "#3a6ea5";
            case "Planned"     -> "#800000";
            case "Considering" -> "#a07020";
            default            -> "#888888";
        };
    }

    // ── Persistence ───────────────────────────────────────────────────────────

    private void saveToDisk() {
        try {
            Files.createDirectories(SAVE_FILE.getParent());
            Files.writeString(SAVE_FILE, GSON.toJson(courses));
        } catch (IOException e) { e.printStackTrace(); }
    }

    private void loadFromDisk() {
        if (!Files.exists(SAVE_FILE)) return;
        try {
            String json = Files.readString(SAVE_FILE);
            Type type = new TypeToken<List<PlannedCourse>>(){}.getType();
            List<PlannedCourse> loaded = GSON.fromJson(json, type);
            if (loaded != null) courses.addAll(loaded);
        } catch (IOException e) { e.printStackTrace(); }
    }

    private void showAlert(String msg) {
        Alert a = new Alert(Alert.AlertType.WARNING, msg, ButtonType.OK);
        a.setHeaderText(null);
        a.setTitle("LabLife");
        a.showAndWait();
    }

    @SuppressWarnings("unused")
    private static Region spacer() {
        Region r = new Region();
        HBox.setHgrow(r, Priority.ALWAYS);
        return r;
    }
}
