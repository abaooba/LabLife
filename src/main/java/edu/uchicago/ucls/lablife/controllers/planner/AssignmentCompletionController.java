package edu.uchicago.ucls.lablife.controllers.planner;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import javafx.application.Platform;
import javafx.beans.property.*;
import javafx.beans.value.ChangeListener;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;
import javafx.scene.control.cell.CheckBoxTableCell;

import java.io.IOException;
import java.lang.reflect.Type;
import java.net.URL;
import java.nio.file.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.ResourceBundle;
import java.util.UUID;

public class AssignmentCompletionController implements Initializable {

    @FXML private TextField tfSubject;
    @FXML private TextField tfTask;
    @FXML private DatePicker dpDueDate;
    @FXML private TableView<HomeworkItem> tableView;
    @FXML private TableColumn<HomeworkItem, Boolean> colDone;
    @FXML private TableColumn<HomeworkItem, String>  colSubject;
    @FXML private TableColumn<HomeworkItem, String>  colTask;
    @FXML private TableColumn<HomeworkItem, String>  colDue;

    private final ObservableList<HomeworkItem> items = FXCollections.observableArrayList();
    private Runnable onBack;

    public static final Gson GSON      = new GsonBuilder().setPrettyPrinting().create();
    public static final Path SAVE_FILE = Paths.get(System.getProperty("user.home"), ".lablife", "homework.json");

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        tableView.setEditable(true);

        colDone.setCellValueFactory(c -> c.getValue().doneProperty());
        colDone.setCellFactory(CheckBoxTableCell.forTableColumn(colDone));
        colDone.setEditable(true);

        colSubject.setCellValueFactory(c -> c.getValue().subjectProperty());
        colTask.setCellValueFactory(c -> c.getValue().taskProperty());
        colDue.setCellValueFactory(c -> c.getValue().dueDateDisplayProperty());

        // Fade out completed rows; right-click to delete
        tableView.setRowFactory(tv -> new TableRow<HomeworkItem>() {
            private HomeworkItem bound;
            private final ChangeListener<Boolean> listener = (obs, o, n) -> applyStyle(n);

            {
                MenuItem deleteItem = new MenuItem("Delete");
                deleteItem.setOnAction(e -> {
                    HomeworkItem rowItem = getItem();
                    if (rowItem != null) {
                        items.remove(rowItem);
                        saveToDisk();
                    }
                });
                setContextMenu(new ContextMenu(deleteItem));
            }

            @Override
            protected void updateItem(HomeworkItem item, boolean empty) {
                if (bound != null) bound.doneProperty().removeListener(listener);
                super.updateItem(item, empty);
                bound = (!empty && item != null) ? item : null;
                if (bound != null) {
                    bound.doneProperty().addListener(listener);
                    applyStyle(bound.doneProperty().get());
                } else {
                    setStyle("");
                }
            }

            private void applyStyle(boolean done) {
                setStyle(done ? "-fx-opacity: 0.4;" : "");
            }
        });

        tableView.setItems(items);
        loadFromDisk();
    }

    private void attachCompletionHandler(HomeworkItem item) {
        item.doneProperty().addListener((obs, wasDone, isDone) -> {
            if (Boolean.TRUE.equals(isDone)) {
                Platform.runLater(() -> {
                    items.remove(item);
                    saveToDisk();
                });
            } else {
                saveToDisk();
            }
        });
    }

    public void setOnBack(Runnable callback) {
        this.onBack = callback;
    }

    @FXML
    private void onBack() {
        if (onBack != null) onBack.run();
    }

    @FXML
    private void onAdd() {
        String task = tfTask.getText().trim();
        if (task.isEmpty()) return;
        LocalDate due = dpDueDate.getValue();
        if (due != null && due.isBefore(LocalDate.now())) {
            Alert alert = new Alert(Alert.AlertType.WARNING,
                "That due date is already in the past. The assignment will go straight to the Overdue pane.",
                ButtonType.OK);
            alert.setHeaderText(null);
            alert.setTitle("LabLife");
            alert.showAndWait();
            return;
        }
        HomeworkItem item = new HomeworkItem(tfSubject.getText().trim(), task, due);
        item.id = UUID.randomUUID().toString();
        attachCompletionHandler(item);
        items.add(item);
        tfSubject.clear();
        tfTask.clear();
        dpDueDate.setValue(null);
        saveToDisk();
    }

    // ── Persistence ───────────────────────────────────────────────────────────

    private void saveToDisk() {
        List<HomeworkRecord> records = new ArrayList<>();
        for (HomeworkItem item : items) records.add(item.toRecord());
        try {
            Files.createDirectories(SAVE_FILE.getParent());
            Files.writeString(SAVE_FILE, GSON.toJson(records));
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private void loadFromDisk() {
        if (!Files.exists(SAVE_FILE)) return;
        try {
            String json = Files.readString(SAVE_FILE);
            Type type = new TypeToken<List<HomeworkRecord>>(){}.getType();
            List<HomeworkRecord> records = GSON.fromJson(json, type);
            if (records == null) return;
            LocalDate today = LocalDate.now();
            boolean removedCompleted = false;
            for (HomeworkRecord r : records) {
                if (r.done) {
                    removedCompleted = true;
                    continue;
                }
                if (isOverdue(r, today)) continue;
                HomeworkItem item = HomeworkItem.fromRecord(r);
                attachCompletionHandler(item);
                items.add(item);
            }
            if (removedCompleted) saveToDisk();
            items.sort(java.util.Comparator.comparing(
                item -> { String d = item.toRecord().dueDate; return d != null ? d : ""; }
            ));
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private static boolean isOverdue(HomeworkRecord r, LocalDate today) {
        if (r.dueDate == null || r.dueDate.isBlank()) return false;
        try {
            return LocalDate.parse(r.dueDate).isBefore(today);
        } catch (Exception e) {
            return false;
        }
    }

    // ── Data model ────────────────────────────────────────────────────────────

    public static class HomeworkItem {
        private static final DateTimeFormatter DISPLAY_FMT = DateTimeFormatter.ofPattern("MMM d, yyyy");

        private final BooleanProperty done           = new SimpleBooleanProperty(false);
        private final StringProperty  subject        = new SimpleStringProperty("");
        private final StringProperty  task           = new SimpleStringProperty("");
        private final StringProperty  dueDateDisplay = new SimpleStringProperty("—");
        private String isoDate;
        private String color;
        String type;
        private String description;
        String id;
        Double gradeScore;
        String gradeLetter;

        public HomeworkItem(String subject, String task, LocalDate dueDate) {
            this.subject.set(subject);
            this.task.set(task);
            if (dueDate != null) {
                this.isoDate = dueDate.toString();
                this.dueDateDisplay.set(dueDate.format(DISPLAY_FMT));
            }
        }

        static HomeworkItem fromRecord(HomeworkRecord r) {
            HomeworkItem item = new HomeworkItem("", "", null);
            item.id          = r.id;
            item.done.set(r.done);
            item.subject.set(r.subject != null ? r.subject : "");
            item.task.set(r.task != null ? r.task : "");
            item.isoDate     = r.dueDate;
            item.dueDateDisplay.set(r.dueDateDisplay != null ? r.dueDateDisplay : "—");
            item.color       = r.color;
            item.type        = r.type;
            item.description = r.description;
            item.gradeScore  = r.gradeScore;
            item.gradeLetter = r.gradeLetter;
            return item;
        }

        HomeworkRecord toRecord() {
            HomeworkRecord r = new HomeworkRecord();
            r.id             = id;
            r.done           = done.get();
            r.subject        = subject.get();
            r.task           = task.get();
            r.dueDate        = isoDate;
            r.dueDateDisplay = dueDateDisplay.get();
            r.color          = color;
            r.type           = type;
            r.description    = description;
            r.gradeScore     = gradeScore;
            r.gradeLetter    = gradeLetter;
            return r;
        }

        public BooleanProperty doneProperty()           { return done; }
        public StringProperty  subjectProperty()        { return subject; }
        public StringProperty  taskProperty()           { return task; }
        public StringProperty  dueDateDisplayProperty() { return dueDateDisplay; }
    }
}
