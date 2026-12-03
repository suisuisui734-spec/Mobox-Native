package com.suisuisui.moboxnative;

import android.content.Context;
import java.io.File;

/** Runtime gate: a diagnostic JNI bridge is not a Windows execution engine. */
public final class EngineStatus {
    private EngineStatus() {}

    public static final class Report {
        public final boolean bridgePresent, prootPresent, box64Present, winePresent, launcherSupported;
        public final String detail;
        Report(boolean bridge, boolean proot, boolean box64, boolean wine, boolean launcher, String detail) {
            this.bridgePresent=bridge; this.prootPresent=proot; this.box64Present=box64; this.winePresent=wine;
            this.launcherSupported=launcher; this.detail=detail;
        }
        public boolean ready() {
            return bridgePresent && prootPresent && box64Present && winePresent && launcherSupported;
        }
    }

    public static Report inspect(Context context) {
        boolean bridge=NativeEngine.isLoaded()
                && "arm64-v8a".equals(NativeEngine.targetAbi())
                && !NativeEngine.buildId().isEmpty();
        boolean launcher=NativeEngine.windowsLaunchSupported();
        boolean proot=false, box64=false, wine=false;
        File runtimes=new File(context.getFilesDir(),"runtimes");
        File[] packages=runtimes.listFiles(File::isDirectory);
        if(packages!=null) for(File pkg:packages) {
            File[] versions=pkg.listFiles(File::isDirectory);
            if(versions==null) continue;
            for(File version:versions) {
                File root=new File(version,"root");
                proot |= hasAarch64(root,"bin/proot") || hasAarch64(root,"usr/bin/proot");
                box64 |= hasAarch64(root,"usr/bin/box64") || hasAarch64(root,"usr/local/bin/box64") || hasAarch64(root,"bin/box64");
                wine |= hasWine(root,"usr/bin/wine") || hasWine(root,"usr/bin/wine64")
                        || hasWine(root,"bin/wine");
            }
        }
        String detail=(bridge?"JNI diagnostics bridge loaded ("+NativeEngine.buildId()+"); ":"JNI bridge unavailable; ")
                +(proot?"valid Android ARM64 PRoot ELF found; ":"Android ARM64 PRoot ELF missing; ")
                +(box64?"valid AArch64 Box64 ELF found; ":"valid AArch64 Box64 ELF missing; ")
                +(wine?"valid 64-bit Wine ELF found; ":"valid 64-bit Wine ELF missing; ")
                +(launcher?"Windows launcher available.":"Windows launcher not implemented.");
        return new Report(bridge,proot,box64,wine,launcher,detail);
    }

    private static boolean hasAarch64(File root,String relative) {
        return ElfBinaryInspector.isAarch64Executable(new File(root,relative));
    }
    private static boolean hasWine(File root,String relative) {
        return ElfBinaryInspector.isWineExecutable(new File(root,relative));
    }
    public static boolean isAvailable(Context context) { return inspect(context).ready(); }
    @Deprecated public static boolean isAvailable() { return false; }
    public static String message() {
        return "JNI diagnostics is available, but Wine/Box64 process launching is not implemented.";
    }
}
