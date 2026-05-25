package com.albertroskiapps.troskinet.service;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

public class PortScannerService {

    private static final int DEFAULT_TIMEOUT_MS = 250;

    private static final List<Integer> COMMON_PORTS = List.of(
            22,    // SSH
            80,    // HTTP
            443,   // HTTPS
            445,   // SMB
            3389,  // RDP
            8080   // HTTP alternativo
    );

    public List<Integer> scanCommonPorts(String ipAddress) {
        List<Integer> openPorts = new ArrayList<>();

        for (int port : COMMON_PORTS) {
            if (Thread.currentThread().isInterrupted()) {
                break;
            }

            if (isPortOpen(ipAddress, port)) {
                openPorts.add(port);
            }
        }

        return openPorts;
    }

    private boolean isPortOpen(String ipAddress, int port) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(ipAddress, port), DEFAULT_TIMEOUT_MS);
            return true;
        } catch (IOException e) {
            return false;
        }
    }

    public String formatOpenPorts(List<Integer> openPorts) {
        if (openPorts == null || openPorts.isEmpty()) {
            return "-";
        }

        return openPorts.stream()
                .map(this::formatPortWithService)
                .collect(Collectors.joining(", "));
    }

    private String formatPortWithService(int port) {
        return switch (port) {
            case 22 -> "22 SSH";
            case 80 -> "80 HTTP";
            case 443 -> "443 HTTPS";
            case 445 -> "445 SMB";
            case 3389 -> "3389 RDP";
            case 8080 -> "8080 HTTP";
            default -> String.valueOf(port);
        };
    }
}