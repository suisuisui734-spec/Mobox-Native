package com.suisuisui.moboxnative;

import android.content.Context;
import java.io.File;

/**
 * Transaction-like installer for a catalogued runtime. A package is not considered
 * installed until download digest verification, extraction, and layout validation pass.
 */
public final class RuntimeInstaller {
    public interface ProgressListener {
        void onProgress(String stage, long current, long total);
    }

    private RuntimeInstaller() {}

    public static File install(Context context, RuntimeCatalog.PackageEntry entry) throws Exception {
        return install(context,entry,null);
    }

    public static File install(Context context, RuntimeCatalog.PackageEntry entry,
                               ProgressListener progress) throws Exception {
        notifyProgress(progress,"Downloading and verifying",0,entry.sizeBytes);
        File archive=RuntimeManager.downloadAndVerify(context,entry,
                (downloaded,total)->notifyProgress(progress,"Downloading and verifying",downloaded,total));
        notifyProgress(progress,"Extracting runtime",0,0);
        File root=RuntimeManager.extractVerified(context,entry);
        if (RuntimeBundle.RUNTIME_ID.equals(entry.id)) {
            notifyProgress(progress,"Validating runtime files",0,0);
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
        notifyProgress(progress,"Installation complete",1,1);
        return root;
    }

    public static File installBundled(Context context, RuntimeCatalog.PackageEntry entry,
                                      java.io.InputStream asset, ProgressListener progress) throws Exception {
        RuntimeBundle existingBundle=RuntimeBundle.find(context);
        if(existingBundle!=null) {
            if(asset!=null) try{asset.close();}catch(Exception ignored){}
            if(!ElfBinaryInspector.isAarch64Executable(existingBundle.proot())
                    || !ElfBinaryInspector.isAarch64Executable(existingBundle.box64())
                    || !ElfBinaryInspector.isWineExecutable(existingBundle.wine64()))
                throw new IllegalStateException("Existing runtime ELF validation failed");
            File marker=new File(existingBundle.root(),".mobox-installed");
            if(!marker.exists() && !marker.createNewFile())
                throw new IllegalStateException("Cannot mark existing runtime as installed");
            notifyProgress(progress,"Existing runtime verified; no extraction needed",1,1);
            return existingBundle.root();
        }
        if(isInstalled(context,entry)) {
            File existing=new File(new File(new File(new File(context.getFilesDir(),"runtimes"),entry.id),entry.version),"root");
            notifyProgress(progress,"Runtime already installed",1,1);
            return existing;
        }
        notifyProgress(progress,"Copying and verifying bundled runtime",0,entry.sizeBytes);
        RuntimeManager.importBundledAndVerify(context,entry,asset,
                (current,total)->notifyProgress(progress,"Copying and verifying bundled runtime",current,total));
        notifyProgress(progress,"Extracting runtime files",0,0);
        File root=RuntimeManager.extractVerified(context,entry);
        if(RuntimeBundle.RUNTIME_ID.equals(entry.id)) {
            notifyProgress(progress,"Validating Wine 11, Box64 and PRoot",0,0);
            RuntimeBundle bundle=RuntimeBundle.find(context);
            if(bundle==null || !bundle.root().getCanonicalFile().equals(root.getCanonicalFile()))
                throw new IllegalStateException("Bundled runtime layout validation failed");
            if(!ElfBinaryInspector.isAarch64Executable(bundle.proot())
                    || !ElfBinaryInspector.isAarch64Executable(bundle.box64())
                    || !ElfBinaryInspector.isWineExecutable(bundle.wine64()))
                throw new IllegalStateException("Bundled runtime ELF validation failed");
        }
        File marker=new File(root,".mobox-installed");
        if(!marker.createNewFile() && !marker.isFile())
            throw new IllegalStateException("Cannot finalize bundled runtime installation");
        RuntimeManager.deleteVerifiedArchive(context,entry);
        notifyProgress(progress,"Runtime ready",1,1);
        return root;
    }

    private static void notifyProgress(ProgressListener listener,String stage,long current,long total) {
        if(listener!=null) listener.onProgress(stage,current,total);
    }

    public static boolean isInstalled(Context context, RuntimeCatalog.PackageEntry entry) {
        File root=new File(new File(new File(new File(context.getFilesDir(),"runtimes"),entry.id),entry.version),"root");
        if (!new File(root,".mobox-installed").isFile()) return false;
        if (RuntimeBundle.RUNTIME_ID.equals(entry.id)) {
            RuntimeBundle bundle=RuntimeBundle.find(context);
            if (bundle==null) return false;
            try {
                return bundle.root().getCanonicalFile().equals(root.getCanonicalFile())
                        && ElfBinaryInspector.isAarch64Executable(bundle.proot())
                        && ElfBinaryInspector.isAarch64Executable(bundle.box64())
                        && ElfBinaryInspector.isWineExecutable(bundle.wine64())
                        && ElfBinaryInspector.isPeX64Executable(bundle.wineboot());
            } catch (java.io.IOException ignored) {
                return false;
            }
        }
        return true;
    }
}
