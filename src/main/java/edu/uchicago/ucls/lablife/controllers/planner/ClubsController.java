package edu.uchicago.ucls.lablife.controllers.planner;

import edu.uchicago.ucls.lablife.controllers.SharedUiSettings;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Accordion;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.control.TitledPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.GridPane;
import javafx.geometry.Insets;
import javafx.scene.layout.VBox;

import java.net.URL;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.ResourceBundle;

public class ClubsController implements Initializable {

    @FXML private VBox clubsContainer;
    @FXML private HBox topHeaderBar;
    @FXML private Button btnBack;
    @FXML private Button btnSettings;
    @FXML private Label lblHeaderTitle;
    @FXML private Label lblHeaderSubTitle;
    @FXML private Label lblPageTitle;
    @FXML private Label lblPageSubTitle;
    @FXML private TextField txtInterestSearch;

    private Runnable onBack;
    private int textSize = 12;
    private String accentColor = "#800000";
    private final Map<String, List<String>> clubsByCategory = new LinkedHashMap<>();

    public void setOnBack(Runnable cb) {
        this.onBack = cb;
    }

    public void setInitialSearch(String query) {
        if (txtInterestSearch == null) return;
        txtInterestSearch.setText(query == null ? "" : query);
    }

    @Override
    public void initialize(URL url, ResourceBundle resourceBundle) {
        textSize = SharedUiSettings.getFontSize(textSize);
        accentColor = SharedUiSettings.getAccentColor(accentColor);
        seedClubs();
        applyTheme();
        rebuildAccordion();
        wireSearch();
    }

    private void rebuildAccordion() {
        Accordion accordion = new Accordion();
        accordion.setStyle("-fx-background-color: transparent;");

        for (Map.Entry<String, List<String>> entry : clubsByCategory.entrySet()) {
            accordion.getPanes().add(buildPane(entry.getKey(), entry.getValue()));
        }

        if (!accordion.getPanes().isEmpty()) {
            accordion.setExpandedPane(accordion.getPanes().get(0));
        }
        VBox missionCard = new VBox(8);
        missionCard.getStyleClass().add("motion-card");
        missionCard.setStyle("-fx-background-color: white; -fx-padding: 14 16 14 16;"
                + "-fx-background-radius: 10; -fx-border-radius: 10; -fx-border-color: #e7d8d8;");

        Label missionTitle = new Label("Clubs Mission");
        missionTitle.setStyle("-fx-font-size: " + (textSize + 3) + "; -fx-font-weight: bold; -fx-text-fill: " + accentColor + ";");

        Label missionBody = new Label(
                "Making the most of a Lab education means taking full advantage of all the extracurricular activities\n\n"
                        + "Students at U-High choose from a wide variety of activities, clubs, special interest groups, and service/civic engagement organizations. "
                        + "We encourage them to become involved, explore their interests, and develop social and leadership skills. "
                        + "At the same time, we advise students to be selective; a genuine commitment to one or two activities is more rewarding than passive membership in several."
        );
        missionBody.setWrapText(true);
        missionBody.setStyle("-fx-font-size: " + (textSize + 1) + "; -fx-text-fill: #2b2b2b;");

        missionCard.getChildren().addAll(missionTitle, missionBody);
        clubsContainer.getChildren().setAll(missionCard, accordion);
    }

    private void wireSearch() {
        if (txtInterestSearch == null) return;
        txtInterestSearch.textProperty().addListener((obs, oldV, newV) -> refreshSearchResults(newV));
    }

    private void refreshSearchResults(String term) {
        rebuildAccordion();
        String q = term == null ? "" : term.trim().toLowerCase();
        if (q.isBlank()) return;

        VBox resultCard = new VBox(8);
        resultCard.getStyleClass().add("motion-card");
        resultCard.setStyle("-fx-background-color: #fffdf6; -fx-padding: 14 16;"
                + "-fx-background-radius: 10; -fx-border-radius: 10; -fx-border-color: " + accentColor + ";");

        Label title = new Label("Search Results");
        title.setStyle("-fx-font-size: " + (textSize + 2) + "; -fx-font-weight: bold; -fx-text-fill: " + accentColor + ";");
        resultCard.getChildren().add(title);

        int count = 0;
        for (Map.Entry<String, List<String>> entry : clubsByCategory.entrySet()) {
            String category = entry.getKey();
            for (String club : entry.getValue()) {
                String hay = (club + " " + category).toLowerCase();
                if (!hay.contains(q)) continue;
                Label row = new Label("• " + club + "  (" + category + ")");
                row.setWrapText(true);
                row.setStyle("-fx-font-size: " + (textSize + 1) + "; -fx-text-fill: #2b2b2b;");
                resultCard.getChildren().add(row);
                count++;
            }
        }

        if (count == 0) {
            Label none = new Label("No matching clubs found in the Lab list.");
            none.setStyle("-fx-font-size: " + (textSize + 1) + "; -fx-text-fill: #666666;");
            resultCard.getChildren().add(none);
        }

        clubsContainer.getChildren().add(0, resultCard);
    }

    private TitledPane buildPane(String title, List<String> clubs) {
        VBox content = new VBox(8);
        content.getStyleClass().add("motion-card");
        content.setStyle("-fx-padding: 14 16 16 16; -fx-background-color: white;"
                + "-fx-background-radius: 10; -fx-border-radius: 10; -fx-border-color: #e7d8d8;");

        for (String club : clubs) {
            HBox row = new HBox(8);
            row.setFillHeight(true);

            Label bullet = new Label("•");
            bullet.setStyle("-fx-font-size: " + (textSize + 4) + "; -fx-text-fill: " + accentColor + ";");
            bullet.setMinWidth(12);

            Label clubLabel = new Label(club);
            clubLabel.setStyle("-fx-font-size: " + (textSize + 1) + "; -fx-text-fill: #2b2b2b;");
            clubLabel.setWrapText(true);
            HBox.setHgrow(clubLabel, Priority.ALWAYS);

            row.getChildren().addAll(bullet, clubLabel);
            content.getChildren().add(row);
        }

        TitledPane pane = new TitledPane(title, content);
        pane.setAnimated(true);
        pane.setStyle("-fx-font-size: " + (textSize + 3) + "; -fx-font-weight: bold;"
                + "-fx-text-fill: #1f1f1f; -fx-border-color: #d9c0c0; -fx-border-radius: 8;"
                + "-fx-background-radius: 8;");
        return pane;
    }

    private void applyTheme() {
        if (topHeaderBar != null) {
            topHeaderBar.setStyle("-fx-background-color: " + accentColor + "; -fx-padding: 12 20;");
        }
        if (lblHeaderTitle != null) {
            lblHeaderTitle.setStyle("-fx-text-fill: white; -fx-font-size: " + (textSize + 6) + "; -fx-font-weight: bold;");
        }
        if (lblHeaderSubTitle != null) {
            lblHeaderSubTitle.setStyle("-fx-text-fill: #ffcccc; -fx-font-size: " + (textSize + 1) + ";");
        }
        if (btnBack != null) {
            btnBack.setStyle("-fx-background-color: rgba(0,0,0,0.2); -fx-text-fill: white;"
                    + "-fx-font-size: " + textSize + "; -fx-padding: 6 14; -fx-background-radius: 4; -fx-cursor: hand;");
        }
        if (btnSettings != null) {
            btnSettings.setStyle("-fx-background-color: white; -fx-text-fill: " + accentColor + ";"
                    + "-fx-padding: 6 14; -fx-background-radius: 4; -fx-border-color: " + accentColor + ";"
                    + "-fx-border-radius: 4; -fx-cursor: hand; -fx-font-size: " + textSize + "; -fx-font-weight: bold;");
        }
        if (lblPageTitle != null) {
            lblPageTitle.setStyle("-fx-font-size: " + (textSize + 12) + "; -fx-font-weight: bold; -fx-text-fill: #222222;");
        }
        if (lblPageSubTitle != null) {
            lblPageSubTitle.setStyle("-fx-font-size: " + textSize + "; -fx-text-fill: #666666;");
        }
        if (clubsContainer != null) {
            clubsContainer.setStyle("-fx-padding: 20 22 28 22;"
                    + "-fx-background-color: linear-gradient(to bottom, #f7f4f4, #f1ecec);");
        }
    }

    @FXML
    private void onSettings() {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Clubs Settings - LabLife");
        dialog.setHeaderText("Customize Clubs View");
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        ComboBox<Integer> fontBox = new ComboBox<>();
        fontBox.getItems().addAll(10, 12, 14, 16, 18, 20);
        fontBox.setValue(textSize);
        fontBox.setPrefWidth(180);

        ComboBox<String> colorBox = new ComboBox<>();
        colorBox.getItems().addAll(
                "Classic Maroon", "Rosewood", "Brick Red", "Wine", "Cranberry",
                "Royal Blue", "Sky Blue", "Teal", "Forest Green", "Orange",
                "Golden Yellow", "Purple"
        );
        colorBox.setValue(labelForAccent(accentColor));
        colorBox.setPrefWidth(180);

        GridPane grid = new GridPane();
        grid.setHgap(12);
        grid.setVgap(12);
        grid.setPadding(new Insets(10, 10, 0, 10));
        grid.add(new Label("Text Size"), 0, 0);
        grid.add(fontBox, 1, 0);
        grid.add(new Label("Accent Color"), 0, 1);
        grid.add(colorBox, 1, 1);

        dialog.getDialogPane().setContent(grid);
        Button okButton = (Button) dialog.getDialogPane().lookupButton(ButtonType.OK);
        okButton.setStyle("-fx-background-color: " + accentColor + "; -fx-text-fill: white; -fx-font-weight: bold;");

        dialog.showAndWait().ifPresent(result -> {
            if (result == ButtonType.OK) {
                textSize = fontBox.getValue();
                accentColor = accentForLabel(colorBox.getValue());
                SharedUiSettings.setFontSize(textSize);
                SharedUiSettings.setAccentColor(accentColor);
                applyTheme();
                rebuildAccordion();
                refreshSearchResults(txtInterestSearch != null ? txtInterestSearch.getText() : "");
            }
        });
    }

    @FXML
    private void onClearSearch() {
        if (txtInterestSearch != null) {
            txtInterestSearch.clear();
        }
    }

    private String accentForLabel(String label) {
        return switch (label) {
            case "Rosewood" -> "#65000B";
            case "Brick Red" -> "#8B1A1A";
            case "Wine" -> "#722F37";
            case "Cranberry" -> "#9E1B32";
            case "Royal Blue" -> "#1E40AF";
            case "Sky Blue" -> "#0284C7";
            case "Teal" -> "#0F766E";
            case "Forest Green" -> "#166534";
            case "Orange" -> "#C2410C";
            case "Golden Yellow" -> "#CA8A04";
            case "Purple" -> "#6D28D9";
            default -> "#800000";
        };
    }

    private String labelForAccent(String color) {
        if (color == null) return "Classic Maroon";
        String c = color.toUpperCase();
        return switch (c) {
            case "#65000B" -> "Rosewood";
            case "#8B1A1A" -> "Brick Red";
            case "#722F37" -> "Wine";
            case "#9E1B32" -> "Cranberry";
            case "#1E40AF", "#1F4EA8" -> "Royal Blue";
            case "#0284C7" -> "Sky Blue";
            case "#0F766E", "#006D77" -> "Teal";
            case "#166534", "#2E7D32" -> "Forest Green";
            case "#C2410C", "#D97A00" -> "Orange";
            case "#CA8A04" -> "Golden Yellow";
            case "#6D28D9" -> "Purple";
            default -> "Classic Maroon";
        };
    }

    private void seedClubs() {
        clubsByCategory.clear();
        clubsByCategory.put("Academic Teams/Interests", new ArrayList<>(List.of(
                "AI and Machine Learning Club", "American Computer Science League Club", "American Rocketry Challenge",
                "Biology Club", "Chemistry Club", "Chicago Youth Science Journal", "Classics Club", "Code@Lab",
                "Debate", "Economics Club", "Entrepreneurship Team", "Ethics Bowl", "F1 in Schools", "Girls Who Code",
                "InFlame History & Economics Magazine", "Junior States of America", "Lab Podcast Club",
                "Ouroboros Literary Translation Club", "Math Explorations Club", "Math Team", "Mediclub",
                "Mock Trial Team", "Model United Nations (MUN)", "National Youth Science Journal", "Physics Club",
                "Robotics", "Science Fair & Research", "Science Olympiad", "Women in STEM (WiSTEM)"
        )));
        clubsByCategory.put("Affinity Groups", new ArrayList<>(List.of("Young Men of Color", "Young Women of Color")));
        clubsByCategory.put("Artistic Interests", new ArrayList<>(List.of(
                "ArtsFest", "Beatmaking Club", "Renaissance Art Board (Art magazine)",
                "Renaissance Lit Board (Literature magazine)", "U-High Musical Ambassadors", "U-High Theater Production Crew"
        )));
        clubsByCategory.put("Culture Clubs", new ArrayList<>(List.of(
                "Asian Students’ Association (ASA)", "Being Racially Aware & Valuing Ethnicity (BRAVE)",
                "Black Students’ Association (BSA)", "Eye to Eye (Students w/learning differences)",
                "Hindu Student Club (HSC)", "Intersectional Feminism", "Jewish Students’ Association (JSA)",
                "Latinos Unidos", "Muslim Students’ Association (MSA)", "Social Justice Committee",
                "Spectrum (LGBTQ)", "Students with Disabilities Association (SDA)", "Young Life (Christian)"
        )));
        clubsByCategory.put("General Interest Clubs", new ArrayList<>(List.of(
                "Active Minds", "Anime and Miyazaki", "Book Club", "Center for Economic and Human Development (CEHD) Club",
                "Careers Club", "Chess Club", "Diplomacy Club", "Dungeons & Dragons", "E-Sports", "Finance Club",
                "Foreign Film Club", "Global Foods Club", "Grand Strategy", "Grid Puzzles Club",
                "HLAB - Library Advisory Board", "Kids Allergy Network Club", "Ping Pong Club",
                "Political Discourse Club", "Powerlifting Club", "Power Words", "STAC: Save the Animal Club",
                "SCAN (Save the Children Action Network)", "Thursday Afternoon Live (comedic improv)",
                "U-High Film Society", "U-High Finance Club", "U-High Health and Fitness Club"
        )));
        clubsByCategory.put("Service and Engagement Clubs", new ArrayList<>(List.of(
                "Conservation Club", "ENGin", "Girl Up", "Global Issues Club", "Heartbeat",
                "Green Team", "PINKRR", "Save the Children Action Network (SCAN)", "U-High Progressives"
        )));
        clubsByCategory.put("Student Governance and Leadership", new ArrayList<>(List.of(
                "10th Grade Mentors (via application process)", "DEI Peer Facilitators (via application process)",
                "Student Council (via election)", "Peer Leaders (via application process; for credit)"
        )));
    }

    @FXML
    private void onBack() {
        if (onBack != null) onBack.run();
    }
}
