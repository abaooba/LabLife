package edu.uchicago.ucls.lablife.controllers;

import edu.uchicago.ucls.lablife.model.Course;
import edu.uchicago.ucls.lablife.model.CourseDataLoader;
import edu.uchicago.ucls.lablife.model.StudentPlan;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;

import java.io.IOException;
import java.net.URL;
import java.util.Map;
import java.util.ResourceBundle;

public class FourYearPlannerController implements Initializable {

    @FXML private VBox rootContainer;
    @FXML private Label lblTitle;

    private Map<String, Course> courseDatabase;
    private StudentPlan studentPlan;

    @Override
    public void initialize(URL url, ResourceBundle resourceBundle) {
        try {
            courseDatabase = CourseDataLoader.loadCourses();
            studentPlan = new StudentPlan(courseDatabase);
            lblTitle.setText("Four Year Course Planner");
        } catch (IOException e) {
            lblTitle.setText("Error loading courses: " + e.getMessage());
            e.printStackTrace();
        }
    }

    public Map<String, Course> getCourseDatabase() {
        return courseDatabase;
    }

    public StudentPlan getStudentPlan() {
        return studentPlan;
    }

    public boolean addCourseToGrade(StudentPlan.Grade grade, String courseCode) {
        return studentPlan.addCourseToGrade(grade, courseCode);
    }

    public boolean removeCourseFromGrade(StudentPlan.Grade grade, String courseCode) {
        return studentPlan.removeCourseFromGrade(grade, courseCode);
    }

    public StudentPlan.PrerequisiteStatus checkPrerequisites(StudentPlan.Grade grade, String courseCode) {
        return studentPlan.checkPrerequisites(grade, courseCode);
    }
}
