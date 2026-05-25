package com.albertroskiapps.troskinet.model;

public final class SshConnectionConfig {

    public static final int DEFAULT_PORT = 22;
    public static final int DEFAULT_CONNECTION_TIMEOUT_MS = 10_000;
    public static final int DEFAULT_COMMAND_TIMEOUT_MS = 15_000;

    private final String host;
    private final int port;
    private final String username;
    private final int connectionTimeoutMs;
    private final int commandTimeoutMs;

    public SshConnectionConfig(String host, int port, String username) {
        this(
                host,
                port,
                username,
                DEFAULT_CONNECTION_TIMEOUT_MS,
                DEFAULT_COMMAND_TIMEOUT_MS
        );
    }

    public SshConnectionConfig(
            String host,
            int port,
            String username,
            int connectionTimeoutMs,
            int commandTimeoutMs
    ) {
        this.host = normalizeHost(host);
        this.port = validatePort(port);
        this.username = normalizeUsername(username);
        this.connectionTimeoutMs = validateTimeout(connectionTimeoutMs, "connectionTimeoutMs");
        this.commandTimeoutMs = validateTimeout(commandTimeoutMs, "commandTimeoutMs");
    }

    public String getHost() {
        return host;
    }

    public int getPort() {
        return port;
    }

    public String getUsername() {
        return username;
    }

    public int getConnectionTimeoutMs() {
        return connectionTimeoutMs;
    }

    public int getCommandTimeoutMs() {
        return commandTimeoutMs;
    }

    public String getConnectionLabel() {
        return username + "@" + host + ":" + port;
    }

    private static String normalizeHost(String host) {
        if (host == null || host.trim().isEmpty()) {
            throw new IllegalArgumentException("El host/IP no puede estar vacío.");
        }

        return host.trim();
    }

    private static String normalizeUsername(String username) {
        if (username == null || username.trim().isEmpty()) {
            throw new IllegalArgumentException("El usuario no puede estar vacío.");
        }

        return username.trim();
    }

    private static int validatePort(int port) {
        if (port < 1 || port > 65535) {
            throw new IllegalArgumentException("El puerto debe estar entre 1 y 65535.");
        }

        return port;
    }

    private static int validateTimeout(int timeoutMs, String fieldName) {
        if (timeoutMs < 1_000) {
            throw new IllegalArgumentException(fieldName + " debe ser como mínimo de 1000 ms.");
        }

        return timeoutMs;
    }

    @Override
    public String toString() {
        return "SshConnectionConfig{" +
                "host='" + host + '\'' +
                ", port=" + port +
                ", username='" + username + '\'' +
                ", connectionTimeoutMs=" + connectionTimeoutMs +
                ", commandTimeoutMs=" + commandTimeoutMs +
                '}';
    }
}