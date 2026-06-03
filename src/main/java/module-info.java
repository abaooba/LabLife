module edu.uchicago.ucls.lablife {
    requires com.google.gson;
    requires java.desktop;
    requires java.net.http;
    requires java.sql;
    requires java.prefs;
    requires javafx.controls;
    requires javafx.fxml;
    requires javafx.graphics;
    requires javafx.web;
    requires javafx.swing;
    requires org.apache.pdfbox;

    opens edu.uchicago.ucls.lablife to javafx.fxml;
    opens edu.uchicago.ucls.lablife.controllers to javafx.fxml;
    opens edu.uchicago.ucls.lablife.controllers.planner to javafx.fxml, com.google.gson;
    opens edu.uchicago.ucls.lablife.controllers.map to javafx.fxml;
    opens edu.uchicago.ucls.lablife.schoology.dto to com.google.gson;
    opens edu.uchicago.ucls.lablife.auth to com.google.gson;

    exports edu.uchicago.ucls.lablife;
}
