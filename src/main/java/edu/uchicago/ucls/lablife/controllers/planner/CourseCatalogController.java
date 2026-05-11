package edu.uchicago.ucls.lablife.controllers.planner;

import javafx.fxml.FXML;

public class CourseCatalogController {

    private Runnable onBack;

    public void setOnBack(Runnable onBack) {
        this.onBack = onBack;
    }

    @FXML
    private void onBack() {
        if (onBack != null) onBack.run();
    }
}
