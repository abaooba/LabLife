package edu.uchicago.ucls.lablife.controllers;

import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.geometry.Insets;
import javafx.scene.control.Alert;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.net.URL;
import java.util.List;
import java.util.ResourceBundle;

public class TransitController implements Initializable {

    @FXML private VBox transitCards;

    private Runnable onBack;

    record TransitOption(String route, String stop, String walk) {}

    private static final List<TransitOption> OPTIONS = List.of(
            new TransitOption("Bus 6, 28, 55", "S Hyde Park & 56th St", "2 min walk"),
            new TransitOption("Bus 59, 171, 172", "59th & Kimbark", "3 min walk"),
            new TransitOption("Metra Electric", "59th St University of Chicago station", "Short walk"),
            new TransitOption("Green Line CTA", "51st/53rd St station", "11 min walk"),
            new TransitOption("UGo Shuttle", "Free with Lab Schools ID", "Campus shuttle")
    );

    public void setOnBack(Runnable onBack) {
        this.onBack = onBack;
    }

    @Override
    public void initialize(URL url, ResourceBundle resourceBundle) {
        transitCards.getChildren().setAll(OPTIONS.stream().map(this::buildCard).toList());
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

        text.getChildren().addAll(route, stop);
        card.getChildren().addAll(text, walk);
        return card;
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
