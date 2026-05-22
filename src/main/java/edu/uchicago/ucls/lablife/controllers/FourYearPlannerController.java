package edu.uchicago.ucls.lablife.controllers;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import edu.uchicago.ucls.lablife.model.Course;
import edu.uchicago.ucls.lablife.model.CourseDataLoader;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.geometry.Insets;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.CubicCurve;
import javafx.scene.shape.Polygon;

import java.io.IOException;
import java.lang.reflect.Type;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.ResourceBundle;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;

public class FourYearPlannerController implements Initializable {

    @FXML private Label      lblTitle;
    @FXML private HBox       deptTabs;
    @FXML private ScrollPane flowchartScroll;
    @FXML private Pane       flowchartPane;
    @FXML private Label      lblCurrentDept;
    @FXML private Label      lblProgress;

    private static final Path PROGRESS_FILE =
            Path.of(System.getProperty("user.home"), ".lablife", "course-progress.json");

    private static final Gson GSON = new Gson();

    public enum Status { NOT_STARTED, IN_PROGRESS, DONE }

    private static final String[] DEPARTMENTS = {
        "English", "History", "Mathematics", "Science", "World Languages", "Computer Science"
    };

    // Department accent colors used for cards, arrows, and header badge
    private static final Map<String, String> DEPT_COLOR = new HashMap<>();
    static {
        DEPT_COLOR.put("English",         "#1565C0");
        DEPT_COLOR.put("History",         "#6A1B9A");
        DEPT_COLOR.put("Mathematics",     "#800000");
        DEPT_COLOR.put("Science",         "#2E7D32");
        DEPT_COLOR.put("World Languages", "#C45400");
        DEPT_COLOR.put("Computer Science","#00695C");
    }

    // Layout constants — top-to-bottom flow (rows = prerequisite depth levels)
    private static final double CARD_W  = 185;
    private static final double CARD_H  = 78;
    private static final double H_GAP   = 20;   // horizontal gap between cards in same row
    private static final double V_GAP   = 70;   // vertical gap between rows (arrow space)
    private static final double X_PAD   = 44;
    private static final double Y_PAD   = 40;

    private Map<String, Course> courseDb;
    private Map<String, Course> nameToCourse;
    private final Map<String, Status> statusMap = new HashMap<>();
    private String currentDept = DEPARTMENTS[0];
    private Runnable onBack;

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        try {
            courseDb = CourseDataLoader.loadCourses();
        } catch (IOException e) {
            lblTitle.setText("/ Course Flowchart — failed to load: " + e.getMessage());
            return;
        }
        nameToCourse = new HashMap<>();
        for (Course c : courseDb.values()) {
            nameToCourse.put(normalize(c.name), c);
        }
        loadProgress();
        buildDeptTabs();
        showDepartment(currentDept);
    }

    public void setOnBack(Runnable r) { this.onBack = r; }

    @FXML
    private void onBack() {
        if (onBack != null) onBack.run();
    }

    // ── Department tabs ──────────────────────────────────────────────────────

    private void buildDeptTabs() {
        ToggleGroup grp = new ToggleGroup();
        deptTabs.getChildren().clear();
        for (String dept : DEPARTMENTS) {
            ToggleButton tb = new ToggleButton(dept);
            tb.setToggleGroup(grp);
            tb.setUserData(dept);
            applyTabStyle(tb, false);
            tb.setOnAction(e -> {
                if (!tb.isSelected()) { tb.setSelected(true); return; }
                for (javafx.scene.control.Toggle t : grp.getToggles()) {
                    if (t instanceof ToggleButton) {
                        applyTabStyle((ToggleButton) t, t == tb);
                    }
                }
                currentDept = dept;
                showDepartment(dept);
            });
            deptTabs.getChildren().add(tb);
        }
        ToggleButton first = (ToggleButton) deptTabs.getChildren().get(0);
        first.setSelected(true);
        applyTabStyle(first, true);
    }

    private void applyTabStyle(ToggleButton tb, boolean selected) {
        String base =
            "-fx-font-size: 12; -fx-font-weight: bold;" +
            "-fx-padding: 6 14; -fx-background-radius: 4;" +
            "-fx-border-color: #800000; -fx-border-radius: 4; -fx-border-width: 1;" +
            "-fx-cursor: hand;";
        if (selected) {
            tb.setStyle(base + "-fx-background-color: #800000; -fx-text-fill: white;");
        } else {
            tb.setStyle(base + "-fx-background-color: white; -fx-text-fill: #800000;");
        }
    }

    // ── Render flowchart (top-to-bottom layout) ──────────────────────────────

    private void showDepartment(String dept) {
        flowchartPane.getChildren().clear();

        String accent = DEPT_COLOR.getOrDefault(dept, "#800000");

        // Update header badge color to match department
        lblCurrentDept.setText(dept);
        lblCurrentDept.setStyle(
            "-fx-text-fill: white; -fx-font-size: 13; -fx-font-weight: bold;" +
            "-fx-background-color: " + accent + ";" +
            "-fx-padding: 4 12; -fx-background-radius: 4;"
        );

        List<Course> deptCourses = courseDb.values().stream()
                .filter(c -> dept.equalsIgnoreCase(c.department))
                .sorted(Comparator.comparing(c -> c.code))
                .collect(Collectors.toList());

        if (deptCourses.isEmpty()) {
            Label empty = new Label("No courses available for " + dept + ".");
            empty.setLayoutX(X_PAD);
            empty.setLayoutY(Y_PAD);
            empty.setStyle("-fx-font-size: 13; -fx-text-fill: #888888;");
            flowchartPane.getChildren().add(empty);
            flowchartPane.setPrefSize(480, 200);
            updateProgressLabel(deptCourses);
            return;
        }

        // Resolve in-department prerequisites for each course
        Map<String, List<Course>> prereqMap = new HashMap<>();
        for (Course c : deptCourses) {
            List<Course> resolved = new ArrayList<>();
            for (String prereqName : c.prerequisites) {
                Course p = nameToCourse.get(normalize(prereqName));
                if (p != null && dept.equalsIgnoreCase(p.department)) {
                    resolved.add(p);
                }
            }
            prereqMap.put(c.code, resolved);
        }

        // Compute prerequisite depth (layer) for each course via DFS
        Map<String, Integer> layer = new HashMap<>();
        for (Course c : deptCourses) {
            computeLayer(c, prereqMap, layer, new HashSet<>());
        }

        // Group courses by layer into rows
        Map<Integer, List<Course>> byLayer = new TreeMap<>();
        for (Course c : deptCourses) {
            int L = layer.getOrDefault(c.code, 0);
            byLayer.computeIfAbsent(L, k -> new ArrayList<>()).add(c);
        }

        // Canvas width based on the widest row
        int maxPerRow = 1;
        for (List<Course> row : byLayer.values()) {
            if (row.size() > maxPerRow) maxPerRow = row.size();
        }
        double canvasWidth = Math.max(500,
            maxPerRow * (CARD_W + H_GAP) - H_GAP + 2.0 * X_PAD);

        // Assign (x, y) positions — each row is centered horizontally
        Map<String, double[]> positions = new HashMap<>();
        double maxY = 0;
        for (Map.Entry<Integer, List<Course>> entry : byLayer.entrySet()) {
            int rowIdx = entry.getKey();
            List<Course> row = entry.getValue();
            row.sort(Comparator.comparing(c -> c.code));

            double rowWidth = row.size() * CARD_W + (row.size() - 1) * H_GAP;
            double startX   = (canvasWidth - rowWidth) / 2.0;
            double y        = Y_PAD + rowIdx * (CARD_H + V_GAP);

            for (int i = 0; i < row.size(); i++) {
                double x = startX + i * (CARD_W + H_GAP);
                positions.put(row.get(i).code, new double[]{x, y});
                maxY = Math.max(maxY, y + CARD_H);
            }
        }

        // Draw curved arrows first so cards render on top
        for (Course c : deptCourses) {
            double[] dst = positions.get(c.code);
            if (dst == null) continue;
            for (Course p : prereqMap.get(c.code)) {
                double[] src = positions.get(p.code);
                if (src == null) continue;
                // Center-bottom of source → center-top of destination
                drawCurvedArrow(
                    src[0] + CARD_W / 2.0, src[1] + CARD_H,
                    dst[0] + CARD_W / 2.0, dst[1],
                    accent
                );
            }
        }

        // Draw cards on top of arrows
        for (Course c : deptCourses) {
            double[] pos = positions.get(c.code);
            if (pos == null) continue;
            flowchartPane.getChildren().add(makeCard(c, pos[0], pos[1], dept, accent));
        }

        flowchartPane.setPrefSize(canvasWidth, maxY + Y_PAD);
        updateProgressLabel(deptCourses);
    }

    // DFS to compute prerequisite depth for a course
    private int computeLayer(Course c, Map<String, List<Course>> prereqMap,
                             Map<String, Integer> layer, Set<String> visiting) {
        Integer cached = layer.get(c.code);
        if (cached != null) return cached;
        if (visiting.contains(c.code)) return 0;
        visiting.add(c.code);
        int best = 0;
        for (Course p : prereqMap.getOrDefault(c.code, java.util.List.of())) {
            int depth = computeLayer(p, prereqMap, layer, visiting);
            if (depth + 1 > best) best = depth + 1;
        }
        layer.put(c.code, best);
        visiting.remove(c.code);
        return best;
    }

    // ── Card rendering ────────────────────────────────────────────────────────

    private VBox makeCard(Course c, double x, double y, String dept, String accent) {
        VBox card = new VBox(3);
        card.setLayoutX(x);
        card.setLayoutY(y);
        card.setPrefSize(CARD_W, CARD_H);
        card.setMinSize(CARD_W, CARD_H);
        card.setMaxSize(CARD_W, CARD_H);
        card.setPadding(new Insets(7, 11, 7, 13));

        Status s = statusMap.getOrDefault(c.code, Status.NOT_STARTED);
        applyCardStyle(card, s, accent);

        // Course code — small monospace label
        Label codeLbl = new Label(c.code);
        codeLbl.setStyle(
            "-fx-font-size: 9; -fx-text-fill: #9e9e9e; -fx-font-family: 'Courier New', monospace;"
        );

        // Course name — bold, wrapping
        Label nameLbl = new Label(c.name);
        nameLbl.setWrapText(true);
        nameLbl.setMaxWidth(CARD_W - 24);
        nameLbl.setStyle("-fx-font-size: 11; -fx-font-weight: bold; -fx-text-fill: #1a1a1a;");

        // Status indicator
        Label statusLbl = new Label(statusLabel(s));
        statusLbl.setStyle(statusLabelStyle(s));

        card.getChildren().addAll(codeLbl, nameLbl, statusLbl);

        // Tooltip with full details
        String prereqText = c.prerequisites.isEmpty()
            ? "None" : String.join(", ", c.prerequisites);
        String semText = c.offeringSemesters.isEmpty()
            ? "—" : c.offeringSemesters.get(0);
        Tooltip tip = new Tooltip(
            c.code + "  ·  " + c.name + "\n" +
            "Prereq: " + prereqText + "\n" +
            "Offered: " + semText + "\n\n" +
            "Click to cycle: ○ Not started  →  ★ You are here  →  ✓ Done"
        );
        tip.setStyle("-fx-font-size: 11;");
        Tooltip.install(card, tip);

        // Click to cycle through statuses
        card.setOnMouseClicked(e -> {
            Status cur = statusMap.getOrDefault(c.code, Status.NOT_STARTED);
            Status next;
            switch (cur) {
                case NOT_STARTED: next = Status.IN_PROGRESS; break;
                case IN_PROGRESS: next = Status.DONE;        break;
                default:          next = Status.NOT_STARTED; break;
            }
            statusMap.put(c.code, next);
            saveProgress();
            applyCardStyle(card, next, accent);
            statusLbl.setText(statusLabel(next));
            statusLbl.setStyle(statusLabelStyle(next));
            updateProgressLabel(courseDb.values().stream()
                    .filter(cc -> currentDept.equalsIgnoreCase(cc.department))
                    .collect(Collectors.toList()));
        });

        return card;
    }

    private void applyCardStyle(VBox card, Status s, String accent) {
        // Left border strip in department accent color; shadow varies by status
        String borderBase =
            "-fx-background-radius: 7; -fx-border-radius: 7;" +
            "-fx-border-width: 0 0 0 4; -fx-cursor: hand;";
        switch (s) {
            case IN_PROGRESS:
                card.setStyle(borderBase +
                    "-fx-background-color: #fff8e1;" +
                    "-fx-border-color: transparent transparent transparent #d4a017;" +
                    "-fx-effect: dropshadow(gaussian, rgba(212,160,23,0.45), 10, 0, 0, 2);");
                break;
            case DONE:
                card.setStyle(borderBase +
                    "-fx-background-color: #f1f8f1;" +
                    "-fx-border-color: transparent transparent transparent " + accent + ";" +
                    "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.13), 7, 0, 0, 1);");
                break;
            default:
                card.setStyle(borderBase +
                    "-fx-background-color: white;" +
                    "-fx-border-color: transparent transparent transparent " + accent + ";" +
                    "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.09), 7, 0, 0, 1);");
        }
    }

    private String statusLabel(Status s) {
        switch (s) {
            case IN_PROGRESS: return "★ You are here";
            case DONE:        return "✓ Done";
            default:          return "○ Not started";
        }
    }

    private String statusLabelStyle(Status s) {
        switch (s) {
            case IN_PROGRESS: return "-fx-font-size: 9; -fx-font-weight: bold; -fx-text-fill: #b8860b;";
            case DONE:        return "-fx-font-size: 9; -fx-font-weight: bold; -fx-text-fill: #2E7D32;";
            default:          return "-fx-font-size: 9; -fx-text-fill: #aaaaaa;";
        }
    }

    // ── Curved arrows (cubic bezier, center-bottom → center-top) ─────────────

    private void drawCurvedArrow(double x1, double y1, double x2, double y2, String color) {
        double midY = (y1 + y2) / 2.0;

        // S-curve: control points pull vertically from each endpoint
        CubicCurve curve = new CubicCurve(x1, y1, x1, midY, x2, midY, x2, y2);
        curve.setFill(Color.TRANSPARENT);
        curve.setStroke(Color.web(color, 0.40));
        curve.setStrokeWidth(1.8);
        flowchartPane.getChildren().add(curve);

        // Downward-pointing arrowhead at (x2, y2)
        double sz = 7;
        Polygon head = new Polygon(
            x2,      y2,
            x2 - sz, y2 - sz * 1.6,
            x2 + sz, y2 - sz * 1.6
        );
        head.setFill(Color.web(color, 0.50));
        head.setStroke(Color.TRANSPARENT);
        flowchartPane.getChildren().add(head);
    }

    // ── Progress label ────────────────────────────────────────────────────────

    private void updateProgressLabel(List<Course> deptCourses) {
        long done   = deptCourses.stream()
                .filter(c -> statusMap.get(c.code) == Status.DONE).count();
        long inProg = deptCourses.stream()
                .filter(c -> statusMap.get(c.code) == Status.IN_PROGRESS).count();
        lblProgress.setText(
            done + " done · " + inProg + " in progress · " +
            (deptCourses.size() - done - inProg) + " not started"
        );
    }

    // ── Persistence ───────────────────────────────────────────────────────────

    private void loadProgress() {
        if (!Files.exists(PROGRESS_FILE)) return;
        try {
            String json = Files.readString(PROGRESS_FILE);
            Type t = new TypeToken<Map<String, Status>>(){}.getType();
            Map<String, Status> loaded = GSON.fromJson(json, t);
            if (loaded != null) statusMap.putAll(loaded);
        } catch (IOException ignored) { }
    }

    private void saveProgress() {
        try {
            Files.createDirectories(PROGRESS_FILE.getParent());
            Files.writeString(PROGRESS_FILE, GSON.toJson(statusMap));
        } catch (IOException ignored) { }
    }

    private static String normalize(String s) {
        return s == null ? "" : s.trim().toLowerCase(Locale.ROOT);
    }

    public Map<String, Course> getCourseDatabase() { return courseDb; }
}
