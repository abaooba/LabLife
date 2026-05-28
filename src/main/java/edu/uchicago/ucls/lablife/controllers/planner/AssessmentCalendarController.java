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
import javafx.scene.web.WebView;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.io.File;
import java.io.IOException;
import java.lang.reflect.Type;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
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
    @FXML private WebView focusHeatmapView;

    private Runnable onBack;
    private Runnable onAddAssessment;

    public void setOnBack(Runnable callback)          { this.onBack = callback; }
    public void setOnAddAssessment(Runnable callback) { this.onAddAssessment = callback; }

    private static final Set<String>        ASSESSMENT_TYPES = Set.of("Test", "Quiz", "Project");
    private static final DateTimeFormatter  DISPLAY_FMT      =
            DateTimeFormatter.ofPattern("MMM d, yyyy");
    private static final File WEB_STORAGE_DIR = Paths.get(
            System.getProperty("user.home"), ".lablife", "web-storage").toFile();
    private static final Path HEATMAP_FILE = Paths.get(
            System.getProperty("user.home"), ".lablife", "focus-heatmap.html");

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        loadFocusHeatmap();
        refresh();
    }

    private void loadFocusHeatmap() {
        if (focusHeatmapView == null) return;
        focusHeatmapView.setContextMenuEnabled(false);
        focusHeatmapView.getEngine().setUserDataDirectory(WEB_STORAGE_DIR);
        String html = buildFocusHeatmapHtml();
        try {
            Files.createDirectories(HEATMAP_FILE.getParent());
            Files.createDirectories(WEB_STORAGE_DIR.toPath());
            Files.writeString(HEATMAP_FILE, html);
            focusHeatmapView.getEngine().load(HEATMAP_FILE.toUri().toString());
        } catch (IOException e) {
            focusHeatmapView.getEngine().loadContent(html);
        }
    }

    private String buildFocusHeatmapHtml() {
        return """
<!doctype html>
<html lang="en">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<style>
:root {
  color-scheme: light dark;
  --bg: #ffffff;
  --panel: #ffffff;
  --text: #24292f;
  --muted: #57606a;
  --border: #d0d7de;
  --empty: #ebedf0;
  --level-1: #f6d9d9;
  --level-2: #e99d9d;
  --level-3: #d45a5a;
  --level-4: #a72f2f;
  --level-5: #800000;
  --button: #f6f8fa;
  --button-text: #24292f;
  --button-active: #800000;
  --button-active-text: #ffffff;
}
@media (prefers-color-scheme: dark) {
  :root {
    --bg: #0d1117;
    --panel: #161b22;
    --text: #e6edf3;
    --muted: #8b949e;
    --border: #30363d;
    --empty: #21262d;
    --level-1: #4d2626;
    --level-2: #713030;
    --level-3: #9a3b3b;
    --level-4: #c24b4b;
    --level-5: #ff6b6b;
    --button: #21262d;
    --button-text: #e6edf3;
    --button-active: #ff6b6b;
    --button-active-text: #0d1117;
  }
}
* { box-sizing: border-box; }
body {
  margin: 0;
  background: var(--bg);
  color: var(--text);
  font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", sans-serif;
  font-size: 13px;
}
.wrap {
  padding: 16px 20px 18px;
  border-bottom: 1px solid var(--border);
  background: var(--panel);
}
.top {
  display: grid;
  grid-template-columns: minmax(180px, 1fr) auto;
  gap: 16px;
  align-items: start;
}
h2 {
  margin: 0 0 4px;
  font-size: 18px;
  line-height: 1.2;
}
.sub, .stat {
  color: var(--muted);
  line-height: 1.35;
}
.rating {
  display: flex;
  gap: 6px;
  align-items: center;
  flex-wrap: wrap;
  justify-content: flex-end;
}
.rating span {
  color: var(--muted);
  margin-right: 2px;
}
button {
  width: 34px;
  height: 30px;
  border: 1px solid var(--border);
  border-radius: 6px;
  background: var(--button);
  color: var(--button-text);
  font: inherit;
  font-weight: 700;
  cursor: pointer;
}
button.active {
  background: var(--button-active);
  border-color: var(--button-active);
  color: var(--button-active-text);
}
.summary {
  display: flex;
  gap: 18px;
  flex-wrap: wrap;
  margin: 14px 0 12px;
}
.heatmap-shell {
  overflow-x: auto;
  padding-bottom: 2px;
}
.heatmap {
  display: grid;
  grid-template-columns: 24px repeat(53, 12px);
  grid-template-rows: 18px repeat(7, 12px);
  gap: 3px;
  width: max-content;
}
.month, .dow {
  color: var(--muted);
  font-size: 10px;
  line-height: 12px;
}
.cell {
  width: 12px;
  height: 12px;
  border-radius: 2px;
  background: var(--empty);
  outline: 1px solid rgba(27, 31, 36, 0.04);
}
.level-1 { background: var(--level-1); }
.level-2 { background: var(--level-2); }
.level-3 { background: var(--level-3); }
.level-4 { background: var(--level-4); }
.level-5 { background: var(--level-5); }
.legend {
  display: flex;
  gap: 6px;
  align-items: center;
  justify-content: flex-end;
  color: var(--muted);
  margin-top: 8px;
  font-size: 11px;
}
.legend .cell { display: inline-block; }
@media (max-width: 640px) {
  .top { grid-template-columns: 1fr; }
  .rating { justify-content: flex-start; }
}
</style>
</head>
<body>
<main class="wrap">
  <section class="top">
    <div>
      <h2>Focus lock-in history</h2>
      <div class="sub">Rate today from 1 to 5 to see when you lock in best.</div>
    </div>
    <div class="rating" aria-label="Rate today's focus">
      <span>Today</span>
      <button data-rating="1" title="Focus 1">1</button>
      <button data-rating="2" title="Focus 2">2</button>
      <button data-rating="3" title="Focus 3">3</button>
      <button data-rating="4" title="Focus 4">4</button>
      <button data-rating="5" title="Focus 5">5</button>
    </div>
  </section>
  <section class="summary" aria-live="polite">
    <div class="stat" id="todayStat"></div>
    <div class="stat" id="bestStat"></div>
    <div class="stat" id="streakStat"></div>
  </section>
  <section class="heatmap-shell" aria-label="Focus rating heatmap">
    <div class="heatmap" id="heatmap"></div>
  </section>
  <div class="legend">
    <span>Less</span>
    <i class="cell"></i><i class="cell level-1"></i><i class="cell level-2"></i><i class="cell level-3"></i><i class="cell level-4"></i><i class="cell level-5"></i>
    <span>More</span>
  </div>
</main>
<script>
const KEY = "csi_mood";
const DAY = 24 * 60 * 60 * 1000;
const buttons = [...document.querySelectorAll("button[data-rating]")];
const heatmap = document.getElementById("heatmap");
const todayStat = document.getElementById("todayStat");
const bestStat = document.getElementById("bestStat");
const streakStat = document.getElementById("streakStat");
const monthNames = ["Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"];
const dowNames = ["Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat"];

function localDate(date = new Date()) {
  const y = date.getFullYear();
  const m = String(date.getMonth() + 1).padStart(2, "0");
  const d = String(date.getDate()).padStart(2, "0");
  return `${y}-${m}-${d}`;
}

function parseDate(value) {
  const [y, m, d] = value.split("-").map(Number);
  return new Date(y, m - 1, d);
}

function loadEntries() {
  try {
    const parsed = JSON.parse(localStorage.getItem(KEY) || "[]");
    if (!Array.isArray(parsed)) return [];
    return parsed
      .filter(item => item && /^\\d{4}-\\d{2}-\\d{2}$/.test(item.date))
      .map(item => ({ date: item.date, rating: Math.max(1, Math.min(5, Number(item.rating) || 1)) }));
  } catch {
    return [];
  }
}

function saveEntries(entries) {
  const byDate = new Map();
  entries.forEach(item => byDate.set(item.date, item.rating));
  const clean = [...byDate.entries()]
    .sort(([a], [b]) => a.localeCompare(b))
    .map(([date, rating]) => ({ date, rating }));
  try {
    localStorage.setItem(KEY, JSON.stringify(clean));
  } catch {
    // The heatmap still renders if storage is temporarily unavailable.
  }
  return clean;
}

function setTodayRating(rating) {
  const today = localDate();
  const entries = loadEntries().filter(item => item.date !== today);
  entries.push({ date: today, rating });
  render(saveEntries(entries));
}

function currentStreak(entriesByDate) {
  let streak = 0;
  let cursor = new Date();
  while (entriesByDate.has(localDate(cursor))) {
    streak++;
    cursor = new Date(cursor.getTime() - DAY);
  }
  return streak;
}

function bestWeekday(entries) {
  const buckets = Array.from({ length: 7 }, () => ({ total: 0, count: 0 }));
  entries.forEach(item => {
    const day = parseDate(item.date).getDay();
    buckets[day].total += item.rating;
    buckets[day].count += 1;
  });
  let best = -1;
  let bestScore = 0;
  buckets.forEach((bucket, index) => {
    const score = bucket.count ? bucket.total / bucket.count : 0;
    if (score > bestScore) {
      best = index;
      bestScore = score;
    }
  });
  return best === -1 ? "Not enough history yet" : `${dowNames[best]} averages ${bestScore.toFixed(1)}/5`;
}

function render(entries = saveEntries(loadEntries())) {
  const byDate = new Map(entries.map(item => [item.date, item.rating]));
  const today = localDate();
  const todayRating = byDate.get(today);
  buttons.forEach(button => button.classList.toggle("active", Number(button.dataset.rating) === todayRating));

  todayStat.textContent = todayRating ? `Today: ${todayRating}/5 focus` : "Today: not rated yet";
  bestStat.textContent = `Best day: ${bestWeekday(entries)}`;
  streakStat.textContent = `${currentStreak(byDate)} day streak`;

  const end = new Date();
  const start = new Date(end.getTime() - (52 * 7 + end.getDay()) * DAY);
  heatmap.innerHTML = "";

  for (let row = 1; row <= 7; row++) {
    const label = document.createElement("div");
    label.className = "dow";
    label.style.gridColumn = "1";
    label.style.gridRow = String(row + 1);
    label.textContent = row % 2 === 0 ? dowNames[row - 1] : "";
    heatmap.appendChild(label);
  }

  let lastMonth = -1;
  for (let week = 0; week < 53; week++) {
    for (let day = 0; day < 7; day++) {
      const date = new Date(start.getTime() + (week * 7 + day) * DAY);
      const dateKey = localDate(date);
      if (day === 0 && date.getMonth() !== lastMonth) {
        lastMonth = date.getMonth();
        const month = document.createElement("div");
        month.className = "month";
        month.style.gridColumn = String(week + 2);
        month.style.gridRow = "1";
        month.textContent = monthNames[date.getMonth()];
        heatmap.appendChild(month);
      }
      const cell = document.createElement("div");
      const rating = byDate.get(dateKey);
      cell.className = `cell${rating ? ` level-${rating}` : ""}`;
      cell.style.gridColumn = String(week + 2);
      cell.style.gridRow = String(day + 2);
      cell.title = `${dateKey}: ${rating ? rating + "/5 focus" : "No rating"}`;
      heatmap.appendChild(cell);
    }
  }
}

buttons.forEach(button => {
  button.addEventListener("click", () => setTodayRating(Number(button.dataset.rating)));
});

render();
</script>
</body>
</html>
""";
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
