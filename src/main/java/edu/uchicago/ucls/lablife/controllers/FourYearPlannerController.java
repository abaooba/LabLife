package edu.uchicago.ucls.lablife.controllers;

import edu.uchicago.ucls.lablife.model.Course;
import edu.uchicago.ucls.lablife.model.CourseDataLoader;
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

    @Override
    public void initialize(URL url, ResourceBundle resourceBundle) {
        try {
            courseDatabase = CourseDataLoader.loadCourses();
            lblTitle.setText("Four Year Course Planner - " + courseDatabase.size() + " courses loaded");
        } catch (IOException e) {
            lblTitle.setText("Error loading courses: " + e.getMessage());
            e.printStackTrace();
        }
    }

    public Map<String, Course> getCourseDatabase() {
        return courseDatabase;
    }
}
