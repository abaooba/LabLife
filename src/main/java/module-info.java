module edu.uchicago.ucls.lablife {
    requires com.google.gson;
    requires javafx.controls;
    requires javafx.fxml;
    requires javafx.graphics;
    requires com.google.gson;

    opens edu.uchicago.ucls.lablife to javafx.fxml;
    opens edu.uchicago.ucls.lablife.controllers to javafx.fxml;
    opens edu.uchicago.ucls.lablife.controllers.planner to javafx.fxml, com.google.gson;

    exports edu.uchicago.ucls.lablife;
}
