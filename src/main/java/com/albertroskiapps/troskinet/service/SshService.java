package com.albertroskiapps.troskinet.service;

import com.albertroskiapps.troskinet.model.SshCommandResult;
import com.albertroskiapps.troskinet.model.SshConnectionConfig;
import com.jcraft.jsch.ChannelExec;
import com.jcraft.jsch.JSch;
import com.jcraft.jsch.JSchException;
import com.jcraft.jsch.Session;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Properties;

public class SshService {

    private Session session;
    private SshConnectionConfig currentConfig;

    public synchronized void connect(SshConnectionConfig config, String password) throws JSchException {
        if (config == null) {
            throw new IllegalArgumentException("La configuración SSH no puede ser nula.");
        }

        if (password == null || password.isBlank()) {
            throw new IllegalArgumentException("La contraseña SSH no puede estar vacía.");
        }

        disconnect();

        JSch jsch = new JSch();

        Session newSession = jsch.getSession(
                config.getUsername(),
                config.getHost(),
                config.getPort()
        );

        newSession.setPassword(password);

        Properties sessionConfig = new Properties();

        /*
         * Versión ligera 1.0:
         * Se evita el prompt interactivo de known_hosts para que la app pueda conectar
         * desde JavaFX sin bloquearse esperando una confirmación externa.
         *
         * Mejora futura recomendada:
         * implementar gestión de known_hosts y verificación explícita de huella SSH.
         */
        sessionConfig.put("StrictHostKeyChecking", "no");

        /*
         * Priorizamos autenticación por contraseña para esta versión 1.0.
         * No guardamos la contraseña en disco ni en memoria persistente.
         */
        sessionConfig.put("PreferredAuthentications", "password,keyboard-interactive");

        newSession.setConfig(sessionConfig);
        newSession.connect(config.getConnectionTimeoutMs());

        this.session = newSession;
        this.currentConfig = config;
    }

    public synchronized SshCommandResult executeCommand(String command) throws JSchException, IOException, InterruptedException {
        ensureConnected();

        if (command == null || command.isBlank()) {
            throw new IllegalArgumentException("El comando SSH no puede estar vacío.");
        }

        String normalizedCommand = command.trim();

        ChannelExec channel = null;

        try {
            channel = (ChannelExec) session.openChannel("exec");
            channel.setCommand(normalizedCommand);
            channel.setInputStream(null);

            ByteArrayOutputStream stderrBuffer = new ByteArrayOutputStream();
            channel.setErrStream(stderrBuffer);

            InputStream stdoutStream = channel.getInputStream();

            channel.connect(currentConfig.getCommandTimeoutMs());

            String stdout = readStdoutUntilChannelClosed(
                    stdoutStream,
                    channel,
                    currentConfig.getCommandTimeoutMs()
            );

            String stderr = stderrBuffer.toString(StandardCharsets.UTF_8);
            int exitStatus = channel.getExitStatus();

            return new SshCommandResult(
                    normalizedCommand,
                    stdout,
                    stderr,
                    exitStatus
            );

        } finally {
            if (channel != null && channel.isConnected()) {
                channel.disconnect();
            }
        }
    }

    public synchronized void disconnect() {
        if (session != null) {
            if (session.isConnected()) {
                session.disconnect();
            }

            session = null;
            currentConfig = null;
        }
    }

    public synchronized boolean isConnected() {
        return session != null && session.isConnected();
    }

    public synchronized SshConnectionConfig getCurrentConfig() {
        return currentConfig;
    }

    private void ensureConnected() {
        if (!isConnected()) {
            throw new IllegalStateException("No hay ninguna sesión SSH activa.");
        }
    }

    private String readStdoutUntilChannelClosed(
            InputStream stdoutStream,
            ChannelExec channel,
            int commandTimeoutMs
    ) throws IOException, InterruptedException, JSchException {

        ByteArrayOutputStream stdoutBuffer = new ByteArrayOutputStream();
        byte[] buffer = new byte[4096];

        long startTime = System.currentTimeMillis();

        while (true) {
            while (stdoutStream.available() > 0) {
                int bytesRead = stdoutStream.read(buffer);

                if (bytesRead < 0) {
                    break;
                }

                stdoutBuffer.write(buffer, 0, bytesRead);
            }

            if (channel.isClosed()) {
                while (stdoutStream.available() > 0) {
                    int bytesRead = stdoutStream.read(buffer);

                    if (bytesRead < 0) {
                        break;
                    }

                    stdoutBuffer.write(buffer, 0, bytesRead);
                }

                break;
            }

            long elapsedTime = System.currentTimeMillis() - startTime;

            if (elapsedTime > commandTimeoutMs) {
                channel.disconnect();
                throw new JSchException("Tiempo máximo de ejecución superado.");
            }

            Thread.sleep(100);
        }

        return stdoutBuffer.toString(StandardCharsets.UTF_8);
    }
}