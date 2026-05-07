package edu.uchicago.ucls.lablife.controllers;

import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.geometry.Insets;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import java.net.URL;
import java.util.List;
import java.util.ResourceBundle;

public class SummerLabController implements Initializable {

    @FXML private VBox programsBox;

    private Runnable onBack;
    public void setOnBack(Runnable cb) { this.onBack = cb; }

    record Program(String name, String sessions, String time, boolean isStem) {}

    private static final List<Program> PROGRAMS_6_8 = List.of(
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
        for (Program p : PROGRAMS_6_8) {
            programsBox.getChildren().add(buildProgramCard(p));
        }
    }

    private HBox buildProgramCard(Program p) {
        HBox card = new HBox(12);
        card.setPadding(new Insets(10, 16, 10, 16));
        String borderColor = p.isStem() ? "#00838f" : "#800000";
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
}
