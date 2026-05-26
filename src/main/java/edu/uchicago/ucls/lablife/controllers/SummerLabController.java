package edu.uchicago.ucls.lablife.controllers;

import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import java.net.URL;
import java.util.List;
import java.util.ResourceBundle;

public class SummerLabController implements Initializable {

    @FXML private BorderPane rootPane;
    @FXML private HBox topHeaderBar;
    @FXML private Button btnSettings;
    @FXML private VBox programsBox;
    @FXML private TextField searchBar;
    @FXML private Label lblSearchCount;

    private final TextHighlighter highlighter = new TextHighlighter();

    private Runnable onBack;
    private int textSize = 12;
    private String accentColor = "#800000";
    public void setOnBack(Runnable cb) { this.onBack = cb; }

    public record Program(String name, String sessions, String time, boolean isStem) {}

    public static final List<Program> PROGRAMS_6_8 = List.of(
        new Program("Acting Lab: Comedy Scenes and Skits",          "Session I",        "Afternoons",       false),
        new Program("Acting Lab: DIY Theatre",                      "Session II",       "Late Mornings",    false),
        new Program("AI Gaming and Machine Learning",               "Session III",      "Early Mornings",   true),
        new Program("Ceramics: Wheel Throwing",                     "Sessions I–II",    "Early/Late Mornings", false),
        new Program("Cheerleading",                                 "Session II",       "Early Mornings",   false),
        new Program("Chess",                                        "Sessions I & III", "Early/Late Mornings", false),
        new Program("Comic Creations",                              "Session II",       "Afternoons",       false),
        new Program("Counselor-in-Training (CIT) — Grade 9 Entry", "Sessions II–III",  "Full Day",         false),
        new Program("Cut from a Different Cloth: Fashion Design",   "Session III",      "Late Mornings",    false),
        new Program("Dance Fusion",                                 "Session I",        "Early Mornings",   false),
        new Program("Darkroom Photography",                         "Session II",       "Early Mornings",   false),
        new Program("Debate Camp",                                  "Session II",       "Full Day",         false),
        new Program("Design Studio",                                "Session II",       "Late Mornings",    false),
        new Program("Directors' Workshop",                          "Session I",        "Late Mornings",    false),
        new Program("Discover Music Through Video Games",           "Session III",      "Late Mornings",    true)
    );

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        textSize = SharedUiSettings.getFontSize(textSize);
        accentColor = SharedUiSettings.getAccentColor(accentColor);
        applyTheme();
        for (Program p : PROGRAMS_6_8) {
            programsBox.getChildren().add(buildProgramCard(p));
        }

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

    private HBox buildProgramCard(Program p) {
        HBox card = new HBox(12);
        card.setPadding(new Insets(10, 16, 10, 16));
        String borderColor = p.isStem() ? "#00838f" : accentColor;
        card.setStyle("-fx-background-color: white;" +
            "-fx-border-color: #e0e0e0 #e0e0e0 #e0e0e0 " + borderColor + ";" +
            "-fx-border-width: 1 1 1 4; -fx-background-radius: 3;");

        VBox textBox = new VBox(3);

        Label name = new Label(p.name());
        name.setStyle("-fx-font-size: 13; -fx-font-weight: bold; -fx-text-fill: #222222;");
        name.setWrapText(true);

        Label meta = new Label(p.sessions() + "  ·  " + p.time()
                + (p.isStem() ? "  ·  STEM" : ""));
        meta.setStyle("-fx-font-size: 11; -fx-text-fill: #666666;");

        textBox.getChildren().addAll(name, meta);
        card.getChildren().add(textBox);
        return card;
    }

    @FXML private void onBack() { if (onBack != null) onBack.run(); }

    @FXML
    private void onSettings() {
        SharedSettingsDialog.show("Summer Lab Settings - LabLife", "Customize LabLife", textSize, accentColor)
                .ifPresent(settings -> {
                    textSize = settings.fontSize();
                    accentColor = settings.accentColor();
                    SharedUiSettings.setFontSize(textSize);
                    SharedUiSettings.setAccentColor(accentColor);
                    applyTheme();
                    programsBox.getChildren().clear();
                    for (Program p : PROGRAMS_6_8) {
                        programsBox.getChildren().add(buildProgramCard(p));
                    }
                });
    }
}
