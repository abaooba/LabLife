package edu.uchicago.ucls.lablife.controllers.planner;

import javafx.fxml.FXML;

public class AssessmentCalendarController {

    private Runnable onBack;

    public void setOnBack(Runnable callback) {
        this.onBack = callback;
    }

    @FXML
    private void onBack() {
        if (onBack != null) onBack.run();
    }
}
