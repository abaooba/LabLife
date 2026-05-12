package edu.uchicago.ucls.lablife.controllers;

import edu.uchicago.ucls.lablife.model.Course;
import edu.uchicago.ucls.lablife.model.CourseDataLoader;
import edu.uchicago.ucls.lablife.model.StudentPlan;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TitledPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.scene.text.Font;

import java.io.IOException;
import java.net.URL;
import java.util.*;
import java.util.stream.Collectors;

public class FourYearPlannerController implements Initializable {

    @FXML private Label lblTitle;
    @FXML private VBox container9th;
    @FXML private VBox container10th;
    @FXML private VBox container11th;
    @FXML private VBox container12th;

    private Map<String, Course> courseDatabase;
    private StudentPlan studentPlan;
    private final Map<StudentPlan.Grade, VBox> gradeContainers = new HashMap<>();

    @Override
    public void initialize(URL url, ResourceBundle resourceBundle) {
        try {
            courseDatabase = CourseDataLoader.loadCourses();
            studentPlan = new StudentPlan(courseDatabase);
            lblTitle.setText("Four Year Course Planner");

            gradeContainers.put(StudentPlan.Grade.NINTH, container9th);
            gradeContainers.put(StudentPlan.Grade.TENTH, container10th);
            gradeContainers.put(StudentPlan.Grade.ELEVENTH, container11th);
            gradeContainers.put(StudentPlan.Grade.TWELFTH, container12th);

            populateAllGrades();
        } catch (IOException e) {
            lblTitle.setText("Error loading courses: " + e.getMessage());
            e.printStackTrace();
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
                .collect(Collectors.groupingBy(c -> c.department, Collectors.toList()));

        for (String dept : coursesByDept.keySet()) {
            TitledPane deptPane = createDepartmentSection(dept, coursesByDept.get(dept), grade);
            container.getChildren().add(deptPane);
        }

        Label creditsLabel = createCreditsLabel(grade);
        container.getChildren().add(creditsLabel);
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
        card.setStyle("-fx-border-color: #e0e0e0; -fx-border-radius: 4; -fx-background-color: #fafafa;");

        VBox courseInfo = new VBox(4);
        Label nameLabel = new Label(course.code + " - " + course.name);
        nameLabel.setFont(new Font("System", 12));
        nameLabel.setStyle("-fx-font-weight: bold;");

        Label detailLabel = new Label(course.credits + " credits | " + course.offeringSemesters.get(0));
        detailLabel.setFont(new Font("System", 10));
        detailLabel.setStyle("-fx-text-fill: #666;");

        courseInfo.getChildren().addAll(nameLabel, detailLabel);

        Button actionBtn = new Button();
        boolean isSelected = studentPlan.getYearPlan(grade).getCourses().contains(course.code);
        configureActionButton(actionBtn, course, grade, isSelected);

        HBox.setHgrow(courseInfo, Priority.ALWAYS);
        card.getChildren().addAll(courseInfo, actionBtn);

        return card;
    }

    private void configureActionButton(Button btn, Course course, StudentPlan.Grade grade, boolean isSelected) {
        if (isSelected) {
            btn.setText("Remove");
            btn.setStyle("-fx-padding: 6 12; -fx-background-color: #d32f2f; -fx-text-fill: white;");
            btn.setOnAction(e -> removeCourseAndRefresh(grade, course.code));
        } else {
            StudentPlan.PrerequisiteStatus status = studentPlan.checkPrerequisites(grade, course.code);
            btn.setText("Add");
            btn.setStyle("-fx-padding: 6 12; -fx-background-color: #388e3c; -fx-text-fill: white;");

            if (status == StudentPlan.PrerequisiteStatus.MISSING_PREREQUISITE) {
                btn.setDisable(true);
                btn.setStyle("-fx-padding: 6 12; -fx-background-color: #ccc; -fx-text-fill: #999;");
                btn.setTooltip(new javafx.scene.control.Tooltip("Prerequisites not met"));
            }

            btn.setOnAction(e -> addCourseAndRefresh(grade, course.code));
        }
    }

    private void addCourseAndRefresh(StudentPlan.Grade grade, String courseCode) {
        if (studentPlan.addCourseToGrade(grade, courseCode)) {
            populateGradeTab(grade);
        }
    }

    private void removeCourseAndRefresh(StudentPlan.Grade grade, String courseCode) {
        if (studentPlan.removeCourseFromGrade(grade, courseCode)) {
            populateGradeTab(grade);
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
}
