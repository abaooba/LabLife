package edu.uchicago.ucls.lablife.controllers;

import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.layout.GridPane;

import java.util.Optional;

public final class SharedSettingsDialog {

    public record UiSettings(int fontSize, String accentColor) {}

    private SharedSettingsDialog() {}

    public static Optional<UiSettings> show(String title, String header, int currentFontSize, String currentAccentColor) {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle(title);
        dialog.setHeaderText(header);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        ComboBox<Integer> fontBox = new ComboBox<>();
        fontBox.getItems().addAll(10, 12, 14, 16, 18, 20);
        fontBox.setValue(currentFontSize);
        fontBox.setPrefWidth(180);

        ComboBox<String> colorBox = new ComboBox<>();
        colorBox.getItems().addAll(
                "Classic Maroon", "Rosewood", "Brick Red", "Wine", "Cranberry",
                "Royal Blue", "Sky Blue", "Teal", "Forest Green", "Orange",
                "Golden Yellow", "Purple"
        );
        colorBox.setValue(labelForAccent(currentAccentColor));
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
        okButton.setStyle("-fx-background-color: " + currentAccentColor + "; -fx-text-fill: white; -fx-font-weight: bold;");

        return dialog.showAndWait()
                .filter(result -> result == ButtonType.OK)
                .map(result -> new UiSettings(fontBox.getValue(), accentForLabel(colorBox.getValue())));
    }

    private static String labelForAccent(String color) {
        return switch (color) {
            case "#65000B" -> "Rosewood";
            case "#8B1A1A" -> "Brick Red";
            case "#722F37" -> "Wine";
            case "#9E1B32" -> "Cranberry";
            case "#1E40AF" -> "Royal Blue";
            case "#0284C7" -> "Sky Blue";
            case "#0F766E" -> "Teal";
            case "#166534" -> "Forest Green";
            case "#C2410C" -> "Orange";
            case "#CA8A04" -> "Golden Yellow";
            case "#6D28D9" -> "Purple";
            default -> "Classic Maroon";
        };
    }

    private static String accentForLabel(String label) {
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
}
