package edu.uchicago.ucls.lablife.controllers.planner;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.io.IOException;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

public class CollegePrepController implements Initializable {

    @FXML private Label      lblStatTotal;
    @FXML private Label      lblStatNextDeadline;
    @FXML private Label      lblStatAccepted;
    @FXML private VBox       collegeList;
    @FXML private VBox       testList;
    @FXML private VBox       checklistContainer;
    @FXML private TextField  tfCollegeName;
    @FXML private ComboBox<String> cbAppType;
    @FXML private DatePicker dpDeadline;
    @FXML private ComboBox<String> cbStatus;
    @FXML private TextField  tfCollegeNotes;
    @FXML private ComboBox<String> cbTestType;
    @FXML private DatePicker dpTestDate;
    @FXML private TextField  tfScore;
    @FXML private TextField  tfTargetScore;
    @FXML private TextField  tfCustomTask;

    private Runnable onBack;
    private PrepData data;

    static final Path SAVE_FILE = Path.of(System.getProperty("user.home"), ".lablife", "college-prep.json");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final DateTimeFormatter DL_FMT = DateTimeFormatter.ofPattern("MMM d, yyyy");

    static class CollegeEntry {
        String id, name, appType, deadline, status, notes;
    }
    static class TestScore {
        String id, type, date;
        Integer score, target;
    }
    static class CheckItem {
        String id, label;
        boolean custom;
    }
    static class PrepData {
        List<CollegeEntry> colleges  = new ArrayList<>();
        List<TestScore>    tests     = new ArrayList<>();
        List<CheckItem>    checklist = new ArrayList<>();
        Set<String>        checked   = new HashSet<>();
    }

    private static final List<CheckItem> DEFAULTS = List.of(
        ci("common-app",    "Create Common App account"),
        ci("college-list",  "Finalize college list"),
        ci("rec-1",         "Request recommendation letter #1"),
        ci("rec-2",         "Request recommendation letter #2"),
        ci("rec-3",         "Request recommendation letter #3 (optional)"),
        ci("counselor-rec", "Counselor recommendation submitted"),
        ci("transcript",    "Request official transcript"),
        ci("main-essay",    "Write Common App personal statement"),
        ci("supplements",   "Complete supplement essays"),
        ci("test-scores",   "Send official test scores"),
        ci("fafsa",         "Complete FAFSA"),
        ci("css",           "Complete CSS Profile"),
        ci("visits",        "Schedule college visits"),
        ci("interviews",    "Complete alumni / school interviews")
    );

    private static CheckItem ci(String id, String label) {
        CheckItem c = new CheckItem(); c.id = id; c.label = label; return c;
    }

    public void setOnBack(Runnable cb) { this.onBack = cb; }

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        cbAppType.getItems().addAll("ED", "EA", "REA", "RD", "Rolling");
        cbStatus.getItems().addAll("Considering", "Applying", "Applied", "Deferred", "Waitlisted", "Accepted", "Denied");
        cbTestType.getItems().addAll("SAT", "ACT", "AP");
        cbAppType.setValue("RD");
        cbStatus.setValue("Considering");
        cbTestType.setValue("SAT");
        cbTestType.valueProperty().addListener((obs, o, type) -> updateScoreHints(type));
        updateScoreHints("SAT");
        restrictToDigits(tfScore);
        restrictToDigits(tfTargetScore);
        data = loadData();
        Set<String> ids = data.checklist.stream().map(c -> c.id).collect(Collectors.toSet());
        DEFAULTS.stream().filter(d -> !ids.contains(d.id)).forEach(data.checklist::add);
        refresh();
    }

    private void refresh() {
        renderColleges();
        renderTests();
        renderChecklist();
        updateStats();
    }

    // ── Colleges ──────────────────────────────────────────────────────────────

    private void renderColleges() {
        collegeList.getChildren().clear();
        List<CollegeEntry> sorted = data.colleges.stream()
            .sorted(Comparator.comparing(c -> c.deadline != null ? c.deadline : "9999"))
            .collect(Collectors.toList());
        if (sorted.isEmpty()) {
            Label e = new Label("No colleges added yet.");
            e.setStyle("-fx-font-size: 13; -fx-text-fill: #999999; -fx-padding: 4 0;");
            collegeList.getChildren().add(e);
            return;
        }
        sorted.forEach(c -> collegeList.getChildren().add(buildCollegeCard(c)));
    }

    private HBox buildCollegeCard(CollegeEntry c) {
        HBox card = new HBox(0);
        card.setAlignment(Pos.CENTER_LEFT);
        card.setMinHeight(56);
        card.setStyle("-fx-background-color: white; -fx-background-radius: 8;" +
                      "-fx-border-color: #ebebeb; -fx-border-radius: 8; -fx-border-width: 1;");

        VBox stripe = new VBox();
        stripe.setMinWidth(5); stripe.setMaxWidth(5); stripe.setMinHeight(56);
        stripe.setStyle("-fx-background-color: " + statusColor(c.status) + "; -fx-background-radius: 8 0 0 8;");

        VBox content = new VBox(2);
        HBox.setHgrow(content, Priority.ALWAYS);
        content.setPadding(new Insets(10, 12, 10, 14));
        Label name = new Label(c.name != null ? c.name : "Unnamed");
        name.setStyle("-fx-font-size: 14; -fx-font-weight: bold; -fx-text-fill: #1a1a1a;");
        StringBuilder meta = new StringBuilder();
        if (c.appType != null) meta.append(c.appType);
        if (c.deadline != null && !c.deadline.isBlank()) {
            try { meta.append(meta.length() > 0 ? "  ·  " : "").append(LocalDate.parse(c.deadline).format(DL_FMT)); }
            catch (Exception ignored) {}
        }
        if (c.notes != null && !c.notes.isBlank()) meta.append(meta.length() > 0 ? "  ·  " : "").append(c.notes);
        Label metaLbl = new Label(meta.toString());
        metaLbl.setStyle("-fx-font-size: 11; -fx-text-fill: #888888;");
        content.getChildren().addAll(name, metaLbl);

        ComboBox<String> statusBox = new ComboBox<>();
        statusBox.getItems().addAll("Considering", "Applying", "Applied", "Deferred", "Waitlisted", "Accepted", "Denied");
        statusBox.setValue(c.status != null ? c.status : "Considering");
        statusBox.setPrefWidth(120);
        statusBox.setOnAction(e -> {
            c.status = statusBox.getValue();
            stripe.setStyle("-fx-background-color: " + statusColor(c.status) + "; -fx-background-radius: 8 0 0 8;");
            saveToDisk(); updateStats();
        });

        Button del = delBtn();
        del.setOnAction(e -> { data.colleges.remove(c); saveToDisk(); refresh(); });

        card.getChildren().addAll(stripe, content, statusBox, del);
        return card;
    }

    // ── Tests ─────────────────────────────────────────────────────────────────

    private void renderTests() {
        testList.getChildren().clear();
        if (data.tests.isEmpty()) {
            Label e = new Label("No test scores recorded yet.");
            e.setStyle("-fx-font-size: 13; -fx-text-fill: #999999; -fx-padding: 4 0;");
            testList.getChildren().add(e); return;
        }
        data.tests.stream()
            .sorted(Comparator.comparing(t -> t.date != null ? t.date : ""))
            .forEach(t -> testList.getChildren().add(buildTestCard(t)));
    }

    private HBox buildTestCard(TestScore t) {
        String accentColor = "ACT".equals(t.type) ? "#1565C0" : "#800000";
        HBox card = new HBox(0);
        card.setAlignment(Pos.CENTER_LEFT); card.setMinHeight(52);
        card.setStyle("-fx-background-color: white; -fx-background-radius: 8;" +
                      "-fx-border-color: #ebebeb; -fx-border-radius: 8; -fx-border-width: 1;");
        VBox stripe = new VBox();
        stripe.setMinWidth(5); stripe.setMaxWidth(5); stripe.setMinHeight(52);
        stripe.setStyle("-fx-background-color: " + accentColor + "; -fx-background-radius: 8 0 0 8;");
        VBox content = new VBox(2);
        HBox.setHgrow(content, Priority.ALWAYS);
        content.setPadding(new Insets(10, 14, 10, 14));
        String scoreStr  = t.score  != null ? String.valueOf(t.score)  : "—";
        String targetStr = t.target != null ? " / " + t.target + " target" : "";
        Label main = new Label((t.type != null ? t.type : "Test") + "  ·  " + scoreStr + targetStr);
        main.setStyle("-fx-font-size: 14; -fx-font-weight: bold; -fx-text-fill: #1a1a1a;");
        String dateStr = "";
        if (t.date != null && !t.date.isBlank()) {
            try { dateStr = LocalDate.parse(t.date).format(DL_FMT); } catch (Exception ignored) { dateStr = t.date; }
        }
        Label dateLbl = new Label(dateStr);
        dateLbl.setStyle("-fx-font-size: 11; -fx-text-fill: #888888;");
        content.getChildren().addAll(main, dateLbl);
        Button del = delBtn();
        del.setOnAction(e -> { data.tests.remove(t); saveToDisk(); renderTests(); });
        card.getChildren().addAll(stripe, content, del);
        return card;
    }

    // ── Checklist ─────────────────────────────────────────────────────────────

    private void renderChecklist() {
        checklistContainer.getChildren().clear();
        int total = data.checklist.size();
        int done  = (int) data.checklist.stream().filter(c -> data.checked.contains(c.id)).count();

        Label progress = new Label(done + " / " + total + " complete");
        progress.setStyle("-fx-font-size: 12; -fx-text-fill: #800000; -fx-font-weight: bold; -fx-padding: 12 16 4 16;");
        ProgressBar pb = new ProgressBar(total > 0 ? (double) done / total : 0);
        pb.setMaxWidth(Double.MAX_VALUE);
        pb.setStyle("-fx-accent: #800000; -fx-pref-height: 5;");
        VBox.setMargin(pb, new Insets(0, 16, 10, 16));
        checklistContainer.getChildren().addAll(progress, pb, new Separator());

        for (CheckItem item : data.checklist) {
            boolean isDone = data.checked.contains(item.id);
            HBox row = new HBox(10);
            row.setAlignment(Pos.CENTER_LEFT);
            row.setPadding(new Insets(10, 16, 10, 16));
            row.setStyle("-fx-border-color: #f0f0f0; -fx-border-width: 1 0 0 0;");

            CheckBox cb = new CheckBox();
            cb.setSelected(isDone);

            Label lbl = new Label(item.label);
            lbl.setStyle("-fx-font-size: 13; -fx-text-fill: " + (isDone ? "#aaaaaa" : "#222222") + ";"
                + (isDone ? " -fx-strikethrough: true;" : ""));
            HBox.setHgrow(lbl, Priority.ALWAYS);

            cb.setOnAction(e -> {
                if (cb.isSelected()) data.checked.add(item.id); else data.checked.remove(item.id);
                lbl.setStyle("-fx-font-size: 13; -fx-text-fill: " + (cb.isSelected() ? "#aaaaaa" : "#222222") + ";"
                    + (cb.isSelected() ? " -fx-strikethrough: true;" : ""));
                saveToDisk();
                int d2 = (int) data.checklist.stream().filter(c -> data.checked.contains(c.id)).count();
                pb.setProgress(total > 0 ? (double) d2 / total : 0);
                progress.setText(d2 + " / " + total + " complete");
            });

            row.getChildren().addAll(cb, lbl);
            if (item.custom) {
                Button del = delBtn();
                del.setOnAction(e -> { data.checklist.remove(item); data.checked.remove(item.id); saveToDisk(); renderChecklist(); });
                row.getChildren().add(del);
            }
            checklistContainer.getChildren().add(row);
        }
    }

    // ── Stats ─────────────────────────────────────────────────────────────────

    private void updateStats() {
        lblStatTotal.setText(String.valueOf(data.colleges.size()));
        lblStatAccepted.setText(String.valueOf(
            data.colleges.stream().filter(c -> "Accepted".equals(c.status)).count()));
        LocalDate today = LocalDate.now();
        data.colleges.stream()
            .filter(c -> c.deadline != null && !c.deadline.isBlank())
            .map(c -> { try { return LocalDate.parse(c.deadline); } catch (Exception e) { return null; } })
            .filter(d -> d != null && !d.isBefore(today))
            .min(Comparator.naturalOrder())
            .ifPresentOrElse(
                d -> lblStatNextDeadline.setText(d.format(DL_FMT)),
                () -> lblStatNextDeadline.setText("—"));
    }

    // ── Actions ───────────────────────────────────────────────────────────────

    @FXML
    private void onAddCollege() {
        String name = tfCollegeName.getText().trim();
        if (name.isEmpty()) { alert("Enter a college name."); return; }
        CollegeEntry c = new CollegeEntry();
        c.id       = UUID.randomUUID().toString();
        c.name     = name;
        c.appType  = cbAppType.getValue();
        c.deadline = dpDeadline.getValue() != null ? dpDeadline.getValue().toString() : null;
        c.status   = cbStatus.getValue() != null ? cbStatus.getValue() : "Considering";
        c.notes    = tfCollegeNotes.getText().trim();
        data.colleges.add(c);
        saveToDisk(); refresh();
        tfCollegeName.clear(); tfCollegeNotes.clear();
        dpDeadline.setValue(null); cbAppType.setValue("RD"); cbStatus.setValue("Considering");
    }

    @FXML
    private void onAddTest() {
        String type = cbTestType.getValue();
        int[] range = scoreRange(type);
        TestScore t = new TestScore();
        t.id   = UUID.randomUUID().toString();
        t.type = type;
        t.date = dpTestDate.getValue() != null ? dpTestDate.getValue().toString() : null;
        if (!tfScore.getText().trim().isEmpty()) {
            try {
                int v = Integer.parseInt(tfScore.getText().trim());
                if (v < range[0] || v > range[1]) {
                    alert(type + " scores must be between " + range[0] + " and " + range[1] + "."); return;
                }
                t.score = v;
            } catch (NumberFormatException ex) { alert("Score must be a number."); return; }
        }
        if (!tfTargetScore.getText().trim().isEmpty()) {
            try {
                int v = Integer.parseInt(tfTargetScore.getText().trim());
                if (v < range[0] || v > range[1]) {
                    alert(type + " target must be between " + range[0] + " and " + range[1] + "."); return;
                }
                t.target = v;
            } catch (NumberFormatException ex) { alert("Target must be a number."); return; }
        }
        data.tests.add(t);
        saveToDisk(); renderTests();
        tfScore.clear(); tfTargetScore.clear(); dpTestDate.setValue(null);
    }

    @FXML
    private void onAddCustomTask() {
        String text = tfCustomTask.getText().trim();
        if (text.isEmpty()) return;
        CheckItem item = new CheckItem();
        item.id = "custom-" + UUID.randomUUID(); item.label = text; item.custom = true;
        data.checklist.add(item);
        saveToDisk(); renderChecklist(); tfCustomTask.clear();
    }

    @FXML
    private void onBack() { if (onBack != null) onBack.run(); }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private PrepData loadData() {
        if (!Files.exists(SAVE_FILE)) return new PrepData();
        try {
            PrepData d = GSON.fromJson(Files.readString(SAVE_FILE), PrepData.class);
            if (d == null) return new PrepData();
            if (d.colleges  == null) d.colleges  = new ArrayList<>();
            if (d.tests     == null) d.tests     = new ArrayList<>();
            if (d.checklist == null) d.checklist = new ArrayList<>();
            if (d.checked   == null) d.checked   = new HashSet<>();
            return d;
        } catch (IOException e) { return new PrepData(); }
    }

    private void saveToDisk() {
        try { Files.createDirectories(SAVE_FILE.getParent()); Files.writeString(SAVE_FILE, GSON.toJson(data)); }
        catch (IOException e) { e.printStackTrace(); }
    }

    private String statusColor(String s) {
        if (s == null) return "#888888";
        return switch (s) {
            case "Considering" -> "#888888";
            case "Applying"    -> "#1565C0";
            case "Applied"     -> "#0277BD";
            case "Deferred"    -> "#E65100";
            case "Waitlisted"  -> "#F9A825";
            case "Accepted"    -> "#2E7D32";
            case "Denied"      -> "#C62828";
            default            -> "#888888";
        };
    }

    private Button delBtn() {
        Button b = new Button("✕");
        String base = "-fx-background-color: transparent; -fx-font-size: 12; -fx-cursor: hand; -fx-padding: 0 16 0 8;";
        b.setStyle(base + "-fx-text-fill: #cccccc;");
        b.setOnMouseEntered(e -> b.setStyle(base + "-fx-text-fill: #ff6666;"));
        b.setOnMouseExited(e  -> b.setStyle(base + "-fx-text-fill: #cccccc;"));
        return b;
    }

    private int[] scoreRange(String type) {
        return switch (type != null ? type : "") {
            case "SAT" -> new int[]{400, 1600};
            case "ACT" -> new int[]{1, 36};
            case "AP"  -> new int[]{1, 5};
            default    -> new int[]{0, Integer.MAX_VALUE};
        };
    }

    private void updateScoreHints(String type) {
        int[] r = scoreRange(type);
        String hint = r[1] == Integer.MAX_VALUE ? "Score" : r[0] + "–" + r[1];
        tfScore.setPromptText(hint);
        tfTargetScore.setPromptText(hint);
    }

    private void restrictToDigits(TextField tf) {
        tf.textProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal != null && !newVal.matches("\\d*")) tf.setText(newVal.replaceAll("[^\\d]", ""));
        });
    }

    private void alert(String msg) {
        Alert a = new Alert(Alert.AlertType.WARNING, msg, ButtonType.OK);
        a.setHeaderText(null); a.setTitle("LabLife"); a.showAndWait();
    }
}
