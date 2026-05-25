package com.albertroskiapps.troskinet;

import com.albertroskiapps.troskinet.controller.MainController;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;
import java.net.URL;
import javafx.scene.image.Image;

public class Main extends Application {

    private static final String APP_TITLE = "TroskiNET";

    @Override
    public void start(Stage stage) throws IOException {
        URL fxmlUrl = getClass().getResource("/view/main-view.fxml");

        if (fxmlUrl == null) {
            throw new IOException("No se ha encontrado el archivo FXML: /view/main-view.fxml");
        }

        FXMLLoader fxmlLoader = new FXMLLoader(fxmlUrl);
        Scene scene = new Scene(fxmlLoader.load(), 1280, 720);

        MainController mainController = fxmlLoader.getController();

        URL cssUrl = getClass().getResource("/styles/main.css");

        if (cssUrl != null) {
            scene.getStylesheets().add(cssUrl.toExternalForm());
        }

        stage.setTitle(APP_TITLE);
        URL iconUrl = getClass().getResource("/icons/troskinet.png");

        if (iconUrl != null) {
            stage.getIcons().add(new Image(iconUrl.toExternalForm()));
        }
        stage.setMinWidth(900);
        stage.setMinHeight(600);
        stage.setScene(scene);

        stage.setOnCloseRequest(event -> {
            if (mainController != null) {
                mainController.shutdown();
            }
        });

        stage.show();
    }

    public static void main(String[] args) {
        launch();
    }
}