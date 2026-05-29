package edu.uchicago.ucls.lablife.controllers.map;

import edu.uchicago.ucls.lablife.App;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.geometry.Insets;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.SubScene;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TabPane;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;
import javafx.stage.Stage;

import java.awt.Desktop;
import java.io.IOException;
import java.net.URI;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.ResourceBundle;

public class MapDashboardController implements Initializable {

    @FXML private BorderPane             rootPane;
    @FXML private TabPane                tabPane;
    @FXML private TextField              searchField;
    @FXML private VBox                   roomList;
    @FXML private Label                  resultCount;
    @FXML private HBox                   catBar;
    @FXML private ImageView              mapImageView;

    // Nested PathfinderController injected via fx:include fx:id="pathfinderTab"
    @FXML private PathfinderController   pathfinderTabController;

    private final RoomRepository repo           = new RoomRepository();
    private       String         selectedSubject = null; // null = all

    // Category chip styles
    private static final String CHIP_ON  =
        "-fx-background-color: #800000; -fx-text-fill: white; -fx-font-size: 12;"
        + "-fx-font-weight: bold; -fx-padding: 5 16; -fx-background-radius: 20; -fx-cursor: hand;";
    private static final String CHIP_OFF =
        "-fx-background-color: white; -fx-text-fill: #800000; -fx-font-size: 12;"
        + "-fx-border-color: #800000; -fx-border-width: 1; -fx-border-radius: 20;"
        + "-fx-background-radius: 20; -fx-padding: 5 16; -fx-cursor: hand;";

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        if (mapImageView != null) {
            URL imgUrl = getClass().getResource("/edu/uchicago/ucls/lablife/images/campus-map.jpg");
            if (imgUrl != null) mapImageView.setImage(new Image(imgUrl.toExternalForm(), true));
        }
        buildCatBar();
        applyFilters();
        searchField.textProperty().addListener((obs, old, val) -> applyFilters());
    }

    // ── Category chip bar ─────────────────────────────────────────────────────
    private void buildCatBar() {
        catBar.getChildren().clear();
        List<String> subjects = new ArrayList<>();
        subjects.add("All");
        subjects.addAll(repo.distinctSubjects());
        for (String s : subjects) {
            Button btn = new Button(chipLabel(s));
            boolean active = (s.equals("All") && selectedSubject == null) || s.equals(selectedSubject);
            btn.setStyle(active ? CHIP_ON : CHIP_OFF);
            btn.setOnAction(e -> {
                selectedSubject = s.equals("All") ? null : s;
                buildCatBar();
                applyFilters();
            });
            catBar.getChildren().add(btn);
        }
    }

    private String chipLabel(String s) {
        return switch (s) {
            case "All"       -> "All Rooms";
            case "Admin"     -> "Administration";
            case "Arts"      -> "Arts & Drama";
            case "Athletics" -> "Athletics";
            case "Dining"    -> "Dining";
            case "English"   -> "English";
            case "History"   -> "History";
            case "Math"      -> "Mathematics";
            case "Reference" -> "Library";
            case "Science"   -> "Science";
            default          -> s;
        };
    }

    // ── Filtering ─────────────────────────────────────────────────────────────
    private void applyFilters() {
        List<String> subjects = selectedSubject != null ? List.of(selectedSubject) : List.of();
        List<Room> rooms = repo.filter(searchField.getText(), List.of(), List.of(), subjects);
        renderRooms(rooms);
        String label = rooms.size() + (rooms.size() == 1 ? " room" : " rooms");
        if (selectedSubject != null) label += " · " + chipLabel(selectedSubject);
        resultCount.setText(label);
    }

    // ── Room cards ────────────────────────────────────────────────────────────
    private void renderRooms(List<Room> rooms) {
        roomList.getChildren().clear();
        if (rooms.isEmpty()) {
            Label empty = new Label("No rooms match your search.");
            empty.setStyle("-fx-font-size: 13; -fx-text-fill: #999999; -fx-padding: 12 0 0 2;");
            roomList.getChildren().add(empty);
            return;
        }
        for (Room r : rooms) roomList.getChildren().add(buildCard(r));
    }

    private HBox buildCard(Room r) {
        HBox card = new HBox(0);
        card.setStyle("-fx-background-color: white; -fx-background-radius: 10;"
            + "-fx-border-color: #e4e4e4; -fx-border-radius: 10; -fx-border-width: 1;");
        card.setOnMouseEntered(e ->
            card.setStyle("-fx-background-color: #fdf8f8; -fx-background-radius: 10;"
                + "-fx-border-color: #c8a0a0; -fx-border-radius: 10; -fx-border-width: 1;"
                + "-fx-cursor: hand;"));
        card.setOnMouseExited(e ->
            card.setStyle("-fx-background-color: white; -fx-background-radius: 10;"
                + "-fx-border-color: #e4e4e4; -fx-border-radius: 10; -fx-border-width: 1;"));
        card.setOnMouseClicked(e -> showRoomDetails(r));

        // ── Photo / placeholder panel ─────────────────────────────────────
        StackPane photoPane = new StackPane();
        photoPane.setPrefWidth(190);
        photoPane.setMinWidth(190);
        photoPane.setMaxWidth(190);
        photoPane.setPrefHeight(140);

        ImageView photo = loadFirstPhoto(r);
        if (photo != null) {
            photo.setFitWidth(190);
            photo.setFitHeight(140);
            photo.setPreserveRatio(false);
            photo.setSmooth(true);
            // Clip left corners to follow card radius
            Rectangle clip = new Rectangle(190, 140);
            clip.setArcWidth(20); clip.setArcHeight(20);
            photo.setClip(clip);
            photoPane.getChildren().add(photo);
        } else {
            Region placeholder = new Region();
            placeholder.setPrefSize(190, 140);
            String clr = catColor(r.subject);
            placeholder.setStyle("-fx-background-color: " + clr + "22;"
                + "-fx-background-radius: 10 0 0 10;");
            Label initial = new Label(r.name != null ? r.name.substring(0, 1).toUpperCase() : "?");
            initial.setStyle("-fx-font-size: 44; -fx-font-weight: bold; -fx-text-fill: " + clr + "99;");
            photoPane.getChildren().addAll(placeholder, initial);
        }

        // ── Details panel ─────────────────────────────────────────────────
        VBox details = new VBox(5);
        HBox.setHgrow(details, Priority.ALWAYS);
        details.setPadding(new Insets(14, 18, 14, 16));

        // Subject badge + room number
        HBox topRow = new HBox(8);
        topRow.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        if (r.subject != null) {
            Label badge = new Label(r.subject.toUpperCase());
            badge.setStyle("-fx-background-color: " + catColor(r.subject) + "22;"
                + "-fx-text-fill: " + catColor(r.subject) + "; -fx-font-size: 9;"
                + "-fx-font-weight: bold; -fx-padding: 2 8; -fx-background-radius: 10;");
            topRow.getChildren().add(badge);
        }
        if (r.roomNumber != null && !r.roomNumber.isBlank()) {
            Label num = new Label(r.roomNumber);
            num.setStyle("-fx-font-size: 11; -fx-text-fill: #999999;");
            topRow.getChildren().add(num);
        }

        // Room name
        Label name = new Label(r.name != null ? r.name : "Unnamed Room");
        name.setStyle("-fx-font-size: 15; -fx-font-weight: bold; -fx-text-fill: #1a1a1a;");
        name.setWrapText(true);

        // Building + floor
        String bldDisplay = "Belfield".equals(r.building) || "Judd".equals(r.building)
                            ? "Judd Hall" : r.building;
        StringBuilder meta = new StringBuilder();
        if (bldDisplay != null) meta.append(bldDisplay);
        if (r.floor != null) meta.append(meta.length() > 0 ? " · " : "").append("Floor ").append(r.floor);
        Label metaLbl = new Label(meta.toString());
        metaLbl.setStyle("-fx-font-size: 11; -fx-text-fill: #777777;");

        // Description
        Label descLbl = null;
        if (r.description != null && !r.description.isBlank()) {
            descLbl = new Label(r.description);
            descLbl.setWrapText(true);
            descLbl.setStyle("-fx-font-size: 12; -fx-text-fill: #555555;");
            descLbl.setMaxHeight(38);
        }

        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);

        // Get Directions button
        Button dirBtn = new Button("Get Directions →");
        dirBtn.setStyle("-fx-background-color: #800000; -fx-text-fill: white;"
            + "-fx-font-size: 12; -fx-font-weight: bold;"
            + "-fx-padding: 6 16; -fx-background-radius: 5; -fx-cursor: hand;");
        dirBtn.setOnAction(e -> openPathfinderFor(r));
        // Prevent mouse-click bubbling to the card's showRoomDetails
        dirBtn.addEventFilter(MouseEvent.MOUSE_CLICKED, javafx.event.Event::consume);

        details.getChildren().addAll(topRow, name, metaLbl);
        if (descLbl != null) details.getChildren().add(descLbl);
        details.getChildren().addAll(spacer, dirBtn);

        card.getChildren().addAll(photoPane, details);
        return card;
    }

    // ── Navigation to Pathfinder ──────────────────────────────────────────────
    private void openPathfinderFor(Room r) {
        tabPane.getSelectionModel().select(2); // Pathfinder is tab index 2
        if (pathfinderTabController != null) {
            pathfinderTabController.setDestination(r);
        }
    }

    /** Open the Pathfinder routing from {@code from} (optional) to {@code to}. */
    public void navigateToRoute(Room from, Room to) {
        tabPane.getSelectionModel().select(2); // Pathfinder is tab index 2
        if (pathfinderTabController != null) {
            pathfinderTabController.navigateRoute(from, to);
        }
    }

    // ── Room detail dialog ────────────────────────────────────────────────────
    private void showRoomDetails(Room r) {
        Dialog<Void> dialog = new Dialog<>();
        dialog.setTitle(r.name);
        dialog.setHeaderText(r.name + (r.roomNumber != null ? "  ·  " + r.roomNumber : ""));

        VBox content = new VBox(12);
        content.setPadding(new Insets(8, 4, 4, 4));
        content.setPrefWidth(560);

        StringBuilder meta = new StringBuilder();
        if (r.building != null) meta.append("Belfield".equals(r.building) || "Judd".equals(r.building)
                                             ? "Judd Hall" : r.building);
        if (r.floor != null) meta.append(meta.length()>0 ? " · " : "").append("Floor ").append(r.floor);
        if (r.subject != null) meta.append(meta.length()>0 ? " · " : "").append(r.subject);
        else if (r.category != null) meta.append(meta.length()>0 ? " · " : "").append(r.category);
        if (meta.length() > 0) {
            Label ml = new Label(meta.toString());
            ml.setStyle("-fx-font-size: 13; -fx-text-fill: #800000; -fx-font-weight: bold;");
            content.getChildren().add(ml);
        }

        if (r.description != null && !r.description.isBlank()) {
            Label dl = new Label(r.description);
            dl.setWrapText(true);
            dl.setStyle("-fx-font-size: 13; -fx-text-fill: #444444;");
            content.getChildren().add(dl);
        }

        SubScene panorama = buildPanoramaIfPresent(r);
        if (panorama != null) {
            Label hint = new Label("Drag to look around · scroll to zoom");
            hint.setStyle("-fx-font-size: 11; -fx-text-fill: #888888;");
            content.getChildren().addAll(panorama, hint);
        } else if (r.photoPath != null && !r.photoPath.isBlank()) {
            boolean any = false;
            for (String p : r.photoPath.split(",")) {
                ImageView iv = loadPhoto(p.trim());
                if (iv == null) continue;
                iv.setFitWidth(540); iv.setPreserveRatio(true); iv.setSmooth(true);
                content.getChildren().add(iv); any = true;
            }
            if (!any) content.getChildren().add(noPhotoLabel());
        } else {
            content.getChildren().add(noPhotoLabel());
        }

        ScrollPane scroller = new ScrollPane(content);
        scroller.setFitToWidth(true);
        scroller.setPrefViewportHeight(520);
        scroller.setStyle("-fx-background-color: transparent; -fx-background: transparent;");
        dialog.getDialogPane().setContent(scroller);
        dialog.getDialogPane().setPrefWidth(600);
        dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
        dialog.showAndWait();
    }

    private Label noPhotoLabel() {
        Label l = new Label("No photo available for this room.");
        l.setStyle("-fx-font-size: 12; -fx-text-fill: #999999; -fx-font-style: italic;");
        return l;
    }

    // ── Photo helpers ─────────────────────────────────────────────────────────
    private ImageView loadFirstPhoto(Room r) {
        if (r.photoPath == null || r.photoPath.isBlank()) return null;
        for (String p : r.photoPath.split(",")) {
            ImageView iv = loadPhoto(p.trim());
            if (iv != null) return iv;
        }
        return null;
    }

    private ImageView loadPhoto(String photoPath) {
        if (photoPath == null || photoPath.isBlank()) return null;
        String absolute = photoPath.startsWith("/") ? photoPath : "/" + photoPath;
        URL cp = App.class.getResource(absolute);
        if (cp != null) return new ImageView(new Image(cp.toExternalForm()));
        Path p = Paths.get(photoPath);
        if (Files.exists(p)) return new ImageView(new Image(p.toUri().toString()));
        return null;
    }

    private SubScene buildPanoramaIfPresent(Room r) {
        if (r.panoramaPath == null || r.panoramaPath.isBlank()) return null;
        URL panoUrl = App.class.getResource(r.panoramaPath.trim());
        if (panoUrl == null) return null;
        Image image = new Image(panoUrl.toExternalForm());
        if (image.isError()) return null;
        SubScene scene = new PanoramaView().build(image, 440, 360);
        scene.setStyle("-fx-background-radius: 4;");
        return scene;
    }

    // ── Category color ────────────────────────────────────────────────────────
    private static String catColor(String subject) {
        if (subject == null) return "#6b7280";
        return switch (subject.toLowerCase()) {
            case "math"      -> "#2563eb";
            case "english"   -> "#7c3aed";
            case "science"   -> "#16a34a";
            case "arts"      -> "#ea580c";
            case "history"   -> "#b45309";
            case "athletics" -> "#0891b2";
            case "admin"     -> "#dc2626";
            case "dining"    -> "#d97706";
            case "reference" -> "#7c3aed";
            default          -> "#6b7280";
        };
    }

    // ── Report error ──────────────────────────────────────────────────────────
    @FXML
    private void onReportError() {
        TextArea area = new TextArea();
        area.setPromptText("Describe the error — wrong room name, missing location, incorrect floor, etc.");
        area.setWrapText(true);
        area.setPrefRowCount(6);
        area.setStyle("-fx-font-size: 13;");

        VBox content = new VBox(8, new Label("What's wrong with the map?"), area);
        content.setPadding(new Insets(4));
        ((Label) content.getChildren().get(0)).setStyle("-fx-font-size: 13; -fx-text-fill: #444444;");

        ButtonType send   = new ButtonType("Send Report", ButtonBar.ButtonData.OK_DONE);
        Dialog<String> dialog = new Dialog<>();
        dialog.setTitle("Report Map Error");
        dialog.setHeaderText("Your report will be emailed to the LabLife team.");
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.CANCEL, send);
        dialog.getDialogPane().setContent(content);
        dialog.getDialogPane().setPrefWidth(440);

        Button sendBtn = (Button) dialog.getDialogPane().lookupButton(send);
        sendBtn.setStyle("-fx-background-color: #c0392b; -fx-text-fill: white; -fx-font-weight: bold;");
        sendBtn.setDisable(true);
        area.textProperty().addListener((obs, old, val) -> sendBtn.setDisable(val.isBlank()));

        dialog.setResultConverter(bt -> bt == send ? area.getText().strip() : null);
        dialog.showAndWait().ifPresent(report -> {
            if (report == null || report.isBlank()) return;
            try {
                String subject = URLEncoder.encode("LabLife Map Error Report", StandardCharsets.UTF_8)
                        .replace("+", "%20");
                String body = URLEncoder.encode(report, StandardCharsets.UTF_8).replace("+", "%20");
                URI uri = new URI("mailto:zeidanwanted@gmail.com?subject=" + subject + "&body=" + body);
                if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.MAIL))
                    Desktop.getDesktop().mail(uri);
            } catch (Exception ex) { ex.printStackTrace(); }
        });
    }

    @FXML
    private void onBack() {
        try {
            FXMLLoader loader = new FXMLLoader(App.class.getResource("fxml/planner/today-dashboard.fxml"));
            Parent root = loader.load();
            Stage stage = (Stage) rootPane.getScene().getWindow();
            stage.setScene(new Scene(root, 900, 640));
            stage.setTitle("LabLife — Today's Overview");
        } catch (IOException e) { e.printStackTrace(); }
    }
}
