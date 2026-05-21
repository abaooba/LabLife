package edu.uchicago.ucls.lablife.controllers.planner;

import javafx.fxml.FXML;
import javafx.scene.control.Alert;

import java.awt.Desktop;
import java.net.URI;

public class LaptopRequestController {

    private static final String REQUEST_URL =
            "https://docs.google.com/forms/d/e/1FAIpQLSchk-6VRULZz4tIjHdGb-nLWEa2T6ZmLBv3MbOLUKLK5uujAg/viewform";

    private Runnable onBack;

    public void setOnBack(Runnable onBack) {
        this.onBack = onBack;
    }

    @FXML
    private void onRequestLaptop() {
        try {
            URI uri = new URI(REQUEST_URL);
            if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
                Desktop.getDesktop().browse(uri);
            }
        } catch (Exception ex) {
            Alert alert = new Alert(Alert.AlertType.ERROR, "Unable to open the laptop request form.");
            alert.setHeaderText("Laptop Request");
            alert.showAndWait();
        }
    }

    @FXML
    private void onBack() {
        if (onBack != null) onBack.run();
    }
}
