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
import javafx.scene.input.ClipboardContent;
import javafx.scene.input.DataFormat;
import javafx.scene.input.Dragboard;
import javafx.scene.input.TransferMode;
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
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.ResourceBundle;
import java.util.Set;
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
    private static final String COL_DEFAULT_STYLE = "-fx-padding: 6 4 6 0;";
    private static final String COL_DROP_STYLE    =
        "-fx-padding: 6 4 6 0; -fx-background-color: #fff5f5;"
      + "-fx-border-color: #800000; -fx-border-width: 1.5; -fx-border-style: dashed;"
      + "-fx-border-radius: 4;";
    private static final DataFormat COURSE_ID_FORMAT =
        new DataFormat("application/x-lablife-planned-course-id");
    private static final Gson   GSON          = new GsonBuilder().setPrettyPrinting().create();
    public  static final Path   SAVE_FILE     =
        Paths.get(System.getProperty("user.home"), ".lablife", "four-year-plan.json");

    private static final String[] YEAR_NAMES = { "Freshman", "Sophomore", "Junior", "Senior" };
    private static final String[] TERMS      = { "Full Year", "Fall", "Winter", "Spring" };
    private static final String[] STATUSES   = { "Considering", "Planned", "In Progress", "Completed" };

    private static final List<String> HISTORY_TIER1 = List.of("early world history");
    private static final List<String> HISTORY_TIER2 = List.of(
        "modern global history",
        "modern world religions",
        "at modern european history",
        "at modern global history",
        "at worlds of asia"
    );
    private static final List<String> HISTORY_TIER3 = List.of(
        "united states history",
        "at united states history",
        "at african american history",
        "at latinx histories",
        "at native american histories"
    );
    private static final List<String> HISTORY_ELECTIVES_11_12 = List.of(
        "economics: theory and application",
        "at war and violence in world history",
        "at comparative politics and global international relations"
    );
    private static final List<String> ENGLISH_3_OPTIONS = List.of(
        "a good life",
        "everybody's the hero",
        "love and war",
        "contemporary latina literature",
        "much madness: haunting stories and irrationality in the modern world"
    );
    /**
     * Math placement entry points — freshmen are placed by the department at one
     * of these levels (not everyone starts in Algebra I).
     */
    private static final List<String> MATH_YEAR_1_PLACEMENTS = List.of(
        "algebra i",
        "geometry",
        "advanced algebra",
        "accelerated advanced algebra/trigonometry",
        "discrete mathematics and statistics"
    );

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
        cbCatalogYear.valueProperty().addListener((obs, oldV, newV) -> renderCatalog());

        try {
            courseDatabase = CourseDataLoader.loadCourses();
        } catch (IOException e) {
            courseDatabase = new HashMap<>();
        }

        tfCatalogSearch.textProperty().addListener((obs, oldV, newV) -> renderCatalog());

        setupDropTarget(col1, 1);
        setupDropTarget(col2, 2);
        setupDropTarget(col3, 3);
        setupDropTarget(col4, 4);

        loadFromDisk();
        renderAll();
        renderCatalog();
    }

    private void setupDropTarget(VBox col, int year) {
        col.setStyle(COL_DEFAULT_STYLE);
        col.setOnDragOver(e -> {
            if (e.getGestureSource() != col && e.getDragboard().hasContent(COURSE_ID_FORMAT)) {
                e.acceptTransferModes(TransferMode.MOVE);
            }
            e.consume();
        });
        col.setOnDragEntered(e -> {
            if (e.getDragboard().hasContent(COURSE_ID_FORMAT)) {
                col.setStyle(COL_DROP_STYLE);
            }
            e.consume();
        });
        col.setOnDragExited(e -> {
            col.setStyle(COL_DEFAULT_STYLE);
            e.consume();
        });
        col.setOnDragDropped(e -> {
            Dragboard db = e.getDragboard();
            boolean success = false;
            if (db.hasContent(COURSE_ID_FORMAT)) {
                String id = (String) db.getContent(COURSE_ID_FORMAT);
                PlannedCourse moved = courses.stream()
                    .filter(c -> c.id != null && c.id.equals(id))
                    .findFirst().orElse(null);
                if (moved != null) {
                    if (moved.year != year) {
                        moved.year = year;
                        saveToDisk();
                        renderAll();
                    }
                    success = true;
                }
            }
            col.setStyle(COL_DEFAULT_STYLE);
            e.setDropCompleted(success);
            e.consume();
        });
    }

    // ── Rendering ─────────────────────────────────────────────────────────────

    private void renderAll() {
        renderYear(col1, 1, lblYear1Credits);
        renderYear(col2, 2, lblYear2Credits);
        renderYear(col3, 3, lblYear3Credits);
        renderYear(col4, 4, lblYear4Credits);
        renderRequirements();
        if (catalogResults != null) renderCatalog();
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

        card.setOnDragDetected(e -> {
            if (c.id == null) return;
            Dragboard db = card.startDragAndDrop(TransferMode.MOVE);
            ClipboardContent content = new ClipboardContent();
            content.put(COURSE_ID_FORMAT, c.id);
            db.setContent(content);
            db.setDragView(card.snapshot(null, null));
            e.consume();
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
        String yearName = cbCatalogYear.getValue();
        int targetYear = yearName == null ? 1 : yearIndexFor(yearName);

        Set<String> alreadyPlannedCodes = courses.stream()
            .map(c -> c.catalogCode)
            .filter(s -> s != null && !s.isBlank())
            .collect(Collectors.toSet());

        List<Course> matchedByQuery = courseDatabase.values().stream()
            .filter(c -> !alreadyPlannedCodes.contains(c.code))
            .filter(c -> q.isEmpty()
                      || c.name.toLowerCase().contains(q)
                      || c.code.toLowerCase().contains(q)
                      || (c.department != null && c.department.toLowerCase().contains(q)))
            .toList();

        List<Course> available = matchedByQuery.stream()
            .filter(c -> isCourseAvailableInYear(c, targetYear))
            .sorted(Comparator.comparing((Course c) -> c.department == null ? "" : c.department)
                              .thenComparing(c -> c.name))
            .limit(200)
            .toList();

        int hiddenCount = matchedByQuery.size() - available.size();

        if (available.isEmpty()) {
            Label none = new Label(hiddenCount > 0
                ? "No courses unlocked for " + yearName + " yet.\nPlan prerequisites in earlier years first."
                : "No matching courses.");
            none.setStyle("-fx-text-fill: #888888; -fx-font-style: italic; -fx-font-size: 11; -fx-wrap-text: true;");
            none.setWrapText(true);
            catalogResults.getChildren().add(none);
            return;
        }

        if (hiddenCount > 0) {
            Label hint = new Label(hiddenCount + " course"
                + (hiddenCount == 1 ? "" : "s")
                + " hidden — prerequisites not met for " + yearName + ".");
            hint.setStyle("-fx-font-size: 9; -fx-text-fill: #888888; -fx-font-style: italic; "
                        + "-fx-padding: 0 0 4 2; -fx-wrap-text: true;");
            hint.setWrapText(true);
            catalogResults.getChildren().add(hint);
        }

        Map<String, List<Course>> byDept = available.stream()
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

    /**
     * Returns true if the given catalog course can be taken in the target year
     * given the user's current plan. Department-specific rules first; everything
     * else falls back to generic prerequisite-name matching.
     */
    private boolean isCourseAvailableInYear(Course course, int targetYear) {
        if (course == null) return false;
        String dept = course.department == null ? "" : course.department;
        String name = course.name == null ? "" : course.name;
        String nameLow = name.toLowerCase();
        String code = course.code == null ? "" : course.code;
        Set<String> earlier = collectEarlierPlannedNames(targetYear);

        if ("English".equalsIgnoreCase(dept))          return englishAvailable(name, nameLow, code, targetYear);
        if ("History".equalsIgnoreCase(dept))          return historyAvailable(nameLow, targetYear, earlier);
        if ("Mathematics".equalsIgnoreCase(dept))      return mathAvailable(course, nameLow, targetYear, earlier);
        if ("Science".equalsIgnoreCase(dept))          return scienceAvailable(course, nameLow, targetYear, earlier);
        if ("Computer Science".equalsIgnoreCase(dept)) return csAvailable(course, nameLow, targetYear, earlier);
        return genericPrereqMet(course, targetYear, earlier);
    }

    private Set<String> collectEarlierPlannedNames(int targetYear) {
        return courses.stream()
            .filter(c -> c.year < targetYear && c.courseName != null)
            .map(c -> c.courseName.toLowerCase().trim())
            .collect(Collectors.toSet());
    }

    /**
     * English: Freshman year is English 1 only. Sophomore year is English 2
     * plus English Seminar (half-year supplement). Juniors pick from the
     * 13xxx "English 3" electives. Seniors pick from 14xxx half-year senior
     * English electives.
     */
    private boolean englishAvailable(String name, String nameLow, String code, int year) {
        if (year == 1) return name.equals("English 1");
        if (year == 2) return name.equals("English 2") || nameLow.startsWith("english seminar");
        if (year == 3) return code.startsWith("13");
        if (year == 4) return code.startsWith("14");
        return false;
    }

    /**
     * History tier gating: must complete each tier before moving to the next.
     * Tier 1 (Early World History) only freshman year; Tier 2 sophomore+ once
     * T1 is planned earlier; Tier 3 junior+ once both T1 and T2 are planned
     * earlier. Grade 11/12 electives open up junior year.
     */
    private boolean historyAvailable(String nameLow, int year, Set<String> earlier) {
        boolean hasT1 = HISTORY_TIER1.stream().anyMatch(earlier::contains);
        boolean hasT2 = HISTORY_TIER2.stream().anyMatch(earlier::contains);

        if (HISTORY_TIER1.contains(nameLow)) return year == 1;
        if (HISTORY_TIER2.contains(nameLow)) return year >= 2 && hasT1;
        if (HISTORY_TIER3.contains(nameLow)) return year >= 3 && hasT1 && hasT2;
        if (HISTORY_ELECTIVES_11_12.contains(nameLow)) {
            if (nameLow.contains("comparative politics")) return year >= 3 && hasT1 && hasT2;
            return year >= 3;
        }
        return false;
    }

    /**
     * Math: Students are placed by the department at one of several entry
     * points (Algebra I, Geometry, Advanced Algebra, AAAT, or Discrete).
     * Until the student has planned a math course, all 5 placement entries
     * are available regardless of year — a sophomore who skipped freshman
     * math still gets the full placement choice. Once a math course is in
     * the plan, subsequent years follow the prerequisite chain.
     */
    private boolean mathAvailable(Course course, String nameLow, int year, Set<String> earlier) {
        boolean alreadyOnMathChain = courses.stream()
            .filter(c -> c.year < year)
            .anyMatch(c -> "Math".equals(c.subject));
        if (!alreadyOnMathChain) return MATH_YEAR_1_PLACEMENTS.contains(nameLow);
        return genericPrereqMet(course, year, earlier);
    }

    /**
     * Science: The first science course must be Biology, so freshman year is
     * Biology only. After Biology is planned, sophomore year opens Foundations
     * of Chemistry, Chemistry, and Accelerated Chemistry. Further sciences
     * unlock via the standard prereq chain.
     */
    private boolean scienceAvailable(Course course, String nameLow, int year, Set<String> earlier) {
        if (year == 1) return nameLow.equals("biology");
        return genericPrereqMet(course, year, earlier);
    }

    /**
     * Computer Science: Intro to Computer Science is required freshman year,
     * so it's the only freshman CS option. Sophomore+ years open up to any CS
     * course (subject to prereq chains).
     */
    private boolean csAvailable(Course course, String nameLow, int year, Set<String> earlier) {
        if (year == 1) return nameLow.equals("introduction to computer science");
        return genericPrereqMet(course, year, earlier);
    }

    private boolean genericPrereqMet(Course course, int year, Set<String> earlier) {
        String prereq = course.rawPrereq;
        if (prereq == null || prereq.isBlank() || prereq.equalsIgnoreCase("None")) return true;
        String pl = prereq.toLowerCase();

        if (pl.contains("two years of science")) {
            long ys = courses.stream()
                .filter(c -> c.year < year && "Science".equals(c.subject))
                .count();
            if (ys < 2) return false;
        }
        if (pl.contains("placement") || pl.contains("departmental")
                || pl.contains("interview") || pl.contains("language requirement")) {
            return true;
        }
        if (pl.matches(".*grade\\s*1[12].*")) return year >= 3;
        if (pl.contains("english 3")) {
            return ENGLISH_3_OPTIONS.stream().anyMatch(earlier::contains);
        }

        Set<String> referenced = collectReferencedCourseNames(course, pl);
        if (referenced.isEmpty()) return true;

        // A planned course satisfies a prereq if its name equals or contains the
        // referenced name (e.g. "Accelerated Chemistry" satisfies a "Chemistry"
        // prereq). The reverse is NOT true — a less-advanced course doesn't
        // satisfy a more-advanced prereq.
        return referenced.stream().anyMatch(ref ->
            earlier.stream().anyMatch(en -> en.equals(ref) || en.contains(ref))
        );
    }

    private Set<String> collectReferencedCourseNames(Course course, String pl) {
        Set<String> referenced = new HashSet<>();
        for (Course other : courseDatabase.values()) {
            if (other == course || other.name == null) continue;
            String low = other.name.toLowerCase();
            if (low.length() < 4) continue;
            if (pl.contains(low)) referenced.add(low);
        }
        if (pl.contains("aaat")) referenced.add("accelerated advanced algebra/trigonometry");
        if (pl.contains("tsdmt")) referenced.add("trigonometry, statistics, and discrete math topics");
        if (pl.contains("discrete math")) referenced.add("discrete mathematics and statistics");
        if (pl.contains("intro to computer science")
                || pl.contains("intro to cs")
                || pl.contains("intro cs")) {
            referenced.add("introduction to computer science");
        }
        if (pl.contains("ap cs") || pl.contains("ap computer science")) {
            referenced.add("ap computer science");
        }
        if (pl.contains("advanced programming")) {
            referenced.add("advanced programming: python");
        }
        return referenced;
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
        renderCatalog();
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
