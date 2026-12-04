package com.suisuisui.moboxnative;

import android.content.Context;
import java.io.File;

/**
 * Transaction-like installer for a catalogued runtime. A package is not considered
 * installed until download digest verification, extraction, and layout validation pass.
 */
public final class RuntimeInstaller {
    private RuntimeInstaller() {}

    public static File install(Context context, RuntimeCatalog.PackageEntry entry) throws Exception {
        File archive=RuntimeManager.downloadAndVerify(context,entry);
        File root=RuntimeManager.extractVerified(context,entry);
        if (WineRuntimeManager.RUNTIME_ID.equals(entry.id)) {
            File wine=new File(root,"usr/lib/wine/wine64");
            File manifest=new File(root,"mobox-runtime.json");
            if (!manifest.isFile() || !ElfBinaryInspector.isWineExecutable(wine))
                throw new IllegalStateException("Wine runtime layout or ELF validation failed");
        }
        if (RuntimeBundle.RUNTIME_ID.equals(entry.id)) {
            RuntimeBundle bundle=RuntimeBundle.find(context);
            if (bundle==null || !bundle.root().getCanonicalFile().equals(root.getCanonicalFile())) {
                throw new IllegalStateException("Composite runtime layout validation failed");
            }
            if (!ElfBinaryInspector.isAarch64Executable(bundle.proot())
                    || !ElfBinaryInspector.isAarch64Executable(bundle.box64())
                    || !ElfBinaryInspector.isWineExecutable(bundle.wine64())) {
                throw new IllegalStateException("Runtime ELF architecture validation failed");
            }
        }
        File marker=new File(root,".mobox-installed");
        if (!marker.createNewFile() && !marker.isFile())
            throw new IllegalStateException("Cannot finalize runtime installation");
        return root;
    }

    public static boolean isInstalled(Context context, RuntimeCatalog.PackageEntry entry) {
        File root=new File(new File(new File(new File(context.getFilesDir(),"runtimes"),entry.id),entry.version),"root");
        return new File(root,".mobox-installed").isFile();
    }
}
