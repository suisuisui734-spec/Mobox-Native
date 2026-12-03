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
        RuntimeBundle bundle=RuntimeBundle.find(context);
        boolean proot=bundle!=null && ElfBinaryInspector.isAarch64Executable(bundle.proot());
        boolean box64=bundle!=null && ElfBinaryInspector.isAarch64Executable(bundle.box64());
        boolean wine=bundle!=null && ElfBinaryInspector.isWineExecutable(bundle.wine64());
        String detail=(bridge?"JNI diagnostics bridge loaded ("+NativeEngine.buildId()+"); ":"JNI bridge unavailable; ")
                +(bundle==null?"complete composite runtime package missing; ":"composite runtime layout found; ")
                +(proot?"Android ARM64 PRoot ELF valid; ":"Android ARM64 PRoot ELF missing/invalid; ")
                +(box64?"glibc AArch64 Box64 ELF valid; ":"glibc AArch64 Box64 ELF missing/invalid; ")
                +(wine?"Wine x86_64 ELF valid; ":"Wine x86_64 ELF missing/invalid; ")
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
