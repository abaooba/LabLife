
package edu.uchicago.ucls.lablife.controllers.planner;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import edu.uchicago.ucls.lablife.App;
import edu.uchicago.ucls.lablife.controllers.CafeteriaMenuController;
import edu.uchicago.ucls.lablife.controllers.ComplimentaryBusController;
import edu.uchicago.ucls.lablife.controllers.DirectoryController;
import edu.uchicago.ucls.lablife.controllers.FourYearPlannerController;
import edu.uchicago.ucls.lablife.controllers.NeighborhoodController;
import edu.uchicago.ucls.lablife.controllers.OrientationHubController;
import edu.uchicago.ucls.lablife.controllers.SummerLabController;
import edu.uchicago.ucls.lablife.controllers.TransitController;
import edu.uchicago.ucls.lablife.controllers.WeatherService;
import edu.uchicago.ucls.lablife.controllers.map.MapDashboardController;
import edu.uchicago.ucls.lablife.controllers.map.Room;
import edu.uchicago.ucls.lablife.controllers.map.RoomRepository;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.geometry.Bounds;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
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
import javafx.animation.FadeTransition;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.util.Duration;

import java.io.IOException;
import java.lang.reflect.Type;
import java.net.URL;
import java.nio.file.Files;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.ResourceBundle;
import java.util.stream.Collectors;

public class TodayDashboardController implements Initializable {

 @FXML private BorderPane rootPane;
 @FXML private Label lblDayName;
 @FXML private Label lblDate;
 @FXML private VBox scheduleCards;
 @FXML private VBox myRoomsCards;
 @FXML private VBox todayCards;
 @FXML private VBox tomorrowCards;
 @FXML private Label lblOverdue;
 @FXML private ImageView imgPhoenix;
 @FXML private Button btnAcademics;
 @FXML private Button btnCulture;
 @FXML private Button btnPlanner;
 @FXML private Button btnMaps;
 @FXML private VBox eventCards;
 @FXML private VBox orientationCard;
 @FXML private Label lblOrientationProgress;
 @FXML private ProgressBar orientationProgressBar;
 @FXML private VBox currentClassBanner;
 @FXML private VBox bannerAccent;
 @FXML private Label lblBannerHeader;
 @FXML private Label lblCurrentClassTitle;
 @FXML private Label lblCurrentClassMeta;
 @FXML private Label lblTimeLeft;
 @FXML private Label lblTimeLeftSub;
 @FXML private VBox timeLeftBox;
 @FXML private Label lblClock;
 @FXML private TextField tfSearch;
 @FXML private VBox upcomingTestsSection;
 @FXML private VBox upcomingTestsContainer;

 private Timeline clockTimeline;
 private List<RecurringScheduleBlock> cachedBlocks = new ArrayList<>();

 private Popup searchPopup;
 private VBox searchResultsBox;
 private Popup activeNavPopup;

 private static final int MAX_PER_CATEGORY = 4;

 private record SR(String category, String title, String subtitle, Runnable action) {}

 static final java.nio.file.Path EVENTS_FILE =
 java.nio.file.Path.of(System.getProperty("user.home"), ".lablife", "events.json");

 private static final DateTimeFormatter FRIENDLY_FMT = DateTimeFormatter.ofPattern("EEEE, MMMM d");
 private static final DateTimeFormatter YEAR_FMT = DateTimeFormatter.ofPattern("yyyy");
 private static final DateTimeFormatter EVENT_DATE_FMT = DateTimeFormatter.ofPattern("MMM d");
 private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm");
 private static final DateTimeFormatter DISPLAY_FMT = DateTimeFormatter.ofPattern("h:mm a");
 private static final String EMPTY_LABEL_STYLE =
 "-fx-font-size: 13; -fx-text-fill: #999999; -fx-padding: 4 0 4 2;";

 static class SchoolEvent {
 String title;
 String date;
 String location;
 String category;
 }

 @Override
 public void initialize(URL url, ResourceBundle rb) {
 LocalDate today = LocalDate.now();
 LocalDate tomorrow = today.plusDays(1);

 lblDayName.setText(today.format(FRIENDLY_FMT));
 lblDate.setText(today.format(YEAR_FMT));
 loadPhoenixHeroImage();
 addWeatherWidget();
 addDailyFunFact(today);
 addDailyMotivationalQuote(today);

 List<HomeworkRecord> all = loadHomework();
 populateSchedule(loadSchedule(), today);
 populateEvents(loadEvents(), today);
 populateOverdue(all, today);
 populateSection(todayCards, all, today);
 populateSection(tomorrowCards, all, tomorrow);

 initOrientationCard();
 cachedBlocks = loadScheduleBlocks();
 populateMyRooms();
 startLiveClock();
 loadUpcomingTests();
 initSearch();
 NotificationService.scheduleOnShown(rootPane);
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

 Label iconLbl = new Label("•");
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
 row.setOnMouseExited(e -> row.setStyle(base + " -fx-background-color: white;"));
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

 try {
 new RoomRepository().filter(query, null, null, null)
 .stream().limit(MAX_PER_CATEGORY).forEach(r -> {
 String title = (r.roomNumber != null ? r.roomNumber + " – " : "") + r.name;
 StringBuilder sub = new StringBuilder();
 if (r.building != null) sub.append(r.building);
 if (r.floor != null) sub.append(" · Floor ").append(r.floor);
 if (r.subject != null && !r.subject.isBlank()) sub.append(" · ").append(r.subject);
 results.add(new SR("Rooms", title, sub.toString(), this::onOpenMap));
 });
 } catch (Exception ignored) {}

 loadHomework().stream()
 .filter(r -> matches(lower, r.task, r.subject, r.type))
 .limit(MAX_PER_CATEGORY)
 .forEach(r -> {
 String sub = (r.type != null && !r.type.isBlank() ? r.type : "Assignment")
 + (r.subject != null && !r.subject.isBlank() ? " · " + r.subject : "")
 + (r.dueDateDisplay != null && !r.dueDateDisplay.isBlank()
 && !r.dueDateDisplay.equals("—") ? " · Due " + r.dueDateDisplay : "");
 results.add(new SR("Assignments", r.task != null ? r.task : "Untitled", sub, this::onOpenPlanner));
 });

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
 String sub = (b.room != null && !b.room.isBlank() ? "Room " + b.room + " · " : "")
 + (b.subject != null && !b.subject.isBlank() ? b.subject : "");
 results.add(new SR("My Schedule",
 b.title != null ? b.title : "Untitled", sub, this::onOpenSchedule));
 });
 }
 } catch (Exception ignored) {}
 }

        // Faculty & Staff
        for (DirectoryController.Department dept : DirectoryController.DEPARTMENTS) {
            dept.teachers().stream()
                .filter(t -> !t.name().startsWith("To be"))
                .filter(t -> matches(lower, t.name(), t.title(), t.email(), dept.name()))
                .limit(MAX_PER_CATEGORY)
                .forEach(t -> {
                    String sub = t.title() + " · " + dept.name();
                    results.add(new SR("Faculty & Staff", t.name(), sub, this::onOpenDirectory));
                });
        }

        // Hyde Park places
        NeighborhoodController.PLACES.stream()
            .filter(p -> matches(lower, p.name(), p.address(), p.description(), p.badge()))
            .limit(MAX_PER_CATEGORY)
            .forEach(p -> results.add(new SR("Hyde Park",
                p.name(), p.distance() + " · " + p.address(), this::onOpenNeighborhood)));

        // Transit options
        TransitController.OPTIONS.stream()
            .filter(o -> matches(lower, o.route(), o.stop(), o.walk()))
            .limit(MAX_PER_CATEGORY)
            .forEach(o -> results.add(new SR("Transit",
                o.route() + " — " + o.stop(), o.walk(), this::onOpenTransit)));

        // Summer Lab programs
        SummerLabController.PROGRAMS_6_8.stream()
            .filter(p -> matches(lower, p.name(), p.sessions(), p.time()))
            .limit(MAX_PER_CATEGORY)
            .forEach(p -> results.add(new SR("Summer Lab",
                p.name(), p.sessions() + " · " + p.time(), this::onOpenSummerLab)));

        // Complimentary bus routes & stops
        ComplimentaryBusController.ROUTES.forEach((routeName, stops) -> {
            if (matches(lower, routeName)) {
                results.add(new SR("Complimentary Bus", routeName,
                    stops.size() + " stops", this::onOpenNeighborhood));
            }
            stops.stream()
                .filter(s -> matches(lower, s.intersection(), s.pickup(), s.dropoff(), routeName))
                .limit(3)
                .forEach(s -> results.add(new SR("Complimentary Bus",
                    routeName + " · " + s.intersection(),
                    s.pickup() + " / " + s.dropoff(), this::onOpenNeighborhood)));
        });

        // Orientation FAQ
        for (String[] qa : OrientationHubController.FAQ) {
            if (matches(lower, qa[0], qa[1])) {
                String preview = qa[1].length() > 70 ? qa[1].substring(0, 70) + "…" : qa[1];
                results.add(new SR("FAQ", qa[0], preview, this::onOpenOrientationHub));
            }
        }

        // New student checklist
        for (String[] item : OrientationHubController.CHECKLIST) {
            if (matches(lower, item[0], item[1])) {
                results.add(new SR("Checklist", item[0], item[1], this::onOpenOrientationHub));
            }
        }

 return results;
 }

 private boolean matches(String lower, String... fields) {
        String[] words = lower.trim().split("\\s+");
        for (String f : fields) {
            if (f == null) continue;
            String fl = f.toLowerCase();
            // full phrase match
            if (fl.contains(lower)) return true;
            // any single word match
            for (String w : words) {
                if (!w.isEmpty() && fl.contains(w)) return true;
            }
        }
        return false;
 }

 private void showCurrentClassBanner() {
 if (!Files.exists(RecurringScheduleController.SAVE_FILE)) return;
 try {
 String json = Files.readString(RecurringScheduleController.SAVE_FILE);
 Type type = new com.google.gson.reflect.TypeToken<List<RecurringScheduleBlock>>(){}.getType();
 List<RecurringScheduleBlock> blocks = new com.google.gson.Gson().fromJson(json, type);
 if (blocks == null) return;

 DayOfWeek today = LocalDate.now().getDayOfWeek();
 LocalTime now = LocalTime.now();

 RecurringScheduleBlock active = blocks.stream()
 .filter(b -> b.days != null && b.days.contains(today.name()))
 .filter(b -> {
 try {
 LocalTime start = LocalTime.parse(b.startTime, TIME_FMT);
 LocalTime end = LocalTime.parse(b.endTime, TIME_FMT);
 return !now.isBefore(start) && now.isBefore(end);
 } catch (Exception e) { return false; }
 })
 .findFirst().orElse(null);

 if (active == null) return;

 String timeRange = LocalTime.parse(active.startTime, TIME_FMT).format(DISPLAY_FMT)
 + " – " + LocalTime.parse(active.endTime, TIME_FMT).format(DISPLAY_FMT);
 String meta = timeRange
 + (active.room != null && !active.room.isBlank() ? " · Room " + active.room : "")
 + (active.subject != null && !active.subject.isBlank() ? " · " + active.subject : "");

 lblCurrentClassTitle.setText(active.title != null ? active.title : "Class");
 lblCurrentClassMeta.setText(meta);

 if (active.color != null && !active.color.isBlank()) {
 currentClassBanner.setStyle(
 "-fx-background-color: " + active.color + ";" +
 "-fx-padding: 16 20; -fx-background-radius: 8;"
 );
 }

 currentClassBanner.setVisible(true);
 currentClassBanner.setManaged(true);
 } catch (Exception e) { /* banner stays hidden */ }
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

 // ── Weather widget ────────────────────────────────────────────────────────

 private void addWeatherWidget() {
  if (lblDate == null || !(lblDate.getParent() instanceof VBox dateCol)) return;

  Label header = new Label("Hyde Park Weather");
  header.setStyle("-fx-font-size: 11; -fx-font-weight: bold; -fx-text-fill: #800000;"
   + "-fx-padding: 14 0 2 0;");

  Label loading = new Label("Fetching weather…");
  loading.setStyle("-fx-font-size: 12; -fx-text-fill: #aaaaaa; -fx-font-style: italic;");

  dateCol.getChildren().addAll(header, loading);

  Thread t = new Thread(() -> {
   try {
    WeatherService.WeatherData data = WeatherService.fetch();
    Platform.runLater(() -> {
     dateCol.getChildren().remove(loading);
     dateCol.getChildren().add(buildWeatherCard(data));
    });
   } catch (Exception ex) {
    Platform.runLater(() -> {
     loading.setText("Weather unavailable offline");
     loading.setStyle("-fx-font-size: 11; -fx-text-fill: #aaaaaa;");
    });
   }
  });
  t.setDaemon(true);
  t.start();
 }

 private HBox buildWeatherCard(WeatherService.WeatherData d) {
  HBox card = new HBox(14);
  card.setAlignment(Pos.CENTER_LEFT);
  card.setPadding(new Insets(6, 0, 0, 0));

  // Large weather icon
  Label icon = new Label(d.icon());
  icon.setStyle("-fx-font-size: 30;");

  // Right-side details
  VBox details = new VBox(3);

  String tempStr = String.format("%.0f°F", d.tempF());
  Label tempLbl = new Label(tempStr + "   " + d.condition());
  tempLbl.setStyle("-fx-font-size: 14; -fx-font-weight: bold; -fx-text-fill: #1a1a1a;");

  Label metaLbl = new Label(
   "Wind " + d.windMph() + " mph  ·  Humidity " + d.humidity() + "%"
   + "  ·  " + d.feelsLikeLabel());
  metaLbl.setStyle("-fx-font-size: 11; -fx-text-fill: #888888;");

  details.getChildren().addAll(tempLbl, metaLbl);
  card.getChildren().addAll(icon, details);
  return card;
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

 private void addDailyMotivationalQuote(LocalDate date) {
 LabMotivationalQuotes.DailyQuote dq = LabMotivationalQuotes.quoteForDate(date);
 if (dq == null || dq.text() == null || dq.text().isBlank()) return;
 if (lblDate == null || !(lblDate.getParent() instanceof VBox)) return;
 VBox dateCol = (VBox) lblDate.getParent();

 LabMotivationalQuotes.Rarity rarity = dq.rarity();
 boolean hasBanner = rarity.banner != null && !rarity.banner.isBlank();

 Label header = new Label("Motivational quote of the day");
 header.setStyle("-fx-font-size: 11; -fx-font-weight: bold; -fx-text-fill: #800000;"
 + "-fx-padding: 12 0 0 0;");
 dateCol.getChildren().add(header);

 if (hasBanner) {
 Label banner = new Label(rarity.banner);
 banner.setStyle("-fx-font-size: 11; -fx-font-weight: bold; -fx-text-fill: white;"
 + "-fx-background-color: " + rarity.color + ";"
 + "-fx-background-radius: 4; -fx-padding: 2 8 2 8;");
 HBox bannerRow = new HBox(banner);
 bannerRow.setPadding(new Insets(2, 0, 0, 0));
 dateCol.getChildren().add(bannerRow);
 }

 Label body = new Label(dq.text());
 body.setWrapText(true);
 body.setMaxWidth(440);
 body.setStyle("-fx-font-size: 13; -fx-text-fill: #333333; -fx-font-style: italic;"
 + "-fx-padding: 2 0 0 0;");
 dateCol.getChildren().add(body);
 }

 private void populateSection(VBox container, List<HomeworkRecord> all, LocalDate date) {
 List<HomeworkRecord> items = all.stream()
 .filter(r -> date.toString().equals(r.dueDate))
 .collect(Collectors.toList());

 if (items.isEmpty()) {
 Label empty = new Label("Nothing due.");
 empty.setStyle(EMPTY_LABEL_STYLE);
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
 if (r.type != null && !r.type.isBlank()) meta.append(r.type);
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
 private void onClearAll() {
     javafx.scene.control.Alert confirm = new javafx.scene.control.Alert(
             javafx.scene.control.Alert.AlertType.CONFIRMATION,
             "This will permanently delete all assignments, tests, quizzes, schedule blocks, and events. This cannot be undone.",
             javafx.scene.control.ButtonType.OK,
             javafx.scene.control.ButtonType.CANCEL);
     confirm.setHeaderText("Clear all planner data?");
     confirm.setTitle("LabLife");
     confirm.showAndWait().ifPresent(btn -> {
         if (btn != javafx.scene.control.ButtonType.OK) return;
         java.nio.file.Path[] files = {
             AssignmentCompletionController.SAVE_FILE,
             RecurringScheduleController.SAVE_FILE,
             EVENTS_FILE
         };
         for (java.nio.file.Path p : files) {
             try { java.nio.file.Files.deleteIfExists(p); } catch (java.io.IOException ignored) {}
         }
         try {
             FXMLLoader loader = new FXMLLoader(App.class.getResource("fxml/planner/today-dashboard.fxml"));
             Parent root = loader.load();
             Stage stage = (Stage) rootPane.getScene().getWindow();
             stage.setScene(new Scene(root, 900, 640));
             stage.setTitle("LabLife — Today's Overview");
         } catch (IOException e) { e.printStackTrace(); }
     });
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
 private void onOpenChatbot() {
 try {
 FXMLLoader loader = new FXMLLoader(App.class.getResource("fxml/chatbot-view.fxml"));
 Parent root = loader.load();
 edu.uchicago.ucls.lablife.controllers.ChatbotController ctrl = loader.getController();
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
 stage.setTitle("LabLife — Assistant");
 } catch (IOException e) { e.printStackTrace(); }
 }

 // ── Category nav popup infrastructure ────────────────────────────────────

 private record NavEntry(String icon, String label, String sub, Runnable action) {}

 private Popup buildCategoryPopup(String title, String accent, List<NavEntry> entries) {
     VBox panel = new VBox(0);
     panel.setStyle(
         "-fx-background-color: white;" +
         "-fx-border-color: #dddddd; -fx-border-radius: 8; -fx-background-radius: 8;" +
         "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.18), 16, 0, 0, 4);"
     );
     panel.setMinWidth(280);

     // Colored header
     VBox header = new VBox(2);
     header.setPadding(new Insets(12, 16, 12, 16));
     header.setStyle("-fx-background-color: " + accent + "; -fx-background-radius: 8 8 0 0;");
     Label titleLbl = new Label(title);
     titleLbl.setStyle("-fx-font-size: 13; -fx-font-weight: bold; -fx-text-fill: white;");
     Label subtitleLbl = new Label("Tap an item to navigate");
     subtitleLbl.setStyle("-fx-font-size: 10; -fx-text-fill: rgba(255,255,255,0.75);");
     header.getChildren().addAll(titleLbl, subtitleLbl);
     panel.getChildren().add(header);

     Popup popup = new Popup();
     popup.setAutoHide(true);

     for (int i = 0; i < entries.size(); i++) {
         panel.getChildren().add(buildNavRow(entries.get(i), accent, popup, i == entries.size() - 1));
     }

     popup.getContent().add(panel);

     // Fade-in animation
     panel.setOpacity(0);
     popup.setOnShown(e -> {
         FadeTransition ft = new FadeTransition(Duration.millis(160), panel);
         ft.setFromValue(0);
         ft.setToValue(1);
         ft.play();
     });

     return popup;
 }

 private HBox buildNavRow(NavEntry entry, String accent, Popup popup, boolean isLast) {
     HBox row = new HBox(12);
     row.setAlignment(Pos.CENTER_LEFT);
     row.setPadding(new Insets(11, 16, 11, 16));
     String borderBottom = isLast ? "transparent" : "#f0f0f0";
     String baseStyle = "-fx-cursor: hand; -fx-border-color: transparent transparent "
         + borderBottom + " transparent; -fx-border-width: 0 0 1 0;";
     row.setStyle(baseStyle + " -fx-background-color: white;");

     Label iconLbl = null;
     if (entry.icon() != null && !entry.icon().isBlank()) {
         iconLbl = new Label(entry.icon());
         iconLbl.setStyle("-fx-font-size: 16; -fx-min-width: 24;");
     }

     VBox text = new VBox(1);
     HBox.setHgrow(text, Priority.ALWAYS);
     Label nameLbl = new Label(entry.label());
     nameLbl.setStyle("-fx-font-size: 13; -fx-font-weight: bold; -fx-text-fill: #1a1a1a;");
     text.getChildren().add(nameLbl);
     if (entry.sub() != null && !entry.sub().isBlank()) {
         Label subLbl = new Label(entry.sub());
         subLbl.setStyle("-fx-font-size: 10; -fx-text-fill: #999999;");
         text.getChildren().add(subLbl);
     }

     Label arrow = new Label("›");
     arrow.setStyle("-fx-font-size: 18; -fx-text-fill: " + accent + "; -fx-font-weight: bold;");

     if (iconLbl != null) row.getChildren().add(iconLbl);
     row.getChildren().addAll(text, arrow);
     row.setOnMouseEntered(e -> row.setStyle(baseStyle + " -fx-background-color: #f5f8ff;"));
     row.setOnMouseExited(e -> row.setStyle(baseStyle + " -fx-background-color: white;"));
     row.setOnMouseClicked(e -> {
         popup.hide();
         activeNavPopup = null;
         entry.action().run();
     });
     return row;
 }

 private void showPopupAbove(Popup popup, Button anchor) {
     if (activeNavPopup != null && activeNavPopup.isShowing()) {
         activeNavPopup.hide();
         if (activeNavPopup == popup) {
             activeNavPopup = null;
             return;
         }
     }
     activeNavPopup = popup;
     Bounds b = anchor.localToScreen(anchor.getBoundsInLocal());
     if (b == null) return;
     popup.show(anchor, b.getMinX(), b.getMinY() - 8);
     // Adjust Y after layout so popup sits flush above button
     double popupH = popup.getHeight();
     if (popupH > 0) popup.setY(b.getMinY() - popupH - 4);
 }

 // ── Category entries ──────────────────────────────────────────────────────

 private List<NavEntry> academicsEntries() {
     return List.of(
         new NavEntry("", "Faculty Directory", "Find teachers and staff", this::onOpenDirectory),
         new NavEntry("", "New Student Hub", "Orientation checklist and tips", this::onOpenOrientationHub),
         new NavEntry("", "Course Flowchart", "Plan your path through departments", this::onOpenCourseFlowchart),
         new NavEntry("", "College Prep", "College planning checklist", this::onOpenCollegePrep)
     );
 }

 private List<NavEntry> cultureEntries() {
     return List.of(
         new NavEntry("", "Hyde Park", "Explore the neighborhood", this::onOpenNeighborhood),
         new NavEntry("", "Clubs & Activities", "Find a club or interest group", this::onOpenClubs),
         new NavEntry("", "Club Match Quiz", "Find clubs that fit you", this::onOpenClubQuiz),
         new NavEntry("☀", "Summer at Lab", "Summer programs and offerings", this::onOpenSummerLab)
     );
 }

 private List<NavEntry> plannerEntries() {
     return List.of(
         new NavEntry("", "My Schedule", "View and edit your class schedule", this::onOpenSchedule),
         new NavEntry("", "Bell Schedule", "Daily period times", this::onOpenBellSchedule),
         new NavEntry("", "Planner", "Assignments, tests, and projects", this::onOpenPlanner)
     );
 }

 private List<NavEntry> mapsEntries() {
     return List.of(
         new NavEntry("", "School Map & Pathfinder", "Find rooms and navigate campus", this::onOpenMap),
         new NavEntry("", "CTA Transit", "Train and bus routes near Lab", this::onOpenTransit),
         new NavEntry("", "Complimentary Bus", "Lab school bus routes", this::onOpenComplimentaryBus),
         new NavEntry("", "Cafeteria Menu", "Today's lunch options", this::onOpenCafeteria)
     );
 }

 // ── Category handlers ─────────────────────────────────────────────────────

 @FXML
 private void onOpenAcademics() {
     showPopupAbove(
         buildCategoryPopup("Academics", "#1565C0", academicsEntries()),
         btnAcademics
     );
 }

 @FXML
 private void onOpenSchoolCulture() {
     showPopupAbove(
         buildCategoryPopup("School Culture", "#2E7D32", cultureEntries()),
         btnCulture
     );
 }

 @FXML
 private void onOpenPlannerMenu() {
     showPopupAbove(
         buildCategoryPopup("Planner", "#800000", plannerEntries()),
         btnPlanner
     );
 }

 @FXML
 private void onOpenMapsMenu() {
     showPopupAbove(
         buildCategoryPopup("Maps & Getting Around", "#C45400", mapsEntries()),
         btnMaps
     );
 }

 // ── Transport navigation ──────────────────────────────────────────────────

 @FXML
 private void onOpenTransit() {
     try {
         FXMLLoader loader = new FXMLLoader(App.class.getResource("fxml/transit-view.fxml"));
         Parent root = loader.load();
         TransitController ctrl = loader.getController();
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
         stage.setTitle("LabLife — CTA Transit");
     } catch (IOException e) { e.printStackTrace(); }
 }

 @FXML
 private void onOpenComplimentaryBus() {
     try {
         FXMLLoader loader = new FXMLLoader(App.class.getResource("fxml/complimentary-bus.fxml"));
         Parent root = loader.load();
         ComplimentaryBusController ctrl = loader.getController();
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
         stage.setTitle("LabLife — Complimentary Bus");
     } catch (IOException e) { e.printStackTrace(); }
 }

 @FXML
 private void onOpenCafeteria() {
     try {
         FXMLLoader loader = new FXMLLoader(App.class.getResource("fxml/cafeteria-menu.fxml"));
         Parent root = loader.load();
         Stage stage = (Stage) rootPane.getScene().getWindow();
         stage.setScene(new Scene(root, 1000, 680));
         stage.setTitle("LabLife — Cafeteria Menu");
     } catch (IOException e) { e.printStackTrace(); }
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
         stage.setScene(new Scene(root, 1000, 680));
         stage.setTitle("LabLife — Summer at Lab");
     } catch (IOException e) { e.printStackTrace(); }
 }

 @FXML
 private void onOpenCollegePrep() {
 try {
 FXMLLoader loader = new FXMLLoader(App.class.getResource("fxml/planner/college-prep.fxml"));
 Parent root = loader.load();
 CollegePrepController ctrl = loader.getController();
 Stage stage = (Stage) rootPane.getScene().getWindow();
 ctrl.setOnBack(() -> {
 try {
 FXMLLoader homeLoader = new FXMLLoader(App.class.getResource("fxml/planner/today-dashboard.fxml"));
 Parent homeRoot = homeLoader.load();
 stage.setScene(new Scene(homeRoot, 900, 640));
 stage.setTitle("LabLife — Today's Overview");
 } catch (IOException ex) { ex.printStackTrace(); }
 });
 stage.setScene(new Scene(root, 1000, 700));
 stage.setTitle("LabLife — College Prep");
 } catch (IOException e) { e.printStackTrace(); }
 }

 @FXML
 private void onOpenCourseFlowchart() {
 try {
 FXMLLoader loader = new FXMLLoader(App.class.getResource("fxml/four-year-planner.fxml"));
 Parent root = loader.load();
 FourYearPlannerController ctrl = loader.getController();
 Stage stage = (Stage) rootPane.getScene().getWindow();
 ctrl.setOnBack(() -> {
 try {
 FXMLLoader homeLoader = new FXMLLoader(App.class.getResource("fxml/planner/today-dashboard.fxml"));
 Parent homeRoot = homeLoader.load();
 stage.setScene(new Scene(homeRoot, 900, 640));
 stage.setTitle("LabLife — Today's Overview");
 } catch (IOException ex) { ex.printStackTrace(); }
 });
 stage.setScene(new Scene(root, 1100, 720));
 stage.setTitle("LabLife — Course Flowchart");
 } catch (IOException e) { e.printStackTrace(); }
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
 private void onOpenSettings() {
 try {
 FXMLLoader loader = new FXMLLoader(App.class.getResource("fxml/settings-view.fxml"));
 Parent root = loader.load();
 Stage stage = (Stage) rootPane.getScene().getWindow();
 stage.setScene(new Scene(root, 1000, 680));
 stage.setTitle("LabLife — Settings");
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
 private void onOpenOrientationHub() {
 try {
 FXMLLoader loader = new FXMLLoader(App.class.getResource("fxml/orientation-hub.fxml"));
 Parent root = loader.load();
 OrientationHubController ctrl = loader.getController();
 Stage stage = (Stage) rootPane.getScene().getWindow();
 ctrl.setOnBack(() -> {
 try {
 FXMLLoader homeLoader = new FXMLLoader(App.class.getResource("fxml/planner/today-dashboard.fxml"));
 Parent homeRoot = homeLoader.load();
 stage.setScene(new Scene(homeRoot, 900, 640));
 stage.setTitle("LabLife — Today's Overview");
 } catch (IOException ex) { ex.printStackTrace(); }
 });
 stage.setScene(new Scene(root, 1000, 700));
 stage.setTitle("LabLife — New Student Hub");
 } catch (IOException e) { e.printStackTrace(); }
 }

 private void initOrientationCard() {
 int total = OrientationHubController.CHECKLIST_SIZE;
 if (!java.nio.file.Files.exists(OrientationHubController.SAVE_FILE)) {
 showOrientationCard(0, total);
 return;
 }
 try {
 String json = java.nio.file.Files.readString(OrientationHubController.SAVE_FILE);
 java.lang.reflect.Type type = new com.google.gson.reflect.TypeToken<java.util.Set<Integer>>(){}.getType();
 java.util.Set<Integer> done = AssignmentCompletionController.GSON.fromJson(json, type);
 int completedCount = done != null ? done.size() : 0;
 if (completedCount < total) {
 showOrientationCard(completedCount, total);
 }
 } catch (java.io.IOException e) {
 showOrientationCard(0, total);
 }
 }

 private void showOrientationCard(int done, int total) {
 lblOrientationProgress.setText(done + " of " + total + " orientation tasks complete");
 orientationProgressBar.setProgress((double) done / total);
 orientationCard.setVisible(true);
 orientationCard.setManaged(true);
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

    private void onOpenClubQuiz() {
        try {
            FXMLLoader loader = new FXMLLoader(App.class.getResource("fxml/planner/club-quiz.fxml"));
            Parent root = loader.load();
            ClubQuizController ctrl = loader.getController();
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
            stage.setTitle("LabLife — Club Match Quiz");
        } catch (IOException e) {
            Alert alert = new Alert(Alert.AlertType.ERROR,
                    "Unable to open Club Match Quiz.\n\n" + e.getClass().getSimpleName() + ": " + e.getMessage());
            alert.setHeaderText("Club quiz failed to load");
            alert.setTitle("LabLife");
            alert.showAndWait();
        }
    }

 private List<RecurringScheduleBlock> loadSchedule() {
 if (!Files.exists(RecurringScheduleController.SAVE_FILE)) return List.of();
 try {
 String json = Files.readString(RecurringScheduleController.SAVE_FILE);
 Type type = new TypeToken<List<RecurringScheduleBlock>>(){}.getType();
 List<RecurringScheduleBlock> blocks = AssignmentCompletionController.GSON.fromJson(json, type);
 return blocks != null ? blocks : List.of();
 } catch (IOException e) {
 return List.of();
 }
 }

 private void populateSchedule(List<RecurringScheduleBlock> blocks, LocalDate date) {
 String today = date.getDayOfWeek().name();
 DateTimeFormatter timeFmt = DateTimeFormatter.ofPattern("h:mm a");

 List<RecurringScheduleBlock> todayBlocks = blocks.stream()
 .filter(b -> b.days != null && b.days.contains(today))
 .sorted(Comparator.comparing(b -> {
 try { return LocalTime.parse(b.startTime); }
 catch (DateTimeParseException | NullPointerException e) { return LocalTime.MIN; }
 }))
 .collect(Collectors.toList());

 if (todayBlocks.isEmpty()) {
 Label empty = new Label("No classes scheduled.");
 empty.setStyle(EMPTY_LABEL_STYLE);
 scheduleCards.getChildren().add(empty);
 } else {
 for (RecurringScheduleBlock b : todayBlocks) {
 scheduleCards.getChildren().add(buildSchedulePill(b, timeFmt));
 }
 }
 }

 private HBox buildSchedulePill(RecurringScheduleBlock b, DateTimeFormatter timeFmt) {
 String color = (b.color != null && !b.color.isBlank()) ? b.color : "#800000";

 String timeRange = "";
 try {
 String start = LocalTime.parse(b.startTime).format(timeFmt);
 String end = LocalTime.parse(b.endTime).format(timeFmt);
 timeRange = start + " – " + end;
 } catch (DateTimeParseException | NullPointerException ignored) {}

 HBox pill = new HBox(12);
 pill.setPadding(new Insets(8, 14, 8, 0));
 pill.setStyle("-fx-background-color: white;"
 + "-fx-border-color: #e0e0e0 #e0e0e0 #e0e0e0 " + color + ";"
 + "-fx-border-width: 1 1 1 4;"
 + "-fx-background-radius: 6; -fx-border-radius: 6;");

 Region spacer = new Region();
 spacer.setMinWidth(6);

 Label titleLbl = new Label(b.title != null ? b.title : "Class");
 titleLbl.setStyle("-fx-font-size: 13; -fx-font-weight: bold; -fx-text-fill: #222222;");
 HBox.setHgrow(titleLbl, Priority.ALWAYS);

 Label timeLbl = new Label(timeRange);
 timeLbl.setStyle("-fx-font-size: 12; -fx-text-fill: #666666;");

 pill.getChildren().addAll(spacer, titleLbl, timeLbl);
 return pill;
 }

 private void populateOverdue(List<HomeworkRecord> all, LocalDate today) {
 long count = all.stream()
 .filter(r -> !r.done && r.dueDate != null && r.dueDate.compareTo(today.toString()) < 0)
 .count();
 if (count > 0) {
 lblOverdue.setText("⚠ " + count + " overdue");
 lblOverdue.setVisible(true);
 lblOverdue.setManaged(true);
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

 private List<SchoolEvent> loadEvents() {
 if (!Files.exists(EVENTS_FILE)) return List.of();
 try {
 String json = Files.readString(EVENTS_FILE);
 Type type = new TypeToken<List<SchoolEvent>>(){}.getType();
 List<SchoolEvent> events = AssignmentCompletionController.GSON.fromJson(json, type);
 return events != null ? events : List.of();
 } catch (IOException e) {
 return List.of();
 }
 }

 private void populateEvents(List<SchoolEvent> events, LocalDate today) {
 LocalDate weekOut = today.plusDays(6);
 List<SchoolEvent> upcoming = events.stream()
 .filter(ev -> {
 if (ev.date == null) return false;
 try {
 LocalDate d = LocalDate.parse(ev.date);
 return !d.isBefore(today) && !d.isAfter(weekOut);
 } catch (Exception ex) { return false; }
 })
 .sorted(Comparator.comparing(ev -> ev.date))
 .collect(Collectors.toList());

 if (upcoming.isEmpty()) {
 Label empty = new Label("No events this week.");
 empty.setStyle(EMPTY_LABEL_STYLE);
 eventCards.getChildren().add(empty);
 } else {
 for (SchoolEvent ev : upcoming) {
 eventCards.getChildren().add(buildEventCard(ev));
 }
 }
 }

 private HBox buildEventCard(SchoolEvent ev) {
 HBox card = new HBox(12);
 card.setPadding(new Insets(9, 14, 9, 14));
 card.setStyle("-fx-background-color: white;"
 + "-fx-border-color: #e0e0e0 #e0e0e0 #e0e0e0 #3d5a80;"
 + "-fx-border-width: 1 1 1 4;"
 + "-fx-background-radius: 6; -fx-border-radius: 6;");

 VBox info = new VBox(2);
 HBox.setHgrow(info, Priority.ALWAYS);

 Label titleLbl = new Label(ev.title != null ? ev.title : "Untitled");
 titleLbl.setStyle("-fx-font-size: 13; -fx-font-weight: bold; -fx-text-fill: #222222;");
 info.getChildren().add(titleLbl);

 if (ev.location != null && !ev.location.isBlank()) {
 Label locLbl = new Label(ev.location);
 locLbl.setStyle("-fx-font-size: 11; -fx-text-fill: #666666;");
 info.getChildren().add(locLbl);
 }

 String dateDisplay = "";
 try {
 dateDisplay = LocalDate.parse(ev.date).format(EVENT_DATE_FMT);
 } catch (Exception ignored) {}

 Label dateLbl = new Label(dateDisplay);
 dateLbl.setStyle("-fx-font-size: 12; -fx-font-weight: bold; -fx-text-fill: #800000;");

 card.getChildren().addAll(info, dateLbl);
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

 // ── zei: live clock banner ────────────────────────────────────────────────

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
 LocalTime now = LocalTime.now();
 DayOfWeek today = LocalDate.now().getDayOfWeek();
 if (lblClock != null) lblClock.setText(now.format(DISPLAY_FMT));

 String todayName = today.name();

 // ── State 1: currently in a class ────────────────────────────────────
 RecurringScheduleBlock active = cachedBlocks.stream()
 .filter(b -> b.days != null && b.days.contains(todayName))
 .filter(b -> {
 try {
 LocalTime s = LocalTime.parse(b.startTime, TIME_FMT);
 LocalTime e = LocalTime.parse(b.endTime, TIME_FMT);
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
 + (active.room != null && !active.room.isBlank() ? " · " + active.room : "")
 + (active.subject != null && !active.subject.isBlank() ? " · " + active.subject : ""));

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
 + (next.room != null && !next.room.isBlank() ? " · " + next.room : "")
 + (next.subject != null && !next.subject.isBlank() ? " · " + next.subject : ""));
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

 // ── zei: upcoming tests / quizzes ─────────────────────────────────────────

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
 String meta = (r.subject != null && !r.subject.isBlank() ? r.subject + " · " : "")
 + typeStr + " · "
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

    // ── My Rooms ────────────────────────────────────────────────────────────────
    private void populateMyRooms() {
        if (myRoomsCards == null) return;
        myRoomsCards.getChildren().clear();

        // distinct room -> class titles that use it (first-seen order)
        Map<String, LinkedHashSet<String>> roomToClasses = new LinkedHashMap<>();
        for (RecurringScheduleBlock b : cachedBlocks) {
            if (b.room == null || b.room.isBlank()) continue;
            roomToClasses
                .computeIfAbsent(b.room.trim(), k -> new LinkedHashSet<>())
                .add(b.title != null && !b.title.isBlank() ? b.title : "Class");
        }

        if (roomToClasses.isEmpty()) {
            Label empty = new Label("No rooms in your schedule yet.");
            empty.setStyle(EMPTY_LABEL_STYLE);
            myRoomsCards.getChildren().add(empty);
            return;
        }

        RecurringScheduleBlock current = currentClassBlock();
        RecurringScheduleBlock next    = nextClassBlock();
        String currentRoom = current != null && current.room != null ? current.room.trim() : null;
        String nextRoom    = next    != null && next.room    != null ? next.room.trim()    : null;

        for (Map.Entry<String, LinkedHashSet<String>> e : roomToClasses.entrySet()) {
            String room    = e.getKey();
            String classes = String.join(", ", e.getValue());
            boolean isCurrent = room.equalsIgnoreCase(currentRoom);
            boolean isNext    = !isCurrent && room.equalsIgnoreCase(nextRoom);
            myRoomsCards.getChildren().add(buildRoomCard(room, classes, isCurrent, isNext));
        }
    }

    private HBox buildRoomCard(String room, String classes, boolean isCurrent, boolean isNext) {
        String accent = isCurrent ? "#800000" : isNext ? "#1e3a5f" : "#cfcfcf";

        HBox card = new HBox(12);
        card.setAlignment(Pos.CENTER_LEFT);
        card.setPadding(new Insets(10, 14, 10, 0));
        card.setStyle("-fx-background-color: white;"
            + "-fx-border-color: #e0e0e0 #e0e0e0 #e0e0e0 " + accent + ";"
            + "-fx-border-width: 1 1 1 4;"
            + "-fx-background-radius: 6; -fx-border-radius: 6;");

        Region spacer = new Region();
        spacer.setMinWidth(6);

        VBox text = new VBox(1);
        Label roomLbl = new Label(room);
        roomLbl.setStyle("-fx-font-size: 13; -fx-font-weight: bold; -fx-text-fill: #222222;");
        Label classesLbl = new Label(classes);
        classesLbl.setStyle("-fx-font-size: 11; -fx-text-fill: #888888;");
        text.getChildren().addAll(roomLbl, classesLbl);
        HBox.setHgrow(text, Priority.ALWAYS);

        card.getChildren().addAll(spacer, text);

        if (isCurrent || isNext) {
            Label badge = new Label(isCurrent ? "NOW" : "NEXT");
            badge.setStyle("-fx-font-size: 9; -fx-font-weight: bold; -fx-text-fill: white;"
                + "-fx-background-color: " + accent + "; -fx-padding: 2 8; -fx-background-radius: 10;");
            card.getChildren().add(badge);
        }

        Button dirBtn = new Button("Directions →");
        dirBtn.setStyle("-fx-background-color: #800000; -fx-text-fill: white;"
            + "-fx-font-size: 11; -fx-font-weight: bold;"
            + "-fx-padding: 5 12; -fx-background-radius: 4; -fx-cursor: hand;");
        dirBtn.setOnAction(e -> onDirectionsTo(room));
        card.getChildren().add(dirBtn);

        return card;
    }

    /** The class happening right now today, or null. */
    private RecurringScheduleBlock currentClassBlock() {
        String todayName = LocalDate.now().getDayOfWeek().name();
        LocalTime now = LocalTime.now();
        return cachedBlocks.stream()
            .filter(b -> b.days != null && b.days.contains(todayName))
            .filter(b -> {
                try {
                    LocalTime s = LocalTime.parse(b.startTime, TIME_FMT);
                    LocalTime en = LocalTime.parse(b.endTime, TIME_FMT);
                    return !now.isBefore(s) && now.isBefore(en);
                } catch (Exception ex) { return false; }
            })
            .findFirst().orElse(null);
    }

    /** The next upcoming class today, or null. */
    private RecurringScheduleBlock nextClassBlock() {
        String todayName = LocalDate.now().getDayOfWeek().name();
        LocalTime now = LocalTime.now();
        return cachedBlocks.stream()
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
    }

    private void onDirectionsTo(String roomText) {
        RoomRepository repo = new RoomRepository();
        Room dest = repo.findByLabel(roomText);
        if (dest == null) {
            Alert a = new Alert(Alert.AlertType.INFORMATION, "This room isn't on the map yet.");
            a.setHeaderText(null);
            a.setTitle("Map");
            a.showAndWait();
            return;
        }
        Room from = null;
        RecurringScheduleBlock current = currentClassBlock();
        if (current != null && current.room != null && !current.room.isBlank()) {
            Room candidate = repo.findByLabel(current.room);
            if (candidate != null && candidate.id != dest.id) from = candidate;
        }
        try {
            FXMLLoader loader = new FXMLLoader(App.class.getResource("fxml/map/map-dashboard.fxml"));
            Parent root = loader.load();
            MapDashboardController ctrl = loader.getController();
            Stage stage = (Stage) rootPane.getScene().getWindow();
            stage.setScene(new Scene(root, 1000, 680));
            stage.setTitle("LabLife — School Map");
            if (ctrl != null) ctrl.navigateToRoute(from, dest);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

}



