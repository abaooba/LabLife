package edu.uchicago.ucls.lablife.controllers.planner;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import edu.uchicago.ucls.lablife.App;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Stage;

import java.io.IOException;
import java.lang.reflect.Type;
import java.net.URL;
import java.nio.file.*;
import java.util.*;

public class ScheduleController implements Initializable {

    @FXML private BorderPane rootPane;

    // ── Schedule list ────────────────────────────────────────────────────────
    @FXML private VBox periodList;

    // ── Add-class form ───────────────────────────────────────────────────────
    @FXML private TextField txtPeriod;
    @FXML private TextField txtSubject;
    @FXML private TextField txtTeacher;
    @FXML private TextField txtRoom;
    @FXML private TextField txtStart;
    @FXML private TextField txtEnd;
    @FXML private HBox      dayButtonBox;
    @FXML private HBox      colorButtonBox;
    @FXML private Label     lblError;

    static final Gson GSON =
            new GsonBuilder().setPrettyPrinting().create();
    static final Path SAVE_FILE =
            Paths.get(System.getProperty("user.home"), ".lablife", "schedule.json");

    private static final String[] DAYS   = {"MON", "TUE", "WED", "THU", "FRI"};
    private static final String[] COLORS = {
        "#800000", "#1565C0", "#2E7D32", "#BF360C",
        "#6A1B9A", "#00695C", "#AD1457", "#37474F"
    };

    private final Set<String> selectedDays = new LinkedHashSet<>();
    private String selectedColor = COLORS[0];

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        buildDayToggles();
        buildColorPicker();
        renderPeriods();
    }

    // ── Form initialization ──────────────────────────────────────────────────

    private void buildDayToggles() {
        for (String day : DAYS) {
            Button btn = new Button(day);
            btn.setStyle(dayStyle(false));
            btn.setOnAction(e -> {
                if (selectedDays.contains(day)) selectedDays.remove(day);
                else selectedDays.add(day);
                btn.setStyle(dayStyle(selectedDays.contains(day)));
            });
            dayButtonBox.getChildren().add(btn);
        }
    }

    private void buildColorPicker() {
        colorButtonBox.getChildren().clear();
        for (String hex : COLORS) {
            Button btn = new Button();
            btn.setPrefSize(22, 22);
            btn.setMaxSize(22, 22);
            btn.setMinSize(22, 22);
            btn.setUserData(hex);
            btn.setStyle(colorDotStyle(hex, hex.equals(selectedColor)));
            btn.setOnAction(e -> {
                selectedColor = hex;
                colorButtonBox.getChildren().forEach(n -> {
                    if (n instanceof Button) {
                        Button b = (Button) n;
                        if (b.getUserData() instanceof String) {
                            String c = (String) b.getUserData();
                            b.setStyle(colorDotStyle(c, c.equals(hex)));
                        }
                    }
                });
            });
            colorButtonBox.getChildren().add(btn);
        }
    }

    // ── Add handler ──────────────────────────────────────────────────────────

    @FXML
    private void onAdd() {
        String period  = txtPeriod.getText().trim();
        String subject = txtSubject.getText().trim();
        if (period.isEmpty() || subject.isEmpty()) {
            lblError.setText("Period name and subject are required.");
            return;
        }
        lblError.setText("");

        ScheduleRecord r = new ScheduleRecord();
        r.id        = UUID.randomUUID().toString();
        r.period    = period;
        r.subject   = subject;
        r.teacher   = txtTeacher.getText().trim();
        r.room      = txtRoom.getText().trim();
        r.startTime = txtStart.getText().trim();
        r.endTime   = txtEnd.getText().trim();
        r.days      = new ArrayList<>(selectedDays);
        r.color     = selectedColor;

        List<ScheduleRecord> records = new ArrayList<>(loadFromDisk());
        records.add(r);
        saveToDisk(records);
        renderPeriods();
        clearForm();
    }

    // ── Rendering ────────────────────────────────────────────────────────────

    private void renderPeriods() {
        periodList.getChildren().clear();
        List<ScheduleRecord> records = loadFromDisk();
        if (records.isEmpty()) {
            Label empty = new Label("No classes added yet.");
            empty.setStyle("-fx-font-size: 13; -fx-text-fill: #999999; -fx-padding: 12 0 0 4;");
            periodList.getChildren().add(empty);
            return;
        }
        for (ScheduleRecord r : records)
            periodList.getChildren().add(buildCard(r));
    }

    private HBox buildCard(ScheduleRecord r) {
        String color = (r.color != null && !r.color.isBlank()) ? r.color : "#800000";

        HBox card = new HBox();
        card.setStyle("-fx-background-color: white;"
                + "-fx-border-color: #e0e0e0 #e0e0e0 #e0e0e0 " + color + ";"
                + "-fx-border-width: 1 1 1 4;"
                + "-fx-background-radius: 3;");

        VBox info = new VBox(3);
        info.setPadding(new Insets(10, 12, 10, 12));
        HBox.setHgrow(info, Priority.ALWAYS);

        Label lblPeriod = new Label(r.period);
        lblPeriod.setStyle("-fx-font-size: 13; -fx-font-weight: bold; -fx-text-fill: #222222;");

        Label lblSubject = new Label(r.subject);
        lblSubject.setStyle("-fx-font-size: 12; -fx-text-fill: #444444;");

        info.getChildren().addAll(lblPeriod, lblSubject);

        StringBuilder meta = new StringBuilder();
        if (r.startTime != null && !r.startTime.isBlank()) {
            meta.append(r.startTime);
            if (r.endTime != null && !r.endTime.isBlank()) meta.append(" – ").append(r.endTime);
        }
        if (r.teacher != null && !r.teacher.isBlank()) {
            if (meta.length() > 0) meta.append("  ·  ");
            meta.append(r.teacher);
        }
        if (r.room != null && !r.room.isBlank()) {
            if (meta.length() > 0) meta.append("  ·  ");
            meta.append("Rm ").append(r.room);
        }
        if (meta.length() > 0) {
            Label lblMeta = new Label(meta.toString());
            lblMeta.setStyle("-fx-font-size: 11; -fx-text-fill: #777777;");
            info.getChildren().add(lblMeta);
        }

        if (r.days != null && !r.days.isEmpty()) {
            HBox pills = new HBox(4);
            pills.setPadding(new Insets(5, 0, 0, 0));
            for (String day : r.days) {
                Label pill = new Label(day);
                pill.setStyle("-fx-background-color: " + color + "; -fx-text-fill: white;"
                        + "-fx-font-size: 9; -fx-padding: 2 6; -fx-background-radius: 3;");
                pills.getChildren().add(pill);
            }
            info.getChildren().add(pills);
        }

        Button del = new Button("×");
        del.setStyle(delStyle(false));
        del.setOnMouseEntered(e -> del.setStyle(delStyle(true)));
        del.setOnMouseExited(e  -> del.setStyle(delStyle(false)));
        del.setOnAction(e -> {
            List<ScheduleRecord> records = new ArrayList<>(loadFromDisk());
            records.removeIf(rec -> r.id.equals(rec.id));
            saveToDisk(records);
            renderPeriods();
        });

        VBox delWrap = new VBox(del);
        delWrap.setAlignment(Pos.TOP_CENTER);
        delWrap.setPadding(new Insets(4, 4, 0, 0));

        card.getChildren().addAll(info, delWrap);
        return card;
    }

    // ── Form helpers ─────────────────────────────────────────────────────────

    private void clearForm() {
        txtPeriod.clear();
        txtSubject.clear();
        txtTeacher.clear();
        txtRoom.clear();
        txtStart.clear();
        txtEnd.clear();
        selectedDays.clear();
        dayButtonBox.getChildren().forEach(n -> {
            if (n instanceof Button) ((Button) n).setStyle(dayStyle(false));
        });
        selectedColor = COLORS[0];
        colorButtonBox.getChildren().forEach(n -> {
            if (n instanceof Button) {
                Button b = (Button) n;
                if (b.getUserData() instanceof String) {
                    String c = (String) b.getUserData();
                    b.setStyle(colorDotStyle(c, c.equals(COLORS[0])));
                }
            }
        });
    }

    // ── Navigation ───────────────────────────────────────────────────────────

    @FXML
    private void onOpenDashboard() {
        navigate("fxml/planner/today-dashboard.fxml", "LabLife — Today's Overview", 900, 640);
    }

    @FXML
    private void onOpenPlanner() {
        navigate("fxml/planner-view.fxml", "LabLife — Academic Planner", 1100, 720);
    }

    private void navigate(String fxml, String title, int w, int h) {
        try {
            Parent root = FXMLLoader.load(App.class.getResource(fxml));
            Stage stage = (Stage) rootPane.getScene().getWindow();
            stage.setScene(new Scene(root, w, h));
            stage.setTitle(title);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    // ── Persistence ──────────────────────────────────────────────────────────

    private List<ScheduleRecord> loadFromDisk() {
        if (!Files.exists(SAVE_FILE)) return List.of();
        try {
            String json = Files.readString(SAVE_FILE);
            Type type = new TypeToken<List<ScheduleRecord>>(){}.getType();
            List<ScheduleRecord> records = GSON.fromJson(json, type);
            return records != null ? records : List.of();
        } catch (IOException e) {
            return List.of();
        }
    }

    private void saveToDisk(List<ScheduleRecord> records) {
        try {
            Files.createDirectories(SAVE_FILE.getParent());
            Files.writeString(SAVE_FILE, GSON.toJson(records));
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    // ── Style constants ───────────────────────────────────────────────────────

    private static String dayStyle(boolean selected) {
        return selected
            ? "-fx-background-color: #800000; -fx-text-fill: white;"
              + "-fx-font-size: 11; -fx-font-weight: bold;"
              + "-fx-padding: 4 8; -fx-background-radius: 4; -fx-cursor: hand;"
            : "-fx-background-color: #eeeeee; -fx-text-fill: #555555;"
              + "-fx-font-size: 11; -fx-padding: 4 8;"
              + "-fx-background-radius: 4; -fx-cursor: hand;";
    }

    private static String colorDotStyle(String hex, boolean selected) {
        return "-fx-background-color: " + hex + "; -fx-background-radius: 50%; -fx-cursor: hand;"
             + (selected ? "-fx-border-color: #333333; -fx-border-radius: 50%; -fx-border-width: 2;" : "");
    }

    private static String delStyle(boolean hovered) {
        return "-fx-background-color: transparent; -fx-font-size: 16; -fx-cursor: hand;"
             + "-fx-padding: 4 10 4 10;"
             + (hovered ? "-fx-text-fill: #e53935;" : "-fx-text-fill: #cccccc;");
    }
}
