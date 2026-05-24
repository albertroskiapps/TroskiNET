module com.albertroskiapps.troskinet {
    requires javafx.controls;
    requires javafx.fxml;

    opens com.albertroskiapps.troskinet.controller to javafx.fxml;

    exports com.albertroskiapps.troskinet;
}