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
        SystemCoreManager.Report core=SystemCoreManager.inspect(context);
        boolean proot=core.ready && ElfBinaryInspector.isAarch64Executable(
                new File(SystemCoreManager.root(context),"bin/proot"));
        boolean box64=core.ready && ElfBinaryInspector.isAarch64Executable(
                new File(SystemCoreManager.root(context),"linux-rootfs/usr/local/bin/box64"));
        File wineFile=WineRuntimeManager.wine64(context);
        boolean wine=wineFile!=null && ElfBinaryInspector.isElf64(wineFile,ElfBinaryInspector.EM_X86_64);
        String detail=(bridge?"JNI diagnostics bridge loaded ("+NativeEngine.buildId()+"); ":"JNI bridge unavailable; ")
                +(core.ready?core.detail+"; ":"System Core unavailable: "+core.detail+"; ")
                +(proot?"Android ARM64 PRoot ELF valid; ":"Android ARM64 PRoot ELF missing/invalid; ")
                +(box64?"glibc AArch64 Box64 ELF valid; ":"glibc AArch64 Box64 ELF missing/invalid; ")
                +(wine?"separately installed Wine runtime ELF valid; ":"Wine 11 runtime not installed or invalid; ")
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
