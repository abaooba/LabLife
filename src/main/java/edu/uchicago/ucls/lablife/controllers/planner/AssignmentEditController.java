package edu.uchicago.ucls.lablife.controllers.planner;

import edu.uchicago.ucls.lablife.model.Assignment;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.stage.Stage;

import java.net.URL;
import java.util.ResourceBundle;
import java.util.function.Consumer;

public class AssignmentEditController implements Initializable {

    @FXML private TextField        txtTitle;
    @FXML private ComboBox<String> cmbType;
    @FXML private TextField        txtSubject;
    @FXML private DatePicker       dpDue;
    @FXML private TextArea         txtDescription;
    @FXML private HBox             colorButtonBox;
    @FXML private HBox             headerBar;
    @FXML private Button           btnSave;

    private Consumer<Assignment> onSaveCallback;
    private String editingId;
    private String selectedColor = "#800000";
    private Button selectedColorBtn;

    private static final String[] PRESET_COLORS = {
        "#800000", "#1565C0", "#2E7D32", "#BF360C",
        "#6A1B9A", "#00695C", "#AD1457", "#37474F"
    };

    public void setOnSaveCallback(Consumer<Assignment> callback) {
        this.onSaveCallback = callback;
    }

    public void loadAssignment(Assignment a) {
        if (a == null) return;
        editingId = a.id;
        txtTitle.setText(a.title != null ? a.title : "");
        cmbType.setValue(a.type != null ? a.type : "Homework");
        txtSubject.setText(a.subject != null ? a.subject : "");
        dpDue.setValue(a.dueDate);
        txtDescription.setText(a.description != null ? a.description : "");

        String color = (a.color != null && !a.color.isBlank()) ? a.color : "#800000";
        selectColor(color);

        String headerStyle = "-fx-background-color: " + color + "; -fx-padding: 14 20;";
        headerBar.setStyle(headerStyle);

        String saveStyle = "-fx-background-color: " + color + "; -fx-text-fill: white;"
                + "-fx-padding: 8 22; -fx-background-radius: 4;"
                + "-fx-cursor: hand; -fx-font-size: 13; -fx-font-weight: bold;";
        btnSave.setStyle(saveStyle);
    }

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        cmbType.getItems().addAll("Homework", "Test", "Quiz", "Project", "Other");
        cmbType.setValue("Homework");
        buildColorButtons();
    }

    private void buildColorButtons() {
        for (String hex : PRESET_COLORS) {
            Button btn = new Button();
            btn.setStyle(colorBtnStyle(hex, hex.equals(selectedColor)));
            btn.setUserData(hex);
            btn.setOnAction(e -> selectColor(hex));
            colorButtonBox.getChildren().add(btn);
            if (hex.equals(selectedColor)) selectedColorBtn = btn;
        }
    }

    private void selectColor(String hex) {
        for (javafx.scene.Node node : colorButtonBox.getChildren()) {
            if (node instanceof Button btn && hex.equals(btn.getUserData())) {
                if (selectedColorBtn != null)
                    selectedColorBtn.setStyle(colorBtnStyle((String) selectedColorBtn.getUserData(), false));
                selectedColor = hex;
                selectedColorBtn = btn;
                btn.setStyle(colorBtnStyle(hex, true));
                return;
            }
        }
    }

    private static String colorBtnStyle(String hex, boolean selected) {
        return "-fx-background-color: " + hex + ";"
             + "-fx-background-radius: 50%;"
             + "-fx-min-width: 28; -fx-min-height: 28;"
             + "-fx-max-width: 28; -fx-max-height: 28;"
             + "-fx-border-radius: 50%;"
             + "-fx-border-width: 3;"
             + (selected ? "-fx-border-color: #333333;" : "-fx-border-color: transparent;")
             + "-fx-cursor: hand;";
    }

    @FXML
    private void onSave() {
        String title = txtTitle.getText().trim();
        if (title.isEmpty()) {
            showWarning("Please enter an assignment title.");
            return;
        }
        if (dpDue.getValue() == null) {
            showWarning("Please select a due date.");
            return;
        }
        Assignment a = new Assignment(
            editingId,
            title,
            cmbType.getValue(),
            txtSubject.getText().trim(),
            null,
            dpDue.getValue(),
            txtDescription.getText().trim(),
            selectedColor
        );
        if (onSaveCallback != null) onSaveCallback.accept(a);
        close();
    }

    @FXML
    private void onCancel() {
        close();
    }

    private void close() {
        ((Stage) txtTitle.getScene().getWindow()).close();
    }

    private void showWarning(String message) {
        Alert alert = new Alert(Alert.AlertType.WARNING, message, ButtonType.OK);
        alert.setHeaderText(null);
        alert.setTitle("LabLife");
        alert.showAndWait();
    }

}