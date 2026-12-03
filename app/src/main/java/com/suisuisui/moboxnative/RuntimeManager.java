package com.suisuisui.moboxnative;

import android.content.Context;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.security.MessageDigest;

public final class RuntimeManager {
    private static final int CONNECT_TIMEOUT_MS = 15000;
    private static final int READ_TIMEOUT_MS = 30000;

    private RuntimeManager() {}

    /**
     * Downloads a catalogued package to private app storage and verifies its pinned
     * SHA-256 before making the file available. Extraction/activation is intentionally
     * separate and must validate archive paths before implementation.
     */
    public static File downloadAndVerify(Context context,
                                         RuntimeCatalog.PackageEntry entry) throws Exception {
        File directory = new File(context.getFilesDir(), "runtime-downloads");
        if (!directory.exists() && !directory.mkdirs())
            throw new IllegalStateException("Cannot create runtime directory");

        File partial = new File(directory, entry.id + ".part");
        File verified = new File(directory, entry.id + ".verified");
        HttpURLConnection connection = (HttpURLConnection) entry.downloadUrl.openConnection();
        connection.setConnectTimeout(CONNECT_TIMEOUT_MS);
        connection.setReadTimeout(READ_TIMEOUT_MS);
        connection.setInstanceFollowRedirects(false);
        connection.setRequestProperty("User-Agent", "MoboxNative/0.1");

        try {
            int code = connection.getResponseCode();
            if (code != HttpURLConnection.HTTP_OK)
                throw new IllegalStateException("Unexpected HTTP status: " + code);
            long declared = connection.getContentLengthLong();
            if (declared > 0 && declared != entry.sizeBytes)
                throw new IllegalStateException("Package size mismatch");

            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            long total = 0;
            try (InputStream input = connection.getInputStream();
                 FileOutputStream output = new FileOutputStream(partial)) {
                byte[] buffer = new byte[64 * 1024];
                int count;
                while ((count = input.read(buffer)) != -1) {
                    total += count;
                    if (total > entry.sizeBytes)
                        throw new IllegalStateException("Package exceeds catalog size");
                    digest.update(buffer, 0, count);
                    output.write(buffer, 0, count);
                }
                output.getFD().sync();
            }

            if (total != entry.sizeBytes)
                throw new IllegalStateException("Downloaded size mismatch");
            StringBuilder actual = new StringBuilder();
            for (byte value : digest.digest())
                actual.append(String.format("%02x", value & 0xff));
            if (!actual.toString().equals(entry.sha256))
                throw new SecurityException("SHA-256 verification failed");

            if (verified.exists() && !verified.delete())
                throw new IllegalStateException("Cannot replace verified package");
            if (!partial.renameTo(verified))
                throw new IllegalStateException("Cannot finalize verified package");
            return verified;
        } catch (Exception error) {
            // Keep no unverified partial package after a failed transfer.
            //noinspection ResultOfMethodCallIgnored
            partial.delete();
            throw error;
        } finally {
            connection.disconnect();
        }
    }
}
