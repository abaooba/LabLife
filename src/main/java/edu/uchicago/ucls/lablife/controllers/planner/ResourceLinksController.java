package edu.uchicago.ucls.lablife.controllers.planner;

import com.google.gson.reflect.TypeToken;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.awt.Desktop;
import java.io.IOException;
import java.lang.reflect.Type;
import java.net.URI;
import java.net.URISyntaxException;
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

public class ResourceLinksController implements Initializable {

    private static final Path SAVE_FILE =
            Path.of(System.getProperty("user.home"), ".lablife", "resource-links.json");
    private static final DateTimeFormatter STORE_FMT = DateTimeFormatter.ISO_LOCAL_DATE_TIME;
    private static final DateTimeFormatter DISPLAY_FMT =
            DateTimeFormatter.ofPattern("MMM d, yyyy");

    @FXML private TextField tfClassName;
    @FXML private TextField tfTitle;
    @FXML private TextField tfUrl;
    @FXML private TextField tfSearch;
    @FXML private TextArea  taNotes;
    @FXML private ComboBox<String> cbType;
    @FXML private FlowPane classBar;
    @FXML private VBox resourceList;
    @FXML private Label lblCounter;

    private final List<ResourceRecord> resources = new ArrayList<>();
    private String activeClass = "";
    private Runnable onBack;

    public void setOnBack(Runnable callback) {
        this.onBack = callback;
    }

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        cbType.setItems(FXCollections.observableArrayList(
                "Website", "YouTube", "Docs", "Article", "Practice", "Reference"));
        cbType.getSelectionModel().select("Website");
        loadResources();
        tfSearch.textProperty().addListener((obs, oldValue, newValue) -> refresh());
        refresh();
    }

    @FXML private void onBack() {
        if (onBack != null) onBack.run();
    }

    @FXML private void onSaveLink() {
        String className = safe(tfClassName.getText()).trim();
        String title = safe(tfTitle.getText()).trim();
        String url = normalizeUrl(tfUrl.getText());

        if (className.isBlank()) {
            tfClassName.requestFocus();
            return;
        }
        if (title.isBlank()) {
            tfTitle.requestFocus();
            return;
        }
        if (!isValidUrl(url)) {
            showError("Enter a valid link, like https://example.com.");
            tfUrl.requestFocus();
            return;
        }

        ResourceRecord record = new ResourceRecord();
        record.id = UUID.randomUUID().toString();
        record.className = className;
        record.title = title;
        record.url = url;
        record.type = safe(cbType.getValue()).isBlank() ? "Website" : cbType.getValue();
        record.notes = safe(taNotes.getText()).trim();
        record.createdAt = LocalDateTime.now().format(STORE_FMT);

        resources.add(record);
        saveResources();
        tfTitle.clear();
        tfUrl.clear();
        taNotes.clear();
        activeClass = className;
        refresh();
    }

    private void refresh() {
        renderClassBar();
        renderResources();
    }

    private void renderClassBar() {
        classBar.getChildren().clear();
        List<String> classes = resources.stream()
                .map(resource -> safe(resource.className).trim())
                .filter(value -> !value.isBlank())
                .collect(Collectors.toCollection(LinkedHashSet::new))
                .stream()
                .sorted(String.CASE_INSENSITIVE_ORDER)
                .collect(Collectors.toList());

        if (classes.isEmpty()) {
            Label empty = new Label("No classes saved yet");
            empty.setStyle("-fx-font-size: 12; -fx-text-fill: #999999;");
            classBar.getChildren().add(empty);
            return;
        }

        Button all = new Button("All");
        all.setOnAction(e -> {
            activeClass = "";
            refresh();
        });
        all.setStyle(activeClass.isBlank() ? activePillStyle() : inactivePillStyle());
        classBar.getChildren().add(all);

        for (String className : classes) {
            Button pill = new Button(className);
            pill.setOnAction(e -> {
                activeClass = className.equalsIgnoreCase(activeClass) ? "" : className;
                refresh();
            });
            pill.setStyle(className.equalsIgnoreCase(activeClass) ? activePillStyle() : inactivePillStyle());
            classBar.getChildren().add(pill);
        }
    }

    private void renderResources() {
        resourceList.getChildren().clear();
        List<ResourceRecord> visible = visibleResources();
        lblCounter.setText(visible.size() + " saved link" + (visible.size() == 1 ? "" : "s"));

        if (visible.isEmpty()) {
            resourceList.getChildren().add(buildEmptyState());
            return;
        }

        String currentClass = null;
        for (ResourceRecord resource : visible) {
            String className = safe(resource.className);
            if (!className.equalsIgnoreCase(safe(currentClass))) {
                Label heading = new Label(className);
                heading.setStyle("-fx-font-size: 16; -fx-font-weight: bold; -fx-text-fill: #800000;"
                        + "-fx-padding: 8 0 0 2;");
                resourceList.getChildren().add(heading);
                currentClass = className;
            }
            resourceList.getChildren().add(buildResourceCard(resource));
        }
    }

    private List<ResourceRecord> visibleResources() {
        String query = safe(tfSearch.getText()).trim().toLowerCase(Locale.ROOT);
        String classFilter = activeClass.toLowerCase(Locale.ROOT);

        return resources.stream()
                .filter(resource -> classFilter.isBlank()
                        || safe(resource.className).toLowerCase(Locale.ROOT).equals(classFilter))
                .filter(resource -> {
                    if (query.isBlank()) return true;
                    return safe(resource.className).toLowerCase(Locale.ROOT).contains(query)
                            || safe(resource.title).toLowerCase(Locale.ROOT).contains(query)
                            || safe(resource.url).toLowerCase(Locale.ROOT).contains(query)
                            || safe(resource.type).toLowerCase(Locale.ROOT).contains(query)
                            || safe(resource.notes).toLowerCase(Locale.ROOT).contains(query);
                })
                .sorted(Comparator
                        .comparing((ResourceRecord resource) -> safe(resource.className).toLowerCase(Locale.ROOT))
                        .thenComparing((ResourceRecord resource) -> safe(resource.title).toLowerCase(Locale.ROOT)))
                .collect(Collectors.toList());
    }

    private VBox buildEmptyState() {
        VBox box = new VBox(8);
        box.setPadding(new Insets(48, 24, 48, 24));
        box.setAlignment(Pos.CENTER);
        box.setStyle("-fx-background-color: white; -fx-background-radius: 8;"
                + "-fx-border-color: #e9e9e9; -fx-border-radius: 8; -fx-border-width: 1;");

        Label title = new Label("No matching links");
        title.setStyle("-fx-font-size: 16; -fx-font-weight: bold; -fx-text-fill: #333333;");
        Label sub = new Label("Save a resource or adjust the class filter and search.");
        sub.setStyle("-fx-font-size: 12; -fx-text-fill: #777777;");
        box.getChildren().addAll(title, sub);
        return box;
    }

    private VBox buildResourceCard(ResourceRecord resource) {
        VBox card = new VBox(8);
        card.setPadding(new Insets(14, 18, 14, 18));
        card.setStyle("-fx-background-color: white; -fx-background-radius: 8;"
                + "-fx-border-color: #e7e0e0; -fx-border-radius: 8; -fx-border-width: 1;");

        Label title = new Label(safe(resource.title));
        title.setWrapText(true);
        title.setMaxWidth(Double.MAX_VALUE);
        title.setStyle("-fx-font-size: 15; -fx-font-weight: bold; -fx-text-fill: #242424;");

        Label meta = new Label(typeText(resource) + " | " + safe(resource.url));
        meta.setWrapText(true);
        meta.setStyle("-fx-font-size: 12; -fx-text-fill: #666666;");

        HBox top = new HBox(10, title, spacer(),
                textButton("Open", "Open link", () -> openLink(resource.url)),
                textButton("Delete", "Delete link", () -> deleteResource(resource)));
        top.setAlignment(Pos.CENTER_LEFT);

        card.getChildren().addAll(top, meta);
        if (!safe(resource.notes).isBlank()) {
            Label notes = new Label(resource.notes);
            notes.setWrapText(true);
            notes.setStyle("-fx-font-size: 12; -fx-text-fill: #555555;");
            card.getChildren().add(notes);
        }
        return card;
    }

    private Button textButton(String text, String tooltip, Runnable action) {
        Button button = new Button(text);
        button.setOnAction(e -> action.run());
        button.setTooltip(new Tooltip(tooltip));
        button.setStyle("-fx-background-color: transparent; -fx-text-fill: #800000;"
                + "-fx-font-size: 12; -fx-font-weight: bold; -fx-cursor: hand;"
                + "-fx-padding: 4 8; -fx-border-color: #ead7d7; -fx-border-radius: 4;");
        return button;
    }

    private void openLink(String url) {
        try {
            if (!Desktop.isDesktopSupported() || !Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
                showError("Opening links is not available on this device.");
                return;
            }
            Desktop.getDesktop().browse(new URI(url));
        } catch (IOException | URISyntaxException ex) {
            showError("Unable to open this link.");
        }
    }

    private void deleteResource(ResourceRecord resource) {
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                "Delete this saved link?", ButtonType.CANCEL, ButtonType.OK);
        confirm.setHeaderText("Resource Links");
        confirm.showAndWait().ifPresent(choice -> {
            if (choice != ButtonType.OK) return;
            resources.removeIf(existing -> safe(existing.id).equals(safe(resource.id)));
            saveResources();
            refresh();
        });
    }

    private void loadResources() {
        resources.clear();
        if (!Files.exists(SAVE_FILE)) return;
        try {
            Type type = new TypeToken<List<ResourceRecord>>(){}.getType();
            List<ResourceRecord> loaded =
                    AssignmentCompletionController.GSON.fromJson(Files.readString(SAVE_FILE), type);
            if (loaded != null) resources.addAll(loaded);
        } catch (IOException ex) {
            showError("Unable to load saved links.");
        }
    }

    private void saveResources() {
        try {
            Files.createDirectories(SAVE_FILE.getParent());
            Files.writeString(SAVE_FILE, AssignmentCompletionController.GSON.toJson(resources));
        } catch (IOException ex) {
            showError("Unable to save links.");
        }
    }

    private String normalizeUrl(String raw) {
        String value = safe(raw).trim();
        if (value.isBlank()) return "";
        if (!value.matches("(?i)^https?://.*")) value = "https://" + value;
        return value;
    }

    private boolean isValidUrl(String value) {
        try {
            URI uri = new URI(value);
            String scheme = safe(uri.getScheme()).toLowerCase(Locale.ROOT);
            return (scheme.equals("http") || scheme.equals("https")) && uri.getHost() != null;
        } catch (URISyntaxException ex) {
            return false;
        }
    }

    private String typeText(ResourceRecord resource) {
        String type = safe(resource.type).isBlank() ? "Website" : resource.type;
        String created = formatDate(resource.createdAt);
        return type + " saved " + created;
    }

    private String formatDate(String stored) {
        try {
            return LocalDateTime.parse(stored, STORE_FMT).format(DISPLAY_FMT);
        } catch (Exception ex) {
            return "recently";
        }
    }

    private Region spacer() {
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        return spacer;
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

    private void showError(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR, message, ButtonType.OK);
        alert.setHeaderText("Resource Links");
        alert.showAndWait();
    }

    private String safe(String value) {
        return value == null ? "" : value;
    }

    public static class ResourceRecord {
        public String id;
        public String className;
        public String title;
        public String url;
        public String type;
        public String notes;
        public String createdAt;
    }
}
