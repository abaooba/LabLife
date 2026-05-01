package edu.uchicago.ucls.lablife.controllers.planner;

import com.google.gson.reflect.TypeToken;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.effect.DropShadow;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;

import java.io.IOException;
import java.lang.reflect.Type;
import java.net.URL;
import java.nio.file.Files;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.ResourceBundle;
import java.util.stream.Collectors;

public class AssignmentNotesController implements Initializable {

    private enum Filter { ALL, WEEK }

    @FXML private Label  lblSummary;
    @FXML private VBox   listBox;
    @FXML private Button btnFilterAll;
    @FXML private Button btnFilterWeek;

    private Runnable onBack;
    private Filter   filter = Filter.ALL;

    private static final DateTimeFormatter DISPLAY_FMT =
            DateTimeFormatter.ofPattern("EEE, MMM d");

    public void setOnBack(Runnable callback) { this.onBack = callback; }

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        styleFilterButtons();
        refresh();
    }

    @FXML private void onBack()      { if (onBack != null) onBack.run(); }
    @FXML private void onShowAll()   { filter = Filter.ALL;  styleFilterButtons(); refresh(); }
    @FXML private void onShowWeek()  { filter = Filter.WEEK; styleFilterButtons(); refresh(); }

    private void styleFilterButtons() {
        String base =
                "-fx-background-radius: 16; -fx-border-radius: 16;"
              + "-fx-padding: 7 16; -fx-cursor: hand; -fx-font-size: 12;";
        String activeStyle = base
              + "-fx-background-color: #800000; -fx-text-fill: white; -fx-font-weight: bold;"
              + "-fx-border-color: #800000; -fx-border-width: 1;";
        String inactiveStyle = base
              + "-fx-background-color: white; -fx-text-fill: #7a5050;"
              + "-fx-border-color: #e6d4d4; -fx-border-width: 1;";

        btnFilterAll.setStyle(filter == Filter.ALL ? activeStyle : inactiveStyle);
        btnFilterWeek.setStyle(filter == Filter.WEEK ? activeStyle : inactiveStyle);
    }

    // ── Rendering ────────────────────────────────────────────────────────────

    private void refresh() {
        listBox.getChildren().clear();

        List<HomeworkRecord> all = loadAssignments();
        LocalDate today = LocalDate.now();

        List<HomeworkRecord> visible = all.stream()
                .filter(r -> {
                    if (filter == Filter.ALL) return true;
                    if (r.dueDate == null || r.dueDate.isBlank()) return false;
                    LocalDate d = LocalDate.parse(r.dueDate);
                    return !d.isBefore(today) && !d.isAfter(today.plusDays(7));
                })
                .sorted(Comparator.comparing(
                        (HomeworkRecord r) -> r.dueDate != null ? r.dueDate : "9999-99-99"))
                .collect(Collectors.toList());

        long withNotes = visible.stream()
                .filter(r -> r.description != null && !r.description.isBlank())
                .count();
        String scope = (filter == Filter.WEEK) ? "in the next 7 days" : "total";
        lblSummary.setText(visible.size() + " assignment"
                + (visible.size() == 1 ? "" : "s") + " " + scope
                + "  ·  " + withNotes + " with notes");

        if (visible.isEmpty()) {
            listBox.getChildren().add(buildEmptyState());
            return;
        }

        for (HomeworkRecord r : visible) {
            listBox.getChildren().add(buildNoteCard(r, today));
        }
    }

    private VBox buildEmptyState() {
        VBox box = new VBox(8);
        box.setAlignment(Pos.CENTER);
        box.setPadding(new Insets(60, 20, 60, 20));
        box.setStyle("-fx-background-color: white; -fx-background-radius: 8;"
                + "-fx-border-color: #ececec; -fx-border-radius: 8; -fx-border-width: 1;");

        Label icon = new Label("✎");
        icon.setStyle("-fx-font-size: 38; -fx-text-fill: #c8a8a8;");

        Label title = new Label(filter == Filter.WEEK
                ? "Nothing due in the next 7 days"
                : "No assignments yet");
        title.setStyle("-fx-font-size: 16; -fx-font-weight: bold; -fx-text-fill: #444444;");

        Label sub = new Label("Add assignments from the calendar to see their notes here.");
        sub.setStyle("-fx-font-size: 12; -fx-text-fill: #999999;");

        box.getChildren().addAll(icon, title, sub);
        return box;
    }

    private VBox buildNoteCard(HomeworkRecord r, LocalDate today) {
        String color = (r.color != null && !r.color.isBlank()) ? r.color : "#800000";

        VBox card = new VBox(10);
        card.setPadding(new Insets(18, 22, 18, 22));
        card.setStyle("-fx-background-color: white;"
                + "-fx-background-radius: 10;"
                + "-fx-border-color: #ececec " + color + " #ececec " + color + ";"
                + "-fx-border-width: 1 1 1 5;"
                + "-fx-border-radius: 10;");
        DropShadow shadow = new DropShadow();
        shadow.setColor(Color.rgb(80, 0, 0, 0.08));
        shadow.setRadius(10);
        shadow.setOffsetY(2);
        card.setEffect(shadow);

        HBox topRow = new HBox(12, buildTitleBlock(r, color), buildDueBlock(r, today));
        topRow.setAlignment(Pos.TOP_LEFT);

        card.getChildren().addAll(topRow, buildNotesPanel(r, color));

        if (r.done) {
            Label status = new Label("✓ Completed");
            status.setStyle("-fx-font-size: 11; -fx-text-fill: #4a8c4a; -fx-font-weight: bold;");
            HBox footer = new HBox(status);
            footer.setAlignment(Pos.CENTER_LEFT);
            card.getChildren().add(footer);
        }

        return card;
    }

    private VBox buildTitleBlock(HomeworkRecord r, String color) {
        VBox titleBlock = new VBox(4);
        HBox.setHgrow(titleBlock, Priority.ALWAYS);

        Label title = new Label(r.task != null && !r.task.isBlank() ? r.task : "Untitled");
        title.setStyle("-fx-font-size: 16; -fx-font-weight: bold; -fx-text-fill: #222222;"
                + "-fx-wrap-text: true;");
        title.setMaxWidth(Double.MAX_VALUE);
        titleBlock.getChildren().add(title);

        HBox metaRow = new HBox(8);
        metaRow.setAlignment(Pos.CENTER_LEFT);
        if (r.type != null && !r.type.isBlank()) {
            Label badge = new Label(r.type);
            badge.setStyle("-fx-background-color: " + color + "; -fx-text-fill: white;"
                    + "-fx-font-size: 10; -fx-font-weight: bold;"
                    + "-fx-padding: 2 9; -fx-background-radius: 10;");
            metaRow.getChildren().add(badge);
        }
        if (r.subject != null && !r.subject.isBlank()) {
            Label subj = new Label(r.subject);
            subj.setStyle("-fx-font-size: 12; -fx-text-fill: #666666;");
            metaRow.getChildren().add(subj);
        }
        if (!metaRow.getChildren().isEmpty()) titleBlock.getChildren().add(metaRow);

        return titleBlock;
    }

    private VBox buildDueBlock(HomeworkRecord r, LocalDate today) {
        VBox dueBlock = new VBox(2);
        dueBlock.setAlignment(Pos.TOP_RIGHT);

        if (r.dueDate == null || r.dueDate.isBlank()) {
            Label noDue = new Label("No due date");
            noDue.setStyle("-fx-font-size: 11; -fx-text-fill: #aaaaaa; -fx-font-style: italic;");
            dueBlock.getChildren().add(noDue);
            return dueBlock;
        }

        LocalDate due = LocalDate.parse(r.dueDate);
        String dueColor = dueColorFor(due, today);

        Label dueLabel = new Label(due.format(DISPLAY_FMT));
        dueLabel.setStyle("-fx-font-size: 12; -fx-font-weight: bold;"
                + "-fx-text-fill: " + dueColor + ";");

        Label rel = new Label(relativeLabel(today, due));
        rel.setStyle("-fx-font-size: 10; -fx-text-fill: " + dueColor + ";"
                + "-fx-font-style: italic;");

        dueBlock.getChildren().addAll(dueLabel, rel);
        return dueBlock;
    }

    private VBox buildNotesPanel(HomeworkRecord r, String color) {
        boolean hasNotes = r.description != null && !r.description.isBlank();
        VBox notesPanel = new VBox(6);
        notesPanel.setPadding(new Insets(12, 14, 12, 14));

        if (hasNotes) {
            notesPanel.setStyle("-fx-background-color: #fbf7f7;"
                    + "-fx-background-radius: 6;"
                    + "-fx-border-color: #f0e3e3; -fx-border-radius: 6; -fx-border-width: 1;");
            Label notesHeader = new Label("NOTES");
            notesHeader.setStyle("-fx-font-size: 9; -fx-font-weight: bold;"
                    + "-fx-text-fill: " + color + "; -fx-letter-spacing: 0.1em;");
            Label body = new Label(r.description);
            body.setStyle("-fx-font-size: 13; -fx-text-fill: #3a3a3a;"
                    + "-fx-wrap-text: true; -fx-line-spacing: 2;");
            body.setMaxWidth(Double.MAX_VALUE);
            notesPanel.getChildren().addAll(notesHeader, body);
        } else {
            notesPanel.setStyle("-fx-background-color: #fafafa;"
                    + "-fx-background-radius: 6;"
                    + "-fx-border-color: #ececec; -fx-border-radius: 6;"
                    + "-fx-border-width: 1; -fx-border-style: dashed;");
            Label empty = new Label("No notes added for this assignment.");
            empty.setStyle("-fx-font-size: 12; -fx-text-fill: #aaaaaa; -fx-font-style: italic;");
            notesPanel.getChildren().add(empty);
        }
        return notesPanel;
    }

    private String dueColorFor(LocalDate due, LocalDate today) {
        if (due.isBefore(today)) return "#c0392b";
        if (!due.isAfter(today.plusDays(2))) return "#b8860b";
        return "#666666";
    }

    private String relativeLabel(LocalDate today, LocalDate due) {
        long days = today.until(due).getDays();
        if (days == 0)  return "Today";
        if (days == 1)  return "Tomorrow";
        if (days == -1) return "Yesterday";
        if (days > 1)   return "in " + days + " days";
        return Math.abs(days) + " days ago";
    }

    // ── Data ─────────────────────────────────────────────────────────────────

    private List<HomeworkRecord> loadAssignments() {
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
}
