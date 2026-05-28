package edu.uchicago.ucls.lablife.controllers.planner;

import javafx.animation.FadeTransition;
import javafx.animation.PauseTransition;
import javafx.animation.TranslateTransition;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Popup;
import javafx.stage.Window;
import javafx.util.Duration;

public final class ReminderToast {

    private ReminderToast() {}

    public static void show(Window owner, ReminderRecord reminder) {
        if (owner == null || reminder == null) return;

        Popup popup = new Popup();
        popup.setAutoFix(true);
        popup.setAutoHide(true);

        VBox card = new VBox(6);
        card.setPadding(new Insets(14, 16, 14, 16));
        card.setPrefWidth(310);
        card.setStyle("-fx-background-color: white;"
                + "-fx-background-radius: 10;"
                + "-fx-border-color: #e7d8d8 #e7d8d8 #e7d8d8 #800000;"
                + "-fx-border-width: 1 1 1 5;"
                + "-fx-border-radius: 10;"
                + "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.18), 16, 0, 0, 5);");

        HBox header = new HBox(8);
        header.setAlignment(Pos.CENTER_LEFT);
        Label label = new Label("Reminder created");
        label.setStyle("-fx-font-size: 12; -fx-font-weight: bold; -fx-text-fill: #800000;");
        header.getChildren().add(label);

        Label title = new Label(reminder.title != null && !reminder.title.isBlank()
                ? reminder.title : "Untitled reminder");
        title.setWrapText(true);
        title.setStyle("-fx-font-size: 14; -fx-font-weight: bold; -fx-text-fill: #222222;");

        Label when = new Label(formatWhen(reminder));
        when.setWrapText(true);
        when.setStyle("-fx-font-size: 12; -fx-text-fill: #666666;");

        card.getChildren().addAll(header, title, when);
        popup.getContent().add(card);

        double x = owner.getX() + owner.getWidth() - 336;
        double y = owner.getY() + 24;
        popup.show(owner, Math.max(owner.getX() + 12, x), y);

        card.setOpacity(0);
        card.setTranslateX(28);
        FadeTransition fadeIn = new FadeTransition(Duration.millis(180), card);
        fadeIn.setFromValue(0);
        fadeIn.setToValue(1);
        TranslateTransition slideIn = new TranslateTransition(Duration.millis(200), card);
        slideIn.setFromX(28);
        slideIn.setToX(0);
        fadeIn.play();
        slideIn.play();

        PauseTransition wait = new PauseTransition(Duration.seconds(3.2));
        wait.setOnFinished(e -> {
            FadeTransition fadeOut = new FadeTransition(Duration.millis(220), card);
            fadeOut.setFromValue(1);
            fadeOut.setToValue(0);
            fadeOut.setOnFinished(done -> popup.hide());
            fadeOut.play();
        });
        wait.play();
    }

    private static String formatWhen(ReminderRecord reminder) {
        String date = reminder.date != null && !reminder.date.isBlank() ? reminder.date : "No date";
        String time = reminder.time != null && !reminder.time.isBlank() ? reminder.time : "No time";
        return date + " at " + time;
    }
}
