package com.albertroskiapps.troskinet.controller;

import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.layout.Pane;

import java.io.IOException;
import java.net.URL;

public class MainController {

    @FXML
    private Pane contentArea;

    private Object currentController;

    @FXML
    public void initialize() {
        showScanner();
    }

    @FXML
    private void showScanner() {
        loadScannerView();
    }

    @FXML
    private void showSsh() {
        loadSshView(null);
    }

    public void openSshWithHost(String host) {
        loadSshView(host);
    }

    public void shutdown() {
        disposeCurrentController();
    }

    private void loadScannerView() {
        try {
            disposeCurrentController();

            FXMLLoader loader = createLoader("/view/scanner-view.fxml");
            Parent view = loader.load();

            ScannerController scannerController = loader.getController();

            if (scannerController != null) {
                scannerController.setMainController(this);
            }

            currentController = scannerController;
            contentArea.getChildren().setAll(view);

        } catch (IOException e) {
            throw new RuntimeException("Error cargando la vista Escáner LAN.", e);
        }
    }

    private void loadSshView(String hostToPreload) {
        try {
            disposeCurrentController();

            FXMLLoader loader = createLoader("/view/ssh-view.fxml");
            Parent view = loader.load();

            SshController sshController = loader.getController();

            currentController = sshController;
            contentArea.getChildren().setAll(view);

            if (hostToPreload != null && !hostToPreload.isBlank() && sshController != null) {
                Platform.runLater(() -> sshController.setHostFromScanner(hostToPreload));
            }

        } catch (IOException e) {
            throw new RuntimeException("Error cargando la vista SSH.", e);
        }
    }

    private void disposeCurrentController() {
        if (currentController instanceof DisposableController disposableController) {
            disposableController.dispose();
        }

        currentController = null;
    }

    private FXMLLoader createLoader(String fxmlPath) {
        URL resource = getClass().getResource(fxmlPath);

        if (resource == null) {
            throw new IllegalStateException("No se ha encontrado el FXML: " + fxmlPath);
        }

        return new FXMLLoader(resource);
    }
}