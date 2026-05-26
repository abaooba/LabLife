package edu.uchicago.ucls.lablife.controllers;

import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.geometry.Insets;
import javafx.scene.control.Alert;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.net.URL;
import java.time.Duration;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.ResourceBundle;

public class TransitController implements Initializable {

    @FXML private BorderPane rootPane;
    @FXML private VBox transitCards;
    @FXML private TextField searchBar;
    @FXML private Label lblSearchCount;

    private final TextHighlighter highlighter = new TextHighlighter();
    private Runnable onBack;

    public record TransitOption(String route, String stop, String walk, String lastDeparture) {}

    public static final List<TransitOption> OPTIONS = List.of(
            new TransitOption("Metra Electric", "59th St", "Short walk", "11:42 PM"),
            new TransitOption("Metra Electric", "55th-57th St", "Short walk", "11:40 PM"),
            new TransitOption("Metra Electric", "51st/53rd St", "Short walk", "11:38 PM"),
            new TransitOption("Metra Electric", "63rd St", "Short walk", "11:35 PM"),
            new TransitOption("CTA Green Line", "Cottage Grove", "11 min walk", "12:58 AM"),
            new TransitOption("CTA Bus", "55th St", "Nearby", "11:50 PM"),
            new TransitOption("CTA Bus", "53rd St", "Nearby", "11:45 PM")
    );
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("h:mm a");

    public void setOnBack(Runnable onBack) {
        this.onBack = onBack;
    }

    @Override
    public void initialize(URL url, ResourceBundle resourceBundle) {
        transitCards.getChildren().setAll(OPTIONS.stream().map(this::buildCard).toList());

        searchBar.textProperty().addListener((obs, oldVal, newVal) -> {
            String q = newVal.trim();
            if (q.isEmpty()) {
                highlighter.clear();
                lblSearchCount.setText("");
            } else {
                int count = highlighter.highlight(rootPane.getCenter(), q);
                lblSearchCount.setText(count > 0 ? count + " found" : "No results");
            }
        });
    }

    private HBox buildCard(TransitOption option) {
        HBox card = new HBox(14);
        card.setPadding(new Insets(16, 18, 16, 18));
        card.setStyle("-fx-background-color: white;"
                + "-fx-border-color: #e1e1e1 #e1e1e1 #e1e1e1 #800000;"
                + "-fx-border-width: 1 1 1 4;"
                + "-fx-background-radius: 8; -fx-border-radius: 8;");

        VBox text = new VBox(5);
        HBox.setHgrow(text, Priority.ALWAYS);

        Label route = new Label(option.route());
        route.setStyle("-fx-font-size: 16; -fx-font-weight: bold; -fx-text-fill: #800000;");

        Label stop = new Label(option.stop());
        stop.setWrapText(true);
        stop.setStyle("-fx-font-size: 13; -fx-text-fill: #333333;");

        Label walk = new Label(option.walk());
        walk.setStyle("-fx-font-size: 12; -fx-text-fill: #666666; -fx-font-weight: bold;");
        Label badge = departureBadge(option.lastDeparture());

        text.getChildren().addAll(route, stop);
        VBox meta = new VBox(6, walk, badge);
        card.getChildren().addAll(text, meta);
        return card;
    }

    private Label departureBadge(String lastDeparture) {
        LocalTime now = LocalTime.now();
        LocalTime departure = LocalTime.parse(lastDeparture, TIME_FMT);
        long minutesUntil = Duration.between(now, departure).toMinutes();
        if (departure.isBefore(LocalTime.of(3, 0)) && now.isAfter(LocalTime.NOON)) {
            minutesUntil += 24 * 60;
        }

        boolean endingSoon = minutesUntil >= 0 && minutesUntil <= 60;
        Label badge = new Label(minutesUntil < 0 ? "Service ended" : "Last departure at " + lastDeparture);
        badge.setVisible(minutesUntil < 0 || endingSoon);
        badge.setManaged(minutesUntil < 0 || endingSoon);
        badge.setStyle((minutesUntil < 0
                ? "-fx-background-color: #eeeeee; -fx-text-fill: #666666;"
                : "-fx-background-color: #b91c1c; -fx-text-fill: white;")
                + "-fx-font-size: 10; -fx-font-weight: bold; -fx-padding: 3 8; -fx-background-radius: 10;");
        return badge;
    }

    @FXML
    private void onBack() {
        if (onBack != null) onBack.run();
    }

    @FXML
    private void onGetTransitInfo() {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("LabLife - Transit Info");
        alert.setHeaderText("Nearby public transit for UChicago / Lab");
        alert.setContentText("""
                Metra Electric:
                - 59th St
                - 55th-57th St
                - 51st/53rd St
                - 63rd St

                CTA Green Line:
                - Cottage Grove

                CTA Bus Routes:
                - 55
                - 6
                - 2
                """);
        alert.showAndWait();
    }
}
