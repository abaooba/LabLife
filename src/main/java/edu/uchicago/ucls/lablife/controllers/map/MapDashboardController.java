package edu.uchicago.ucls.lablife.controllers.map;

import edu.uchicago.ucls.lablife.App;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.geometry.Insets;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.io.IOException;
import java.net.URL;
import java.util.List;
import java.util.ResourceBundle;

public class MapDashboardController implements Initializable {

    @FXML private BorderPane rootPane;
    @FXML private TextField  searchField;
    @FXML private VBox       roomList;
    @FXML private Label      resultCount;

    private final RoomRepository repo = new RoomRepository();

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        renderRooms(repo.findAll());
        searchField.textProperty().addListener((obs, old, val) -> renderRooms(repo.search(val)));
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
        card.setStyle("-fx-background-color: white;"
                + "-fx-border-color: #e0e0e0 #e0e0e0 #e0e0e0 #800000;"
                + "-fx-border-width: 1 1 1 4;"
                + "-fx-background-radius: 3;");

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
        if (r.category != null) {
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
