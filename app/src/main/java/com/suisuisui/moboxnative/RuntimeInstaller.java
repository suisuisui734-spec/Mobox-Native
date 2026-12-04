package com.suisuisui.moboxnative;

import android.content.Context;
import java.io.File;

/** Installs verified standalone runtime components into app-private storage. */
public final class RuntimeInstaller {
    public interface ProgressListener {
        void onProgress(String stage, long current, long total);
    }

    private RuntimeInstaller() {}

    public static File install(Context context, RuntimeCatalog.PackageEntry entry) throws Exception {
        return install(context, entry, null);
    }

    public static File install(Context context, RuntimeCatalog.PackageEntry entry,
                               ProgressListener progress) throws Exception {
        if (entry == null || !WineRuntimeManager.RUNTIME_ID.equals(entry.id)) {
            throw new IllegalArgumentException("Only the verified Wine 11 standalone runtime is supported.");
        }
        File existing = installedRoot(context, entry);
        if (existing != null) {
            notifyProgress(progress, "Wine 11 already installed and validated", 1, 1);
            return existing;
        }

        notifyProgress(progress, "Downloading and verifying Wine 11", 0, entry.sizeBytes);
        RuntimeManager.downloadAndVerify(context, entry,
                (downloaded, total) -> notifyProgress(progress, "Downloading and verifying Wine 11", downloaded, total));
        notifyProgress(progress, "Extracting Wine 11", 0, 0);
        File root = RuntimeManager.extractVerified(context, entry);
        boolean committed = false;
        try {
            notifyProgress(progress, "Validating Wine 11 manifest and executables", 0, 0);
            if (!WineRuntimeManager.isValidRoot(root, entry.version)) {
                throw new IllegalStateException("Wine 11 package manifest, wine64 or wineboot validation failed.");
            }
            File marker = new File(root, ".mobox-installed");
            try (java.io.FileOutputStream out = new java.io.FileOutputStream(marker, false)) {
                out.write("mobox-runtime-installed-v1\n".getBytes(java.nio.charset.StandardCharsets.UTF_8));
                out.getFD().sync();
            }
            if (!WineRuntimeManager.isValidRoot(root, entry.version) || !marker.isFile()) {
                throw new IllegalStateException("Wine 11 installation did not pass its final validation.");
            }
            committed = true;
            RuntimeManager.deleteVerifiedArchive(context, entry);
            notifyProgress(progress, "Wine 11 runtime ready", 1, 1);
            return root;
        } finally {
            if (!committed) deleteTree(root);
        }
    }

    private static File installedRoot(Context context, RuntimeCatalog.PackageEntry entry) {
        File root = new File(new File(new File(new File(context.getFilesDir(), "runtimes"),
                entry.id), entry.version), "root");
        return new File(root, ".mobox-installed").isFile()
                && WineRuntimeManager.isValidRoot(root, entry.version) ? root : null;
    }

    public static boolean isInstalled(Context context, RuntimeCatalog.PackageEntry entry) {
        return entry != null && WineRuntimeManager.RUNTIME_ID.equals(entry.id)
                && installedRoot(context, entry) != null;
    }

    private static void notifyProgress(ProgressListener listener, String stage, long current, long total) {
        if (listener != null) listener.onProgress(stage, current, total);
    }

    private static void deleteTree(File file) {
        if (file == null || !file.exists()) return;
        File[] children = file.listFiles();
        if (children != null) for (File child : children) deleteTree(child);
        file.delete();
    }
}
