package com.albertroskiapps.troskinet.service;

import com.albertroskiapps.troskinet.model.LocalNetworkInfo;
import com.albertroskiapps.troskinet.model.NetworkDevice;
import javafx.application.Platform;
import javafx.concurrent.Task;

import java.net.InetAddress;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletionService;
import java.util.concurrent.ExecutorCompletionService;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

public class NetworkScannerService {

    private static final int DEFAULT_TIMEOUT_MS = 400;
    private static final int MAX_THREADS = 64;

    private final ArpService arpService = new ArpService();
    private final PortScannerService portScannerService = new PortScannerService();
    private final LocalNetworkInfoService localNetworkInfoService = new LocalNetworkInfoService();
    private final MacVendorService macVendorService = new MacVendorService();
    private final HostnameResolverService hostnameResolverService = new HostnameResolverService();

    public Task<Void> createScanTask(String cidrRange, Consumer<NetworkDevice> onDeviceFound) {
        return new Task<>() {
            @Override
            protected Void call() throws Exception {
                validateRange(cidrRange);

                LocalNetworkInfo localNetworkInfo = localNetworkInfoService.detectLocalNetworkInfo();

                List<String> ipAddresses = generateIpAddressesFromCidr24(cidrRange);
                int totalIps = ipAddresses.size();

                Set<String> publishedIps = new HashSet<>();
                Map<String, NetworkDevice> publishedDevices = new HashMap<>();

                Map<String, String> arpTableBeforeScan = arpService.readArpTable();

                ExecutorService executorService = Executors.newFixedThreadPool(MAX_THREADS);
                CompletionService<NetworkDevice> completionService = new ExecutorCompletionService<>(executorService);

                int submittedTasks = 0;
                int completedTasks = 0;
                int foundDevices = 0;

                try {
                    updateProgress(0, totalIps);
                    updateMessage("Iniciando escaneo LAN con identificación básica de fabricante...");

                    for (String ipAddress : ipAddresses) {
                        if (isCancelled()) {
                            break;
                        }

                        completionService.submit(() -> scanHost(ipAddress, arpTableBeforeScan, localNetworkInfo));
                        submittedTasks++;
                    }

                    while (completedTasks < submittedTasks) {
                        if (isCancelled()) {
                            updateMessage("Cancelando escaneo...");
                            break;
                        }

                        Future<NetworkDevice> future = completionService.poll(100, TimeUnit.MILLISECONDS);

                        if (future == null) {
                            continue;
                        }

                        NetworkDevice device = future.get();
                        completedTasks++;

                        if (device != null && publishedIps.add(device.getIpAddress())) {
                            foundDevices++;

                            publishedDevices.put(device.getIpAddress(), device);

                            NetworkDevice detectedDevice = device;
                            Platform.runLater(() -> onDeviceFound.accept(detectedDevice));
                        }

                        updateProgress(completedTasks, submittedTasks);
                        updateMessage(
                                "Escaneando... " +
                                        completedTasks + "/" + submittedTasks +
                                        " | Dispositivos detectados: " + foundDevices
                        );
                    }

                    if (!isCancelled()) {
                        updateMessage("Actualizando información ARP y fabricantes...");

                        Map<String, String> arpTableAfterScan = arpService.readArpTable();

                        for (Map.Entry<String, String> arpEntry : arpTableAfterScan.entrySet()) {
                            if (isCancelled()) {
                                break;
                            }

                            String ipAddress = arpEntry.getKey();
                            String macAddress = arpEntry.getValue();

                            if (!isIpInsideCidr24(ipAddress, cidrRange)) {
                                continue;
                            }

                            if (publishedIps.contains(ipAddress)) {
                                NetworkDevice existingDevice = publishedDevices.get(ipAddress);

                                if (existingDevice != null &&
                                        "No disponible".equals(existingDevice.getMacAddress())) {

                                    String detectedVendor = macVendorService.detectVendor(macAddress);

                                    Platform.runLater(() -> {
                                        existingDevice.setMacAddress(macAddress);
                                        existingDevice.setVendor(detectedVendor);
                                    });
                                }

                                continue;
                            }

                            NetworkDevice arpDevice = createDeviceFromArp(ipAddress, macAddress);

                            publishedIps.add(ipAddress);
                            publishedDevices.put(ipAddress, arpDevice);
                            foundDevices++;

                            Platform.runLater(() -> onDeviceFound.accept(arpDevice));
                        }

                        updateProgress(1, 1);
                        updateMessage("Escaneo finalizado. Dispositivos encontrados: " + foundDevices);
                    }

                } finally {
                    executorService.shutdownNow();
                }

                return null;
            }
        };
    }

    private NetworkDevice scanHost(
            String ipAddress,
            Map<String, String> arpTable,
            LocalNetworkInfo localNetworkInfo
    ) {
        try {
            InetAddress inetAddress = InetAddress.getByName(ipAddress);

            long startTime = System.nanoTime();
            boolean reachable = inetAddress.isReachable(DEFAULT_TIMEOUT_MS);
            long endTime = System.nanoTime();

            List<Integer> openPorts = portScannerService.scanCommonPorts(ipAddress);
            boolean detectedByPort = !openPorts.isEmpty();

            boolean isLocalComputer = localNetworkInfo.isDetected()
                    && ipAddress.equals(localNetworkInfo.getIpAddress());

            if (!reachable && !detectedByPort && !isLocalComputer) {
                return null;
            }

            int latencyMs = reachable
                    ? (int) TimeUnit.NANOSECONDS.toMillis(endTime - startTime)
                    : 0;

            String hostname = isLocalComputer
                    ? localNetworkInfo.getHostname()
                    : hostnameResolverService.resolveHostname(ipAddress);

            String macAddress = isLocalComputer
                    ? localNetworkInfo.getMacAddress()
                    : arpTable.getOrDefault(ipAddress, "No disponible");

            String vendor = macVendorService.detectVendor(macAddress);
            String openPortsText = portScannerService.formatOpenPorts(openPorts);

            String status;

            if (isLocalComputer) {
                status = "Equipo local";
            } else if (reachable) {
                status = "Online";
            } else {
                status = "Online por puerto";
            }

            return new NetworkDevice(
                    ipAddress,
                    hostname,
                    macAddress,
                    vendor,
                    status,
                    latencyMs,
                    openPortsText,
                    getCurrentDateTime()
            );

        } catch (Exception e) {
            return null;
        }
    }

    private NetworkDevice createDeviceFromArp(String ipAddress, String macAddress) {
        String hostname = hostnameResolverService.resolveHostname(ipAddress);
        String vendor = macVendorService.detectVendor(macAddress);

        return new NetworkDevice(
                ipAddress,
                hostname,
                macAddress,
                vendor,
                "Detectado por ARP",
                0,
                "-",
                getCurrentDateTime()
        );
    }

    private String getCurrentDateTime() {
        return LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss"));
    }

    private void validateRange(String cidrRange) {
        if (cidrRange == null || cidrRange.isBlank()) {
            throw new IllegalArgumentException("El rango no puede estar vacío.");
        }

        if (!cidrRange.endsWith("/24")) {
            throw new IllegalArgumentException("De momento solo se permite escanear rangos /24. Ejemplo: 192.168.1.0/24");
        }

        String baseIp = cidrRange.replace("/24", "");
        String[] parts = baseIp.split("\\.");

        if (parts.length != 4) {
            throw new IllegalArgumentException("Formato de rango incorrecto. Ejemplo válido: 192.168.1.0/24");
        }

        for (String part : parts) {
            try {
                int number = Integer.parseInt(part);

                if (number < 0 || number > 255) {
                    throw new IllegalArgumentException("La IP contiene valores fuera de rango.");
                }

            } catch (NumberFormatException e) {
                throw new IllegalArgumentException("La IP solo puede contener números. Ejemplo válido: 192.168.1.0/24");
            }
        }
    }

    private List<String> generateIpAddressesFromCidr24(String cidrRange) {
        String baseIp = cidrRange.replace("/24", "");
        String[] parts = baseIp.split("\\.");

        String networkPrefix = parts[0] + "." + parts[1] + "." + parts[2] + ".";

        List<String> ipAddresses = new ArrayList<>();

        for (int i = 1; i <= 254; i++) {
            ipAddresses.add(networkPrefix + i);
        }

        return ipAddresses;
    }

    private boolean isIpInsideCidr24(String ipAddress, String cidrRange) {
        String baseIp = cidrRange.replace("/24", "");

        String[] baseParts = baseIp.split("\\.");
        String[] ipParts = ipAddress.split("\\.");

        if (baseParts.length != 4 || ipParts.length != 4) {
            return false;
        }

        return baseParts[0].equals(ipParts[0])
                && baseParts[1].equals(ipParts[1])
                && baseParts[2].equals(ipParts[2]);
    }
}