package com.albertroskiapps.troskinet.service;

import com.albertroskiapps.troskinet.model.MacVendorEntry;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class MacVendorService {

    private static final String OUI_RESOURCE_PATH =
            "/data/mac-vendors.json";

    private final Map<String, String> vendorPrefixes = new HashMap<>();

    public MacVendorService() {
        loadVendorsFromJson();
    }

    public String detectVendor(String macAddress) {
        if (macAddress == null || macAddress.isBlank()) {
            return "Desconocido";
        }

        if ("No disponible".equalsIgnoreCase(macAddress)) {
            return "Desconocido";
        }

        String normalizedMac = normalizeMacWithoutSeparators(macAddress);

        if (normalizedMac.length() < 6) {
            return "Desconocido";
        }

        /*
         * Búsqueda por prefijo más largo.
         * Normalmente OUI clásico usa 6 caracteres hex: AABBCC.
         * Pero algunos datasets pueden incluir prefijos más largos.
         */
        for (int prefixLength = Math.min(normalizedMac.length(), 12); prefixLength >= 6; prefixLength -= 2) {
            String prefix = normalizedMac.substring(0, prefixLength);

            String vendor = vendorPrefixes.get(prefix);

            if (vendor != null && !vendor.isBlank()) {
                return vendor;
            }
        }

        return "Desconocido";
    }

    private void loadVendorsFromJson() {
        try (InputStream inputStream = getClass().getResourceAsStream(OUI_RESOURCE_PATH)) {
            if (inputStream == null) {
                System.err.println("No se ha encontrado el archivo OUI: " + OUI_RESOURCE_PATH);
                return;
            }

            try (InputStreamReader reader = new InputStreamReader(inputStream, StandardCharsets.UTF_8)) {
                Gson gson = new Gson();

                Type vendorListType = new TypeToken<List<MacVendorEntry>>() {
                }.getType();

                List<MacVendorEntry> entries = gson.fromJson(reader, vendorListType);

                if (entries == null || entries.isEmpty()) {
                    System.err.println("El archivo OUI está vacío o no tiene el formato esperado.");
                    return;
                }

                for (MacVendorEntry entry : entries) {
                    if (entry == null) {
                        continue;
                    }

                    String macPrefix = entry.getMacPrefix();
                    String vendorName = entry.getVendorName();

                    if (macPrefix == null || macPrefix.isBlank()) {
                        continue;
                    }

                    if (vendorName == null || vendorName.isBlank()) {
                        continue;
                    }

                    String normalizedPrefix = normalizeMacWithoutSeparators(macPrefix);

                    if (normalizedPrefix.length() < 6) {
                        continue;
                    }

                    vendorPrefixes.put(normalizedPrefix, vendorName.trim());
                }

                System.out.println("Diccionario OUI cargado. Fabricantes registrados: " + vendorPrefixes.size());
            }

        } catch (Exception e) {
            System.err.println("Error cargando diccionario OUI: " + e.getMessage());
        }
    }

    private String normalizeMacWithoutSeparators(String macAddress) {
        return macAddress
                .replace(":", "")
                .replace("-", "")
                .replace(".", "")
                .trim()
                .toUpperCase();
    }
}