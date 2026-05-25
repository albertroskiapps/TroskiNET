package com.albertroskiapps.troskinet.model;

import com.google.gson.annotations.SerializedName;

public class MacVendorEntry {

    private String macPrefix;
    private String vendorName;

    @SerializedName("private")
    private boolean privateEntry;

    private String blockType;
    private String lastUpdate;

    public String getMacPrefix() {
        return macPrefix;
    }

    public String getVendorName() {
        return vendorName;
    }

    public boolean isPrivateEntry() {
        return privateEntry;
    }

    public String getBlockType() {
        return blockType;
    }

    public String getLastUpdate() {
        return lastUpdate;
    }
}