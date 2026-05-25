module com.albertroskiapps.troskinet {
    requires javafx.controls;
    requires javafx.fxml;
    requires java.desktop;
    requires com.google.gson;
    requires com.jcraft.jsch;

    opens com.albertroskiapps.troskinet to javafx.fxml;
    opens com.albertroskiapps.troskinet.controller to javafx.fxml;
    opens com.albertroskiapps.troskinet.model to com.google.gson;

    exports com.albertroskiapps.troskinet;
    exports com.albertroskiapps.troskinet.controller;
    exports com.albertroskiapps.troskinet.model;
    exports com.albertroskiapps.troskinet.service;
}