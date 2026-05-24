package com.albertroskiapps.troskinet.controller;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.layout.StackPane;

import java.io.IOException;
import java.net.URL;

public class MainController {

    @FXML
    private StackPane contentArea;

    @FXML
    private Button dashboardButton;

    @FXML
    private Button scannerButton;

    @FXML
    private Button devicesButton;

    @FXML
    private Button sshButton;

    @FXML
    private Button historyButton;

    @FXML
    private Button settingsButton;

    @FXML
    public void initialize() {
        showDashboard();
    }

    @FXML
    private void showDashboard() {
        loadView("/view/dashboard-view.fxml");
        setActiveButton(dashboardButton);
    }

    @FXML
    private void showScanner() {
        loadView("/view/scanner-view.fxml");
        setActiveButton(scannerButton);
    }

    @FXML
    private void showDevices() {
        loadView("/view/devices-view.fxml");
        setActiveButton(devicesButton);
    }

    @FXML
    private void showSsh() {
        loadView("/view/ssh-view.fxml");
        setActiveButton(sshButton);
    }

    @FXML
    private void showHistory() {
        loadView("/view/history-view.fxml");
        setActiveButton(historyButton);
    }

    @FXML
    private void showSettings() {
        loadView("/view/settings-view.fxml");
        setActiveButton(settingsButton);
    }

    private void loadView(String fxmlPath) {
        try {
            URL viewUrl = getClass().getResource(fxmlPath);

            if (viewUrl == null) {
                throw new IOException("No se ha encontrado la vista: " + fxmlPath);
            }

            Parent view = FXMLLoader.load(viewUrl);
            contentArea.getChildren().setAll(view);

        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private void setActiveButton(Button activeButton) {
        Button[] buttons = {
                dashboardButton,
                scannerButton,
                devicesButton,
                sshButton,
                historyButton,
                settingsButton
        };

        for (Button button : buttons) {
            button.getStyleClass().remove("nav-button-active");
        }

        if (!activeButton.getStyleClass().contains("nav-button-active")) {
            activeButton.getStyleClass().add("nav-button-active");
        }
    }
}