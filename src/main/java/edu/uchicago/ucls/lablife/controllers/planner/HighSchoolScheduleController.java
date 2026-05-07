package edu.uchicago.ucls.lablife.controllers.planner;

import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Alert;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.image.ImageView;
import javafx.scene.layout.VBox;
import javafx.embed.swing.SwingFXUtils;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.rendering.PDFRenderer;

import java.net.URL;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ResourceBundle;

public class HighSchoolScheduleController implements Initializable {

    private static final Path WEEKLY_PDF = Path.of("/Users/alexanderwoo/Downloads/weekly.pdf");

    @FXML private ScrollPane pdfScroll;
    @FXML private VBox       pdfPages;
    @FXML private Label      lblStatus;

    private Runnable onBack;
    public void setOnBack(Runnable cb) { this.onBack = cb; }

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        loadPdf();
    }

    private void loadPdf() {
        if (!Files.exists(WEEKLY_PDF)) {
            lblStatus.setText("Could not find weekly.pdf at /Users/alexanderwoo/Downloads/weekly.pdf");
            pdfScroll.setVisible(false);
            pdfScroll.setManaged(false);
            return;
        }

        try (PDDocument doc = Loader.loadPDF(WEEKLY_PDF.toFile())) {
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

            lblStatus.setText("Showing: " + WEEKLY_PDF.getFileName() + " (" + doc.getNumberOfPages() + " pages)");
        } catch (Exception ex) {
            lblStatus.setText("Unable to render PDF in-app. File exists at: " + WEEKLY_PDF);
            pdfScroll.setVisible(false);
            pdfScroll.setManaged(false);
            Alert alert = new Alert(Alert.AlertType.WARNING,
                    "Could not render weekly.pdf. Please verify the PDF is not corrupted.");
            alert.setHeaderText(null);
            alert.setTitle("LabLife");
            alert.showAndWait();
        }
    }

    @FXML
    private void onBack() {
        if (onBack != null) onBack.run();
    }
}
