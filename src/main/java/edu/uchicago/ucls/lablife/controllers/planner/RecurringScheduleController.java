package edu.uchicago.ucls.lablife.controllers.planner;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import edu.uchicago.ucls.lablife.controllers.SharedSettingsDialog;
import edu.uchicago.ucls.lablife.controllers.SharedUiSettings;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.util.Duration;

import java.io.IOException;
import java.lang.reflect.Type;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.ResourceBundle;
import java.util.UUID;
import java.util.stream.Collectors;

public class RecurringScheduleController implements Initializable {

    @FXML private VBox             rootPane;
    @FXML private HBox             topHeaderBar;
    @FXML private Button           btnSettings;
    @FXML private Label            lblClock;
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
    @FXML private HBox             listPane;
    @FXML private ScrollPane       weekScrollPane;
    @FXML private HBox             weekContainer;

    private final List<RecurringScheduleBlock> blocks = new ArrayList<>();
    private RecurringScheduleBlock selectedBlock;
    private Runnable onBack;
    private Timeline clockTimeline;
    private boolean  weekMode = false;
    private int textSize = 12;
    private String accentColor = "#800000";

    private static final String DEFAULT_COLOR = "#800000";
    private static final String FX_BG        = "-fx-background-color: ";
    private static final String COLOR_WHITE  = "white";
    private static final Gson   GSON          = new GsonBuilder().setPrettyPrinting().create();
    public  static final Path   SAVE_FILE     = Paths.get(System.getProperty("user.home"), ".lablife", "recurring-blocks.json");

    private static final DateTimeFormatter TIME_FMT    = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter DISPLAY_FMT = DateTimeFormatter.ofPattern("h:mm a");

    // Ordered from most-specific to least — tried left-to-right on user input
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

    public void setOnBack(Runnable cb) { this.onBack = cb; }

    @FXML
    private void onBack() {
        if (clockTimeline != null) clockTimeline.stop();
        if (onBack != null) onBack.run();
    }

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        textSize = SharedUiSettings.getFontSize(textSize);
        accentColor = SharedUiSettings.getAccentColor(accentColor);
        applyTheme();
        cbSubject.getItems().addAll(PRESET_SUBJECTS);
        cpColor.setValue(Color.web(accentColor));
        loadFromDisk();
        renderBlocks();
        startClock();
    }

    @FXML
    private void onSettings() {
        SharedSettingsDialog.show("Schedule Settings - LabLife", "Customize LabLife", textSize, accentColor)
                .ifPresent(settings -> {
                    textSize = settings.fontSize();
                    accentColor = settings.accentColor();
                    SharedUiSettings.setFontSize(textSize);
                    SharedUiSettings.setAccentColor(accentColor);
                    applyTheme();
                    renderBlocks();
                });
    }

    private void applyTheme() {
        if (rootPane != null) {
            rootPane.setStyle("-fx-background-color: white; -fx-padding: 24; -fx-font-size: " + textSize + ";");
        }
        if (btnSettings != null) {
            btnSettings.setStyle("-fx-background-color: white; -fx-text-fill: " + accentColor + ";"
                    + "-fx-padding: 5 14; -fx-background-radius: 4;"
                    + "-fx-border-color: " + accentColor + "; -fx-border-radius: 4;"
                    + "-fx-cursor: hand; -fx-font-size: " + textSize + "; -fx-font-weight: bold;");
        }
    }

    // ── Time helpers ──────────────────────────────────────────────────────────

    static LocalTime parseTime(String raw) {
        if (raw == null || raw.isBlank()) return null;
        raw = raw.trim().toUpperCase();
        for (DateTimeFormatter fmt : PARSE_FMTS) {
            try { return LocalTime.parse(raw, fmt); }
            catch (DateTimeParseException ignored) { /* try next format */ }
        }
        return null;
    }

    static String fmt12h(String hhmm) {
        if (hhmm == null || hhmm.isBlank()) return "";
        try { return LocalTime.parse(hhmm, TIME_FMT).format(DISPLAY_FMT); }
        catch (Exception e) { return hhmm; }
    }

    // ── Clock ─────────────────────────────────────────────────────────────────

    private void startClock() {
        lblClock.setText(LocalTime.now().format(DISPLAY_FMT));
        clockTimeline = new Timeline(new KeyFrame(Duration.seconds(1), e -> {
            LocalTime now = LocalTime.now();
            lblClock.setText(now.format(DISPLAY_FMT));
            if (now.getSecond() == 0) renderBlocks();
        }));
        clockTimeline.setCycleCount(Timeline.INDEFINITE);
        clockTimeline.play();
    }

    // ── Active-block check ────────────────────────────────────────────────────

    private boolean isActive(RecurringScheduleBlock b) {
        try {
            if (b.days == null || !b.days.contains(LocalDate.now().getDayOfWeek().name())) return false;
            LocalTime now   = LocalTime.now();
            LocalTime start = LocalTime.parse(b.startTime, TIME_FMT);
            LocalTime end   = LocalTime.parse(b.endTime,   TIME_FMT);
            return !now.isBefore(start) && now.isBefore(end);
        } catch (Exception e) {
            return false;
        }
    }

    // ── View toggle ───────────────────────────────────────────────────────────

    @FXML
    private void onToggleView() {
        weekMode = !weekMode;
        renderBlocks();
    }

    private void renderBlocks() {
        if (weekMode) {
            listPane.setVisible(false);
            listPane.setManaged(false);
            weekScrollPane.setVisible(true);
            weekScrollPane.setManaged(true);
            renderWeeklyView();
        } else {
            weekScrollPane.setVisible(false);
            weekScrollPane.setManaged(false);
            listPane.setVisible(true);
            listPane.setManaged(true);
            renderListView();
        }
    }

    // ── List view ─────────────────────────────────────────────────────────────

    private void renderListView() {
        blocksContainer.getChildren().clear();
        String todayName = LocalDate.now().getDayOfWeek().name();
        List<RecurringScheduleBlock> todayBlocks = blocks.stream()
            .filter(b -> b.days != null && b.days.contains(todayName))
            .sorted(Comparator.comparing(b -> {
                try { return LocalTime.parse(b.startTime, TIME_FMT); }
                catch (Exception ex) { return LocalTime.MIDNIGHT; }
            }))
            .collect(Collectors.toList());

        if (todayBlocks.isEmpty()) {
            Label empty = new Label("No blocks today — add one or check the week view →");
            empty.setStyle("-fx-text-fill: #aaaaaa; -fx-font-style: italic; -fx-font-size: 12; -fx-padding: 12 0 0 0;");
            blocksContainer.getChildren().add(empty);
            return;
        }
        for (RecurringScheduleBlock b : todayBlocks) {
            blocksContainer.getChildren().add(buildBlockCard(b));
        }
    }

    private VBox buildBlockCard(RecurringScheduleBlock b) {
        String blockColor = (b.color != null && !b.color.isBlank()) ? b.color : DEFAULT_COLOR;
        boolean active   = isActive(b);
        boolean selected = (b == selectedBlock);
        double  height   = Math.max(72, durationMinutes(b) * 2.0);

        VBox card = new VBox(5);
        card.setPrefHeight(height);
        card.setMaxHeight(height);
        card.setPadding(new Insets(10, 12, 10, 14));

        if (active) {
            card.setStyle(FX_BG + blockColor + "; -fx-background-radius: 6; -fx-cursor: hand;");
        } else if (selected) {
            card.setStyle(
                FX_BG + COLOR_WHITE + ";" +
                "-fx-border-color: " + blockColor + ";" +
                "-fx-border-width: 2 2 2 6; -fx-background-radius: 3; -fx-cursor: hand;"
            );
        } else {
            card.setStyle(
                FX_BG + COLOR_WHITE + ";" +
                "-fx-border-color: #e0e0e0 #e0e0e0 #e0e0e0 " + blockColor + ";" +
                "-fx-border-width: 1 1 1 5; -fx-background-radius: 3; -fx-cursor: hand;"
            );
        }

        String titleColor = active ? COLOR_WHITE : "#222222";
        String metaColor  = active ? "rgba(255,255,255,0.85)" : "#666666";

        Label titleLbl = new Label(b.title != null ? b.title : "Untitled");
        titleLbl.setStyle("-fx-font-weight: bold; -fx-font-size: 13; -fx-text-fill: " + titleColor + "; -fx-wrap-text: true;");
        titleLbl.setMaxWidth(Double.MAX_VALUE);

        Label timeLbl = new Label(dayAbbreviation(b.days) + "  " + fmt12h(b.startTime) + "–" + fmt12h(b.endTime));
        timeLbl.setStyle("-fx-font-size: 11; -fx-text-fill: " + metaColor + ";");
        card.getChildren().addAll(titleLbl, timeLbl);

        if (b.subject != null && !b.subject.isBlank()) {
            Label sub = new Label(b.subject);
            sub.setStyle("-fx-font-size: 11; -fx-text-fill: " + metaColor + ";");
            card.getChildren().add(sub);
        }
        if (active) {
            Label nowLbl = new Label("● Now");
            nowLbl.setStyle("-fx-font-size: 10; -fx-text-fill: white; -fx-font-weight: bold;");
            card.getChildren().add(nowLbl);
        }

        card.setOnMouseClicked(e -> { selectedBlock = b; populateForm(b); renderBlocks(); });
        return card;
    }

    // ── Weekly view ───────────────────────────────────────────────────────────

    private void renderWeeklyView() {
        weekContainer.getChildren().clear();

        DayOfWeek[] days    = { DayOfWeek.SUNDAY, DayOfWeek.MONDAY, DayOfWeek.TUESDAY,
                                 DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY, DayOfWeek.SATURDAY };
        String[]    headers = { "Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat" };
        DayOfWeek   today   = LocalDate.now().getDayOfWeek();

        for (int i = 0; i < 7; i++) {
            final DayOfWeek dow = days[i];
            boolean isToday = today == dow;

            List<RecurringScheduleBlock> dayBlocks = blocks.stream()
                .filter(b -> b.days != null && b.days.contains(dow.name()))
                .sorted(Comparator.comparing(b -> {
                    try { return LocalTime.parse(b.startTime, TIME_FMT); }
                    catch (Exception ex) { return LocalTime.MIDNIGHT; }
                }))
                .collect(Collectors.toList());

            VBox col = new VBox(5);
            HBox.setHgrow(col, Priority.ALWAYS);
            col.setPadding(new Insets(8));
            col.setStyle(
                FX_BG + (isToday ? "#fff5f5" : COLOR_WHITE) + ";" +
                "-fx-border-color: #e8e8e8; -fx-border-width: 0 1 0 0;"
            );

            Label hdr = new Label(headers[i]);
            hdr.setMaxWidth(Double.MAX_VALUE);
            hdr.setStyle(
                "-fx-font-weight: bold; -fx-font-size: 12; -fx-padding: 0 0 4 0;" +
                (isToday ? "-fx-text-fill: #800000;" : "-fx-text-fill: #555555;")
            );
            col.getChildren().add(hdr);

            if (dayBlocks.isEmpty()) {
                Label none = new Label("—");
                none.setStyle("-fx-text-fill: #cccccc; -fx-font-size: 10;");
                col.getChildren().add(none);
            } else {
                for (RecurringScheduleBlock b : dayBlocks) {
                    col.getChildren().add(buildWeekCard(b));
                }
            }
            weekContainer.getChildren().add(col);
        }
    }

    private VBox buildWeekCard(RecurringScheduleBlock b) {
        String blockColor = (b.color != null && !b.color.isBlank()) ? b.color : DEFAULT_COLOR;
        boolean active = isActive(b);
        double  height = Math.max(44, durationMinutes(b) * 1.2);

        VBox card = new VBox(2);
        card.setPrefHeight(height);
        card.setMaxHeight(height);
        card.setMaxWidth(Double.MAX_VALUE);
        card.setPadding(new Insets(4, 6, 4, 8));

        if (active) {
            card.setStyle(FX_BG + blockColor + "; -fx-background-radius: 4; -fx-cursor: hand;");
        } else {
            card.setStyle(
                FX_BG + COLOR_WHITE + ";" +
                "-fx-border-color: #e0e0e0 #e0e0e0 #e0e0e0 " + blockColor + ";" +
                "-fx-border-width: 0.5 0.5 0.5 3; -fx-cursor: hand;"
            );
        }

        String titleColor = active ? COLOR_WHITE : "#333333";
        String metaColor  = active ? "rgba(255,255,255,0.85)" : "#777777";

        Label titleLbl = new Label(b.title != null ? b.title : "Untitled");
        titleLbl.setStyle("-fx-font-weight: bold; -fx-font-size: 10; -fx-text-fill: " + titleColor + "; -fx-wrap-text: true;");
        titleLbl.setMaxWidth(Double.MAX_VALUE);

        Label timeLbl = new Label(fmt12h(b.startTime) + "–" + fmt12h(b.endTime));
        timeLbl.setStyle("-fx-font-size: 9; -fx-text-fill: " + metaColor + ";");

        card.getChildren().addAll(titleLbl, timeLbl);
        // Clicking a week card exits week mode, selects that block, and opens the form
        card.setOnMouseClicked(e -> { weekMode = false; selectedBlock = b; populateForm(b); renderBlocks(); });
        return card;
    }

    // ── Shared helpers ────────────────────────────────────────────────────────

    private double durationMinutes(RecurringScheduleBlock b) {
        try {
            return java.time.Duration.between(
                LocalTime.parse(b.startTime, TIME_FMT),
                LocalTime.parse(b.endTime,   TIME_FMT)
            ).toMinutes();
        } catch (Exception e) { return 60; }
    }

    private String dayAbbreviation(List<String> days) {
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

    // ── CRUD handlers ─────────────────────────────────────────────────────────

    @FXML
    private void onSave() {
        RecurringScheduleBlock built = buildFromForm();
        if (built == null) return;
        if (selectedBlock != null) {
            selectedBlock.title     = built.title;
            selectedBlock.subject   = built.subject;
            selectedBlock.days      = built.days;
            selectedBlock.startTime = built.startTime;
            selectedBlock.endTime   = built.endTime;
            selectedBlock.color     = built.color;
            selectedBlock.notes     = built.notes;
            selectedBlock.room      = built.room;
        } else {
            built.id = UUID.randomUUID().toString();
            blocks.add(built);
        }
        saveToDisk();
        renderBlocks();
        clearForm();
    }

    @FXML
    private void onDelete() {
        if (selectedBlock == null) return;
        blocks.remove(selectedBlock);
        selectedBlock = null;
        saveToDisk();
        renderBlocks();
        clearForm();
    }

    @FXML
    private void onClear() {
        selectedBlock = null;
        clearForm();
        renderBlocks();
    }

    private RecurringScheduleBlock buildFromForm() {
        String title = tfTitle.getText().trim();
        if (title.isEmpty()) { showAlert("Please enter a title."); return null; }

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
        b.startTime = start.format(TIME_FMT);  // always stored as HH:mm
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

    private void populateForm(RecurringScheduleBlock b) {
        tfTitle.setText(b.title   != null ? b.title   : "");
        cbSubject.setValue(b.subject != null ? b.subject : "");
        tbSun.setSelected(b.days != null && b.days.contains(DayOfWeek.SUNDAY.name()));
        tbMon.setSelected(b.days != null && b.days.contains(DayOfWeek.MONDAY.name()));
        tbTue.setSelected(b.days != null && b.days.contains(DayOfWeek.TUESDAY.name()));
        tbWed.setSelected(b.days != null && b.days.contains(DayOfWeek.WEDNESDAY.name()));
        tbThu.setSelected(b.days != null && b.days.contains(DayOfWeek.THURSDAY.name()));
        tbFri.setSelected(b.days != null && b.days.contains(DayOfWeek.FRIDAY.name()));
        tbSat.setSelected(b.days != null && b.days.contains(DayOfWeek.SATURDAY.name()));
        tfStart.setText(fmt12h(b.startTime));
        tfEnd.setText(fmt12h(b.endTime));
        try {
            cpColor.setValue(b.color != null ? Color.web(b.color) : Color.web(DEFAULT_COLOR));
        } catch (Exception e) {
            cpColor.setValue(Color.web(DEFAULT_COLOR));
        }
        taNotes.setText(b.notes != null ? b.notes : "");
        tfRoom.setText(b.room != null ? b.room : "");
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

    // ── Persistence ───────────────────────────────────────────────────────────

    private void saveToDisk() {
        try {
            Files.createDirectories(SAVE_FILE.getParent());
            Files.writeString(SAVE_FILE, GSON.toJson(blocks));
        } catch (IOException e) { e.printStackTrace(); }
    }

    private void loadFromDisk() {
        if (!Files.exists(SAVE_FILE)) return;
        try {
            String json = Files.readString(SAVE_FILE);
            Type type = new TypeToken<List<RecurringScheduleBlock>>(){}.getType();
            List<RecurringScheduleBlock> loaded = GSON.fromJson(json, type);
            if (loaded != null) blocks.addAll(loaded);
        } catch (IOException e) { e.printStackTrace(); }
    }

    private void showAlert(String msg) {
        Alert alert = new Alert(Alert.AlertType.WARNING, msg, ButtonType.OK);
        alert.setHeaderText(null);
        alert.setTitle("LabLife");
        alert.showAndWait();
    }
}
