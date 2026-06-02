package edu.uchicago.ucls.lablife.controllers.planner;

import com.google.gson.reflect.TypeToken;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.Tooltip;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Window;

import java.io.IOException;
import java.lang.reflect.Type;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.ResourceBundle;
import java.util.UUID;
import java.util.stream.Collectors;

public class NotesController implements Initializable {

    private static final Path SAVE_FILE =
            Path.of(System.getProperty("user.home"), ".lablife", "notes.json");
    private static final DateTimeFormatter STORE_FMT = DateTimeFormatter.ISO_LOCAL_DATE_TIME;
    private static final DateTimeFormatter DISPLAY_FMT =
            DateTimeFormatter.ofPattern("MMM d, yyyy 'at' h:mm a");

    @FXML private TextArea  taNote;
    @FXML private TextField tfTags;
    @FXML private TextField tfSearch;
    @FXML private FlowPane  tagBar;
    @FXML private VBox      noteList;
    @FXML private Label     lblCounter;
    @FXML private Button    btnAdd;

    private final List<NoteRecord> notes = new ArrayList<>();
    private String activeTag = "";
    private Runnable onBack;

    public void setOnBack(Runnable callback) {
        this.onBack = callback;
    }

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        loadNotes();
        tfSearch.textProperty().addListener((obs, oldValue, newValue) -> refresh());
        taNote.setOnKeyPressed(event -> {
            if (event.getCode() == KeyCode.ENTER && event.isShortcutDown()) {
                event.consume();
                onAddNote();
            }
        });
        refresh();
    }

    @FXML private void onBack() {
        if (onBack != null) onBack.run();
    }

    @FXML private void onAddNote() {
        String body = safe(taNote.getText()).trim();
        if (body.isBlank()) {
            taNote.requestFocus();
            return;
        }

        NoteRecord note = new NoteRecord();
        note.id = UUID.randomUUID().toString();
        note.body = body;
        note.tags = parseTags(tfTags.getText());
        String now = LocalDateTime.now().format(STORE_FMT);
        note.createdAt = now;
        note.updatedAt = now;

        notes.add(note);
        saveNotes();
        taNote.clear();
        tfTags.clear();
        refresh();
    }

    @FXML private void onExport() {
        List<NoteRecord> visible = visibleNotes();
        if (visible.isEmpty()) {
            showInfo("No notes to export.");
            return;
        }

        FileChooser chooser = new FileChooser();
        chooser.setTitle("Export Notes");
        chooser.setInitialFileName("lablife-notes.md");
        chooser.getExtensionFilters().addAll(
                new FileChooser.ExtensionFilter("Markdown", "*.md"),
                new FileChooser.ExtensionFilter("Text", "*.txt")
        );

        Window window = noteList.getScene() != null ? noteList.getScene().getWindow() : null;
        java.io.File file = chooser.showSaveDialog(window);
        if (file == null) return;

        try {
            Files.writeString(file.toPath(), exportText(visible));
            showInfo("Notes exported.");
        } catch (IOException ex) {
            showError("Unable to export notes.");
        }
    }

    private void refresh() {
        renderTagBar();
        renderNotes();
    }

    private void renderTagBar() {
        tagBar.getChildren().clear();

        List<String> tags = notes.stream()
                .flatMap(note -> note.tags == null ? java.util.stream.Stream.empty() : note.tags.stream())
                .filter(tag -> tag != null && !tag.isBlank())
                .collect(Collectors.toCollection(LinkedHashSet::new))
                .stream()
                .sorted(String.CASE_INSENSITIVE_ORDER)
                .collect(Collectors.toList());

        if (tags.isEmpty()) {
            Label empty = new Label("No tags yet");
            empty.setStyle("-fx-font-size: 12; -fx-text-fill: #999999;");
            tagBar.getChildren().add(empty);
            return;
        }

        for (String tag : tags) {
            Button pill = new Button("#" + tag);
            pill.setOnAction(e -> {
                activeTag = tag.equalsIgnoreCase(activeTag) ? "" : tag;
                refresh();
            });
            boolean active = tag.equalsIgnoreCase(activeTag);
            pill.setStyle(active ? activePillStyle() : inactivePillStyle());
            tagBar.getChildren().add(pill);
        }
    }

    private void renderNotes() {
        noteList.getChildren().clear();
        List<NoteRecord> visible = visibleNotes();
        lblCounter.setText(visible.size() + " note" + (visible.size() == 1 ? "" : "s"));

        if (visible.isEmpty()) {
            noteList.getChildren().add(buildEmptyState());
            return;
        }

        for (NoteRecord note : visible) {
            noteList.getChildren().add(buildNoteCard(note));
        }
    }

    private List<NoteRecord> visibleNotes() {
        String query = safe(tfSearch.getText()).trim().toLowerCase(Locale.ROOT);
        String tagFilter = activeTag.toLowerCase(Locale.ROOT);
        return notes.stream()
                .filter(note -> tagFilter.isBlank() || noteTags(note).stream()
                        .anyMatch(tag -> tag.toLowerCase(Locale.ROOT).equals(tagFilter)))
                .filter(note -> {
                    if (query.isBlank()) return true;
                    String body = safe(note.body).toLowerCase(Locale.ROOT);
                    boolean bodyMatch = body.contains(query);
                    boolean tagMatch = noteTags(note).stream()
                            .anyMatch(tag -> tag.toLowerCase(Locale.ROOT).contains(query));
                    return bodyMatch || tagMatch;
                })
                .sorted(Comparator.comparing((NoteRecord note) -> safe(note.createdAt)).reversed())
                .collect(Collectors.toList());
    }

    private VBox buildEmptyState() {
        VBox box = new VBox(8);
        box.setPadding(new Insets(48, 24, 48, 24));
        box.setAlignment(Pos.CENTER);
        box.setStyle("-fx-background-color: white; -fx-background-radius: 8;"
                + "-fx-border-color: #e9e9e9; -fx-border-radius: 8; -fx-border-width: 1;");

        Label title = new Label("No matching notes");
        title.setStyle("-fx-font-size: 16; -fx-font-weight: bold; -fx-text-fill: #333333;");
        Label sub = new Label("Create a note or adjust the search and tag filter.");
        sub.setStyle("-fx-font-size: 12; -fx-text-fill: #777777;");
        box.getChildren().addAll(title, sub);
        return box;
    }

    private VBox buildNoteCard(NoteRecord note) {
        VBox card = new VBox(10);
        card.setPadding(new Insets(16, 18, 16, 18));
        card.setStyle("-fx-background-color: white; -fx-background-radius: 8;"
                + "-fx-border-color: #e7e0e0; -fx-border-radius: 8; -fx-border-width: 1;");

        Label body = new Label(safe(note.body));
        body.setWrapText(true);
        body.setMaxWidth(Double.MAX_VALUE);
        body.setStyle("-fx-font-size: 14; -fx-text-fill: #242424; -fx-line-spacing: 3;");

        Label timestamp = new Label(timestampText(note));
        timestamp.setStyle("-fx-font-size: 11; -fx-text-fill: #777777;");

        HBox topRow = new HBox(10, timestamp, spacer(), iconButton("Edit", "Edit note", () -> openEditDialog(note)),
                iconButton("Delete", "Delete note", () -> deleteNote(note)));
        topRow.setAlignment(Pos.CENTER_LEFT);

        FlowPane tags = new FlowPane(6, 6);
        for (String tag : noteTags(note)) {
            Button pill = new Button("#" + tag);
            pill.setOnAction(e -> {
                activeTag = tag.equalsIgnoreCase(activeTag) ? "" : tag;
                refresh();
            });
            pill.setStyle(inlineTagStyle());
            tags.getChildren().add(pill);
        }

        card.getChildren().addAll(topRow, body);
        if (!tags.getChildren().isEmpty()) card.getChildren().add(tags);
        return card;
    }

    private void openEditDialog(NoteRecord note) {
        javafx.scene.control.Dialog<ButtonType> dialog = new javafx.scene.control.Dialog<>();
        dialog.setTitle("Edit Note");
        dialog.setHeaderText(null);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.CANCEL, ButtonType.OK);

        TextArea editBody = new TextArea(safe(note.body));
        editBody.setWrapText(true);
        editBody.setPrefRowCount(8);
        editBody.setStyle(inputStyle());

        TextField editTags = new TextField(String.join(", ", noteTags(note)));
        editTags.setPromptText("school, homework, csi");
        editTags.setStyle(inputStyle());

        VBox content = new VBox(10,
                label("Note"),
                editBody,
                label("Tags"),
                editTags
        );
        content.setPadding(new Insets(18));
        content.setPrefWidth(520);
        dialog.getDialogPane().setContent(content);

        dialog.showAndWait().ifPresent(choice -> {
            if (choice != ButtonType.OK) return;
            String body = safe(editBody.getText()).trim();
            if (body.isBlank()) {
                deleteNote(note);
                return;
            }
            note.body = body;
            note.tags = parseTags(editTags.getText());
            note.updatedAt = LocalDateTime.now().format(STORE_FMT);
            saveNotes();
            refresh();
        });
    }

    private Button iconButton(String text, String tooltip, Runnable action) {
        Button button = new Button(text);
        button.setOnAction(e -> action.run());
        button.setTooltip(new Tooltip(tooltip));
        button.setStyle("-fx-background-color: transparent; -fx-text-fill: #800000;"
                + "-fx-font-size: 12; -fx-font-weight: bold; -fx-cursor: hand;"
                + "-fx-padding: 4 8; -fx-border-color: #ead7d7; -fx-border-radius: 4;");
        return button;
    }

    private Region spacer() {
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        return spacer;
    }

    private Label label(String text) {
        Label label = new Label(text);
        label.setStyle("-fx-font-size: 12; -fx-font-weight: bold; -fx-text-fill: #555555;");
        return label;
    }

    private void deleteNote(NoteRecord note) {
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                "Delete this note?", ButtonType.CANCEL, ButtonType.OK);
        confirm.setHeaderText("Notes");
        confirm.showAndWait().ifPresent(choice -> {
            if (choice != ButtonType.OK) return;
            notes.removeIf(existing -> safe(existing.id).equals(safe(note.id)));
            saveNotes();
            refresh();
        });
    }

    private String timestampText(NoteRecord note) {
        String written = "Written " + formatDate(note.createdAt);
        if (note.updatedAt != null && !safe(note.updatedAt).equals(safe(note.createdAt))) {
            written += " | Edited " + formatDate(note.updatedAt);
        }
        return written;
    }

    private String formatDate(String stored) {
        try {
            return LocalDateTime.parse(stored, STORE_FMT).format(DISPLAY_FMT);
        } catch (Exception ex) {
            return "unknown date";
        }
    }

    private List<String> parseTags(String raw) {
        if (raw == null || raw.isBlank()) return new ArrayList<>();
        return java.util.Arrays.stream(raw.split(","))
                .map(String::trim)
                .filter(tag -> !tag.isBlank())
                .map(tag -> tag.startsWith("#") ? tag.substring(1).trim() : tag)
                .filter(tag -> !tag.isBlank())
                .collect(Collectors.toCollection(LinkedHashSet::new))
                .stream()
                .collect(Collectors.toList());
    }

    private List<String> noteTags(NoteRecord note) {
        return note.tags != null ? note.tags : List.of();
    }

    private void loadNotes() {
        notes.clear();
        if (!Files.exists(SAVE_FILE)) return;
        try {
            Type type = new TypeToken<List<NoteRecord>>(){}.getType();
            List<NoteRecord> loaded = AssignmentCompletionController.GSON.fromJson(Files.readString(SAVE_FILE), type);
            if (loaded != null) notes.addAll(loaded);
        } catch (IOException ex) {
            showError("Unable to load saved notes.");
        }
    }

    private void saveNotes() {
        try {
            Files.createDirectories(SAVE_FILE.getParent());
            Files.writeString(SAVE_FILE, AssignmentCompletionController.GSON.toJson(notes));
        } catch (IOException ex) {
            showError("Unable to save notes.");
        }
    }

    private String exportText(List<NoteRecord> records) {
        StringBuilder out = new StringBuilder("# LabLife Notes\n\n");
        for (NoteRecord note : records) {
            out.append("## ").append(timestampText(note)).append("\n\n");
            if (!noteTags(note).isEmpty()) {
                out.append("Tags: ")
                        .append(noteTags(note).stream().map(tag -> "#" + tag).collect(Collectors.joining(", ")))
                        .append("\n\n");
            }
            out.append(safe(note.body)).append("\n\n---\n\n");
        }
        return out.toString();
    }

    private void showInfo(String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION, message, ButtonType.OK);
        alert.setHeaderText("Notes");
        alert.showAndWait();
    }

    private void showError(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR, message, ButtonType.OK);
        alert.setHeaderText("Notes");
        alert.showAndWait();
    }

    private String activePillStyle() {
        return "-fx-background-color: #800000; -fx-text-fill: white; -fx-font-weight: bold;"
                + "-fx-padding: 6 12; -fx-background-radius: 16; -fx-cursor: hand;";
    }

    private String inactivePillStyle() {
        return "-fx-background-color: white; -fx-text-fill: #800000;"
                + "-fx-border-color: #e2caca; -fx-border-radius: 16; -fx-border-width: 1;"
                + "-fx-padding: 6 12; -fx-background-radius: 16; -fx-cursor: hand;";
    }

    private String inlineTagStyle() {
        return "-fx-background-color: #f8eeee; -fx-text-fill: #800000;"
                + "-fx-padding: 3 9; -fx-background-radius: 12; -fx-cursor: hand;"
                + "-fx-font-size: 11;";
    }

    private String inputStyle() {
        return "-fx-background-color: white; -fx-border-color: #dccaca;"
                + "-fx-border-radius: 6; -fx-background-radius: 6;"
                + "-fx-padding: 8 10; -fx-font-size: 13;";
    }

    private String safe(String value) {
        return value == null ? "" : value;
    }

    public static class NoteRecord {
        public String id;
        public String body;
        public List<String> tags = new ArrayList<>();
        public String createdAt;
        public String updatedAt;
    }
}
