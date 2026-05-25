package com.albertroskiapps.troskinet.service;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.Charset;
import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class ArpService {

    private static final Pattern WINDOWS_ARP_PATTERN = Pattern.compile(
            "(\\d{1,3}(?:\\.\\d{1,3}){3})\\s+([0-9a-fA-F]{2}(?:[:-][0-9a-fA-F]{2}){5})"
    );

    private static final Pattern UNIX_ARP_PATTERN = Pattern.compile(
            "\\((\\d{1,3}(?:\\.\\d{1,3}){3})\\)\\s+at\\s+([0-9a-fA-F]{2}(?:[:-][0-9a-fA-F]{2}){5})"
    );

    public Map<String, String> readArpTable() {
        Map<String, String> arpEntries = new HashMap<>();

        try {
            ProcessBuilder processBuilder = new ProcessBuilder(getArpCommand());
            processBuilder.redirectErrorStream(true);

            Process process = processBuilder.start();

            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(process.getInputStream(), Charset.defaultCharset())
            )) {
                String line;

                while ((line = reader.readLine()) != null) {
                    parseArpLine(line, arpEntries);
                }
            }

            process.waitFor();

        } catch (Exception e) {
            // Si ARP falla, no rompemos el escaneo.
            // Simplemente devolvemos el mapa vacío.
        }

        return arpEntries;
    }

    private String[] getArpCommand() {
        String osName = System.getProperty("os.name").toLowerCase();

        if (osName.contains("win")) {
            return new String[]{"arp", "-a"};
        }

        return new String[]{"arp", "-a"};
    }

    private void parseArpLine(String line, Map<String, String> arpEntries) {
        Matcher windowsMatcher = WINDOWS_ARP_PATTERN.matcher(line);

        if (windowsMatcher.find()) {
            String ipAddress = windowsMatcher.group(1);
            String macAddress = normalizeMacAddress(windowsMatcher.group(2));

            arpEntries.put(ipAddress, macAddress);
            return;
        }

        Matcher unixMatcher = UNIX_ARP_PATTERN.matcher(line);

        if (unixMatcher.find()) {
            String ipAddress = unixMatcher.group(1);
            String macAddress = normalizeMacAddress(unixMatcher.group(2));

            arpEntries.put(ipAddress, macAddress);
        }
    }

    private String normalizeMacAddress(String macAddress) {
        return macAddress
                .replace("-", ":")
                .toUpperCase();
    }
}