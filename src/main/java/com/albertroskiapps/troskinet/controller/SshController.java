package com.albertroskiapps.troskinet.controller;

import com.albertroskiapps.troskinet.model.SshCommandResult;
import com.albertroskiapps.troskinet.model.SshConnectionConfig;
import com.albertroskiapps.troskinet.service.SshService;
import javafx.application.Platform;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class SshController implements DisposableController {

    @FXML
    private TextField hostField;

    @FXML
    private TextField portField;

    @FXML
    private TextField usernameField;

    @FXML
    private PasswordField passwordField;

    @FXML
    private TextField commandField;

    @FXML
    private Button connectButton;

    @FXML
    private Button executeCommandButton;

    @FXML
    private Button disconnectButton;

    @FXML
    private Button clearOutputButton;

    @FXML
    private TextArea outputArea;

    @FXML
    private Label connectionStatusLabel;

    private final SshService sshService = new SshService();

    private static final DateTimeFormatter TIME_FORMATTER =
            DateTimeFormatter.ofPattern("HH:mm:ss");

    @FXML
    public void initialize() {
        configureInitialState();
        configureButtonActions();

        appendInfo("Módulo SSH preparado.");
        appendInfo("Introduce los datos de conexión para continuar.");
        appendInfo("Uso previsto: servidores propios o autorizados.");
        appendInfo("La contraseña solo se usa durante la sesión y no se guarda.");
    }

    private void configureInitialState() {
        portField.setText(String.valueOf(SshConnectionConfig.DEFAULT_PORT));

        commandField.setDisable(true);
        executeCommandButton.setDisable(true);
        disconnectButton.setDisable(true);

        setDisconnectedState();

        Platform.runLater(() -> hostField.requestFocus());
    }

    private void configureButtonActions() {
        connectButton.setOnAction(event -> connect());
        executeCommandButton.setOnAction(event -> executeCommand());
        disconnectButton.setOnAction(event -> disconnect());
        clearOutputButton.setOnAction(event -> clearOutput());

        commandField.setOnAction(event -> {
            if (!executeCommandButton.isDisabled()) {
                executeCommand();
            }
        });

        passwordField.setOnAction(event -> {
            if (!connectButton.isDisabled()) {
                connect();
            }
        });
    }

    private void connect() {
        try {
            SshConnectionConfig config = buildConnectionConfigFromFields();
            String password = passwordField.getText();

            if (password == null || password.isBlank()) {
                appendError("La contraseña no puede estar vacía.");
                passwordField.requestFocus();
                return;
            }

            setWorkingState("Conectando...");
            appendInfo("Intentando conectar con " + config.getConnectionLabel() + "...");

            Task<Void> task = new Task<>() {
                @Override
                protected Void call() throws Exception {
                    sshService.connect(config, password);
                    return null;
                }
            };

            task.setOnSucceeded(event -> {
                clearSensitiveFields();
                setConnectedState();

                appendSuccess("Conexión SSH establecida con " + config.getConnectionLabel() + ".");
                appendInfo("Ya puedes ejecutar comandos simples.");

                Platform.runLater(() -> commandField.requestFocus());
            });

            task.setOnFailed(event -> {
                clearSensitiveFields();
                sshService.disconnect();
                setDisconnectedState();

                appendError("No se pudo establecer la conexión SSH.");
                appendError(getReadableError(task.getException()));

                Platform.runLater(() -> passwordField.requestFocus());
            });

            startBackgroundTask(task, "troskinet-ssh-connect");

        } catch (IllegalArgumentException e) {
            appendError(e.getMessage());
            setDisconnectedState();
        }
    }

    private void executeCommand() {
        if (!sshService.isConnected()) {
            appendError("No hay ninguna sesión SSH activa.");
            setDisconnectedState();
            return;
        }

        String command = commandField.getText();

        if (command == null || command.isBlank()) {
            appendError("El comando no puede estar vacío.");
            commandField.requestFocus();
            return;
        }

        String normalizedCommand = command.trim();

        setWorkingState("Ejecutando...");
        appendCommand(normalizedCommand);

        Task<SshCommandResult> task = new Task<>() {
            @Override
            protected SshCommandResult call() throws Exception {
                return sshService.executeCommand(normalizedCommand);
            }
        };

        task.setOnSucceeded(event -> {
            SshCommandResult result = task.getValue();

            setConnectedState();
            printCommandResult(result);
            commandField.clear();

            Platform.runLater(() -> commandField.requestFocus());
        });

        task.setOnFailed(event -> {
            if (sshService.isConnected()) {
                setConnectedState();
            } else {
                setDisconnectedState();
            }

            appendError("Error ejecutando comando SSH.");
            appendError(getReadableError(task.getException()));

            Platform.runLater(() -> commandField.requestFocus());
        });

        startBackgroundTask(task, "troskinet-ssh-command");
    }

    private void disconnect() {
        if (!sshService.isConnected()) {
            appendInfo("No hay ninguna sesión SSH activa.");
            clearSensitiveFields();
            setDisconnectedState();
            Platform.runLater(() -> hostField.requestFocus());
            return;
        }

        setWorkingState("Desconectando...");
        appendInfo("Cerrando sesión SSH...");

        Task<Void> task = new Task<>() {
            @Override
            protected Void call() {
                sshService.disconnect();
                return null;
            }
        };

        task.setOnSucceeded(event -> {
            clearSensitiveFields();
            setDisconnectedState();
            appendSuccess("Sesión SSH cerrada correctamente.");

            Platform.runLater(() -> hostField.requestFocus());
        });

        task.setOnFailed(event -> {
            clearSensitiveFields();
            setDisconnectedState();

            appendError("Error durante la desconexión SSH.");
            appendError(getReadableError(task.getException()));

            Platform.runLater(() -> hostField.requestFocus());
        });

        startBackgroundTask(task, "troskinet-ssh-disconnect");
    }

    private void clearOutput() {
        outputArea.clear();
        appendInfo("Consola SSH limpiada.");
    }

    private SshConnectionConfig buildConnectionConfigFromFields() {
        String host = hostField.getText();
        String username = usernameField.getText();
        int port = parsePort(portField.getText());

        return new SshConnectionConfig(host, port, username);
    }

    private int parsePort(String rawPort) {
        if (rawPort == null || rawPort.isBlank()) {
            throw new IllegalArgumentException("El puerto no puede estar vacío.");
        }

        try {
            return Integer.parseInt(rawPort.trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("El puerto debe ser un número válido.");
        }
    }

    private void printCommandResult(SshCommandResult result) {
        if (result == null) {
            appendError("No se recibió resultado del comando.");
            return;
        }

        if (result.hasStdout()) {
            appendRawBlock("STDOUT", result.getStdout());
        } else {
            appendInfo("STDOUT vacío.");
        }

        if (result.hasStderr()) {
            appendRawBlock("STDERR", result.getStderr());
        }

        if (result.isSuccessful()) {
            appendSuccess("Comando finalizado correctamente. Código de salida: " + result.getExitStatus());
        } else {
            appendError("Comando finalizado con código de salida: " + result.getExitStatus());
        }
    }

    private void setConnectedState() {
        connectButton.setDisable(true);
        disconnectButton.setDisable(false);

        hostField.setDisable(true);
        portField.setDisable(true);
        usernameField.setDisable(true);
        passwordField.setDisable(true);

        commandField.setDisable(false);
        executeCommandButton.setDisable(false);

        connectionStatusLabel.setText("Conectado");
        connectionStatusLabel.setStyle(
                "-fx-font-size: 12px;" +
                        "-fx-text-fill: #bbf7d0;" +
                        "-fx-background-color: #14532d;" +
                        "-fx-background-radius: 999;" +
                        "-fx-padding: 4 10 4 10;"
        );
    }

    private void setDisconnectedState() {
        connectButton.setDisable(false);
        disconnectButton.setDisable(true);

        hostField.setDisable(false);
        portField.setDisable(false);
        usernameField.setDisable(false);
        passwordField.setDisable(false);

        commandField.setDisable(true);
        executeCommandButton.setDisable(true);

        connectionStatusLabel.setText("Desconectado");
        connectionStatusLabel.setStyle(
                "-fx-font-size: 12px;" +
                        "-fx-text-fill: #fecaca;" +
                        "-fx-background-color: #7f1d1d;" +
                        "-fx-background-radius: 999;" +
                        "-fx-padding: 4 10 4 10;"
        );
    }

    private void setWorkingState(String statusText) {
        connectButton.setDisable(true);
        disconnectButton.setDisable(true);
        executeCommandButton.setDisable(true);

        hostField.setDisable(true);
        portField.setDisable(true);
        usernameField.setDisable(true);
        passwordField.setDisable(true);
        commandField.setDisable(true);

        connectionStatusLabel.setText(statusText);
        connectionStatusLabel.setStyle(
                "-fx-font-size: 12px;" +
                        "-fx-text-fill: #fde68a;" +
                        "-fx-background-color: #78350f;" +
                        "-fx-background-radius: 999;" +
                        "-fx-padding: 4 10 4 10;"
        );
    }

    private void clearSensitiveFields() {
        passwordField.clear();
    }

    private void startBackgroundTask(Task<?> task, String threadName) {
        Thread thread = new Thread(task);
        thread.setName(threadName);
        thread.setDaemon(true);
        thread.start();
    }

    private void appendInfo(String message) {
        appendOutput("INFO", message);
    }

    private void appendSuccess(String message) {
        appendOutput("OK", message);
    }

    private void appendError(String message) {
        appendOutput("ERROR", message);
    }

    private void appendCommand(String command) {
        appendOutput("CMD", "$ " + command);
    }

    private void appendOutput(String level, String message) {
        String timestamp = LocalDateTime.now().format(TIME_FORMATTER);
        String line = "[" + timestamp + "] [" + level + "] " + message + System.lineSeparator();

        if (Platform.isFxApplicationThread()) {
            outputArea.appendText(line);
        } else {
            Platform.runLater(() -> outputArea.appendText(line));
        }
    }

    private void appendRawBlock(String title, String content) {
        String normalizedContent = content == null ? "" : content.stripTrailing();

        String block = System.lineSeparator()
                + "----- " + title + " -----"
                + System.lineSeparator()
                + normalizedContent
                + System.lineSeparator()
                + "----------------"
                + System.lineSeparator();

        if (Platform.isFxApplicationThread()) {
            outputArea.appendText(block);
        } else {
            Platform.runLater(() -> outputArea.appendText(block));
        }
    }

    private String getReadableError(Throwable throwable) {
        if (throwable == null) {
            return "Error desconocido.";
        }

        String rawMessage = throwable.getMessage();

        if (rawMessage == null || rawMessage.isBlank()) {
            rawMessage = throwable.getClass().getSimpleName();
        }

        String message = rawMessage.toLowerCase();

        if (message.contains("auth fail")) {
            return "Autenticación fallida. Revisa usuario, contraseña o permisos del servidor SSH.";
        }

        if (message.contains("connection refused")) {
            return "Conexión rechazada. El host responde, pero el puerto SSH no está abierto o el servicio no está activo.";
        }

        if (message.contains("connection timed out") || message.contains("timeout")) {
            return "Tiempo de conexión agotado. Revisa la IP, el puerto, firewall o conectividad de red.";
        }

        if (message.contains("unknownhostexception") || message.contains("unknown host")) {
            return "Host no encontrado. Revisa que la IP o el nombre del equipo sean correctos.";
        }

        if (message.contains("no route to host")) {
            return "No hay ruta hasta el host. Revisa red, VPN, puerta de enlace o firewall.";
        }

        if (message.contains("algorithm negotiation fail")) {
            return "No se pudo negociar algoritmo SSH. El servidor puede usar algoritmos antiguos o incompatibles.";
        }

        return rawMessage;
    }

    public void setHostFromScanner(String host) {
        if (host == null || host.isBlank()) {
            return;
        }

        if (sshService.isConnected()) {
            appendError("No se puede cambiar el host mientras hay una sesión SSH activa.");
            return;
        }

        String normalizedHost = host.trim();

        hostField.setText(normalizedHost);
        portField.setText(String.valueOf(SshConnectionConfig.DEFAULT_PORT));

        appendInfo("Host recibido desde Scanner LAN: " + normalizedHost);
        appendInfo("Introduce usuario y contraseña para iniciar la conexión SSH.");

        Platform.runLater(() -> usernameField.requestFocus());
    }

    @Override
    public void dispose() {
        sshService.disconnect();
        clearSensitiveFields();
    }
}