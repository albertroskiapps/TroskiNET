package com.albertroskiapps.troskinet.controller;

import com.albertroskiapps.troskinet.model.LocalNetworkInfo;
import com.albertroskiapps.troskinet.model.NetworkDevice;
import com.albertroskiapps.troskinet.service.LocalNetworkInfoService;
import com.albertroskiapps.troskinet.service.NetworkScannerService;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.Alert;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.MenuItem;
import javafx.scene.control.SeparatorMenuItem;
import javafx.scene.control.TextInputDialog;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;

import java.awt.Desktop;
import java.net.URI;
import java.util.Optional;

import javafx.scene.control.TableCell;
import javafx.scene.control.TableRow;

import javafx.collections.transformation.SortedList;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

public class ScannerController implements DisposableController {

    @FXML
    private TextField rangeField;

    @FXML
    private Button startScanButton;

    @FXML
    private Button cancelScanButton;

    @FXML
    private Button clearButton;

    @FXML
    private ProgressBar scanProgressBar;

    @FXML
    private Label scanStatusLabel;

    @FXML
    private Label localNetworkInfoLabel;

    @FXML
    private TableView<NetworkDevice> devicesTable;

    @FXML
    private TableColumn<NetworkDevice, String> ipColumn;

    @FXML
    private TableColumn<NetworkDevice, String> hostnameColumn;

    @FXML
    private TableColumn<NetworkDevice, String> macColumn;

    @FXML
    private TableColumn<NetworkDevice, String> vendorColumn;

    @FXML
    private TableColumn<NetworkDevice, String> statusColumn;

    @FXML
    private TableColumn<NetworkDevice, Number> latencyColumn;

    @FXML
    private TableColumn<NetworkDevice, String> portsColumn;

    @FXML
    private TableColumn<NetworkDevice, String> lastSeenColumn;

    private final ObservableList<NetworkDevice> devices = FXCollections.observableArrayList();

    private final NetworkScannerService networkScannerService = new NetworkScannerService();
    private final LocalNetworkInfoService localNetworkInfoService = new LocalNetworkInfoService();

    private Task<Void> currentScanTask;
    private MainController mainController;

    @FXML
    private void initialize() {
        configureTable();
        configureInitialState();
        detectLocalNetworkInfo();
    }

    private void configureTable() {
        ipColumn.setCellValueFactory(cellData -> cellData.getValue().ipAddressProperty());
        hostnameColumn.setCellValueFactory(cellData -> cellData.getValue().hostnameProperty());
        macColumn.setCellValueFactory(cellData -> cellData.getValue().macAddressProperty());
        portsColumn.setCellValueFactory(cellData -> cellData.getValue().openPortsProperty());
        statusColumn.setCellValueFactory(cellData -> cellData.getValue().statusProperty());
        latencyColumn.setCellValueFactory(cellData -> cellData.getValue().latencyMsProperty());
        vendorColumn.setCellValueFactory(cellData -> cellData.getValue().vendorProperty());
        lastSeenColumn.setCellValueFactory(cellData -> cellData.getValue().lastSeenProperty());

        devicesTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);

        configureColumnComparators();

        SortedList<NetworkDevice> sortedDevices = new SortedList<>(devices);
        sortedDevices.comparatorProperty().bind(devicesTable.comparatorProperty());

        devicesTable.setItems(sortedDevices);

        ipColumn.setSortType(TableColumn.SortType.ASCENDING);
        devicesTable.getSortOrder().setAll(ipColumn);

        configureStatusColumnStyle();
        configureRowStyle();
    }

    private void configureColumnComparators() {
        ipColumn.setComparator(this::compareIpAddresses);

        hostnameColumn.setComparator(String::compareToIgnoreCase);
        macColumn.setComparator(String::compareToIgnoreCase);
        portsColumn.setComparator(this::comparePorts);
        statusColumn.setComparator(this::compareStatus);
        latencyColumn.setComparator((latency1, latency2) ->
                Integer.compare(latency1.intValue(), latency2.intValue())
        );
        vendorColumn.setComparator(String::compareToIgnoreCase);
        lastSeenColumn.setComparator(this::compareDates);
    }

    private int compareIpAddresses(String ip1, String ip2) {
        int[] firstIpParts = parseIpAddress(ip1);
        int[] secondIpParts = parseIpAddress(ip2);

        for (int i = 0; i < 4; i++) {
            int comparison = Integer.compare(firstIpParts[i], secondIpParts[i]);

            if (comparison != 0) {
                return comparison;
            }
        }

        return 0;
    }

    private int[] parseIpAddress(String ipAddress) {
        int[] result = new int[]{0, 0, 0, 0};

        if (ipAddress == null || ipAddress.isBlank()) {
            return result;
        }

        String[] parts = ipAddress.split("\\.");

        if (parts.length != 4) {
            return result;
        }

        for (int i = 0; i < 4; i++) {
            try {
                result[i] = Integer.parseInt(parts[i]);
            } catch (NumberFormatException e) {
                result[i] = 0;
            }
        }

        return result;
    }

    private int comparePorts(String ports1, String ports2) {
        int firstPort = extractFirstPort(ports1);
        int secondPort = extractFirstPort(ports2);

        return Integer.compare(firstPort, secondPort);
    }

    private int extractFirstPort(String portsText) {
        if (portsText == null || portsText.isBlank() || "-".equals(portsText)) {
            return Integer.MAX_VALUE;
        }

        String firstPortText = portsText.split(",")[0].trim().split(" ")[0];

        try {
            return Integer.parseInt(firstPortText);
        } catch (NumberFormatException e) {
            return Integer.MAX_VALUE;
        }
    }

    private int compareStatus(String status1, String status2) {
        return Integer.compare(getStatusPriority(status1), getStatusPriority(status2));
    }

    private int getStatusPriority(String status) {
        if (status == null) {
            return 99;
        }

        return switch (status) {
            case "Equipo local" -> 1;
            case "Online" -> 2;
            case "Online por puerto" -> 3;
            case "Detectado por ARP" -> 4;
            default -> 99;
        };
    }

    private int compareDates(String date1, String date2) {
        LocalDateTime firstDate = parseDate(date1);
        LocalDateTime secondDate = parseDate(date2);

        return firstDate.compareTo(secondDate);
    }

    private LocalDateTime parseDate(String dateText) {
        if (dateText == null || dateText.isBlank()) {
            return LocalDateTime.MIN;
        }

        try {
            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");
            return LocalDateTime.parse(dateText, formatter);
        } catch (DateTimeParseException e) {
            return LocalDateTime.MIN;
        }
    }

    private void configureStatusColumnStyle() {
        statusColumn.setCellFactory(column -> new TableCell<>() {
            @Override
            protected void updateItem(String status, boolean empty) {
                super.updateItem(status, empty);

                getStyleClass().removeAll(
                        "status-online",
                        "status-local",
                        "status-arp",
                        "status-port",
                        "status-unknown"
                );

                if (empty || status == null) {
                    setText(null);
                    return;
                }

                setText(status);

                switch (status) {
                    case "Online" -> getStyleClass().add("status-online");
                    case "Equipo local" -> getStyleClass().add("status-local");
                    case "Detectado por ARP" -> getStyleClass().add("status-arp");
                    case "Online por puerto" -> getStyleClass().add("status-port");
                    default -> getStyleClass().add("status-unknown");
                }
            }
        });
    }

    private void configureRowStyle() {
        devicesTable.setRowFactory(tableView -> new TableRow<>() {
            @Override
            protected void updateItem(NetworkDevice device, boolean empty) {
                super.updateItem(device, empty);

                getStyleClass().removeAll(
                        "row-online",
                        "row-local",
                        "row-arp",
                        "row-port",
                        "row-unknown"
                );

                if (empty || device == null) {
                    setContextMenu(null);
                    return;
                }

                String status = device.getStatus();

                switch (status) {
                    case "Online" -> getStyleClass().add("row-online");
                    case "Equipo local" -> getStyleClass().add("row-local");
                    case "Detectado por ARP" -> getStyleClass().add("row-arp");
                    case "Online por puerto" -> getStyleClass().add("row-port");
                    default -> getStyleClass().add("row-unknown");
                }

                setContextMenu(createDeviceContextMenu(device));
            }
        });
    }

    private ContextMenu createDeviceContextMenu(NetworkDevice device) {
        ContextMenu contextMenu = new ContextMenu();

        MenuItem copyIpItem = new MenuItem("Copiar IP");
        copyIpItem.setOnAction(event -> copyToClipboard(device.getIpAddress(), "IP copiada al portapapeles."));

        MenuItem copyMacItem = new MenuItem("Copiar MAC");
        copyMacItem.setDisable(device.getMacAddress() == null || "No disponible".equals(device.getMacAddress()));
        copyMacItem.setOnAction(event -> copyToClipboard(device.getMacAddress(), "MAC copiada al portapapeles."));

        MenuItem copySummaryItem = new MenuItem("Copiar resumen del dispositivo");
        copySummaryItem.setOnAction(event -> copyDeviceSummary(device));

        MenuItem openHttpItem = new MenuItem("Abrir HTTP");
        openHttpItem.setOnAction(event -> openUrl("http://" + device.getIpAddress()));

        MenuItem openHttpsItem = new MenuItem("Abrir HTTPS");
        openHttpsItem.setOnAction(event -> openUrl("https://" + device.getIpAddress()));

        MenuItem openDetectedWebPortItem = new MenuItem("Abrir puerto web detectado");
        openDetectedWebPortItem.setDisable(!hasAnyPort(device, 80, 443, 8080));
        openDetectedWebPortItem.setOnAction(event -> openDetectedWebPort(device));

        MenuItem copySshCommandItem = new MenuItem("Copiar comando SSH");
        copySshCommandItem.setDisable(!hasPort(device, 22));
        copySshCommandItem.setOnAction(event -> copySshCommand(device));

        MenuItem openSshItem = new MenuItem("Enviar a SSH");
        openSshItem.setDisable(!hasPort(device, 22));
        openSshItem.setOnAction(event -> sendSelectedDeviceToSsh());

        MenuItem openNetworkFolderItem = new MenuItem("Abrir carpeta de red SMB");
        openNetworkFolderItem.setDisable(!hasPort(device, 445));
        openNetworkFolderItem.setOnAction(event -> openWindowsNetworkFolder(device));

        MenuItem openRdpItem = new MenuItem("Abrir RDP");
        openRdpItem.setDisable(!hasPort(device, 3389));
        openRdpItem.setOnAction(event -> openRdp(device));

        MenuItem showDetailsItem = new MenuItem("Ver detalles rápidos");
        showDetailsItem.setOnAction(event -> showDeviceDetails(device));

        contextMenu.getItems().addAll(
                copyIpItem,
                copyMacItem,
                copySummaryItem,
                new SeparatorMenuItem(),
                openHttpItem,
                openHttpsItem,
                openDetectedWebPortItem,
                new SeparatorMenuItem(),
                copySshCommandItem,
                openSshItem,
                openNetworkFolderItem,
                openRdpItem,
                new SeparatorMenuItem(),
                showDetailsItem

        );

        return contextMenu;
    }

    private void copyToClipboard(String text, String successMessage) {
        ClipboardContent content = new ClipboardContent();
        content.putString(text);

        Clipboard.getSystemClipboard().setContent(content);

        scanStatusLabel.setText(successMessage);
    }

    private void copyDeviceSummary(NetworkDevice device) {
        String summary = """
            IP: %s
            Hostname: %s
            MAC: %s
            Fabricante: %s
            Estado: %s
            Latencia: %d ms
            Puertos: %s
            Última detección: %s
            """.formatted(
                device.getIpAddress(),
                device.getHostname(),
                device.getMacAddress(),
                device.getVendor(),
                device.getStatus(),
                device.getLatencyMs(),
                device.getOpenPorts(),
                device.getLastSeen()
        );

        copyToClipboard(summary, "Resumen del dispositivo copiado al portapapeles.");
    }

    private void openUrl(String url) {
        try {
            if (!Desktop.isDesktopSupported()) {
                showWarning("Acción no disponible", "Desktop no está soportado en este sistema.");
                return;
            }

            Desktop.getDesktop().browse(new URI(url));
            scanStatusLabel.setText("Abriendo: " + url);

        } catch (Exception e) {
            showWarning("No se ha podido abrir la URL", e.getMessage());
        }
    }

    private void openDetectedWebPort(NetworkDevice device) {
        String ipAddress = device.getIpAddress();

        if (hasPort(device, 443)) {
            openUrl("https://" + ipAddress);
            return;
        }

        if (hasPort(device, 80)) {
            openUrl("http://" + ipAddress);
            return;
        }

        if (hasPort(device, 8080)) {
            openUrl("http://" + ipAddress + ":8080");
            return;
        }

        showWarning("Sin puerto web", "No se ha detectado ningún puerto web conocido en este dispositivo.");
    }

    private void copySshCommand(NetworkDevice device) {
        TextInputDialog dialog = new TextInputDialog("usuario");
        dialog.setTitle("Comando SSH");
        dialog.setHeaderText("Generar comando SSH");
        dialog.setContentText("Usuario SSH:");

        Optional<String> result = dialog.showAndWait();

        if (result.isEmpty()) {
            return;
        }

        String username = result.get().trim();

        if (username.isBlank()) {
            showWarning("Usuario no válido", "El usuario SSH no puede estar vacío.");
            return;
        }

        String command = "ssh " + username + "@" + device.getIpAddress() + " -p 22";

        copyToClipboard(command, "Comando SSH copiado al portapapeles.");
    }

    private void openWindowsNetworkFolder(NetworkDevice device) {
        if (!isWindows()) {
            showWarning(
                    "Acción solo disponible en Windows",
                    "La apertura directa de \\\\IP está pensada para sistemas Windows."
            );
            return;
        }

        try {
            String path = "\\\\" + device.getIpAddress();
            new ProcessBuilder("explorer.exe", path).start();

            scanStatusLabel.setText("Abriendo carpeta de red: " + path);

        } catch (Exception e) {
            showWarning("No se ha podido abrir la carpeta de red", e.getMessage());
        }
    }

    private void openRdp(NetworkDevice device) {
        if (!isWindows()) {
            showWarning(
                    "Acción solo disponible en Windows",
                    "La apertura directa de RDP con mstsc está pensada para sistemas Windows."
            );
            return;
        }

        try {
            new ProcessBuilder("mstsc", "/v:" + device.getIpAddress()).start();

            scanStatusLabel.setText("Abriendo RDP hacia: " + device.getIpAddress());

        } catch (Exception e) {
            showWarning("No se ha podido abrir RDP", e.getMessage());
        }
    }

    private void showDeviceDetails(NetworkDevice device) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Detalles del dispositivo");
        alert.setHeaderText(device.getIpAddress());

        alert.setContentText("""
            Hostname: %s
            MAC: %s
            Fabricante: %s
            Estado: %s
            Latencia: %d ms
            Puertos: %s
            Última detección: %s
            """.formatted(
                device.getHostname(),
                device.getMacAddress(),
                device.getVendor(),
                device.getStatus(),
                device.getLatencyMs(),
                device.getOpenPorts(),
                device.getLastSeen()
        ));

        alert.showAndWait();
    }

    private void sendSelectedDeviceToSsh() {
        NetworkDevice selectedDevice = devicesTable.getSelectionModel().getSelectedItem();

        if (selectedDevice == null) {
            return;
        }

        if (mainController == null) {
            return;
        }

        String ipAddress = selectedDevice.getIpAddress();

        if (ipAddress == null || ipAddress.isBlank()) {
            return;
        }

        mainController.openSshWithHost(ipAddress);
    }

    private boolean hasAnyPort(NetworkDevice device, int... ports) {
        for (int port : ports) {
            if (hasPort(device, port)) {
                return true;
            }
        }

        return false;
    }

    private boolean hasPort(NetworkDevice device, int port) {
        if (device == null || device.getOpenPorts() == null) {
            return false;
        }

        String openPorts = device.getOpenPorts();

        if (openPorts.isBlank() || "-".equals(openPorts)) {
            return false;
        }

        String[] portParts = openPorts.split(",");

        for (String portPart : portParts) {
            String cleanPortPart = portPart.trim();

            if (cleanPortPart.equals(String.valueOf(port))
                    || cleanPortPart.startsWith(port + " ")) {
                return true;
            }
        }

        return false;
    }

    private boolean isWindows() {
        return System.getProperty("os.name").toLowerCase().contains("win");
    }

    private void showWarning(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.WARNING);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    private void configureInitialState() {
        rangeField.setText("192.168.1.0/24");
        scanProgressBar.setProgress(0);
        scanStatusLabel.setText("Preparado para iniciar un escaneo LAN.");
        cancelScanButton.setDisable(true);
    }

    private void detectLocalNetworkInfo() {
        LocalNetworkInfo localNetworkInfo = localNetworkInfoService.detectLocalNetworkInfo();

        rangeField.setText(localNetworkInfo.getSuggestedCidrRange());

        if (localNetworkInfo.isDetected()) {
            localNetworkInfoLabel.setText(
                    "Equipo local: " +
                            localNetworkInfo.getHostname() +
                            " | IP: " +
                            localNetworkInfo.getIpAddress() +
                            " | MAC: " +
                            localNetworkInfo.getMacAddress() +
                            " | Interfaz: " +
                            localNetworkInfo.getInterfaceDisplayName() +
                            " | Gateway sugerido: " +
                            localNetworkInfo.getSuggestedGateway()
            );
        } else {
            localNetworkInfoLabel.setText(
                    "No se ha podido detectar la red local automáticamente. Usando rango por defecto: "
                            + localNetworkInfo.getSuggestedCidrRange()
            );
        }
    }

    @FXML
    private void onStartScan() {
        if (currentScanTask != null && currentScanTask.isRunning()) {
            scanStatusLabel.setText("Ya hay un escaneo en ejecución.");
            return;
        }

        devices.clear();

        String cidrRange = rangeField.getText();

        currentScanTask = networkScannerService.createScanTask(cidrRange, devices::add);

        bindScanTask(currentScanTask);
        setScanningState(true);

        currentScanTask.setOnSucceeded(event -> {
            unbindScanTask();
            setScanningState(false);

            scanProgressBar.setProgress(1);
            scanStatusLabel.setText("Escaneo finalizado. Dispositivos encontrados: " + devices.size());
        });

        currentScanTask.setOnFailed(event -> {
            unbindScanTask();
            setScanningState(false);

            scanProgressBar.setProgress(0);

            Throwable exception = currentScanTask.getException();

            if (exception != null) {
                scanStatusLabel.setText("Error: " + exception.getMessage());
            } else {
                scanStatusLabel.setText("Error desconocido durante el escaneo.");
            }
        });

        currentScanTask.setOnCancelled(event -> {
            unbindScanTask();
            setScanningState(false);

            scanStatusLabel.setText("Escaneo cancelado. Resultados parciales encontrados: " + devices.size());
        });

        Thread scanThread = new Thread(currentScanTask);
        scanThread.setDaemon(true);
        scanThread.start();
    }

    @FXML
    private void onCancelScan() {
        if (currentScanTask == null || !currentScanTask.isRunning()) {
            scanStatusLabel.setText("No hay ningún escaneo en ejecución.");
            return;
        }

        scanStatusLabel.textProperty().unbind();
        scanStatusLabel.setText("Cancelando escaneo...");

        currentScanTask.cancel();
        cancelScanButton.setDisable(true);
    }

    @FXML
    private void onClearResults() {
        if (currentScanTask != null && currentScanTask.isRunning()) {
            currentScanTask.cancel();
        }

        devices.clear();

        scanProgressBar.progressProperty().unbind();
        scanStatusLabel.textProperty().unbind();

        scanProgressBar.setProgress(0);
        scanStatusLabel.setText("Resultados limpiados.");
    }

    private void bindScanTask(Task<Void> scanTask) {
        scanProgressBar.progressProperty().bind(scanTask.progressProperty());
        scanStatusLabel.textProperty().bind(scanTask.messageProperty());
    }

    private void unbindScanTask() {
        scanProgressBar.progressProperty().unbind();
        scanStatusLabel.textProperty().unbind();
    }

    private void setScanningState(boolean scanning) {
        startScanButton.setDisable(scanning);
        clearButton.setDisable(scanning);
        cancelScanButton.setDisable(!scanning);
        rangeField.setDisable(scanning);
    }

    public void setMainController(MainController mainController) {
        this.mainController = mainController;
    }

    @Override
    public void dispose() {
        if (currentScanTask != null && currentScanTask.isRunning()) {
            currentScanTask.cancel();
        }

        scanProgressBar.progressProperty().unbind();
        scanStatusLabel.textProperty().unbind();
    }
}