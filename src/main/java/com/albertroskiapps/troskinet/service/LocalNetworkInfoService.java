package com.albertroskiapps.troskinet.service;

import com.albertroskiapps.troskinet.model.LocalNetworkInfo;

import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.util.Enumeration;

public class LocalNetworkInfoService {

    public LocalNetworkInfo detectLocalNetworkInfo() {
        try {
            Enumeration<NetworkInterface> networkInterfaces = NetworkInterface.getNetworkInterfaces();

            LocalNetworkInfo bestCandidate = null;
            int bestScore = -1;

            while (networkInterfaces.hasMoreElements()) {
                NetworkInterface networkInterface = networkInterfaces.nextElement();

                if (!isUsableNetworkInterface(networkInterface)) {
                    continue;
                }

                Enumeration<InetAddress> addresses = networkInterface.getInetAddresses();

                while (addresses.hasMoreElements()) {
                    InetAddress address = addresses.nextElement();

                    if (!isUsableIpv4Address(address)) {
                        continue;
                    }

                    String ipAddress = address.getHostAddress();
                    String macAddress = formatMacAddress(networkInterface.getHardwareAddress());
                    String hostname = detectHostname();
                    String suggestedGateway = calculateSuggestedGateway(ipAddress);
                    String suggestedCidrRange = calculateSuggestedCidrRange(ipAddress);

                    LocalNetworkInfo candidate = new LocalNetworkInfo(
                            true,
                            ipAddress,
                            macAddress,
                            hostname,
                            networkInterface.getName(),
                            networkInterface.getDisplayName(),
                            suggestedGateway,
                            suggestedCidrRange,
                            "Red local detectada correctamente."
                    );

                    int score = calculateCandidateScore(networkInterface, ipAddress, macAddress);

                    if (score > bestScore) {
                        bestScore = score;
                        bestCandidate = candidate;
                    }
                }
            }

            if (bestCandidate == null) {
                return LocalNetworkInfo.notDetected("No se ha podido detectar una interfaz IPv4 activa.");
            }

            return bestCandidate;

        } catch (Exception e) {
            return LocalNetworkInfo.notDetected("Error detectando red local: " + e.getMessage());
        }
    }

    private boolean isUsableNetworkInterface(NetworkInterface networkInterface) {
        try {
            return networkInterface.isUp()
                    && !networkInterface.isLoopback()
                    && !networkInterface.isVirtual();
        } catch (Exception e) {
            return false;
        }
    }

    private boolean isUsableIpv4Address(InetAddress address) {
        return address instanceof Inet4Address
                && !address.isLoopbackAddress()
                && !address.isLinkLocalAddress()
                && !address.isAnyLocalAddress();
    }

    private int calculateCandidateScore(NetworkInterface networkInterface, String ipAddress, String macAddress) {
        int score = 0;

        if (isPrivateIpv4(ipAddress)) {
            score += 50;
        }

        if (!"No disponible".equals(macAddress)) {
            score += 20;
        }

        String name = networkInterface.getName().toLowerCase();
        String displayName = networkInterface.getDisplayName() == null
                ? ""
                : networkInterface.getDisplayName().toLowerCase();

        if (name.contains("wi-fi")
                || name.contains("wifi")
                || name.contains("wlan")
                || displayName.contains("wi-fi")
                || displayName.contains("wifi")
                || displayName.contains("wireless")) {
            score += 20;
        }

        if (name.contains("eth")
                || displayName.contains("ethernet")) {
            score += 20;
        }

        if (displayName.contains("virtual")
                || displayName.contains("vmware")
                || displayName.contains("virtualbox")
                || displayName.contains("hyper-v")) {
            score -= 40;
        }

        return score;
    }

    private boolean isPrivateIpv4(String ipAddress) {
        String[] parts = ipAddress.split("\\.");

        if (parts.length != 4) {
            return false;
        }

        int first = Integer.parseInt(parts[0]);
        int second = Integer.parseInt(parts[1]);

        return first == 10
                || (first == 172 && second >= 16 && second <= 31)
                || (first == 192 && second == 168);
    }

    private String detectHostname() {
        try {
            String hostname = InetAddress.getLocalHost().getHostName();

            if (hostname == null || hostname.isBlank()) {
                return "No disponible";
            }

            return hostname;

        } catch (Exception e) {
            String windowsComputerName = System.getenv("COMPUTERNAME");

            if (windowsComputerName != null && !windowsComputerName.isBlank()) {
                return windowsComputerName;
            }

            String linuxHostname = System.getenv("HOSTNAME");

            if (linuxHostname != null && !linuxHostname.isBlank()) {
                return linuxHostname;
            }

            return "No disponible";
        }
    }

    private String formatMacAddress(byte[] macBytes) {
        if (macBytes == null || macBytes.length == 0) {
            return "No disponible";
        }

        StringBuilder macAddress = new StringBuilder();

        for (int i = 0; i < macBytes.length; i++) {
            macAddress.append(String.format("%02X", macBytes[i]));

            if (i < macBytes.length - 1) {
                macAddress.append(":");
            }
        }

        return macAddress.toString();
    }

    private String calculateSuggestedGateway(String ipAddress) {
        String[] parts = ipAddress.split("\\.");

        if (parts.length != 4) {
            return "No disponible";
        }

        return parts[0] + "." + parts[1] + "." + parts[2] + ".1";
    }

    private String calculateSuggestedCidrRange(String ipAddress) {
        String[] parts = ipAddress.split("\\.");

        if (parts.length != 4) {
            return "192.168.1.0/24";
        }

        return parts[0] + "." + parts[1] + "." + parts[2] + ".0/24";
    }
}