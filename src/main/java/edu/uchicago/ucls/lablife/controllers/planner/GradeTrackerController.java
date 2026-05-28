package edu.uchicago.ucls.lablife.controllers.planner;

import com.google.gson.reflect.TypeToken;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;
import javafx.scene.control.cell.TextFieldTableCell;

import java.io.IOException;
import java.lang.reflect.Type;
import java.net.URL;
import java.nio.file.Files;
import java.util.*;
import java.util.stream.Collectors;
import java.util.OptionalDouble;
import java.util.ResourceBundle;

public class GradeTrackerController implements Initializable {

    @FXML private TableView<AssignmentCompletionController.HomeworkItem> tableView;
    @FXML private TableColumn<AssignmentCompletionController.HomeworkItem, String> colTask;
    @FXML private TableColumn<AssignmentCompletionController.HomeworkItem, String> colSubject;
    @FXML private TableColumn<AssignmentCompletionController.HomeworkItem, String> colType;
    @FXML private TableColumn<AssignmentCompletionController.HomeworkItem, String> colDue;
    @FXML private TableColumn<AssignmentCompletionController.HomeworkItem, String> colScore;
    @FXML private TableColumn<AssignmentCompletionController.HomeworkItem, String> colLetter;
    @FXML private ComboBox<String> cmbSubject;
    @FXML private Label lblCount;
    @FXML private Label lblOverallAvg;
    @FXML private Label lblSubjectAvg;

    private Runnable onBack;
    private List<AssignmentCompletionController.HomeworkItem> allGraded = new ArrayList<>();

    public void setOnBack(Runnable onBack) { this.onBack = onBack; }

    @FXML private void onBack() { if (onBack != null) onBack.run(); }

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        tableView.setEditable(true);

        colTask.setCellValueFactory(c -> c.getValue().taskProperty());
        colSubject.setCellValueFactory(c -> c.getValue().subjectProperty());

        colType.setCellValueFactory(c -> {
            String t = c.getValue().type;
            return new javafx.beans.property.SimpleStringProperty(t != null ? t : "");
        });
        colDue.setCellValueFactory(c -> c.getValue().dueDateDisplayProperty());

        colScore.setCellFactory(TextFieldTableCell.forTableColumn());
        colScore.setCellValueFactory(c -> {
            Double s = c.getValue().gradeScore;
            return new javafx.beans.property.SimpleStringProperty(s != null ? String.valueOf(s) : "");
        });
        colScore.setOnEditCommit(e -> {
            String raw = e.getNewValue() == null ? "" : e.getNewValue().trim();
            AssignmentCompletionController.HomeworkItem item = e.getRowValue();
            if (raw.isEmpty()) {
                item.gradeScore = null;
            } else {
                try {
                    double v = Double.parseDouble(raw);
                    if (v >= 0 && v <= 100) item.gradeScore = v;
                } catch (NumberFormatException ex) { /* ignore bad input */ }
            }
            saveRecord(item);
            refreshStats();
            tableView.refresh();
        });

        colLetter.setCellFactory(TextFieldTableCell.forTableColumn());
        colLetter.setCellValueFactory(c -> {
            String l = c.getValue().gradeLetter;
            return new javafx.beans.property.SimpleStringProperty(l != null ? l : "");
        });
        colLetter.setOnEditCommit(e -> {
            String raw = e.getNewValue() == null ? "" : e.getNewValue().trim();
            AssignmentCompletionController.HomeworkItem item = e.getRowValue();
            item.gradeLetter = raw.isEmpty() ? null : raw;
            saveRecord(item);
            tableView.refresh();
        });

        loadGraded();
        populateSubjectCombo();
        refreshStats();

        cmbSubject.setOnAction(e -> applyFilter(cmbSubject.getValue()));
    }

    private void loadGraded() {
        allGraded.clear();
        if (!Files.exists(AssignmentCompletionController.SAVE_FILE)) return;
        try {
            String json = Files.readString(AssignmentCompletionController.SAVE_FILE);
            Type listType = new TypeToken<List<HomeworkRecord>>() {}.getType();
            List<HomeworkRecord> records = AssignmentCompletionController.GSON.fromJson(json, listType);
            if (records == null) return;
            records.stream()
                    .filter(r -> r.done)
                    .sorted(Comparator.comparing(
                            r -> r.dueDate != null ? r.dueDate : "",
                            Comparator.reverseOrder()))
                    .map(AssignmentCompletionController.HomeworkItem::fromRecord)
                    .forEach(allGraded::add);
        } catch (IOException ex) {
            ex.printStackTrace();
        }
        tableView.setItems(FXCollections.observableArrayList(allGraded));
    }

    private void populateSubjectCombo() {
        cmbSubject.getItems().clear();
        cmbSubject.getItems().add("All Subjects");
        allGraded.stream()
                .map(i -> i.subjectProperty().get())
                .filter(s -> s != null && !s.isBlank())
                .distinct()
                .sorted()
                .forEach(cmbSubject.getItems()::add);
        cmbSubject.setValue("All Subjects");
    }

    private void applyFilter(String subject) {
        if (subject == null || subject.equals("All Subjects")) {
            tableView.setItems(FXCollections.observableArrayList(allGraded));
        } else {
            ObservableList<AssignmentCompletionController.HomeworkItem> filtered =
                    allGraded.stream()
                            .filter(i -> subject.equals(i.subjectProperty().get()))
                            .collect(Collectors.toCollection(FXCollections::observableArrayList));
            tableView.setItems(filtered);
        }
        refreshStats();
    }

    private void refreshStats() {
        List<AssignmentCompletionController.HomeworkItem> visible = tableView.getItems();

        int total = visible.size();
        long graded = visible.stream().filter(i -> i.gradeScore != null).count();
        lblCount.setText(total + " completed assignment" + (total == 1 ? "" : "s") +
                " · " + graded + " graded");

        OptionalDouble avg = visible.stream()
                .filter(i -> i.gradeScore != null)
                .mapToDouble(i -> i.gradeScore)
                .average();
        lblOverallAvg.setText(avg.isPresent()
                ? String.format("Overall average: %.1f%%", avg.getAsDouble())
                : "Overall average: —");

        Map<String, Double> bySubject = visible.stream()
                .filter(i -> i.gradeScore != null
                        && i.subjectProperty().get() != null
                        && !i.subjectProperty().get().isBlank())
                .collect(Collectors.groupingBy(
                        i -> i.subjectProperty().get(),
                        Collectors.averagingDouble(i -> i.gradeScore)));

        if (bySubject.isEmpty()) {
            lblSubjectAvg.setText("");
        } else {
            String summary = bySubject.entrySet().stream()
                    .sorted(Map.Entry.comparingByKey())
                    .map(e -> e.getKey() + " " + String.format("%.0f", e.getValue()) + "%")
                    .collect(Collectors.joining(" · "));
            lblSubjectAvg.setText(summary);
        }
    }

    private void saveRecord(AssignmentCompletionController.HomeworkItem updated) {
        if (!Files.exists(AssignmentCompletionController.SAVE_FILE)) return;
        try {
            String json = Files.readString(AssignmentCompletionController.SAVE_FILE);
            Type listType = new TypeToken<List<HomeworkRecord>>() {}.getType();
            List<HomeworkRecord> records = AssignmentCompletionController.GSON.fromJson(json, listType);
            if (records == null) return;
            for (HomeworkRecord r : records) {
                if (updated.id != null && updated.id.equals(r.id)) {
                    r.gradeScore  = updated.gradeScore;
                    r.gradeLetter = updated.gradeLetter;
                    break;
                }
            }
            Files.writeString(AssignmentCompletionController.SAVE_FILE,
                    AssignmentCompletionController.GSON.toJson(records));
        } catch (IOException ex) {
            ex.printStackTrace();
        }
    }
}
