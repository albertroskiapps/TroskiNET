package com.albertroskiapps.troskinet.model;

import javafx.beans.property.IntegerProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;

public class NetworkDevice {

    private final StringProperty ipAddress;
    private final StringProperty hostname;
    private final StringProperty macAddress;
    private final StringProperty vendor;
    private final StringProperty status;
    private final IntegerProperty latencyMs;
    private final StringProperty openPorts;
    private final StringProperty lastSeen;

    public NetworkDevice(
            String ipAddress,
            String hostname,
            String macAddress,
            String vendor,
            String status,
            int latencyMs,
            String openPorts,
            String lastSeen
    ) {
        this.ipAddress = new SimpleStringProperty(ipAddress);
        this.hostname = new SimpleStringProperty(hostname);
        this.macAddress = new SimpleStringProperty(macAddress);
        this.vendor = new SimpleStringProperty(vendor);
        this.status = new SimpleStringProperty(status);
        this.latencyMs = new SimpleIntegerProperty(latencyMs);
        this.openPorts = new SimpleStringProperty(openPorts);
        this.lastSeen = new SimpleStringProperty(lastSeen);
    }

    public String getIpAddress() {
        return ipAddress.get();
    }

    public StringProperty ipAddressProperty() {
        return ipAddress;
    }

    public void setIpAddress(String ipAddress) {
        this.ipAddress.set(ipAddress);
    }

    public String getHostname() {
        return hostname.get();
    }

    public StringProperty hostnameProperty() {
        return hostname;
    }

    public void setHostname(String hostname) {
        this.hostname.set(hostname);
    }

    public String getMacAddress() {
        return macAddress.get();
    }

    public StringProperty macAddressProperty() {
        return macAddress;
    }

    public void setMacAddress(String macAddress) {
        this.macAddress.set(macAddress);
    }

    public String getVendor() {
        return vendor.get();
    }

    public StringProperty vendorProperty() {
        return vendor;
    }

    public void setVendor(String vendor) {
        this.vendor.set(vendor);
    }

    public String getStatus() {
        return status.get();
    }

    public StringProperty statusProperty() {
        return status;
    }

    public void setStatus(String status) {
        this.status.set(status);
    }

    public int getLatencyMs() {
        return latencyMs.get();
    }

    public IntegerProperty latencyMsProperty() {
        return latencyMs;
    }

    public void setLatencyMs(int latencyMs) {
        this.latencyMs.set(latencyMs);
    }

    public String getOpenPorts() {
        return openPorts.get();
    }

    public StringProperty openPortsProperty() {
        return openPorts;
    }

    public void setOpenPorts(String openPorts) {
        this.openPorts.set(openPorts);
    }

    public String getLastSeen() {
        return lastSeen.get();
    }

    public StringProperty lastSeenProperty() {
        return lastSeen;
    }

    public void setLastSeen(String lastSeen) {
        this.lastSeen.set(lastSeen);
    }
}