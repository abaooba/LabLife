package edu.uchicago.ucls.lablife.controllers.planner;

import com.google.gson.reflect.TypeToken;
import edu.uchicago.ucls.lablife.App;
import edu.uchicago.ucls.lablife.controllers.DirectoryController;
import edu.uchicago.ucls.lablife.controllers.NeighborhoodController;
import edu.uchicago.ucls.lablife.controllers.SharedSettingsDialog;
import edu.uchicago.ucls.lablife.controllers.SharedUiSettings;
import edu.uchicago.ucls.lablife.controllers.SummerLabController;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.geometry.Insets;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Alert;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.io.IOException;
import java.lang.reflect.Type;
import java.net.URL;
import java.nio.file.Files;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.ResourceBundle;
import java.util.stream.Collectors;

public class TodayDashboardController implements Initializable {

    @FXML private BorderPane rootPane;
    @FXML private HBox       topHeaderBar;
    @FXML private Button     btnSettings;
    @FXML private Label      lblDayName;
    @FXML private Label      lblDate;
    @FXML private VBox       todayCards;
    @FXML private VBox       tomorrowCards;
    @FXML private ImageView  imgPhoenix;
    private int textSize = 12;
    private String accentColor = "#800000";

    private static final DateTimeFormatter FRIENDLY_FMT = DateTimeFormatter.ofPattern("EEEE, MMMM d");
    private static final DateTimeFormatter YEAR_FMT     = DateTimeFormatter.ofPattern("yyyy");

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        textSize = SharedUiSettings.getFontSize(textSize);
        accentColor = SharedUiSettings.getAccentColor(accentColor);
        applyTheme();
        LocalDate today    = LocalDate.now();
        LocalDate tomorrow = today.plusDays(1);

        lblDayName.setText(today.format(FRIENDLY_FMT));
        lblDate.setText(today.format(YEAR_FMT));
        loadPhoenixHeroImage();
        addDailyFunFact(today);

        List<HomeworkRecord> all = loadHomework();
        populateSection(todayCards,    all, today);
        populateSection(tomorrowCards, all, tomorrow);

        NotificationService.scheduleOnShown(rootPane);
    }

    private void applyTheme() {
        if (rootPane != null) {
            rootPane.setStyle("-fx-background-color: #f4f4f4; -fx-font-size: " + textSize + ";");
        }
        if (topHeaderBar != null) {
            topHeaderBar.setStyle("-fx-background-color: " + accentColor + "; -fx-padding: 12 20;");
        }
        if (btnSettings != null) {
            btnSettings.setStyle("-fx-background-color: white; -fx-text-fill: " + accentColor + ";"
                    + "-fx-padding: 6 14; -fx-background-radius: 4;"
                    + "-fx-border-color: " + accentColor + "; -fx-border-radius: 4;"
                    + "-fx-cursor: hand; -fx-font-size: " + textSize + "; -fx-font-weight: bold;");
        }
    }

    @FXML
    private void onSettings() {
        SharedSettingsDialog.show("Dashboard Settings - LabLife", "Customize LabLife", textSize, accentColor)
                .ifPresent(settings -> {
                    textSize = settings.fontSize();
                    accentColor = settings.accentColor();
                    SharedUiSettings.setFontSize(textSize);
                    SharedUiSettings.setAccentColor(accentColor);
                    applyTheme();
                });
    }

    private void loadPhoenixHeroImage() {
        if (imgPhoenix == null) return;
        String phoenixUrl = "https://creative.uchicago.edu/files/2023/09/UChicago_Phoenix_Outlined_1Color_Maroon_RGB.png";
        try {
            Image image = new Image(phoenixUrl, true);
            imgPhoenix.setImage(image);
            image.exceptionProperty().addListener((obs, oldVal, ex) -> {
                if (ex != null) {
                    imgPhoenix.setStyle("-fx-background-color: rgba(255,255,255,0.15); -fx-border-color: #ffe5ea; -fx-border-radius: 8;");
                }
            });
        } catch (Exception ex) {
            imgPhoenix.setStyle("-fx-background-color: rgba(255,255,255,0.15); -fx-border-color: #ffe5ea; -fx-border-radius: 8;");
        }
    }

    private void addDailyFunFact(LocalDate date) {
        String fact = LabFunFacts.factForDate(date);
        if (fact.isBlank() || lblDate == null || !(lblDate.getParent() instanceof VBox)) return;
        VBox dateCol = (VBox) lblDate.getParent();

        Label header = new Label("Lab fact of the day");
        header.setStyle("-fx-font-size: 11; -fx-font-weight: bold; -fx-text-fill: #800000;"
                + "-fx-padding: 14 0 0 0;");

        Label body = new Label(fact);
        body.setWrapText(true);
        body.setMaxWidth(440);
        body.setStyle("-fx-font-size: 13; -fx-text-fill: #333333; -fx-font-style: italic;");

        dateCol.getChildren().addAll(header, body);
    }

    private void populateSection(VBox container, List<HomeworkRecord> all, LocalDate date) {
        List<HomeworkRecord> items = all.stream()
                .filter(r -> date.toString().equals(r.dueDate))
                .collect(Collectors.toList());

        if (items.isEmpty()) {
            Label empty = new Label("Nothing due.");
            empty.setStyle("-fx-font-size: 13; -fx-text-fill: #999999; -fx-padding: 4 0 4 2;");
            container.getChildren().add(empty);
        } else {
            for (HomeworkRecord r : items) {
                container.getChildren().add(buildCard(r));
            }
        }
    }

    private VBox buildCard(HomeworkRecord r) {
        String color = (r.color != null && !r.color.isBlank()) ? r.color : accentColor;

        VBox card = new VBox(4);
        card.setPadding(new Insets(10, 14, 10, 14));
        card.setStyle("-fx-background-color: white;"
                + "-fx-border-color: #e0e0e0 #e0e0e0 #e0e0e0 " + color + ";"
                + "-fx-border-width: 1 1 1 4;"
                + "-fx-background-radius: 3;");

        Label title = new Label(r.task != null ? r.task : "Untitled");
        title.setWrapText(true);
        title.setStyle("-fx-font-size: 14; -fx-font-weight: bold;"
                + (r.done ? "-fx-text-fill: #999999; -fx-strikethrough: true;"
                          : "-fx-text-fill: #222222;"));
        card.getChildren().add(title);

        StringBuilder meta = new StringBuilder();
        if (r.type    != null && !r.type.isBlank())    meta.append(r.type);
        if (r.subject != null && !r.subject.isBlank()) {
            if (!meta.isEmpty()) meta.append(" · ");
            meta.append(r.subject);
        }
        if (!meta.isEmpty()) {
            Label metaLbl = new Label(meta.toString());
            metaLbl.setStyle("-fx-font-size: 11; -fx-text-fill: #666666;");
            card.getChildren().add(metaLbl);
        }

        return card;
    }

    @FXML
    private void onOpenPlanner() {
        try {
            FXMLLoader loader = new FXMLLoader(App.class.getResource("fxml/planner-view.fxml"));
            Parent root = loader.load();
            Stage stage = (Stage) rootPane.getScene().getWindow();
            stage.setScene(new Scene(root, 1100, 720));
            stage.setTitle("LabLife — Academic Planner");
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    @FXML
    private void onOpenMap() {
        try {
            FXMLLoader loader = new FXMLLoader(App.class.getResource("fxml/map/map-dashboard.fxml"));
            Parent root = loader.load();
            Stage stage = (Stage) rootPane.getScene().getWindow();
            stage.setScene(new Scene(root, 1000, 680));
            stage.setTitle("LabLife — School Map");
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    @FXML
    private void onOpenBellSchedule() {
        try {
            FXMLLoader loader = new FXMLLoader(App.class.getResource("fxml/planner/bell-schedule.fxml"));
            Parent root = loader.load();
            BellScheduleController ctrl = loader.getController();
            Stage stage = (Stage) rootPane.getScene().getWindow();
            ctrl.setOnBack(() -> {
                try {
                    FXMLLoader homeLoader = new FXMLLoader(App.class.getResource("fxml/planner/today-dashboard.fxml"));
                    Parent homeRoot = homeLoader.load();
                    stage.setScene(new Scene(homeRoot, 900, 640));
                    stage.setTitle("LabLife — Today's Overview");
                } catch (IOException ex) { ex.printStackTrace(); }
            });
            stage.setScene(new Scene(root, 900, 680));
            stage.setTitle("LabLife — Bell Schedule");
        } catch (IOException e) { e.printStackTrace(); }
    }

    @FXML
    private void onOpenSchedule() {
        try {
            FXMLLoader loader = new FXMLLoader(App.class.getResource("fxml/planner/recurring-schedule.fxml"));
            Parent root = loader.load();
            RecurringScheduleController ctrl = loader.getController();
            Stage stage = (Stage) rootPane.getScene().getWindow();
            ctrl.setOnBack(() -> {
                try {
                    FXMLLoader homeLoader = new FXMLLoader(App.class.getResource("fxml/planner/today-dashboard.fxml"));
                    Parent homeRoot = homeLoader.load();
                    stage.setScene(new Scene(homeRoot, 900, 640));
                    stage.setTitle("LabLife — Today's Overview");
                } catch (IOException ex) {
                    ex.printStackTrace();
                }
            });
            stage.setScene(new Scene(root, 1000, 680));
            stage.setTitle("LabLife — My Schedule");
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    @FXML
    private void onOpenSummerLab() {
        try {
            FXMLLoader loader = new FXMLLoader(App.class.getResource("fxml/summer-lab.fxml"));
            Parent root = loader.load();
            SummerLabController ctrl = loader.getController();
            Stage stage = (Stage) rootPane.getScene().getWindow();
            ctrl.setOnBack(() -> {
                try {
                    FXMLLoader homeLoader = new FXMLLoader(App.class.getResource("fxml/planner/today-dashboard.fxml"));
                    Parent homeRoot = homeLoader.load();
                    stage.setScene(new Scene(homeRoot, 900, 640));
                    stage.setTitle("LabLife — Today's Overview");
                } catch (IOException ex) { ex.printStackTrace(); }
            });
            stage.setScene(new Scene(root, 900, 680));
            stage.setTitle("LabLife — Summer Lab");
        } catch (IOException e) { e.printStackTrace(); }
    }

    @FXML
    private void onOpenNeighborhood() {
        try {
            FXMLLoader loader = new FXMLLoader(App.class.getResource("fxml/neighborhood.fxml"));
            Parent root = loader.load();
            NeighborhoodController ctrl = loader.getController();
            Stage stage = (Stage) rootPane.getScene().getWindow();
            ctrl.setOnBack(() -> {
                try {
                    FXMLLoader homeLoader = new FXMLLoader(App.class.getResource("fxml/planner/today-dashboard.fxml"));
                    Parent homeRoot = homeLoader.load();
                    stage.setScene(new Scene(homeRoot, 900, 640));
                    stage.setTitle("LabLife — Today's Overview");
                } catch (IOException ex) { ex.printStackTrace(); }
            });
            stage.setScene(new Scene(root, 1000, 680));
            stage.setTitle("LabLife — Hyde Park");
        } catch (IOException e) { e.printStackTrace(); }
    }

    @FXML
    private void onOpenClubs() {
        try {
            URL clubsUrl = getClass().getResource("/edu/uchicago/ucls/lablife/fxml/planner/clubs-view.fxml");
            if (clubsUrl == null) {
                Alert alert = new Alert(Alert.AlertType.ERROR, "Could not find clubs-view.fxml in resources.");
                alert.setHeaderText("Clubs page not found");
                alert.setTitle("LabLife");
                alert.showAndWait();
                return;
            }

            FXMLLoader loader = new FXMLLoader(clubsUrl);
            Parent root = loader.load();
            ClubsController ctrl = loader.getController();
            Stage stage = (Stage) rootPane.getScene().getWindow();
            ctrl.setOnBack(() -> {
                try {
                    FXMLLoader homeLoader = new FXMLLoader(App.class.getResource("fxml/planner/today-dashboard.fxml"));
                    Parent homeRoot = homeLoader.load();
                    stage.setScene(new Scene(homeRoot, 900, 640));
                    stage.setTitle("LabLife — Today's Overview");
                } catch (IOException ex) {
                    ex.printStackTrace();
                }
            });
            stage.setScene(new Scene(root, 1000, 700));
            stage.setTitle("LabLife — Clubs");
        } catch (Exception e) {
            Alert alert = new Alert(Alert.AlertType.ERROR,
                    "Unable to open Clubs page.\n\n" + e.getClass().getSimpleName() + ": " + e.getMessage());
            alert.setHeaderText("Clubs page failed to load");
            alert.setTitle("LabLife");
            alert.showAndWait();
        }
    }

    @FXML
    private void onOpenCafeteriaMenu() {
        try {
            FXMLLoader loader = new FXMLLoader(App.class.getResource("fxml/cafeteria-menu.fxml"));
            Parent root = loader.load();
            Stage stage = (Stage) rootPane.getScene().getWindow();
            stage.setScene(new Scene(root, 1000, 700));
            stage.setTitle("LabLife - Cafeteria Menu");
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    @FXML
    private void onOpenDirectory() {
        try {
            FXMLLoader loader = new FXMLLoader(App.class.getResource("fxml/directory-view.fxml"));
            Parent root = loader.load();
            DirectoryController ctrl = loader.getController();
            Stage stage = (Stage) rootPane.getScene().getWindow();
            ctrl.setOnBack(() -> {
                try {
                    FXMLLoader homeLoader = new FXMLLoader(App.class.getResource("fxml/planner/today-dashboard.fxml"));
                    Parent homeRoot = homeLoader.load();
                    stage.setScene(new Scene(homeRoot, 900, 640));
                    stage.setTitle("LabLife — Today's Overview");
                } catch (IOException ex) {
                    ex.printStackTrace();
                }
            });
            stage.setScene(new Scene(root, 1000, 680));
            stage.setTitle("LabLife — Faculty Directory");
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private List<HomeworkRecord> loadHomework() {
        if (!Files.exists(AssignmentCompletionController.SAVE_FILE)) return List.of();
        try {
            String json = Files.readString(AssignmentCompletionController.SAVE_FILE);
            Type type = new TypeToken<List<HomeworkRecord>>(){}.getType();
            List<HomeworkRecord> records = AssignmentCompletionController.GSON.fromJson(json, type);
            return records != null ? records : List.of();
        } catch (IOException e) {
            return List.of();
        }
    }
}
