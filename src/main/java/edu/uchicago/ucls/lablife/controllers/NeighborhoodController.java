package edu.uchicago.ucls.lablife.controllers;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.awt.Desktop;
import java.io.IOException;
import java.net.URI;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.ResourceBundle;

public class NeighborhoodController implements Initializable {

    @FXML private BorderPane rootPane;
    @FXML private HBox   topHeaderBar;
    @FXML private Button btnSettings;
    @FXML private Button btnTransit;
    @FXML private Button btnComplimentaryBus;
    @FXML private VBox  placeBox;
    @FXML private VBox  categoryBox;
    @FXML private TextField searchBar;
    @FXML private Label lblSearchCount;
    @FXML private Label lblAppTitle;
    @FXML private Label lblSectionTitle;
    @FXML private Label lblExplore;
    @FXML private Label lblTransit;
    @FXML private Label lblHeroTitle;
    @FXML private Label lblHeroSubtitle;
    @FXML private Label lblHeroMeta;

    private final TextHighlighter highlighter = new TextHighlighter();
    private Runnable onBack;
    private Node mainContent;
    private int textSize = 12;
    private String accentColor = "#800000";
    public void setOnBack(Runnable cb) { this.onBack = cb; }

    public enum Category { ALL, FOOD, STUDY, THINGS_TO_DO, ON_CAMPUS }

    public record Place(
        String name,
        Category category,
        String distance,
        String address,
        String description,
        String badge,
        String badgeColor
    ) {}

    public static final List<Place> PLACES = List.of(
        new Place("Medici on 57th",
            Category.FOOD, "~6 min walk", "1327 E. 57th St., Chicago",
            "A Hyde Park institution. Pizza, burgers, and milkshakes in a cozy brick setting. Great after school.",
            "Food", "#c0392b"),
        new Place("Noodles Etc.",
            Category.FOOD, "~6 min walk", "1333 E. 57th St., Chicago",
            "Affordable and filling Asian noodle dishes. Popular with students for a quick meal.",
            "Food", "#c0392b"),
        new Place("Salonica",
            Category.FOOD, "~7 min walk", "1440 E. 57th St., Chicago",
            "A no-frills Greek diner known for a hearty breakfast and friendly atmosphere.",
            "Food", "#c0392b"),
        new Place("Bonjour Patisserie",
            Category.FOOD, "~10 min walk", "1550 E. 55th St., Chicago",
            "French bakery with excellent coffee, croissants, and sandwiches. Great for a quiet snack.",
            "Food", "#c0392b"),
        new Place("Kikuya",
            Category.FOOD, "~10 min walk", "1601 E. 55th St., Chicago",
            "Cozy Japanese ramen spot. Warm broth and generous portions — perfect on cold days.",
            "Food", "#c0392b"),
        new Place("Valois Restaurant",
            Category.FOOD, "~16 min walk", "1518 E. 53rd St., Chicago",
            "Obama's favorite Hyde Park diner. Cafeteria-style breakfast and lunch, cash-only, no-frills.",
            "Food", "#c0392b"),
        new Place("Virtue Restaurant",
            Category.FOOD, "~16 min walk", "1462 E. 53rd St., Chicago",
            "James Beard Award semifinalist. Southern-inspired cooking, elevated atmosphere.",
            "Food", "#c0392b"),
        new Place("Harold's Chicken",
            Category.FOOD, "~18 min walk", "1208 E. 53rd St., Chicago",
            "A Chicago legend. Classic fried chicken with mild or hot sauce, slaw, and bread.",
            "Food", "#c0392b"),

        new Place("57th Street Books",
            Category.STUDY, "~5 min walk", "1301 E. 57th St., Chicago",
            "Beloved independent bookstore with comfortable reading nooks. Great for browsing or settling in.",
            "Study", "#1565C0"),
        new Place("Mansueto Library (UChicago)",
            Category.STUDY, "~10 min walk", "1100 E. 57th St., Chicago",
            "Stunning glass-dome library on the UChicago campus. Quiet and beautiful — a must-visit.",
            "Study", "#1565C0"),
        new Place("Regenstein Library (UChicago)",
            Category.STUDY, "~10 min walk", "1100 E. 57th St., Chicago",
            "The main UChicago library with massive stacks, private study rooms, and reliable Wi-Fi.",
            "Study", "#1565C0"),
        new Place("Hyde Park Public Library",
            Category.STUDY, "~16 min walk", "1449 E. 53rd St., Chicago",
            "Open to all Chicago residents. Quiet study space, free printing, and community programs.",
            "Study", "#1565C0"),

        new Place("Rockefeller Memorial Chapel",
            Category.THINGS_TO_DO, "~3 min walk", "5850 S. Woodlawn Ave., Chicago",
            "A stunning Gothic chapel right next to campus. Free to walk through, hosts concerts and events.",
            "Things To Do", "#2e7d32"),
        new Place("Frank Lloyd Wright's Robie House",
            Category.THINGS_TO_DO, "~4 min walk", "5757 S. Woodlawn Ave., Chicago",
            "UNESCO World Heritage Site. One of the most important Prairie-style buildings ever built.",
            "Things To Do", "#2e7d32"),
        new Place("Smart Museum of Art",
            Category.THINGS_TO_DO, "~7 min walk", "5550 S. Greenwood Ave., Chicago",
            "Free UChicago art museum with modern and contemporary collections. Great rotating exhibits.",
            "Things To Do", "#2e7d32"),
        new Place("Oriental Institute",
            Category.THINGS_TO_DO, "~6 min walk", "1155 E. 58th St., Chicago",
            "Free museum of ancient Egypt, Mesopotamia, and the Near East. World-class artifacts.",
            "Things To Do", "#2e7d32"),
        new Place("DuSable Black History Museum",
            Category.THINGS_TO_DO, "~10 min walk", "740 E. 56th Pl., Chicago",
            "Chronicles African-American history and culture from its roots through the present.",
            "Things To Do", "#2e7d32"),
        new Place("Museum of Science and Industry",
            Category.THINGS_TO_DO, "~12 min walk", "5700 S. Lake Shore Dr., Chicago",
            "One of the largest science museums in the world. Submarines, coal mines, space exhibits.",
            "Things To Do", "#2e7d32"),
        new Place("Jackson Park & Osaka Garden",
            Category.THINGS_TO_DO, "~15 min walk", "6401 S. Stony Island Ave., Chicago",
            "Beautiful lakefront park with a Japanese garden, lagoons, and walking paths.",
            "Things To Do", "#2e7d32"),
        new Place("Promontory Point",
            Category.THINGS_TO_DO, "~20 min walk", "5491 S. Shore Dr., Chicago",
            "A lakefront peninsula with incredible views of the city skyline. Popular hangout spot.",
            "Things To Do", "#2e7d32"),

        new Place("Café Lab",
            Category.ON_CAMPUS, "On campus", "1362 E. 59th St., Chicago",
            "The school café — grab a snack or coffee between classes without leaving the building.",
            "On Campus", "#6a1b9a"),
        new Place("Gordon Parks Arts Hall",
            Category.ON_CAMPUS, "On campus", "1362 E. 59th St., Chicago",
            "Hosts performances, exhibitions, and events. Named after iconic photographer Gordon Parks.",
            "On Campus", "#6a1b9a")
    );

    private Category activeCategory = Category.ALL;
    private List<Button> categoryButtons;

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        mainContent = rootPane.getCenter();
        textSize = SharedUiSettings.getFontSize(textSize);
        accentColor = SharedUiSettings.getAccentColor(accentColor);
        applyTheme();
        buildCategoryBar();
        renderPlaces();

        searchBar.textProperty().addListener((obs, oldVal, newVal) -> {
            String q = newVal.trim();
            if (q.isEmpty()) {
                highlighter.clear();
                lblSearchCount.setText("");
            } else {
                int count = highlighter.highlight(placeBox, q);
                lblSearchCount.setText(count > 0 ? count + " found" : "No results");
            }
        });
    }

    private void buildCategoryBar() {
        record Cat(String label, Category cat) {}
        List<Cat> cats = List.of(
            new Cat("All",           Category.ALL),
            new Cat("Food",          Category.FOOD),
            new Cat("Study Spots",   Category.STUDY),
            new Cat("Things To Do",  Category.THINGS_TO_DO),
            new Cat("On Campus",     Category.ON_CAMPUS)
        );

        categoryButtons = new java.util.ArrayList<>();
        for (Cat c : cats) {
            Button btn = new Button(c.label());
            btn.setMaxWidth(Double.MAX_VALUE);
            btn.setPadding(new Insets(9, 16, 9, 16));
            btn.setOnAction(e -> {
                activeCategory = c.cat();
                refreshButtons();
                renderPlaces();
            });
            categoryButtons.add(btn);
            categoryBox.getChildren().add(btn);
        }
        refreshButtons();
    }

    private void refreshButtons() {
        record CatColor(Category cat, String color) {}
        List<CatColor> colors = List.of(
            new CatColor(Category.ALL,          accentColor),
            new CatColor(Category.FOOD,         "#c0392b"),
            new CatColor(Category.STUDY,        "#1565C0"),
            new CatColor(Category.THINGS_TO_DO, "#2e7d32"),
            new CatColor(Category.ON_CAMPUS,    "#6a1b9a")
        );

        for (int i = 0; i < categoryButtons.size(); i++) {
            Button btn = categoryButtons.get(i);
            boolean active = colors.get(i).cat() == activeCategory;
            String accent = colors.get(i).color();
            if (active) {
                btn.setStyle(
                    "-fx-background-color: " + accent + "; -fx-text-fill: white;"
                    + "-fx-font-size: " + textSize + "; -fx-font-weight: bold;"
                    + "-fx-background-radius: 4; -fx-cursor: hand;");
            } else {
                btn.setStyle(
                    "-fx-background-color: #2a2a2a; -fx-text-fill: #cccccc;"
                    + "-fx-font-size: " + textSize + "; -fx-background-radius: 4; -fx-cursor: hand;");
            }
        }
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
        if (searchBar != null) {
            searchBar.setStyle("-fx-background-color: white; -fx-background-radius: 6;"
                    + "-fx-border-color: transparent; -fx-padding: 6 10;"
                    + "-fx-font-size: " + textSize + ";");
        }
        if (lblSearchCount != null) {
            lblSearchCount.setStyle("-fx-text-fill: #ffcccc; -fx-font-size: " + Math.max(10, textSize - 1)
                    + "; -fx-min-width: 60;");
        }
        if (lblAppTitle != null) {
            lblAppTitle.setStyle("-fx-text-fill: white; -fx-font-size: " + (textSize + 6)
                    + "; -fx-font-weight: bold;");
        }
        if (lblSectionTitle != null) {
            lblSectionTitle.setStyle("-fx-text-fill: #ffcccc; -fx-font-size: " + (textSize + 1) + ";");
        }
        if (lblExplore != null) {
            lblExplore.setStyle("-fx-text-fill: #888888; -fx-font-size: " + Math.max(9, textSize - 2)
                    + "; -fx-font-weight: bold; -fx-padding: 20 16 10 16;");
        }
        if (lblTransit != null) {
            lblTransit.setStyle("-fx-text-fill: #888888; -fx-font-size: " + Math.max(9, textSize - 2)
                    + "; -fx-font-weight: bold; -fx-padding: 8 16 10 16;");
        }
        if (btnTransit != null) {
            btnTransit.setStyle("-fx-background-color: " + accentColor + "; -fx-text-fill: white;"
                    + "-fx-font-size: " + textSize + "; -fx-font-weight: bold;"
                    + "-fx-alignment: CENTER_LEFT; -fx-padding: 9 16;"
                    + "-fx-background-radius: 4; -fx-cursor: hand;"
                    + "-fx-border-color: transparent; -fx-translate-x: 10;");
        }
        if (btnComplimentaryBus != null) {
            btnComplimentaryBus.setStyle("-fx-background-color: #2a2a2a; -fx-text-fill: #eeeeee;"
                    + "-fx-font-size: " + textSize + "; -fx-font-weight: bold;"
                    + "-fx-alignment: CENTER_LEFT; -fx-padding: 9 16;"
                    + "-fx-background-radius: 4; -fx-cursor: hand;"
                    + "-fx-border-color: transparent; -fx-translate-x: 10; -fx-translate-y: 6;");
        }
        if (lblHeroTitle != null) {
            lblHeroTitle.setStyle("-fx-font-size: " + (textSize + 10)
                    + "; -fx-font-weight: bold; -fx-text-fill: white;");
        }
        if (lblHeroSubtitle != null) {
            lblHeroSubtitle.setStyle("-fx-font-size: " + textSize + "; -fx-text-fill: #aac4e0;");
        }
        if (lblHeroMeta != null) {
            lblHeroMeta.setStyle("-fx-font-size: " + Math.max(10, textSize - 1)
                    + "; -fx-text-fill: #7a9bbf; -fx-padding: 2 0 0 0;");
        }
    }

    private void renderPlaces() {
        placeBox.getChildren().clear();
        PLACES.stream()
            .filter(p -> activeCategory == Category.ALL || p.category() == activeCategory)
            .forEach(p -> placeBox.getChildren().add(buildCard(p)));
        reapplySearch();
    }

    private void reapplySearch() {
        if (searchBar == null) return;
        String q = searchBar.getText().trim();
        if (q.isEmpty()) { highlighter.clear(); return; }
        int count = highlighter.highlight(placeBox, q);
        if (lblSearchCount != null)
            lblSearchCount.setText(count > 0 ? count + " found" : "No results");
    }

    private VBox buildCard(Place p) {
        VBox card = new VBox(6);
        card.setPadding(new Insets(14, 18, 14, 18));
        card.setStyle(
            "-fx-background-color: white;"
            + "-fx-border-color: #e0e0e0 #e0e0e0 #e0e0e0 " + p.badgeColor() + ";"
            + "-fx-border-width: 1 1 1 4; -fx-background-radius: 3;");

        HBox topRow = new HBox(8);
        topRow.setAlignment(javafx.geometry.Pos.CENTER_LEFT);

        Label name = new Label(p.name());
        name.setStyle("-fx-font-size: " + (textSize + 2) + "; -fx-font-weight: bold; -fx-text-fill: #222222;");
        name.setWrapText(true);
        HBox.setHgrow(name, Priority.ALWAYS);

        Label badge = new Label(p.badge());
        badge.setPadding(new Insets(2, 8, 2, 8));
        badge.setStyle(
            "-fx-background-color: " + p.badgeColor() + "22;"
            + "-fx-text-fill: " + p.badgeColor() + ";"
            + "-fx-font-size: " + Math.max(9, textSize - 2) + "; -fx-font-weight: bold;"
            + "-fx-background-radius: 10;");

        topRow.getChildren().addAll(name, badge);

        Label dist = new Label(p.distance() + "  ·  " + p.address());
        dist.setStyle("-fx-font-size: " + Math.max(10, textSize - 1) + "; -fx-text-fill: #888888;");

        Label desc = new Label(p.description());
        desc.setWrapText(true);
        desc.setStyle("-fx-font-size: " + textSize + "; -fx-text-fill: #444444; -fx-padding: 2 0 0 0;");

        Button mapsBtn = new Button("Open in Google Maps →");
        mapsBtn.setStyle(
            "-fx-background-color: transparent; -fx-text-fill: " + p.badgeColor() + ";"
            + "-fx-font-size: " + Math.max(10, textSize - 1) + "; -fx-font-weight: bold; -fx-cursor: hand;"
            + "-fx-padding: 4 0 0 0; -fx-border-color: transparent;");
        mapsBtn.setOnAction(e -> openMaps(p.address()));

        card.getChildren().addAll(topRow, dist, desc, mapsBtn);
        return card;
    }

    private void openMaps(String address) {
        try {
            String encoded = URLEncoder.encode(address, StandardCharsets.UTF_8);
            URI uri = new URI("https://www.google.com/maps/search/?api=1&query=" + encoded);
            if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
                Desktop.getDesktop().browse(uri);
            }
        } catch (Exception ex) {
            ex.printStackTrace();
        }
    }

    @FXML private void onBack() { if (onBack != null) onBack.run(); }

    @FXML
    private void onOpenTransit() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/edu/uchicago/ucls/lablife/fxml/transit-view.fxml"));
            Node view = loader.load();
            TransitController controller = loader.getController();
            controller.setOnBack(() -> rootPane.setCenter(mainContent));
            rootPane.setCenter(view);
        } catch (IOException ex) {
            ex.printStackTrace();
            Alert alert = new Alert(Alert.AlertType.ERROR, "Unable to open Transit Helper.");
            alert.setHeaderText("UGo");
            alert.showAndWait();
        }
    }

    @FXML
    private void onOpenComplimentaryBus() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/edu/uchicago/ucls/lablife/fxml/complimentary-bus.fxml"));
            Node view = loader.load();
            ComplimentaryBusController controller = loader.getController();
            controller.setOnBack(() -> rootPane.setCenter(mainContent));
            rootPane.setCenter(view);
        } catch (IOException ex) {
            ex.printStackTrace();
            Alert alert = new Alert(Alert.AlertType.ERROR, "Unable to open Complimentary Bus routes.");
            alert.setHeaderText("Complimentary Bus");
            alert.showAndWait();
        }
    }

    @FXML
    private void onSettings() {
        SharedSettingsDialog.show("Hyde Park Settings - LabLife", "Customize LabLife", textSize, accentColor)
                .ifPresent(settings -> {
                    textSize = settings.fontSize();
                    accentColor = settings.accentColor();
                    SharedUiSettings.setFontSize(textSize);
                    SharedUiSettings.setAccentColor(accentColor);
                    applyTheme();
                    refreshButtons();
                    renderPlaces();
                });
    }
}
