package com.suisuisui.moboxnative;

import java.net.URL;
import java.util.Locale;

/** Immutable metadata for one downloadable ARM64 runtime package. */
public final class RuntimeCatalog {
    private RuntimeCatalog() {}

    public static PackageEntry bundledFullRuntime() throws Exception {
        return new PackageEntry(
            "mobox-native-full","0.1.0","Mobox Native — Wine 11 + Box64 + PRoot",
            "arm64-v8a",
            new URL("https://github.com/suisuisui734-spec/Mobox-Native/releases/download/v0.1.0/mobox-native-full-arm64-wine11.tar.zst"),
            "5f368114a033800502fa39ba23f09e450faabcef93f863b6d441721307f14f1f",
            745447674L,"tar.zst");
    }

    public static final class PackageEntry {
        public final String id, version, displayName, abi, sha256, archiveFormat;
        public final URL downloadUrl;
        public final long sizeBytes;

        public PackageEntry(String id, String version, String displayName, String abi,
                            URL downloadUrl, String sha256, long sizeBytes, String archiveFormat) {
            if (!safeToken(id) || !safeToken(version))
                throw new IllegalArgumentException("Invalid runtime id/version");
            if (displayName == null || displayName.trim().isEmpty())
                throw new IllegalArgumentException("Missing runtime name");
            if (!"arm64-v8a".equals(abi))
                throw new IllegalArgumentException("Only arm64-v8a packages are supported");
            if (downloadUrl == null || !"https".equalsIgnoreCase(downloadUrl.getProtocol()))
                throw new IllegalArgumentException("HTTPS URL required");
            if (sha256 == null || !sha256.matches("(?i)[0-9a-f]{64}"))
                throw new IllegalArgumentException("Pinned SHA-256 required");
            if (sizeBytes <= 0 || sizeBytes > 4L * 1024 * 1024 * 1024)
                throw new IllegalArgumentException("Invalid package size");
            if (!"zip".equals(archiveFormat) && !"tar.zst".equals(archiveFormat)
                    && !"tzst".equals(archiveFormat))
                throw new IllegalArgumentException("Unsupported archive format");
            this.id=id; this.version=version; this.displayName=displayName; this.abi=abi;
            this.downloadUrl=downloadUrl; this.sha256=sha256.toLowerCase(Locale.ROOT);
            this.sizeBytes=sizeBytes; this.archiveFormat=archiveFormat;
        }

        private static boolean safeToken(String value) {
            return value != null && value.matches("[A-Za-z0-9._-]{1,80}")
                    && !value.equals(".") && !value.equals("..");
        }
    }
}
