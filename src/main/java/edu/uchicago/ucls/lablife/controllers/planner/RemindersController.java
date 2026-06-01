package edu.uchicago.ucls.lablife.controllers.planner;

import com.google.gson.reflect.TypeToken;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.io.IOException;
import java.lang.reflect.Type;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.ResourceBundle;
import java.util.UUID;

public class RemindersController implements Initializable {

    public static final Path SAVE_FILE =
            Path.of(System.getProperty("user.home"), ".lablife", "reminders.json");

    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter DISPLAY_DATE = DateTimeFormatter.ofPattern("EEE, MMM d");
    private static final DateTimeFormatter DISPLAY_TIME = DateTimeFormatter.ofPattern("h:mm a");

    @FXML private TextField tfTitle;
    @FXML private DatePicker dpDate;
    @FXML private TextField tfTime;
    @FXML private TextArea taNotes;
    @FXML private CheckBox cbAppleReminders;
    @FXML private VBox reminderList;
    @FXML private Label lblCount;

    private final List<ReminderRecord> reminders = new ArrayList<>();
    private Runnable onBack;

    public void setOnBack(Runnable callback) {
        this.onBack = callback;
    }

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        dpDate.setValue(LocalDate.now());
        tfTime.setText(LocalTime.now().plusHours(1).withMinute(0).format(TIME_FMT));
        // Apple Reminders is macOS-only; hide the option entirely elsewhere.
        boolean appleAvailable = AppleRemindersService.isAvailable();
        cbAppleReminders.setVisible(appleAvailable);
        cbAppleReminders.setManaged(appleAvailable);
        loadReminders();
        refresh();
    }

    @FXML private void onBack() {
        if (onBack != null) onBack.run();
    }

    @FXML private void onCreateReminder() {
        String title = tfTitle.getText() == null ? "" : tfTitle.getText().trim();
        if (title.isBlank()) {
            tfTitle.requestFocus();
            return;
        }

        String time = tfTime.getText() == null ? "" : tfTime.getText().trim();
        if (!time.isBlank()) {
            try {
                time = LocalTime.parse(time, TIME_FMT).format(TIME_FMT);
            } catch (Exception ex) {
                showError("Use 24-hour time like 08:30 or 15:45.");
                tfTime.requestFocus();
                return;
            }
        }

        ReminderRecord reminder = new ReminderRecord();
        reminder.id = UUID.randomUUID().toString();
        reminder.title = title;
        reminder.date = dpDate.getValue() != null ? dpDate.getValue().toString() : "";
        reminder.time = time;
        reminder.notes = taNotes.getText() == null ? "" : taNotes.getText().trim();
        reminder.createdAt = LocalDateTime.now().toString();
        reminder.done = false;

        reminders.add(reminder);
        saveReminders();
        boolean sendToApple = cbAppleReminders.isVisible() && cbAppleReminders.isSelected();
        clearForm();
        refresh();
        if (reminderList.getScene() != null) {
            ReminderToast.show(reminderList.getScene().getWindow(), reminder);
        }
        if (sendToApple) {
            pushToAppleReminders(reminder);
        }
    }

    /** Sends the reminder to the macOS Reminders app off the UI thread. */
    private void pushToAppleReminders(ReminderRecord reminder) {
        Thread worker = new Thread(() -> {
            try {
                AppleRemindersService.addReminder(reminder);
            } catch (Exception ex) {
                Platform.runLater(() -> showError(
                        "Couldn't add this to Apple Reminders.\n\n" + ex.getMessage()));
            }
        }, "apple-reminders-export");
        worker.setDaemon(true);
        worker.start();
    }

    private void clearForm() {
        tfTitle.clear();
        dpDate.setValue(LocalDate.now());
        tfTime.setText(LocalTime.now().plusHours(1).withMinute(0).format(TIME_FMT));
        taNotes.clear();
    }

    private void refresh() {
        reminderList.getChildren().clear();
        List<ReminderRecord> active = reminders.stream()
                .filter(r -> !r.done)
                .sorted(Comparator
                        .comparing((ReminderRecord r) -> r.date != null && !r.date.isBlank() ? r.date : "9999-99-99")
                        .thenComparing(r -> r.time != null && !r.time.isBlank() ? r.time : "99:99"))
                .toList();

        lblCount.setText(active.size() + " active reminder" + (active.size() == 1 ? "" : "s"));
        if (active.isEmpty()) {
            reminderList.getChildren().add(emptyState());
            return;
        }

        for (ReminderRecord reminder : active) {
            reminderList.getChildren().add(cardFor(reminder));
        }
    }

    private VBox emptyState() {
        VBox box = new VBox(8);
        box.setAlignment(Pos.CENTER);
        box.setPadding(new Insets(44, 20, 44, 20));
        box.setStyle("-fx-background-color: white; -fx-background-radius: 8;"
                + "-fx-border-color: #e6e0e0; -fx-border-radius: 8; -fx-border-width: 1;");
        Label title = new Label("No active reminders");
        title.setStyle("-fx-font-size: 16; -fx-font-weight: bold; -fx-text-fill: #333333;");
        Label sub = new Label("Create one and it will pop up in the top-right corner.");
        sub.setStyle("-fx-font-size: 12; -fx-text-fill: #777777;");
        box.getChildren().addAll(title, sub);
        return box;
    }

    private VBox cardFor(ReminderRecord reminder) {
        VBox card = new VBox(8);
        card.setPadding(new Insets(15, 18, 15, 18));
        card.setStyle("-fx-background-color: white; -fx-background-radius: 8;"
                + "-fx-border-color: #e6e0e0 #e6e0e0 #e6e0e0 #800000;"
                + "-fx-border-width: 1 1 1 5; -fx-border-radius: 8;");

        HBox top = new HBox(10);
        top.setAlignment(Pos.CENTER_LEFT);
        Label title = new Label(reminder.title != null ? reminder.title : "Untitled reminder");
        title.setWrapText(true);
        title.setStyle("-fx-font-size: 15; -fx-font-weight: bold; -fx-text-fill: #222222;");
        HBox.setHgrow(title, Priority.ALWAYS);

        Button complete = smallButton("Done");
        complete.setOnAction(e -> markDone(reminder));
        Button delete = smallButton("Delete");
        delete.setOnAction(e -> deleteReminder(reminder));
        top.getChildren().addAll(title, complete, delete);

        Label when = new Label(displayWhen(reminder));
        when.setStyle("-fx-font-size: 12; -fx-text-fill: #800000; -fx-font-weight: bold;");

        card.getChildren().addAll(top, when);
        if (reminder.notes != null && !reminder.notes.isBlank()) {
            Label notes = new Label(reminder.notes);
            notes.setWrapText(true);
            notes.setStyle("-fx-font-size: 12; -fx-text-fill: #555555; -fx-line-spacing: 2;");
            card.getChildren().add(notes);
        }
        return card;
    }

    private Button smallButton(String text) {
        Button button = new Button(text);
        button.setStyle("-fx-background-color: white; -fx-text-fill: #800000;"
                + "-fx-font-size: 12; -fx-font-weight: bold;"
                + "-fx-padding: 5 10; -fx-background-radius: 4;"
                + "-fx-border-color: #e0caca; -fx-border-radius: 4;"
                + "-fx-cursor: hand;");
        return button;
    }

    private void markDone(ReminderRecord target) {
        target.done = true;
        saveReminders();
        refresh();
    }

    private void deleteReminder(ReminderRecord target) {
        reminders.removeIf(r -> target.id != null && target.id.equals(r.id));
        saveReminders();
        refresh();
    }

    private String displayWhen(ReminderRecord reminder) {
        String date = reminder.date;
        try {
            date = LocalDate.parse(reminder.date).format(DISPLAY_DATE);
        } catch (Exception ignored) {}
        String time = reminder.time;
        try {
            time = LocalTime.parse(reminder.time, TIME_FMT).format(DISPLAY_TIME);
        } catch (Exception ignored) {}
        if (date == null || date.isBlank()) date = "No date";
        if (time == null || time.isBlank()) time = "No time";
        return date + " at " + time;
    }

    private void loadReminders() {
        reminders.clear();
        if (!Files.exists(SAVE_FILE)) return;
        try {
            Type type = new TypeToken<List<ReminderRecord>>(){}.getType();
            List<ReminderRecord> loaded = AssignmentCompletionController.GSON.fromJson(Files.readString(SAVE_FILE), type);
            if (loaded != null) reminders.addAll(loaded);
        } catch (IOException ex) {
            showError("Unable to load reminders.");
        }
    }

    private void saveReminders() {
        try {
            Files.createDirectories(SAVE_FILE.getParent());
            Files.writeString(SAVE_FILE, AssignmentCompletionController.GSON.toJson(reminders));
        } catch (IOException ex) {
            showError("Unable to save reminders.");
        }
    }

    private void showError(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR, message, ButtonType.OK);
        alert.setHeaderText("Reminders");
        alert.showAndWait();
    }
}
