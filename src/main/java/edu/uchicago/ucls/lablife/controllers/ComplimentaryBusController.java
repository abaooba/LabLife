package edu.uchicago.ucls.lablife.controllers;

import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.geometry.Insets;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.net.URL;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.ResourceBundle;

public class ComplimentaryBusController implements Initializable {

    @FXML private BorderPane rootPane;
    @FXML private ComboBox<String> routeBox;
    @FXML private VBox routeRows;
    @FXML private TextField searchBar;
    @FXML private Label lblSearchCount;

    private final TextHighlighter highlighter = new TextHighlighter();
    private Runnable onBack;

    public record Stop(String pickup, String intersection, String dropoff) {}

    public static final Map<String, List<Stop>> ROUTES = new LinkedHashMap<>();

    static {
        ROUTES.put("West Loop / South Loop", List.of(
                new Stop("7:10 a.m. NW", "Adams and Racine", "4:15-4:20 p.m. SE"),
                new Stop("7:13 a.m. NW", "Harrison and Racine", "4:10-4:15 p.m. SE"),
                new Stop("7:20 a.m. SE", "Roosevelt and Halsted", "4:05-4:10 p.m. NE"),
                new Stop("7:28 a.m. NW", "Michigan and 13th", "3:55-4 p.m. SE"),
                new Stop("7:36 a.m. NW", "Michigan and 31st", "3:45-3:50 p.m. SE")
        ));
        ROUTES.put("Ravenswood / Lakeview", List.of(
                new Stop("7:00 a.m. NW", "Lincoln and Montrose", "4:20-4:25 p.m. NE"),
                new Stop("7:08 a.m. NW", "Addison and Ashland", "4:10-4:15 p.m. NE"),
                new Stop("7:18 a.m. NW", "Belmont and Halsted", "4-4:05 p.m. NE"),
                new Stop("7:25 a.m. NW", "Oakdale and Inner Lakeshore", "3:55-4 p.m. SE")
        ));
        ROUTES.put("Lincoln Park / DePaul / Gold Coast", List.of(
                new Stop("7:00 a.m. NE", "Fullerton and Geneva", "4:20-4:25 p.m. SE"),
                new Stop("7:06 a.m. NW", "Sheffield and Webster", "4:15-4:20 p.m. NE"),
                new Stop("7:11 a.m. SW", "Armitage and Orchard", "4:10-4:15 p.m. NE"),
                new Stop("7:16 a.m.", "1730 N. Clark", "4:05-4:10 p.m."),
                new Stop("7:22 a.m. NW", "Delaware and Michigan", "4-4:05 p.m. SE"),
                new Stop("7:30 a.m. NW", "Grand and Michigan", "3:55-4 p.m. SE")
        ));
        ROUTES.put("Beverly / Evergreen Park", List.of(
                new Stop("7:10 a.m. NE", "107th and Longwood", "4:10-4:15 p.m. NW"),
                new Stop("7:14 a.m. SE", "99th and Longwood", "4:05-4:10 p.m. NW"),
                new Stop("7:17 a.m. SE", "95th and Longwood", "4-4:05 p.m. NW")
        ));
    }

    public void setOnBack(Runnable onBack) {
        this.onBack = onBack;
    }

    @Override
    public void initialize(URL url, ResourceBundle resourceBundle) {
        routeBox.getItems().setAll(ROUTES.keySet());
        routeBox.valueProperty().addListener((obs, oldRoute, newRoute) -> renderRoute(newRoute));
        routeBox.getSelectionModel().selectFirst();

        searchBar.textProperty().addListener((obs, oldVal, newVal) -> {
            String q = newVal.trim();
            if (q.isEmpty()) {
                highlighter.clear();
                lblSearchCount.setText("");
            } else {
                int count = highlighter.highlight(routeRows, q);
                lblSearchCount.setText(count > 0 ? count + " found" : "No results");
            }
        });
    }

    private void renderRoute(String routeName) {
        routeRows.getChildren().clear();
        List<Stop> stops = ROUTES.get(routeName);
        if (stops == null) return;

        GridPane header = buildRow("Pick Up", "Intersection", "Drop Off", true);
        routeRows.getChildren().add(header);
        for (Stop stop : stops) {
            routeRows.getChildren().add(buildRow(stop.pickup(), stop.intersection(), stop.dropoff(), false));
        }
        if (searchBar != null && !searchBar.getText().isBlank()) {
            int count = highlighter.highlight(routeRows, searchBar.getText().trim());
            if (lblSearchCount != null)
                lblSearchCount.setText(count > 0 ? count + " found" : "No results");
        }
    }

    private GridPane buildRow(String pickup, String intersection, String dropoff, boolean header) {
        GridPane row = new GridPane();
        row.setHgap(12);
        row.setPadding(new Insets(10, 12, 10, 12));
        row.setStyle(header
                ? "-fx-background-color: #800000; -fx-background-radius: 6;"
                : "-fx-background-color: white; -fx-border-color: #e1e1e1; -fx-border-radius: 6; -fx-background-radius: 6;");

        Label pickupLabel = cell(pickup, header);
        Label intersectionLabel = cell(intersection, header);
        Label dropoffLabel = cell(dropoff, header);

        row.add(pickupLabel, 0, 0);
        row.add(intersectionLabel, 1, 0);
        row.add(dropoffLabel, 2, 0);
        GridPane.setHgrow(pickupLabel, Priority.ALWAYS);
        GridPane.setHgrow(intersectionLabel, Priority.ALWAYS);
        GridPane.setHgrow(dropoffLabel, Priority.ALWAYS);
        return row;
    }

    private Label cell(String text, boolean header) {
        Label label = new Label(text);
        label.setWrapText(true);
        label.setMaxWidth(Double.MAX_VALUE);
        label.setStyle(header
                ? "-fx-font-size: 12; -fx-font-weight: bold; -fx-text-fill: white;"
                : "-fx-font-size: 12; -fx-text-fill: #333333;");
        return label;
    }

    @FXML
    private void onBack() {
        if (onBack != null) onBack.run();
    }
}
