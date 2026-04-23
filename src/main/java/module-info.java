module edu.uchicago.ucls.lablife {
    requires javafx.controls;
    requires javafx.fxml;
    requires javafx.graphics;

    opens edu.uchicago.ucls.lablife to javafx.fxml;
    opens edu.uchicago.ucls.lablife.controllers to javafx.fxml;
    opens edu.uchicago.ucls.lablife.controllers.planner to javafx.fxml;

    exports edu.uchicago.ucls.lablife;
}
