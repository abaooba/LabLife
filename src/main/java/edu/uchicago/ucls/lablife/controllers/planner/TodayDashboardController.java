package edu.uchicago.ucls.lablife.controllers.planner;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import edu.uchicago.ucls.lablife.App;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.util.Duration;
import edu.uchicago.ucls.lablife.controllers.DirectoryController;
import edu.uchicago.ucls.lablife.controllers.NeighborhoodController;
import edu.uchicago.ucls.lablife.controllers.map.Room;
import edu.uchicago.ucls.lablife.controllers.map.RoomRepository;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.geometry.Bounds;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Popup;
import javafx.stage.Stage;

import java.io.IOException;
import java.lang.reflect.Type;
import java.net.URL;
import java.nio.file.Files;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.ResourceBundle;
import java.util.stream.Collectors;

public class TodayDashboardController implements Initializable {

    @FXML private BorderPane rootPane;
    @FXML private Label      lblDayName;
    @FXML private Label      lblDate;
    @FXML private VBox       todayCards;
    @FXML private VBox       tomorrowCards;
    @FXML private ImageView  imgPhoenix;
    @FXML private VBox       currentClassBanner;
    @FXML private VBox       bannerAccent;
    @FXML private Label      lblBannerHeader;
    @FXML private Label      lblCurrentClassTitle;
    @FXML private Label      lblCurrentClassMeta;
    @FXML private Label      lblTimeLeft;
    @FXML private Label      lblTimeLeftSub;
    @FXML private VBox       timeLeftBox;
    @FXML private Label      lblClock;
    @FXML private TextField  tfSearch;
    @FXML private VBox       upcomingTestsSection;
    @FXML private VBox       upcomingTestsContainer;

    private Popup    searchPopup;
    private VBox     searchResultsBox;
    private Timeline clockTimeline;
    private List<RecurringScheduleBlock> cachedBlocks = new ArrayList<>();

    private static final int MAX_PER_CATEGORY = 4;

    private record SR(String category, String title, String subtitle, Runnable action) {}

    private static final DateTimeFormatter FRIENDLY_FMT = DateTimeFormatter.ofPattern("EEEE, MMMM d");
    private static final DateTimeFormatter YEAR_FMT     = DateTimeFormatter.ofPattern("yyyy");
    private static final DateTimeFormatter TIME_FMT     = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter DISPLAY_FMT  = DateTimeFormatter.ofPattern("h:mm a");

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        LocalDate today    = LocalDate.now();
        LocalDate tomorrow = today.plusDays(1);

        lblDayName.setText(today.format(FRIENDLY_FMT));
        lblDate.setText(today.format(YEAR_FMT));
        loadPhoenixHeroImage();

        List<HomeworkRecord> all = loadHomework();
        populateSection(todayCards,    all, today);
        populateSection(tomorrowCards, all, tomorrow);

        cachedBlocks = loadScheduleBlocks();
        startLiveClock();
        loadUpcomingTests();
        initSearch();
        NotificationService.scheduleOnShown(rootPane);
    }

    // ── Live clock + class banner ─────────────────────────────────────────────

    private void startLiveClock() {
        tick(); // immediate render
        clockTimeline = new Timeline(new KeyFrame(Duration.seconds(1), e -> tick()));
        clockTimeline.setCycleCount(Timeline.INDEFINITE);
        clockTimeline.play();
        // stop when we navigate away
        rootPane.sceneProperty().addListener((obs, oldScene, newScene) -> {
            if (newScene == null && clockTimeline != null) clockTimeline.stop();
        });
    }

    private void tick() {
        LocalTime now   = LocalTime.now();
        DayOfWeek today = LocalDate.now().getDayOfWeek();
        if (lblClock != null) lblClock.setText(now.format(DISPLAY_FMT));

        String todayName = today.name();

        // ── State 1: currently in a class ────────────────────────────────────
        RecurringScheduleBlock active = cachedBlocks.stream()
            .filter(b -> b.days != null && b.days.contains(todayName))
            .filter(b -> {
                try {
                    LocalTime s = LocalTime.parse(b.startTime, TIME_FMT);
                    LocalTime e = LocalTime.parse(b.endTime,   TIME_FMT);
                    return !now.isBefore(s) && now.isBefore(e);
                } catch (Exception ex) { return false; }
            })
            .findFirst().orElse(null);

        if (active != null) {
            String color = (active.color != null && !active.color.isBlank()) ? active.color : "#800000";
            bannerAccent.setStyle("-fx-background-color: " + color + "; -fx-background-radius: 10 0 0 10;");
            lblBannerHeader.setText("NOW");

            String range = LocalTime.parse(active.startTime, TIME_FMT).format(DISPLAY_FMT)
                + " – " + LocalTime.parse(active.endTime, TIME_FMT).format(DISPLAY_FMT);
            lblCurrentClassTitle.setText(active.title != null ? active.title : "Class");
            lblCurrentClassMeta.setText(range
                + (active.room    != null && !active.room.isBlank()    ? "  ·  " + active.room    : "")
                + (active.subject != null && !active.subject.isBlank() ? "  ·  " + active.subject : ""));

            LocalTime end = LocalTime.parse(active.endTime, TIME_FMT);
            long minsLeft = (long) end.getHour() * 60 + end.getMinute()
                          - (long) now.getHour() * 60 - now.getMinute();
            lblTimeLeft.setText(minsLeft <= 0 ? "< 1" : minsLeft >= 60
                ? (minsLeft / 60) + "h " + (minsLeft % 60 > 0 ? minsLeft % 60 + "m" : "")
                : minsLeft + " min");
            lblTimeLeftSub.setText(minsLeft <= 1 ? "left" : "remaining");
            timeLeftBox.setVisible(true);
            timeLeftBox.setManaged(true);
            return;
        }

        // ── State 2: next class coming up today ───────────────────────────────
        RecurringScheduleBlock next = cachedBlocks.stream()
            .filter(b -> b.days != null && b.days.contains(todayName))
            .filter(b -> {
                try { return now.isBefore(LocalTime.parse(b.startTime, TIME_FMT)); }
                catch (Exception ex) { return false; }
            })
            .min(Comparator.comparing(b -> {
                try { return LocalTime.parse(b.startTime, TIME_FMT); }
                catch (Exception ex) { return LocalTime.MAX; }
            }))
            .orElse(null);

        if (next != null) {
            bannerAccent.setStyle("-fx-background-color: #1e3a5f; -fx-background-radius: 10 0 0 10;");
            lblBannerHeader.setText("UP NEXT");
            LocalTime nextStart = LocalTime.parse(next.startTime, TIME_FMT);
            long minsUntil = (long) nextStart.getHour() * 60 + nextStart.getMinute()
                           - (long) now.getHour() * 60 - now.getMinute();
            lblCurrentClassTitle.setText(next.title != null ? next.title : "Class");
            lblCurrentClassMeta.setText(nextStart.format(DISPLAY_FMT)
                + (next.room != null && !next.room.isBlank() ? "  ·  " + next.room : "")
                + (next.subject != null && !next.subject.isBlank() ? "  ·  " + next.subject : ""));
            lblTimeLeft.setText(minsUntil >= 60
                ? (minsUntil / 60) + "h " + (minsUntil % 60 > 0 ? minsUntil % 60 + "m" : "")
                : minsUntil + " min");
            lblTimeLeftSub.setText("away");
            timeLeftBox.setVisible(true);
            timeLeftBox.setManaged(true);
            return;
        }

        // ── State 3: school day is over ───────────────────────────────────────
        bannerAccent.setStyle("-fx-background-color: #cccccc; -fx-background-radius: 10 0 0 10;");
        lblBannerHeader.setText("DONE FOR TODAY");
        lblCurrentClassTitle.setText("No more classes today");

        // find last class to display end time
        cachedBlocks.stream()
            .filter(b -> b.days != null && b.days.contains(todayName))
            .max(Comparator.comparing(b -> {
                try { return LocalTime.parse(b.endTime, TIME_FMT); }
                catch (Exception ex) { return LocalTime.MIN; }
            }))
            .ifPresentOrElse(
                last -> lblCurrentClassMeta.setText("Last class ended at "
                    + LocalTime.parse(last.endTime, TIME_FMT).format(DISPLAY_FMT)),
                () -> lblCurrentClassMeta.setText("No classes scheduled today")
            );
        lblTimeLeft.setText("");
        lblTimeLeftSub.setText("");
        timeLeftBox.setVisible(false);
        timeLeftBox.setManaged(false);
    }

    private List<RecurringScheduleBlock> loadScheduleBlocks() {
        if (!Files.exists(RecurringScheduleController.SAVE_FILE)) return new ArrayList<>();
        try {
            String json = Files.readString(RecurringScheduleController.SAVE_FILE);
            Type type = new TypeToken<List<RecurringScheduleBlock>>(){}.getType();
            List<RecurringScheduleBlock> loaded = new Gson().fromJson(json, type);
            return loaded != null ? loaded : new ArrayList<>();
        } catch (Exception e) { return new ArrayList<>(); }
    }

    // ── Global search ─────────────────────────────────────────────────────────

    private void initSearch() {
        searchResultsBox = new VBox(0);
        searchResultsBox.setStyle(
            "-fx-background-color: white;" +
            "-fx-border-color: #dddddd; -fx-border-radius: 6; -fx-background-radius: 6;" +
            "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.12), 10, 0, 0, 3);"
        );
        searchResultsBox.setMinWidth(440);

        searchPopup = new Popup();
        searchPopup.setAutoHide(true);
        searchPopup.getContent().add(searchResultsBox);

        tfSearch.textProperty().addListener((obs, oldVal, newVal) -> updateSearch(newVal));
    }

    private void updateSearch(String query) {
        if (query == null || query.trim().length() < 2) {
            searchPopup.hide();
            return;
        }
        List<SR> results = doSearch(query.trim());
        searchResultsBox.getChildren().clear();

        if (results.isEmpty()) {
            Label none = new Label("No results for \"" + query.trim() + "\"");
            none.setStyle("-fx-padding: 14 18; -fx-text-fill: #999999; -fx-font-size: 13;");
            searchResultsBox.getChildren().add(none);
        } else {
            String lastCat = null;
            for (SR r : results) {
                if (!r.category().equals(lastCat)) {
                    lastCat = r.category();
                    Label hdr = new Label(r.category().toUpperCase());
                    hdr.setMaxWidth(Double.MAX_VALUE);
                    hdr.setStyle(
                        "-fx-font-size: 10; -fx-font-weight: bold; -fx-text-fill: #888888;" +
                        "-fx-padding: 9 16 5 16; -fx-background-color: #f8f8f8;" +
                        "-fx-border-color: #eeeeee; -fx-border-width: 0 0 1 0;"
                    );
                    searchResultsBox.getChildren().add(hdr);
                }
                searchResultsBox.getChildren().add(buildResultRow(r));
            }
        }

        if (tfSearch.getScene() != null) {
            Bounds b = tfSearch.localToScreen(tfSearch.getBoundsInLocal());
            if (b != null && !searchPopup.isShowing()) {
                searchPopup.show(tfSearch, b.getMinX(), b.getMaxY() + 4);
            }
        }
    }

    private HBox buildResultRow(SR r) {
        HBox row = new HBox(12);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setPadding(new Insets(10, 18, 10, 18));
        String base = "-fx-cursor: hand; -fx-border-color: #f0f0f0; -fx-border-width: 0 0 1 0;";
        row.setStyle(base + " -fx-background-color: white;");

        String icon = switch (r.category()) {
            case "Rooms"       -> "📍";
            case "Assignments" -> "📋";
            case "My Schedule" -> "📅";
            default            -> "•";
        };
        Label iconLbl = new Label(icon);
        iconLbl.setStyle("-fx-font-size: 15;");

        VBox text = new VBox(1);
        Label title = new Label(r.title());
        title.setStyle("-fx-font-size: 13; -fx-font-weight: bold; -fx-text-fill: #222222;");
        text.getChildren().add(title);
        if (r.subtitle() != null && !r.subtitle().isBlank()) {
            Label sub = new Label(r.subtitle());
            sub.setStyle("-fx-font-size: 11; -fx-text-fill: #888888;");
            text.getChildren().add(sub);
        }
        HBox.setHgrow(text, Priority.ALWAYS);

        Label arrow = new Label("→");
        arrow.setStyle("-fx-font-size: 12; -fx-text-fill: #cccccc;");

        row.getChildren().addAll(iconLbl, text, arrow);
        row.setOnMouseEntered(e -> row.setStyle(base + " -fx-background-color: #f5f5f5;"));
        row.setOnMouseExited(e  -> row.setStyle(base + " -fx-background-color: white;"));
        row.setOnMouseClicked(e -> {
            searchPopup.hide();
            tfSearch.clear();
            r.action().run();
        });
        return row;
    }

    private List<SR> doSearch(String query) {
        String lower = query.toLowerCase();
        List<SR> results = new ArrayList<>();

        // Rooms (SQLite)
        try {
            new RoomRepository().filter(query, null, null, null)
                .stream().limit(MAX_PER_CATEGORY).forEach(r -> {
                    String title = (r.roomNumber != null ? r.roomNumber + " – " : "") + r.name;
                    StringBuilder sub = new StringBuilder();
                    if (r.building != null) sub.append(r.building);
                    if (r.floor    != null) sub.append(" · Floor ").append(r.floor);
                    if (r.subject  != null && !r.subject.isBlank()) sub.append(" · ").append(r.subject);
                    results.add(new SR("Rooms", title, sub.toString(), this::onOpenMap));
                });
        } catch (Exception ignored) {}

        // Assignments (JSON)
        loadHomework().stream()
            .filter(r -> matches(lower, r.task, r.subject, r.type))
            .limit(MAX_PER_CATEGORY)
            .forEach(r -> {
                String sub = (r.type    != null && !r.type.isBlank()    ? r.type    : "Assignment")
                    + (r.subject != null && !r.subject.isBlank() ? " · " + r.subject : "")
                    + (r.dueDateDisplay != null && !r.dueDateDisplay.isBlank()
                        && !r.dueDateDisplay.equals("—") ? " · Due " + r.dueDateDisplay : "");
                results.add(new SR("Assignments", r.task != null ? r.task : "Untitled", sub, this::onOpenPlanner));
            });

        // Schedule blocks (JSON)
        if (Files.exists(RecurringScheduleController.SAVE_FILE)) {
            try {
                String json = Files.readString(RecurringScheduleController.SAVE_FILE);
                Type type = new TypeToken<List<RecurringScheduleBlock>>(){}.getType();
                List<RecurringScheduleBlock> blocks = new Gson().fromJson(json, type);
                if (blocks != null) {
                    blocks.stream()
                        .filter(b -> matches(lower, b.title, b.subject, b.room))
                        .limit(MAX_PER_CATEGORY)
                        .forEach(b -> {
                            String sub = (b.room    != null && !b.room.isBlank()    ? "Room " + b.room + " · " : "")
                                       + (b.subject != null && !b.subject.isBlank() ? b.subject : "");
                            results.add(new SR("My Schedule",
                                b.title != null ? b.title : "Untitled", sub, this::onOpenSchedule));
                        });
                }
            } catch (Exception ignored) {}
        }

        return results;
    }

    private boolean matches(String lower, String... fields) {
        for (String f : fields) {
            if (f != null && f.toLowerCase().contains(lower)) return true;
        }
        return false;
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
        String color = (r.color != null && !r.color.isBlank()) ? r.color : "#800000";

        VBox card = new VBox(4);
        card.setPadding(new Insets(10, 14, 10, 14));
        card.getStyleClass().add("motion-card");
        card.setStyle("-fx-background-color: white;"
                + "-fx-border-color: #e0e0e0 #e0e0e0 #e0e0e0 " + color + ";"
                + "-fx-border-width: 1 1 1 4;"
                + "-fx-background-radius: 6; -fx-border-radius: 6;");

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

    // ── Upcoming tests / quizzes ──────────────────────────────────────────────

    private void loadUpcomingTests() {
        LocalDate today = LocalDate.now();

        List<HomeworkRecord> upcoming = loadHomework().stream()
            .filter(r -> !r.done)
            .filter(r -> r.type != null &&
                (r.type.equalsIgnoreCase("Test") || r.type.equalsIgnoreCase("Quiz")))
            .filter(r -> r.dueDate != null && !r.dueDate.isBlank())
            .filter(r -> {
                try { return !LocalDate.parse(r.dueDate).isBefore(today); }
                catch (Exception e) { return false; }
            })
            .sorted(Comparator.comparing(r -> {
                try { return LocalDate.parse(r.dueDate); }
                catch (Exception e) { return LocalDate.MAX; }
            }))
            .limit(3)
            .collect(Collectors.toList());

        if (upcoming.isEmpty()) {
            upcomingTestsSection.setVisible(false);
            upcomingTestsSection.setManaged(false);
            return;
        }

        upcomingTestsContainer.getChildren().clear();
        for (HomeworkRecord r : upcoming) {
            upcomingTestsContainer.getChildren().add(buildTestCard(r, today));
        }
        upcomingTestsSection.setVisible(true);
        upcomingTestsSection.setManaged(true);
    }

    private HBox buildTestCard(HomeworkRecord r, LocalDate today) {
        LocalDate due = LocalDate.parse(r.dueDate);
        long daysUntil = ChronoUnit.DAYS.between(today, due);

        boolean isQuiz = r.type != null && r.type.equalsIgnoreCase("Quiz");
        String accentColor = (r.color != null && !r.color.isBlank()) ? r.color
            : (isQuiz ? "#F9A825" : "#C62828");

        HBox card = new HBox(0);
        card.setAlignment(Pos.CENTER_LEFT);
        card.setMinHeight(64);
        card.setStyle(
            "-fx-background-color: white; -fx-background-radius: 8;" +
            "-fx-border-color: #ebebeb; -fx-border-radius: 8; -fx-border-width: 1;" +
            "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.05), 8, 0, 0, 1);"
        );

        // Left accent stripe
        VBox accent = new VBox();
        accent.setMinWidth(5);
        accent.setMaxWidth(5);
        accent.setStyle("-fx-background-color: " + accentColor + "; -fx-background-radius: 8 0 0 8;");

        // Text content
        VBox content = new VBox(4);
        HBox.setHgrow(content, Priority.ALWAYS);
        content.setPadding(new Insets(12, 14, 12, 14));

        Label title = new Label(r.task != null ? r.task : "Untitled");
        title.setStyle("-fx-font-size: 14; -fx-font-weight: bold; -fx-text-fill: #1a1a1a;");
        title.setMaxWidth(Double.MAX_VALUE);

        String typeStr = r.type != null ? r.type : "";
        String meta = (r.subject != null && !r.subject.isBlank() ? r.subject + "  ·  " : "")
            + typeStr + "  ·  "
            + due.format(DateTimeFormatter.ofPattern("EEE, MMM d"));
        Label subLbl = new Label(meta);
        subLbl.setStyle("-fx-font-size: 11; -fx-text-fill: #999999;");

        content.getChildren().addAll(title, subLbl);

        // Countdown
        String countText;
        String countColor;
        if (daysUntil == 0) {
            countText = "today";
            countColor = "#C62828";
        } else if (daysUntil == 1) {
            countText = "tmrw";
            countColor = "#E65100";
        } else {
            countText = daysUntil + "d";
            countColor = daysUntil <= 3 ? "#E65100" : "#999999";
        }

        VBox countdown = new VBox();
        countdown.setAlignment(Pos.CENTER);
        countdown.setPadding(new Insets(0, 20, 0, 0));
        Label countLbl = new Label(countText);
        boolean isShortText = countText.length() <= 3;
        countLbl.setStyle(
            "-fx-font-size: " + (isShortText ? "20" : "13") + ";" +
            "-fx-font-weight: bold; -fx-text-fill: " + countColor + ";"
        );
        countdown.getChildren().add(countLbl);

        card.getChildren().addAll(accent, content, countdown);
        return card;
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
