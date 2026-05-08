package edu.uchicago.ucls.lablife.controllers.planner;

import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.geometry.Insets;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TitledPane;
import javafx.scene.layout.VBox;

import java.awt.Desktop;
import java.io.IOException;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.URL;
import java.util.ResourceBundle;

public class AlumniController implements Initializable {

    private static final String LABNOTE_URL =
        "https://docs.google.com/forms/d/e/1FAIpQLSf19-mPkU3h8aXs5cHMERnUGtpZNT7cc23oOEDOQW0ElwfvqQ/viewform";

    @FXML private VBox alumniContainer;

    private Runnable onBack;

    public void setOnBack(Runnable onBack) {
        this.onBack = onBack;
    }

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        alumniContainer.getChildren().setAll(
            buildLabNotePane(),
            buildInfoPane(
                "Join a Reunion Class Committee",
                "Each spring during our Alumni Weekend, Lab welcomes back to campus classes celebrating milestone reunions with class years ending zero or five. Each reunion class is led by a Class Representative and Committee that lead its planning and promotions efforts, including making several key decisions, personalizing important communications, and soliciting alumni and recruiting them to attend Alumni Weekend. If your graduation year is without a Class representative or you are interested in volunteering to serve on a reunion year committee, email alumni@ucls.uchicago.edu."
            ),
            buildInfoPane(
                "Host a Regional Event",
                "Labbies are worldwide! Each year, Lab is proud to gather alumni in cities outside of the Chicagoland area. Regular visit locations include New York, Washington D.C., Boston, Los Angeles, and San Francisco. Other locations are added regularly. For each of these receptions, we look for a host to help identify a location for the celebration, recruit fellow alumni to attend, and share a few words with the group on the night of the event.\n\nIf you are interested in volunteering to host an event in your area, please email Director of Alumni Relations Suresh Mudragada at smudragada@ucls.uchicago.edu."
            ),
            buildInfoPane(
                "Become a Maroon Mentor",
                "The Alumni Association in collaboration with the all-student Maroon Keys, host several events to share career experience, advice, and industry insights with other Labbies and current students. Maroon mentors also consult on projects students are working on whether it's engineering and robotics, math, theater, or finance. Are you interested in becoming a virtual Maroon Mentor? Let us know. smudragada@ucls.uchicago.edu"
            )
        );
    }

    @FXML
    private void onBack() {
        if (onBack != null) onBack.run();
    }

    @FXML
    private void onMakeLabNote() {
        try {
            URI uri = new URI(LABNOTE_URL);
            if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
                Desktop.getDesktop().browse(uri);
            } else {
                showMessage("Open this link in your browser:\n" + LABNOTE_URL);
            }
        } catch (IOException | URISyntaxException e) {
            showMessage("Could not open the LabNOTE form:\n" + LABNOTE_URL);
        }
    }

    private TitledPane buildLabNotePane() {
        VBox content = buildContentBox(
            "Lab Notes is a dedicated channel for University of Chicago Laboratory Schools alumni to share updates with the school community about their personal and professional lives. Whether it's career achievements, personal milestones, or news about fellow classmates, Lab Notes serves as a vibrant hub for reconnecting and celebrating the diverse accomplishments of our alumni network. We invite you to keep your fellow alumni informed and inspired by the ongoing stories and achievements within our extended school family through this engaging platform."
        );

        Button button = new Button("Make a LabNOTE");
        button.setOnAction(event -> onMakeLabNote());
        button.setStyle(
            "-fx-background-color: #800000; -fx-text-fill: white; -fx-font-weight: bold;" +
            "-fx-padding: 8 16; -fx-background-radius: 4; -fx-cursor: hand;"
        );
        content.getChildren().add(button);

        return buildPane("Submit a LabNOTE", content);
    }

    private TitledPane buildInfoPane(String title, String body) {
        return buildPane(title, buildContentBox(body));
    }

    private TitledPane buildPane(String title, VBox content) {
        TitledPane pane = new TitledPane(title, content);
        pane.setExpanded(false);
        pane.setMaxWidth(Double.MAX_VALUE);
        pane.setStyle(
            "-fx-font-size: 14; -fx-font-weight: bold; -fx-text-fill: #1a2a56;"
        );
        return pane;
    }

    private VBox buildContentBox(String body) {
        Label label = new Label(body);
        label.setWrapText(true);
        label.setMaxWidth(Double.MAX_VALUE);
        label.setStyle("-fx-font-size: 13; -fx-font-weight: normal; -fx-text-fill: #333333; -fx-line-spacing: 3;");

        VBox box = new VBox(12, label);
        box.setPadding(new Insets(12, 14, 14, 14));
        box.setStyle("-fx-background-color: white;");
        return box;
    }

    private void showMessage(String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("LabLife");
        alert.setHeaderText("Alumni");
        alert.setContentText(message);
        alert.showAndWait();
    }
}
