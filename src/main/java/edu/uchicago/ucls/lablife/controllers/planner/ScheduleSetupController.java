package edu.uchicago.ucls.lablife.controllers.planner;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;

import java.io.IOException;
import java.lang.reflect.Type;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.ResourceBundle;
import java.util.UUID;
import java.util.stream.Collectors;

public class ScheduleSetupController implements Initializable {

    @FXML private TextField        tfTitle;
    @FXML private ComboBox<String> cbSubject;
    @FXML private ToggleButton     tbSun;
    @FXML private ToggleButton     tbMon;
    @FXML private ToggleButton     tbTue;
    @FXML private ToggleButton     tbWed;
    @FXML private ToggleButton     tbThu;
    @FXML private ToggleButton     tbFri;
    @FXML private ToggleButton     tbSat;
    @FXML private TextField        tfStart;
    @FXML private TextField        tfEnd;
    @FXML private ColorPicker      cpColor;
    @FXML private TextField        tfRoom;
    @FXML private TextArea         taNotes;
    @FXML private VBox             blocksContainer;
    @FXML private Label            lblCount;

    private final List<RecurringScheduleBlock> blocks = new ArrayList<>();
    private Runnable onContinue;

    private static final String   DEFAULT_COLOR = "#800000";
    private static final Gson     GSON          = new GsonBuilder().setPrettyPrinting().create();
    public  static final Path     SETUP_MARKER  =
        Paths.get(System.getProperty("user.home"), ".lablife", "setup-complete");

    private static final DateTimeFormatter TIME_FMT    = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter DISPLAY_FMT = DateTimeFormatter.ofPattern("h:mm a");

    private static final DateTimeFormatter[] PARSE_FMTS = {
        DateTimeFormatter.ofPattern("h:mm a"),
        DateTimeFormatter.ofPattern("hh:mm a"),
        DateTimeFormatter.ofPattern("h:mma"),
        DateTimeFormatter.ofPattern("hh:mma"),
        DateTimeFormatter.ofPattern("h:mm"),
        DateTimeFormatter.ofPattern("H:mm"),
        DateTimeFormatter.ofPattern("HH:mm"),
    };

    private static final String[] PRESET_SUBJECTS = {
        "Math", "English", "Science", "History", "Computer Science",
        "Art", "Music", "PE", "Language", "Free Period"
    };

    public void setOnContinue(Runnable cb) { this.onContinue = cb; }

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        cbSubject.getItems().addAll(PRESET_SUBJECTS);
        cpColor.setValue(Color.web(DEFAULT_COLOR));
        loadExisting();
        renderBlocks();
    }

    private void loadExisting() {
        if (!Files.exists(RecurringScheduleController.SAVE_FILE)) return;
        try {
            String json = Files.readString(RecurringScheduleController.SAVE_FILE);
            Type type = new TypeToken<List<RecurringScheduleBlock>>(){}.getType();
            List<RecurringScheduleBlock> loaded = GSON.fromJson(json, type);
            if (loaded != null) blocks.addAll(loaded);
        } catch (IOException e) { e.printStackTrace(); }
    }

    @FXML
    private void onAddClass() {
        RecurringScheduleBlock b = buildFromForm();
        if (b == null) return;
        b.id = UUID.randomUUID().toString();
        blocks.add(b);
        saveToDisk();
        renderBlocks();
        clearForm();
    }

    @FXML
    private void onDone() {
        if (!tfTitle.getText().trim().isEmpty()) {
            RecurringScheduleBlock b = buildFromForm();
            if (b != null) {
                b.id = UUID.randomUUID().toString();
                blocks.add(b);
                saveToDisk();
            }
        }
        markSetupComplete();
        if (onContinue != null) onContinue.run();
    }

    @FXML
    private void onSkip() {
        saveToDisk(); // writes [] if empty
        markSetupComplete();
        if (onContinue != null) onContinue.run();
    }

    private void markSetupComplete() {
        try {
            Files.createDirectories(SETUP_MARKER.getParent());
            Files.writeString(SETUP_MARKER, "done");
        } catch (IOException e) { e.printStackTrace(); }
    }

    private void renderBlocks() {
        blocksContainer.getChildren().clear();
        if (lblCount != null) {
            int n = blocks.size();
            lblCount.setText(n == 0 ? "No classes added yet"
                : n + " class" + (n == 1 ? "" : "es") + " added");
        }
        for (RecurringScheduleBlock b : blocks) {
            blocksContainer.getChildren().add(buildMiniCard(b));
        }
    }

    private VBox buildMiniCard(RecurringScheduleBlock b) {
        String color = (b.color != null && !b.color.isBlank()) ? b.color : DEFAULT_COLOR;
        VBox card = new VBox(3);
        card.setPadding(new Insets(8, 12, 8, 14));
        card.setStyle(
            "-fx-background-color: white;" +
            "-fx-border-color: #e0e0e0 #e0e0e0 #e0e0e0 " + color + ";" +
            "-fx-border-width: 1 1 1 4; -fx-background-radius: 4; -fx-border-radius: 4;"
        );
        Label title = new Label(b.title != null ? b.title : "Untitled");
        title.setStyle("-fx-font-weight: bold; -fx-font-size: 13; -fx-text-fill: #222222;");
        Label meta = new Label(dayAbbrev(b.days) + "  " + fmt12h(b.startTime) + "–" + fmt12h(b.endTime)
            + (b.room != null && !b.room.isBlank() ? "  ·  Room " + b.room : ""));
        meta.setStyle("-fx-font-size: 11; -fx-text-fill: #666666;");
        card.getChildren().addAll(title, meta);
        return card;
    }

    private RecurringScheduleBlock buildFromForm() {
        String title = tfTitle.getText().trim();
        if (title.isEmpty()) { showAlert("Please enter a class name."); return null; }

        List<String> days = new ArrayList<>();
        if (tbSun.isSelected()) days.add(DayOfWeek.SUNDAY.name());
        if (tbMon.isSelected()) days.add(DayOfWeek.MONDAY.name());
        if (tbTue.isSelected()) days.add(DayOfWeek.TUESDAY.name());
        if (tbWed.isSelected()) days.add(DayOfWeek.WEDNESDAY.name());
        if (tbThu.isSelected()) days.add(DayOfWeek.THURSDAY.name());
        if (tbFri.isSelected()) days.add(DayOfWeek.FRIDAY.name());
        if (tbSat.isSelected()) days.add(DayOfWeek.SATURDAY.name());
        if (days.isEmpty()) { showAlert("Please select at least one day."); return null; }

        LocalTime start = parseTime(tfStart.getText());
        LocalTime end   = parseTime(tfEnd.getText());
        if (start == null || end == null) {
            showAlert("Enter times like \"9:30 AM\" or \"14:30\".");
            return null;
        }
        if (!end.isAfter(start)) { showAlert("End time must be after start time."); return null; }

        RecurringScheduleBlock b = new RecurringScheduleBlock();
        b.title     = title;
        b.subject   = cbSubject.getValue() != null ? cbSubject.getValue().trim() : "";
        b.days      = days;
        b.startTime = start.format(TIME_FMT);
        b.endTime   = end.format(TIME_FMT);
        Color c     = cpColor.getValue();
        b.color     = "#%02X%02X%02X".formatted(
            (int)(c.getRed()   * 255),
            (int)(c.getGreen() * 255),
            (int)(c.getBlue()  * 255));
        b.notes     = taNotes.getText().trim();
        b.room      = tfRoom.getText().trim();
        return b;
    }

    private void clearForm() {
        tfTitle.clear();
        cbSubject.setValue(null);
        tbSun.setSelected(false);
        tbMon.setSelected(false);
        tbTue.setSelected(false);
        tbWed.setSelected(false);
        tbThu.setSelected(false);
        tbFri.setSelected(false);
        tbSat.setSelected(false);
        tfStart.clear();
        tfEnd.clear();
        cpColor.setValue(Color.web(DEFAULT_COLOR));
        taNotes.clear();
        tfRoom.clear();
    }

    private void saveToDisk() {
        try {
            Files.createDirectories(RecurringScheduleController.SAVE_FILE.getParent());
            Files.writeString(RecurringScheduleController.SAVE_FILE, GSON.toJson(blocks));
        } catch (IOException e) { e.printStackTrace(); }
    }

    private LocalTime parseTime(String raw) {
        if (raw == null || raw.isBlank()) return null;
        raw = raw.trim().toUpperCase();
        for (DateTimeFormatter fmt : PARSE_FMTS) {
            try { return LocalTime.parse(raw, fmt); }
            catch (DateTimeParseException ignored) {}
        }
        return null;
    }

    private String fmt12h(String hhmm) {
        if (hhmm == null || hhmm.isBlank()) return "";
        try { return LocalTime.parse(hhmm, TIME_FMT).format(DISPLAY_FMT); }
        catch (Exception e) { return hhmm; }
    }

    private String dayAbbrev(List<String> days) {
        if (days == null) return "";
        return days.stream().map(d -> switch (d) {
            case "SUNDAY"    -> "Su";
            case "MONDAY"    -> "M";
            case "TUESDAY"   -> "Tu";
            case "WEDNESDAY" -> "W";
            case "THURSDAY"  -> "Th";
            case "FRIDAY"    -> "F";
            case "SATURDAY"  -> "Sa";
            default          -> d;
        }).collect(Collectors.joining(""));
    }

    private void showAlert(String msg) {
        Alert alert = new Alert(Alert.AlertType.WARNING, msg, ButtonType.OK);
        alert.setHeaderText(null);
        alert.setTitle("LabLife");
        alert.showAndWait();
    }
}
