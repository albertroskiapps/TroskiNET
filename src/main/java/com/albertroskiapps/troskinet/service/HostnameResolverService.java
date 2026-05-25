package com.albertroskiapps.troskinet.service;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.InetAddress;
import java.nio.charset.Charset;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class HostnameResolverService {

    private static final String NOT_AVAILABLE = "No disponible";
    private static final int COMMAND_TIMEOUT_MS = 900;

    private static final Pattern WINDOWS_PING_HOST_PATTERN_EN = Pattern.compile(
            "Pinging\\s+([^\\s\\[]+)\\s+\\[\\d{1,3}(?:\\.\\d{1,3}){3}]",
            Pattern.CASE_INSENSITIVE
    );

    private static final Pattern WINDOWS_PING_HOST_PATTERN_ES = Pattern.compile(
            "Haciendo ping a\\s+([^\\s\\[]+)\\s+\\[\\d{1,3}(?:\\.\\d{1,3}){3}]",
            Pattern.CASE_INSENSITIVE
    );

    public String resolveHostname(String ipAddress) {
        if (ipAddress == null || ipAddress.isBlank()) {
            return NOT_AVAILABLE;
        }

        String hostnameFromJava = resolveWithJavaDns(ipAddress);

        if (isValidHostname(hostnameFromJava, ipAddress)) {
            return hostnameFromJava;
        }

        if (isWindows()) {
            String hostnameFromPing = resolveWithWindowsPing(ipAddress);

            if (isValidHostname(hostnameFromPing, ipAddress)) {
                return hostnameFromPing;
            }

            String hostnameFromNbtstat = resolveWithNbtstat(ipAddress);

            if (isValidHostname(hostnameFromNbtstat, ipAddress)) {
                return hostnameFromNbtstat;
            }
        }

        return NOT_AVAILABLE;
    }

    public String resolveHostname(InetAddress inetAddress) {
        if (inetAddress == null) {
            return NOT_AVAILABLE;
        }

        return resolveHostname(inetAddress.getHostAddress());
    }

    private String resolveWithJavaDns(String ipAddress) {
        try {
            InetAddress inetAddress = InetAddress.getByName(ipAddress);
            String hostname = inetAddress.getCanonicalHostName();

            if (hostname == null || hostname.isBlank()) {
                return NOT_AVAILABLE;
            }

            return hostname.trim();

        } catch (Exception e) {
            return NOT_AVAILABLE;
        }
    }

    private String resolveWithWindowsPing(String ipAddress) {
        try {
            ProcessBuilder processBuilder = new ProcessBuilder(
                    "cmd.exe",
                    "/c",
                    "ping",
                    "-a",
                    "-n",
                    "1",
                    "-w",
                    String.valueOf(COMMAND_TIMEOUT_MS),
                    ipAddress
            );

            processBuilder.redirectErrorStream(true);

            Process process = processBuilder.start();

            StringBuilder output = new StringBuilder();

            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(process.getInputStream(), Charset.defaultCharset())
            )) {
                String line;

                while ((line = reader.readLine()) != null) {
                    output.append(line).append(System.lineSeparator());
                }
            }

            process.waitFor(COMMAND_TIMEOUT_MS + 300L, TimeUnit.MILLISECONDS);

            String detectedHostname = extractHostnameFromPingOutput(output.toString());

            if (detectedHostname == null || detectedHostname.isBlank()) {
                return NOT_AVAILABLE;
            }

            return detectedHostname.trim();

        } catch (Exception e) {
            return NOT_AVAILABLE;
        }
    }

    private String extractHostnameFromPingOutput(String output) {
        if (output == null || output.isBlank()) {
            return NOT_AVAILABLE;
        }

        Matcher englishMatcher = WINDOWS_PING_HOST_PATTERN_EN.matcher(output);

        if (englishMatcher.find()) {
            return englishMatcher.group(1);
        }

        Matcher spanishMatcher = WINDOWS_PING_HOST_PATTERN_ES.matcher(output);

        if (spanishMatcher.find()) {
            return spanishMatcher.group(1);
        }

        return NOT_AVAILABLE;
    }

    private String resolveWithNbtstat(String ipAddress) {
        try {
            ProcessBuilder processBuilder = new ProcessBuilder(
                    "cmd.exe",
                    "/c",
                    "nbtstat",
                    "-A",
                    ipAddress
            );

            processBuilder.redirectErrorStream(true);

            Process process = processBuilder.start();

            String detectedHostname = NOT_AVAILABLE;

            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(process.getInputStream(), Charset.defaultCharset())
            )) {
                String line;

                while ((line = reader.readLine()) != null) {
                    String candidate = extractHostnameFromNbtstatLine(line);

                    if (isValidHostname(candidate, ipAddress)) {
                        detectedHostname = candidate;
                        break;
                    }
                }
            }

            process.waitFor(COMMAND_TIMEOUT_MS + 300L, TimeUnit.MILLISECONDS);

            return detectedHostname;

        } catch (Exception e) {
            return NOT_AVAILABLE;
        }
    }

    private String extractHostnameFromNbtstatLine(String line) {
        if (line == null || line.isBlank()) {
            return NOT_AVAILABLE;
        }

        String cleanLine = line.trim();

        if (!cleanLine.contains("<00>")) {
            return NOT_AVAILABLE;
        }

        String upperLine = cleanLine.toUpperCase();

        if (upperLine.contains("GROUP") || upperLine.contains("GRUPO")) {
            return NOT_AVAILABLE;
        }

        if (upperLine.contains("MAC ADDRESS") || upperLine.contains("DIRECCIÓN MAC")) {
            return NOT_AVAILABLE;
        }

        String[] parts = cleanLine.split("\\s+");

        if (parts.length == 0) {
            return NOT_AVAILABLE;
        }

        String hostname = parts[0].trim();

        if (hostname.isBlank() || hostname.contains("<")) {
            return NOT_AVAILABLE;
        }

        return hostname;
    }

    private boolean isValidHostname(String hostname, String ipAddress) {
        if (hostname == null || hostname.isBlank()) {
            return false;
        }

        if (NOT_AVAILABLE.equalsIgnoreCase(hostname)) {
            return false;
        }

        if (hostname.equals(ipAddress)) {
            return false;
        }

        if (hostname.matches("\\d{1,3}(?:\\.\\d{1,3}){3}")) {
            return false;
        }

        return true;
    }

    private boolean isWindows() {
        return System.getProperty("os.name").toLowerCase().contains("win");
    }
}