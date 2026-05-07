package edu.uchicago.ucls.lablife.controllers.map;

import edu.uchicago.ucls.lablife.App;
import javafx.fxml.FXML;
import javafx.scene.control.TextArea;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.geometry.Insets;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.SubScene;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.awt.Desktop;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.net.URI;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.ResourceBundle;

public class MapDashboardController implements Initializable {

    @FXML private BorderPane     rootPane;
    @FXML private TextField      searchField;
    @FXML private VBox           roomList;
    @FXML private Label          resultCount;
    @FXML private Button         filterButton;
    @FXML private ComboBox<String> sortBox;
    @FXML private ImageView      mapImageView;

    private final RoomRepository repo = new RoomRepository();

    private final List<String>  selectedBuildings = new ArrayList<>();
    private final List<Integer> selectedFloors    = new ArrayList<>();
    private final List<String>  selectedSubjects  = new ArrayList<>();

    private static final String SORT_NAME     = "Name (A–Z)";
    private static final String SORT_ROOM_NUM = "Room number";
    private static final String SORT_BUILDING = "Building";
    private static final String SORT_FLOOR    = "Floor";

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        sortBox.getItems().addAll(SORT_NAME, SORT_ROOM_NUM, SORT_BUILDING, SORT_FLOOR);
        sortBox.getSelectionModel().select(SORT_NAME);
        sortBox.valueProperty().addListener((obs, old, val) -> applyFilters());

        if (mapImageView != null) {
            URL imgUrl = getClass().getResource("/edu/uchicago/ucls/lablife/images/campus-map.jpg");
            if (imgUrl != null) {
                mapImageView.setImage(new Image(imgUrl.toExternalForm(), true));
            }
        }
        applyFilters();
        searchField.textProperty().addListener((obs, old, val) -> applyFilters());
    }

    private void applyFilters() {
        List<Room> rooms = repo.filter(searchField.getText(), selectedBuildings, selectedFloors, selectedSubjects);
        rooms.sort(currentComparator());
        renderRooms(rooms);
        int active = selectedBuildings.size() + selectedFloors.size() + selectedSubjects.size();
        filterButton.setText(active == 0 ? "Filter" : "Filter (" + active + ")");
    }

    private Comparator<Room> currentComparator() {
        Comparator<String>  nullSafeStr = Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER);
        Comparator<Integer> nullSafeInt = Comparator.nullsLast(Comparator.naturalOrder());
        Comparator<Room> byName = Comparator.comparing(r -> r.name, nullSafeStr);
        String sel = sortBox.getValue();
        if (sel == null) return byName;
        return switch (sel) {
            case SORT_ROOM_NUM -> Comparator.comparing((Room r) -> r.roomNumber, nullSafeStr).thenComparing(byName);
            case SORT_BUILDING -> Comparator.comparing((Room r) -> r.building,   nullSafeStr).thenComparing(byName);
            case SORT_FLOOR    -> Comparator.comparing((Room r) -> r.floor,      nullSafeInt).thenComparing(byName);
            default            -> byName;
        };
    }

    private void renderRooms(List<Room> rooms) {
        roomList.getChildren().clear();
        resultCount.setText(rooms.size() + (rooms.size() == 1 ? " room" : " rooms"));
        if (rooms.isEmpty()) {
            Label empty = new Label("No rooms match your search.");
            empty.setStyle("-fx-font-size: 13; -fx-text-fill: #999999; -fx-padding: 8 0 0 2;");
            roomList.getChildren().add(empty);
            return;
        }
        for (Room r : rooms) {
            roomList.getChildren().add(buildCard(r));
        }
    }

    private VBox buildCard(Room r) {
        VBox card = new VBox(4);
        card.setPadding(new Insets(12, 16, 12, 16));
        String baseStyle = "-fx-border-color: #e0e0e0 #e0e0e0 #e0e0e0 #800000;"
                + "-fx-border-width: 1 1 1 4;"
                + "-fx-background-radius: 3;";
        card.setStyle("-fx-background-color: white;" + baseStyle);
        card.setOnMouseEntered(e -> card.setStyle("-fx-background-color: #f5ecec;" + baseStyle + "-fx-cursor: hand;"));
        card.setOnMouseExited(e -> card.setStyle("-fx-background-color: white;" + baseStyle));
        card.setOnMouseClicked(e -> showRoomDetails(r));

        HBox titleRow = new HBox(8);
        Label name = new Label(r.name);
        name.setStyle("-fx-font-size: 14; -fx-font-weight: bold; -fx-text-fill: #222222;");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        Label number = new Label(r.roomNumber != null ? r.roomNumber : "");
        number.setStyle("-fx-font-size: 12; -fx-text-fill: #800000; -fx-font-weight: bold;");
        titleRow.getChildren().addAll(name, spacer, number);

        StringBuilder meta = new StringBuilder();
        if (r.building != null) meta.append(r.building);
        if (r.floor != null) {
            if (!meta.isEmpty()) meta.append(" · ");
            meta.append("Floor ").append(r.floor);
        }
        if (r.subject != null) {
            if (!meta.isEmpty()) meta.append(" · ");
            meta.append(r.subject);
        } else if (r.category != null) {
            if (!meta.isEmpty()) meta.append(" · ");
            meta.append(r.category);
        }

        card.getChildren().add(titleRow);
        if (!meta.isEmpty()) {
            Label metaLbl = new Label(meta.toString());
            metaLbl.setStyle("-fx-font-size: 11; -fx-text-fill: #666666;");
            card.getChildren().add(metaLbl);
        }
        if (r.description != null && !r.description.isBlank()) {
            Label desc = new Label(r.description);
            desc.setWrapText(true);
            desc.setStyle("-fx-font-size: 12; -fx-text-fill: #444444;");
            card.getChildren().add(desc);
        }
        return card;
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

    private void showRoomDetails(Room r) {
        Dialog<Void> dialog = new Dialog<>();
        dialog.setTitle(r.name);
        dialog.setHeaderText(r.name + (r.roomNumber != null ? "  ·  " + r.roomNumber : ""));

        VBox content = new VBox(12);
        content.setPadding(new Insets(8, 4, 4, 4));
        content.setPrefWidth(560);

        StringBuilder meta = new StringBuilder();
        if (r.building != null) meta.append(r.building);
        if (r.floor != null) {
            if (!meta.isEmpty()) meta.append(" · ");
            meta.append("Floor ").append(r.floor);
        }
        if (r.subject != null) {
            if (!meta.isEmpty()) meta.append(" · ");
            meta.append(r.subject);
        } else if (r.category != null) {
            if (!meta.isEmpty()) meta.append(" · ");
            meta.append(r.category);
        }
        if (!meta.isEmpty()) {
            Label metaLbl = new Label(meta.toString());
            metaLbl.setStyle("-fx-font-size: 13; -fx-text-fill: #800000; -fx-font-weight: bold;");
            content.getChildren().add(metaLbl);
        }

        if (r.description != null && !r.description.isBlank()) {
            Label desc = new Label(r.description);
            desc.setWrapText(true);
            desc.setStyle("-fx-font-size: 13; -fx-text-fill: #444444;");
            content.getChildren().add(desc);
        }

        SubScene panorama = buildPanoramaIfPresent(r);
        if (panorama != null) {
            Label hint = new Label("Drag to look around · scroll to zoom");
            hint.setStyle("-fx-font-size: 11; -fx-text-fill: #888888;");
            content.getChildren().addAll(panorama, hint);
        } else if (r.photoPath != null && !r.photoPath.isBlank()) {
            boolean any = false;
            for (String path : r.photoPath.split(",")) {
                String trimmed = path.trim();
                if (trimmed.isEmpty()) continue;
                ImageView iv = loadPhoto(trimmed);
                if (iv == null) continue;
                iv.setFitWidth(540);
                iv.setPreserveRatio(true);
                iv.setSmooth(true);
                content.getChildren().add(iv);
                any = true;
            }
            if (!any) {
                Label noPhoto = new Label("No photo available for this room.");
                noPhoto.setStyle("-fx-font-size: 12; -fx-text-fill: #999999; -fx-font-style: italic;");
                content.getChildren().add(noPhoto);
            }
        } else {
            Label noPhoto = new Label("No photo available for this room.");
            noPhoto.setStyle("-fx-font-size: 12; -fx-text-fill: #999999; -fx-font-style: italic;");
            content.getChildren().add(noPhoto);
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

    private ImageView loadPhoto(String photoPath) {
        if (photoPath == null || photoPath.isBlank()) return null;
        String absolute = photoPath.startsWith("/") ? photoPath : "/" + photoPath;
        URL classpath = App.class.getResource(absolute);
        if (classpath != null) {
            return new ImageView(new Image(classpath.toExternalForm()));
        }
        Path p = Paths.get(photoPath);
        if (Files.exists(p)) {
            return new ImageView(new Image(p.toUri().toString()));
        }
        return null;
    }


    @FXML
    private void onOpenFilter() {
        Dialog<Boolean> dialog = new Dialog<>();
        dialog.setTitle("Filter rooms");
        dialog.setHeaderText("Show rooms that match any selected option in each group.");

        VBox buildingBox = buildCheckGroup(repo.distinctBuildings(), selectedBuildings);
        VBox floorBox    = buildIntCheckGroup(repo.distinctFloors(), selectedFloors);
        VBox subjectBox  = buildCheckGroup(repo.distinctSubjects(), selectedSubjects);

        VBox content = new VBox(16,
            sectionHeader("Building"), buildingBox,
            sectionHeader("Floor"),    floorBox,
            sectionHeader("Subject"),  subjectBox
        );
        content.setPadding(new Insets(8, 4, 4, 4));

        ButtonType apply = new ButtonType("Apply", ButtonBar.ButtonData.OK_DONE);
        ButtonType clear = new ButtonType("Clear all", ButtonBar.ButtonData.LEFT);
        dialog.getDialogPane().getButtonTypes().addAll(clear, ButtonType.CANCEL, apply);
        dialog.getDialogPane().setContent(content);
        dialog.getDialogPane().setPrefWidth(420);

        Button clearBtn = (Button) dialog.getDialogPane().lookupButton(clear);
        clearBtn.addEventFilter(javafx.event.ActionEvent.ACTION, e -> {
            buildingBox.getChildren().forEach(n -> { if (n instanceof CheckBox cb) cb.setSelected(false); });
            floorBox.getChildren().forEach(n ->    { if (n instanceof CheckBox cb) cb.setSelected(false); });
            subjectBox.getChildren().forEach(n ->  { if (n instanceof CheckBox cb) cb.setSelected(false); });
            e.consume();
        });

        dialog.setResultConverter(bt -> bt == apply);
        dialog.showAndWait().ifPresent(applied -> {
            if (!applied) return;
            selectedBuildings.clear();
            for (var n : buildingBox.getChildren()) {
                if (n instanceof CheckBox cb && cb.isSelected()) selectedBuildings.add(cb.getText());
            }
            selectedFloors.clear();
            for (var n : floorBox.getChildren()) {
                if (n instanceof CheckBox cb && cb.isSelected()) {
                    selectedFloors.add((Integer) cb.getUserData());
                }
            }
            selectedSubjects.clear();
            for (var n : subjectBox.getChildren()) {
                if (n instanceof CheckBox cb && cb.isSelected()) selectedSubjects.add(cb.getText());
            }
            applyFilters();
        });
    }

    private Label sectionHeader(String text) {
        Label l = new Label(text);
        l.setStyle("-fx-font-size: 13; -fx-font-weight: bold; -fx-text-fill: #800000;");
        return l;
    }

    private VBox buildCheckGroup(List<String> options, List<String> currentlySelected) {
        VBox box = new VBox(4);
        for (String opt : options) {
            CheckBox cb = new CheckBox(opt);
            cb.setSelected(currentlySelected.contains(opt));
            box.getChildren().add(cb);
        }
        return box;
    }

    private VBox buildIntCheckGroup(List<Integer> options, List<Integer> currentlySelected) {
        VBox box = new VBox(4);
        for (Integer opt : options) {
            CheckBox cb = new CheckBox("Floor " + opt);
            cb.setUserData(opt);
            cb.setSelected(currentlySelected.contains(opt));
            box.getChildren().add(cb);
        }
        return box;
    }

    @FXML
    private void onReportError() {
        TextArea area = new TextArea();
        area.setPromptText("Describe the error — wrong room name, missing location, incorrect floor, etc.");
        area.setWrapText(true);
        area.setPrefRowCount(6);
        area.setStyle("-fx-font-size: 13;");

        VBox content = new VBox(8,
            new Label("What's wrong with the map?"),
            area
        );
        content.setPadding(new Insets(4, 4, 4, 4));
        ((Label) content.getChildren().get(0)).setStyle(
            "-fx-font-size: 13; -fx-text-fill: #444444;");

        ButtonType send   = new ButtonType("Send Report", ButtonBar.ButtonData.OK_DONE);
        ButtonType cancel = ButtonType.CANCEL;

        Dialog<String> dialog = new Dialog<>();
        dialog.setTitle("Report Map Error");
        dialog.setHeaderText("Your report will be emailed to the LabLife team.");
        dialog.getDialogPane().getButtonTypes().addAll(cancel, send);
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
                String body = URLEncoder.encode(report, StandardCharsets.UTF_8)
                        .replace("+", "%20");
                URI uri = new URI("mailto:zeidanwanted@gmail.com?subject=" + subject + "&body=" + body);
                if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.MAIL)) {
                    Desktop.getDesktop().mail(uri);
                }
            } catch (Exception ex) {
                ex.printStackTrace();
            }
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
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
