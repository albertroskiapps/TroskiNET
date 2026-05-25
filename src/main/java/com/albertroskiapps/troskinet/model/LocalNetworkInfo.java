package com.albertroskiapps.troskinet.model;

public class LocalNetworkInfo {

    private final boolean detected;
    private final String ipAddress;
    private final String macAddress;
    private final String hostname;
    private final String interfaceName;
    private final String interfaceDisplayName;
    private final String suggestedGateway;
    private final String suggestedCidrRange;
    private final String message;

    public LocalNetworkInfo(
            boolean detected,
            String ipAddress,
            String macAddress,
            String hostname,
            String interfaceName,
            String interfaceDisplayName,
            String suggestedGateway,
            String suggestedCidrRange,
            String message
    ) {
        this.detected = detected;
        this.ipAddress = ipAddress;
        this.macAddress = macAddress;
        this.hostname = hostname;
        this.interfaceName = interfaceName;
        this.interfaceDisplayName = interfaceDisplayName;
        this.suggestedGateway = suggestedGateway;
        this.suggestedCidrRange = suggestedCidrRange;
        this.message = message;
    }

    public static LocalNetworkInfo notDetected(String message) {
        return new LocalNetworkInfo(
                false,
                "No disponible",
                "No disponible",
                "No disponible",
                "No disponible",
                "No disponible",
                "No disponible",
                "192.168.1.0/24",
                message
        );
    }

    public boolean isDetected() {
        return detected;
    }

    public String getIpAddress() {
        return ipAddress;
    }

    public String getMacAddress() {
        return macAddress;
    }

    public String getHostname() {
        return hostname;
    }

    public String getInterfaceName() {
        return interfaceName;
    }

    public String getInterfaceDisplayName() {
        return interfaceDisplayName;
    }

    public String getSuggestedGateway() {
        return suggestedGateway;
    }

    public String getSuggestedCidrRange() {
        return suggestedCidrRange;
    }

    public String getMessage() {
        return message;
    }
}