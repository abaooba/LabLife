package edu.uchicago.ucls.lablife.controllers;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import edu.uchicago.ucls.lablife.model.Course;
import edu.uchicago.ucls.lablife.model.CourseDataLoader;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Line;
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

    private static final double CARD_W   = 190;
    private static final double CARD_H   = 78;
    private static final double COL_GAP  = 70;
    private static final double ROW_GAP  = 18;
    private static final double X_PAD    = 28;
    private static final double Y_PAD    = 28;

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

    // ── Department tabs ─────────────────────────────────────────────────────

    private void buildDeptTabs() {
        ToggleGroup grp = new ToggleGroup();
        deptTabs.getChildren().clear();
        for (String dept : DEPARTMENTS) {
            ToggleButton tb = new ToggleButton(dept);
            tb.setToggleGroup(grp);
            applyTabStyle(tb, false);
            tb.setOnAction(e -> {
                if (!tb.isSelected()) {
                    tb.setSelected(true);
                    return;
                }
                for (javafx.scene.control.Toggle t : grp.getToggles()) {
                    if (t instanceof ToggleButton) {
                        ToggleButton other = (ToggleButton) t;
                        applyTabStyle(other, other == tb);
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

    // ── Render flowchart for one department ─────────────────────────────────

    private void showDepartment(String dept) {
        flowchartPane.getChildren().clear();
        lblCurrentDept.setText(dept);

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
            flowchartPane.setPrefSize(400, 200);
            updateProgressLabel(deptCourses);
            return;
        }

        Map<String, List<Course>> prereqMap = new HashMap<>();
        for (Course c : deptCourses) {
            List<Course> resolved = new ArrayList<>();
            for (String prereq : c.prerequisites) {
                Course p = nameToCourse.get(normalize(prereq));
                if (p != null && dept.equalsIgnoreCase(p.department)) resolved.add(p);
            }
            prereqMap.put(c.code, resolved);
        }

        Map<String, Integer> layer = new HashMap<>();
        for (Course c : deptCourses) {
            computeLayer(c, prereqMap, layer, new HashSet<>());
        }

        Map<Integer, List<Course>> byLayer = new TreeMap<>();
        for (Course c : deptCourses) {
            int L = layer.getOrDefault(c.code, 0);
            byLayer.computeIfAbsent(L, k -> new ArrayList<>()).add(c);
        }

        Map<String, double[]> positions = new HashMap<>();
        int colIdx = 0;
        double maxX = 400, maxY = 200;
        for (Map.Entry<Integer, List<Course>> e : byLayer.entrySet()) {
            List<Course> col = e.getValue();
            col.sort(Comparator.comparing(c -> c.code));
            for (int i = 0; i < col.size(); i++) {
                Course c = col.get(i);
                double x = X_PAD + colIdx * (CARD_W + COL_GAP);
                double y = Y_PAD + i * (CARD_H + ROW_GAP);
                positions.put(c.code, new double[]{x, y});
                maxX = Math.max(maxX, x + CARD_W);
                maxY = Math.max(maxY, y + CARD_H);
            }
            colIdx++;
        }

        for (Course c : deptCourses) {
            double[] dst = positions.get(c.code);
            if (dst == null) continue;
            for (Course p : prereqMap.get(c.code)) {
                double[] src = positions.get(p.code);
                if (src == null) continue;
                drawArrow(src[0] + CARD_W, src[1] + CARD_H / 2.0,
                          dst[0],         dst[1] + CARD_H / 2.0);
            }
        }

        for (Course c : deptCourses) {
            double[] pos = positions.get(c.code);
            if (pos == null) continue;
            flowchartPane.getChildren().add(makeCard(c, pos[0], pos[1]));
        }

        flowchartPane.setPrefSize(maxX + X_PAD, maxY + Y_PAD);
        updateProgressLabel(deptCourses);
    }

    private int computeLayer(Course c, Map<String, List<Course>> prereqMap,
                             Map<String, Integer> layer, Set<String> visiting) {
        Integer cached = layer.get(c.code);
        if (cached != null) return cached;
        if (visiting.contains(c.code)) return 0;
        visiting.add(c.code);
        int best = 0;
        for (Course p : prereqMap.getOrDefault(c.code, List.of())) {
            best = Math.max(best, computeLayer(p, prereqMap, layer, visiting) + 1);
        }
        layer.put(c.code, best);
        visiting.remove(c.code);
        return best;
    }

    // ── Card rendering + click-to-cycle status ──────────────────────────────

    private VBox makeCard(Course c, double x, double y) {
        VBox card = new VBox(2);
        card.setLayoutX(x);
        card.setLayoutY(y);
        card.setPrefSize(CARD_W, CARD_H);
        card.setMinSize(CARD_W, CARD_H);
        card.setMaxSize(CARD_W, CARD_H);
        card.setPadding(new Insets(8, 10, 8, 10));

        Status s = statusMap.getOrDefault(c.code, Status.NOT_STARTED);
        applyCardStyle(card, s);

        Label codeLbl = new Label(c.code);
        codeLbl.setStyle("-fx-font-size: 10; -fx-text-fill: #888888;");

        Label nameLbl = new Label(c.name);
        nameLbl.setWrapText(true);
        nameLbl.setStyle("-fx-font-size: 12; -fx-font-weight: bold; -fx-text-fill: #222222;");

        Label statusLbl = new Label(statusLabel(s));
        statusLbl.setStyle(statusLabelStyle(s));

        card.getChildren().addAll(codeLbl, nameLbl, statusLbl);

        Tooltip tip = new Tooltip(
            c.code + " — " + c.name + "\n" +
            "Prereq: " + (c.prerequisites.isEmpty() ? "None" : String.join(", ", c.prerequisites)) + "\n" +
            "Click to cycle: Not started → You are here ★ → Done"
        );
        Tooltip.install(card, tip);

        card.setOnMouseClicked(e -> {
            Status cur = statusMap.getOrDefault(c.code, Status.NOT_STARTED);
            Status next;
            switch (cur) {
                case NOT_STARTED: next = Status.IN_PROGRESS;   break;
                case IN_PROGRESS: next = Status.DONE;          break;
                case DONE:        next = Status.NOT_STARTED;   break;
                default:          next = Status.NOT_STARTED;
            }
            statusMap.put(c.code, next);
            saveProgress();
            applyCardStyle(card, next);
            statusLbl.setText(statusLabel(next));
            statusLbl.setStyle(statusLabelStyle(next));
            updateProgressLabel(courseDb.values().stream()
                    .filter(cc -> currentDept.equalsIgnoreCase(cc.department))
                    .collect(Collectors.toList()));
        });

        return card;
    }

    private void applyCardStyle(VBox card, Status s) {
        String base =
            "-fx-background-radius: 6; -fx-border-radius: 6;" +
            "-fx-border-width: 2; -fx-cursor: hand;";
        switch (s) {
            case IN_PROGRESS:
                card.setStyle(base +
                    "-fx-background-color: #fff8e1; -fx-border-color: #d4a017;" +
                    "-fx-effect: dropshadow(gaussian, rgba(212,160,23,0.35), 8, 0, 0, 0);");
                break;
            case DONE:
                card.setStyle(base +
                    "-fx-background-color: #ece7e1; -fx-border-color: #800000;");
                break;
            default:
                card.setStyle(base +
                    "-fx-background-color: white; -fx-border-color: #cccccc;");
        }
    }

    private String statusLabel(Status s) {
        switch (s) {
            case IN_PROGRESS: return "★ You are here";
            case DONE:        return "✓ Done";
            case NOT_STARTED:
            default:          return "○ Not started";
        }
    }

    private String statusLabelStyle(Status s) {
        switch (s) {
            case IN_PROGRESS: return "-fx-font-size: 10; -fx-font-weight: bold; -fx-text-fill: #b8860b;";
            case DONE:        return "-fx-font-size: 10; -fx-font-weight: bold; -fx-text-fill: #800000;";
            default:          return "-fx-font-size: 10; -fx-text-fill: #999999;";
        }
    }

    // ── Arrows ──────────────────────────────────────────────────────────────

    private void drawArrow(double x1, double y1, double x2, double y2) {
        Line line = new Line(x1, y1, x2, y2);
        line.setStroke(Color.web("#888888"));
        line.setStrokeWidth(1.5);
        flowchartPane.getChildren().add(line);

        double angle = Math.atan2(y2 - y1, x2 - x1);
        double size = 8;
        double xa1 = x2 - size * Math.cos(angle - Math.PI / 6);
        double ya1 = y2 - size * Math.sin(angle - Math.PI / 6);
        double xa2 = x2 - size * Math.cos(angle + Math.PI / 6);
        double ya2 = y2 - size * Math.sin(angle + Math.PI / 6);
        Polygon head = new Polygon(x2, y2, xa1, ya1, xa2, ya2);
        head.setFill(Color.web("#888888"));
        flowchartPane.getChildren().add(head);
    }

    // ── Progress label ──────────────────────────────────────────────────────

    private void updateProgressLabel(List<Course> deptCourses) {
        long done = deptCourses.stream()
                .filter(c -> statusMap.get(c.code) == Status.DONE)
                .count();
        long inProg = deptCourses.stream()
                .filter(c -> statusMap.get(c.code) == Status.IN_PROGRESS)
                .count();
        lblProgress.setText(
            done + " done · " + inProg + " in progress · " +
            (deptCourses.size() - done - inProg) + " not started"
        );
    }

    // ── Persistence ─────────────────────────────────────────────────────────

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
