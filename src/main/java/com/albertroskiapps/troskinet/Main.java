package com.albertroskiapps.troskinet;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;
import java.net.URL;

public class Main extends Application {

    private static final String APP_TITLE = "TroskiNET";

    @Override
    public void start(Stage stage) throws IOException {
        URL fxmlUrl = getClass().getResource("/view/main-view.fxml");

        if (fxmlUrl == null) {
            throw new IOException("No se ha encontrado el archivo FXML: /view/main-view.fxml");
        }

        FXMLLoader fxmlLoader = new FXMLLoader(fxmlUrl);
        Scene scene = new Scene(fxmlLoader.load(), 1100, 700);

        URL cssUrl = getClass().getResource("/styles/main.css");

        if (cssUrl != null) {
            scene.getStylesheets().add(cssUrl.toExternalForm());
        }

        stage.setTitle(APP_TITLE);
        stage.setMinWidth(900);
        stage.setMinHeight(600);
        stage.setScene(scene);
        stage.show();
    }

    public static void main(String[] args) {
        launch();
    }
}