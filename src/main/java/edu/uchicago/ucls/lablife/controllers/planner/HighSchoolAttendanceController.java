package edu.uchicago.ucls.lablife.controllers.planner;

import javafx.embed.swing.SwingFXUtils;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Alert;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.image.ImageView;
import javafx.scene.layout.VBox;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.rendering.PDFRenderer;

import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.net.URL;
import java.util.ResourceBundle;

public class HighSchoolAttendanceController implements Initializable {

    private static final String PDF_RESOURCE =
            "/edu/uchicago/ucls/lablife/pdfs/high-school-attendance-2025.pdf";

    @FXML private ScrollPane pdfScroll;
    @FXML private VBox pdfPages;
    @FXML private Label lblStatus;

    private Runnable onBack;

    public void setOnBack(Runnable onBack) {
        this.onBack = onBack;
    }

    @Override
    public void initialize(URL url, ResourceBundle resourceBundle) {
        loadPdf();
    }

    private void loadPdf() {
        try (InputStream input = getClass().getResourceAsStream(PDF_RESOURCE)) {
            if (input == null) {
                showUnavailable("Could not find the attendance PDF in app resources.");
                return;
            }

            byte[] pdfBytes = input.readAllBytes();
            try (PDDocument doc = Loader.loadPDF(pdfBytes)) {
                PDFRenderer renderer = new PDFRenderer(doc);
                pdfPages.getChildren().clear();

                for (int i = 0; i < doc.getNumberOfPages(); i++) {
                    BufferedImage buffered = renderer.renderImageWithDPI(i, 150);
                    ImageView pageView = new ImageView(SwingFXUtils.toFXImage(buffered, null));
                    pageView.setPreserveRatio(true);
                    pageView.setFitWidth(940);
                    pageView.setStyle("-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.18), 8, 0, 0, 2);");
                    pdfPages.getChildren().add(pageView);
                }

                lblStatus.setText("Showing: High School Attendance Infographic effective 2025");
            }
        } catch (Exception ex) {
            showUnavailable("Could not render the attendance PDF.");
        }
    }

    private void showUnavailable(String message) {
        lblStatus.setText(message);
        pdfScroll.setVisible(false);
        pdfScroll.setManaged(false);
        Alert alert = new Alert(Alert.AlertType.WARNING, message);
        alert.setHeaderText(null);
        alert.setTitle("LabLife");
        alert.showAndWait();
    }

    @FXML
    private void onBack() {
        if (onBack != null) onBack.run();
    }
}
