package edu.uchicago.ucls.lablife.controllers.planner;

import edu.uchicago.ucls.lablife.model.Assignment;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;
import javafx.stage.Stage;

import java.net.URL;
import java.time.LocalDate;
import java.util.ResourceBundle;
import java.util.function.Consumer;

public class HomeworkEntryController implements Initializable {

    @FXML private TextField        txtTitle;
    @FXML private ComboBox<String> cmbType;
    @FXML private TextField        txtSubject;
    @FXML private DatePicker       dpStart;
    @FXML private DatePicker       dpDue;
    @FXML private TextArea         txtDescription;

    private Consumer<Assignment> onSaveCallback;

    public void setOnSaveCallback(Consumer<Assignment> callback) {
        this.onSaveCallback = callback;
    }

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        cmbType.getItems().addAll("Homework", "Test", "Quiz", "Project", "Other");
        cmbType.setValue("Homework");
        dpStart.setValue(LocalDate.now());
        dpDue.setValue(LocalDate.now());
    }

    @FXML
    private void onSave() {
        String title = txtTitle.getText().trim();
        if (title.isEmpty()) {
            showWarning("Please enter an assignment title.");
            return;
        }
        LocalDate dueDate = dpDue.getValue();
        if (dueDate == null) {
            showWarning("Please select a due date.");
            return;
        }
        Assignment a = new Assignment(
            title,
            cmbType.getValue(),
            txtSubject.getText().trim(),
            dpStart.getValue(),
            dueDate,
            txtDescription.getText().trim()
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
