package edu.uchicago.ucls.lablife.controllers;

import edu.uchicago.ucls.lablife.App;
import edu.uchicago.ucls.lablife.model.Course;
import edu.uchicago.ucls.lablife.model.CourseDataLoader;
import edu.uchicago.ucls.lablife.model.PlanPersistence;
import edu.uchicago.ucls.lablife.model.StudentPlan;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.geometry.Insets;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.scene.text.Font;
import javafx.stage.Stage;

import java.io.IOException;
import java.net.URL;
import java.util.*;
import java.util.stream.Collectors;

public class FourYearCatalogController implements Initializable {

    @FXML private Label lblTitle;
    @FXML private Button btnBack;
    @FXML private TextField searchField;
    @FXML private VBox container9th;
    @FXML private VBox container10th;
    @FXML private VBox container11th;
    @FXML private VBox container12th;

    private Map<String, Course> courseDatabase;
    private StudentPlan studentPlan;
    private final Map<StudentPlan.Grade, VBox> gradeContainers = new HashMap<>();
    private String currentSearchTerm = "";
    private Runnable onBack;

    @Override
    public void initialize(URL url, ResourceBundle resourceBundle) {
        try {
            courseDatabase = CourseDataLoader.loadCourses();
            studentPlan = PlanPersistence.loadPlan(courseDatabase);
            lblTitle.setText("Four Year Course Planner");

            gradeContainers.put(StudentPlan.Grade.NINTH, container9th);
            gradeContainers.put(StudentPlan.Grade.TENTH, container10th);
            gradeContainers.put(StudentPlan.Grade.ELEVENTH, container11th);
            gradeContainers.put(StudentPlan.Grade.TWELFTH, container12th);

            setupBackButton();
            setupSearch();
            populateAllGrades();
        } catch (IOException e) {
            lblTitle.setText("Error loading courses: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private void setupBackButton() {
        btnBack.setOnAction(e -> goBack());
    }

    private void setupSearch() {
        searchField.textProperty().addListener((obs, oldVal, newVal) -> {
            currentSearchTerm = newVal.toLowerCase().trim();
            populateAllGrades();
        });
    }

    private void goBack() {
        if (onBack != null) {
            onBack.run();
        } else {
            try {
                FXMLLoader loader = new FXMLLoader(App.class.getResource("fxml/planner/today-dashboard.fxml"));
                Parent root = loader.load();
                Stage stage = (Stage) container9th.getScene().getWindow();
                stage.setScene(new Scene(root, 1000, 700));
                stage.setTitle("LabLife");
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
    }

    private void populateAllGrades() {
        for (StudentPlan.Grade grade : StudentPlan.Grade.values()) {
            populateGradeTab(grade);
        }
    }

    private void populateGradeTab(StudentPlan.Grade grade) {
        VBox container = gradeContainers.get(grade);
        container.getChildren().clear();

        Map<String, List<Course>> coursesByDept = courseDatabase.values().stream()
                .filter(this::matchesSearch)
                .collect(Collectors.groupingBy(c -> c.department, Collectors.toList()));

        for (String dept : coursesByDept.keySet()) {
            TitledPane deptPane = createDepartmentSection(dept, coursesByDept.get(dept), grade);
            container.getChildren().add(deptPane);
        }

        Label creditsLabel = createCreditsLabel(grade);
        container.getChildren().add(creditsLabel);
    }

    private boolean matchesSearch(Course course) {
        if (currentSearchTerm.isEmpty()) {
            return true;
        }
        return course.code.toLowerCase().contains(currentSearchTerm) ||
               course.name.toLowerCase().contains(currentSearchTerm) ||
               course.department.toLowerCase().contains(currentSearchTerm);
    }

    private TitledPane createDepartmentSection(String dept, List<Course> courses, StudentPlan.Grade grade) {
        VBox courseList = new VBox();
        courseList.setSpacing(8);

        for (Course course : courses) {
            HBox courseCard = createCourseCard(course, grade);
            courseList.getChildren().add(courseCard);
        }

        TitledPane pane = new TitledPane(dept + " (" + courses.size() + ")", courseList);
        pane.setCollapsible(true);
        pane.setExpanded(false);
        pane.setStyle("-fx-padding: 5;");
        return pane;
    }

    private HBox createCourseCard(Course course, StudentPlan.Grade grade) {
        HBox card = new HBox(10);
        card.setPadding(new Insets(10));

        boolean isSelected = studentPlan.getYearPlan(grade).getCourses().contains(course.code);
        StudentPlan.PrerequisiteStatus status = studentPlan.checkPrerequisites(grade, course.code);

        String bgColor = isSelected ? "#e8f5e9" : "#fafafa";
        String borderColor = getStatusBorderColor(isSelected, status);
        card.setStyle("-fx-border-color: " + borderColor + "; -fx-border-radius: 4; -fx-background-color: " + bgColor + "; -fx-border-width: 2;");

        VBox courseInfo = new VBox(4);
        Label nameLabel = new Label(course.code + " - " + course.name);
        nameLabel.setFont(new Font("System", 12));
        nameLabel.setStyle("-fx-font-weight: bold;");

        Label detailLabel = new Label(course.credits + " credits | " + course.offeringSemesters.get(0));
        detailLabel.setFont(new Font("System", 10));
        detailLabel.setStyle("-fx-text-fill: #666;");

        courseInfo.getChildren().addAll(nameLabel, detailLabel);

        Button detailsBtn = new Button("Details");
        detailsBtn.setStyle("-fx-padding: 6 12; -fx-font-size: 10; -fx-background-color: #e3f2fd; -fx-text-fill: #1976d2; -fx-cursor: hand;");
        detailsBtn.setOnAction(e -> showCourseDetails(course));

        Button actionBtn = new Button();
        configureActionButton(actionBtn, course, grade, isSelected, status);

        HBox.setHgrow(courseInfo, Priority.ALWAYS);
        card.getChildren().addAll(courseInfo, detailsBtn, actionBtn);

        return card;
    }

    private String getStatusBorderColor(boolean isSelected, StudentPlan.PrerequisiteStatus status) {
        if (isSelected) return "#4caf50";
        if (status == StudentPlan.PrerequisiteStatus.MISSING_PREREQUISITE) return "#ff9800";
        return "#ddd";
    }

    private void configureActionButton(Button btn, Course course, StudentPlan.Grade grade,
                                       boolean isSelected, StudentPlan.PrerequisiteStatus status) {
        if (isSelected) {
            btn.setText("Remove");
            btn.setStyle("-fx-padding: 6 12; -fx-background-color: #d32f2f; -fx-text-fill: white; -fx-cursor: hand;");
            btn.setOnAction(e -> removeCourseAndRefresh(grade, course.code));
        } else {
            btn.setText("Add");
            btn.setStyle("-fx-padding: 6 12; -fx-background-color: #388e3c; -fx-text-fill: white; -fx-cursor: hand;");

            if (status == StudentPlan.PrerequisiteStatus.MISSING_PREREQUISITE) {
                btn.setDisable(true);
                btn.setStyle("-fx-padding: 6 12; -fx-background-color: #ccc; -fx-text-fill: #999;");
                btn.setTooltip(new Tooltip("Prerequisites not met"));
            }

            btn.setOnAction(e -> addCourseAndRefresh(grade, course.code));
        }
    }

    private void showCourseDetails(Course course) {
        Dialog<Void> dialog = new Dialog<>();
        dialog.setTitle("Course Details - " + course.code);
        dialog.setHeaderText(course.name);

        VBox content = new VBox(15);
        content.setPadding(new Insets(20));

        Label deptLabel = new Label("Department: " + course.department);
        Label creditsLabel = new Label("Credits: " + course.credits);
        Label semesterLabel = new Label("Offered: " + String.join(", ", course.offeringSemesters));

        content.getChildren().addAll(
            new Separator(),
            deptLabel, creditsLabel, semesterLabel
        );

        if (!course.prerequisites.isEmpty()) {
            content.getChildren().add(new Separator());
            Label prereqHeader = new Label("Prerequisites:");
            prereqHeader.setStyle("-fx-font-weight: bold;");
            content.getChildren().add(prereqHeader);

            for (String prereqCode : course.prerequisites) {
                Course prereq = courseDatabase.get(prereqCode);
                String prereqText = prereq != null ? prereqCode + " - " + prereq.name : prereqCode;
                Label prereqLabel = new Label("  • " + prereqText);
                content.getChildren().add(prereqLabel);
            }
        }

        dialog.getDialogPane().setContent(content);
        dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
        dialog.showAndWait();
    }

    private void addCourseAndRefresh(StudentPlan.Grade grade, String courseCode) {
        if (studentPlan.addCourseToGrade(grade, courseCode)) {
            savePlan();
            populateGradeTab(grade);
        }
    }

    private void removeCourseAndRefresh(StudentPlan.Grade grade, String courseCode) {
        if (studentPlan.removeCourseFromGrade(grade, courseCode)) {
            savePlan();
            populateGradeTab(grade);
        }
    }

    private void savePlan() {
        try {
            PlanPersistence.savePlan(studentPlan);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private Label createCreditsLabel(StudentPlan.Grade grade) {
        int totalCredits = studentPlan.getYearPlan(grade).getTotalCredits(courseDatabase);
        Label label = new Label("Total Credits: " + totalCredits);
        label.setFont(new Font("System Bold", 14));
        label.setStyle("-fx-padding: 15; -fx-text-fill: #333;");
        return label;
    }

    public Map<String, Course> getCourseDatabase() {
        return courseDatabase;
    }

    public StudentPlan getStudentPlan() {
        return studentPlan;
    }

    public void clearPlan() {
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Clear Plan");
        confirm.setHeaderText("Clear all courses?");
        confirm.setContentText("This will remove all courses from your 4-year plan. This cannot be undone.");

        if (confirm.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK) {
            for (StudentPlan.Grade grade : StudentPlan.Grade.values()) {
                studentPlan.getYearPlan(grade).clear();
            }
            savePlan();
            populateAllGrades();
        }
    }

    public void exportPlan() {
        String export = PlanPersistence.exportPlanAsText(studentPlan, courseDatabase);

        Dialog<Void> dialog = new Dialog<>();
        dialog.setTitle("Export Plan");
        dialog.setHeaderText("Your Course Plan");

        TextArea textArea = new TextArea(export);
        textArea.setWrapText(true);
        textArea.setStyle("-fx-font-family: 'Courier New'; -fx-font-size: 11;");
        textArea.setPrefHeight(400);

        dialog.getDialogPane().setContent(textArea);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK);
        dialog.showAndWait();
    }

    public void setOnBack(Runnable callback) {
        this.onBack = callback;
    }
}
