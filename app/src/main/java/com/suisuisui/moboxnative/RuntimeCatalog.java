package com.suisuisui.moboxnative;

import java.net.URL;

public final class RuntimeCatalog {
    private RuntimeCatalog() {}

    public static final class PackageEntry {
        public final String id;
        public final String displayName;
        public final URL downloadUrl;
        public final String sha256;
        public final long sizeBytes;

        public PackageEntry(String id, String displayName, URL downloadUrl,
                            String sha256, long sizeBytes) {
            if (id == null || id.isEmpty()) throw new IllegalArgumentException("Missing id");
            if (displayName == null || displayName.isEmpty()) throw new IllegalArgumentException("Missing name");
            if (downloadUrl == null || !"https".equalsIgnoreCase(downloadUrl.getProtocol()))
                throw new IllegalArgumentException("HTTPS URL required");
            if (sha256 == null || !sha256.matches("(?i)[0-9a-f]{64}"))
                throw new IllegalArgumentException("Pinned SHA-256 required");
            if (sizeBytes <= 0) throw new IllegalArgumentException("Invalid package size");
            this.id = id;
            this.displayName = displayName;
            this.downloadUrl = downloadUrl;
            this.sha256 = sha256.toLowerCase();
            this.sizeBytes = sizeBytes;
        }
    }
}
