package edu.uchicago.ucls.lablife.controllers;

import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;

import java.net.URL;
import java.util.List;
import java.util.ResourceBundle;

public class DirectoryController implements Initializable {

    @FXML private VBox  deptBox;
    @FXML private VBox  teacherBox;
    @FXML private Label lblDeptTitle;
    @FXML private Label lblDeptCount;

    private Runnable onBack;
    public void setOnBack(Runnable cb) { this.onBack = cb; }

    private static final String BTN_IDLE =
        "-fx-background-color: #2e2e2e; -fx-text-fill: #dddddd; " +
        "-fx-alignment: CENTER_LEFT; -fx-padding: 10 14; " +
        "-fx-cursor: hand; -fx-background-radius: 4;";
    private static final String BTN_ACTIVE =
        "-fx-background-color: #800000; -fx-text-fill: white; " +
        "-fx-alignment: CENTER_LEFT; -fx-padding: 10 14; " +
        "-fx-cursor: hand; -fx-background-radius: 4;";

    record Teacher(String name, String title, String email) {}
    record Department(String name, String color, List<Teacher> teachers) {}

    private static final List<Department> DEPARTMENTS = List.of(

        new Department("Mathematics", "#1565C0", List.of(
            new Teacher("To be added", "Math Teacher", ""),
            new Teacher("To be added", "Math Teacher", "")
        )),

        new Department("English", "#2e7d32", List.of(
            new Teacher("To be added", "English Teacher", ""),
            new Teacher("To be added", "English Teacher", "")
        )),

        new Department("Science", "#6a1b9a", List.of(
            new Teacher("To be added", "Science Teacher", ""),
            new Teacher("To be added", "Science Teacher", ""),
            new Teacher("To be added", "Science Teacher", "")
        )),

        new Department("History & Social Studies", "#e65100", List.of(
            new Teacher("To be added", "History Teacher", ""),
            new Teacher("To be added", "History Teacher", "")
        )),

        new Department("World Languages", "#00838f", List.of(
            new Teacher("To be added", "Spanish Teacher", ""),
            new Teacher("To be added", "French Teacher", ""),
            new Teacher("To be added", "Mandarin Teacher", ""),
            new Teacher("To be added", "Latin Teacher", "")
        )),

        new Department("Visual Arts", "#ad1457", List.of(
            new Teacher("To be added", "Art Teacher", ""),
            new Teacher("To be added", "Art Teacher", "")
        )),

        new Department("Music", "#283593", List.of(
            new Teacher("To be added", "Music Teacher", ""),
            new Teacher("To be added", "Band Director", ""),
            new Teacher("To be added", "Choir Director", "")
        )),

        new Department("Physical Education", "#558b2f", List.of(
            new Teacher("To be added", "PE Teacher / Coach", ""),
            new Teacher("To be added", "PE Teacher / Coach", "")
        )),

        new Department("Computer Science", "#37474f", List.of(
            new Teacher("To be added", "CS Teacher", ""),
            new Teacher("To be added", "CS Teacher", "")
        )),

        new Department("Counseling & Advising", "#4e342e", List.of(
            new Teacher("To be added", "School Counselor", ""),
            new Teacher("To be added", "School Counselor", ""),
            new Teacher("To be added", "College Counselor", "")
        )),

        new Department("Library & Media", "#00695c", List.of(
            new Teacher("To be added", "Librarian", "")
        )),

        new Department("Administration", "#4a148c", List.of(
            new Teacher("To be added", "Principal", ""),
            new Teacher("To be added", "Assistant Principal", ""),
            new Teacher("To be added", "Dean of Students", "")
        ))
    );

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        for (Department dept : DEPARTMENTS) {
            Button btn = new Button(dept.name());
            btn.setMaxWidth(Double.MAX_VALUE);
            btn.setStyle(BTN_IDLE);
            btn.setOnAction(e -> {
                deptBox.getChildren().forEach(n -> {
                    if (n instanceof Button b) b.setStyle(BTN_IDLE);
                });
                btn.setStyle(BTN_ACTIVE);
                showDepartment(dept);
            });
            deptBox.getChildren().add(btn);
        }
        if (!DEPARTMENTS.isEmpty()) {
            ((Button) deptBox.getChildren().get(0)).setStyle(BTN_ACTIVE);
            showDepartment(DEPARTMENTS.get(0));
        }
    }

    private void showDepartment(Department dept) {
        teacherBox.getChildren().clear();
        lblDeptTitle.setText(dept.name());
        int count = dept.teachers().size();
        lblDeptCount.setText(count + " teacher" + (count == 1 ? "" : "s"));
        for (Teacher t : dept.teachers()) {
            teacherBox.getChildren().add(buildCard(t, dept.color()));
        }
    }

    private VBox buildCard(Teacher t, String color) {
        VBox card = new VBox(5);
        card.setPadding(new Insets(14, 18, 14, 18));
        card.setStyle("-fx-background-color: white;" +
            "-fx-border-color: #e0e0e0 #e0e0e0 #e0e0e0 " + color + ";" +
            "-fx-border-width: 1 1 1 4; -fx-background-radius: 3;");

        Label name = new Label(t.name());
        name.setStyle("-fx-font-size: 15; -fx-font-weight: bold; -fx-text-fill: #222222;");
        card.getChildren().add(name);

        if (t.title() != null && !t.title().isBlank()) {
            Label title = new Label(t.title());
            title.setStyle("-fx-font-size: 12; -fx-text-fill: #555555;");
            card.getChildren().add(title);
        }

        if (t.email() != null && !t.email().isBlank()) {
            Label email = new Label(t.email());
            email.setStyle("-fx-font-size: 11; -fx-text-fill: #800000;");
            card.getChildren().add(email);
        }
        return card;
    }

    @FXML private void onBack() { if (onBack != null) onBack.run(); }
}
