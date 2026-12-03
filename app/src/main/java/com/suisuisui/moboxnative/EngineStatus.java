package com.suisuisui.moboxnative;

import android.content.Context;
import java.io.File;

/** Runtime capability gate. Never reports readiness based on downloaded archives alone. */
public final class EngineStatus {
    private EngineStatus() {}

    public static final class Report {
        public final boolean bridgePresent;
        public final boolean box64Present;
        public final boolean winePresent;
        public final String detail;
        Report(boolean bridge, boolean box64, boolean wine, String detail) {
            this.bridgePresent=bridge; this.box64Present=box64; this.winePresent=wine; this.detail=detail;
        }
        public boolean ready() { return bridgePresent && box64Present && winePresent; }
    }

    public static Report inspect(Context context) {
        File libDir=new File(context.getApplicationInfo().nativeLibraryDir);
        boolean bridge=new File(libDir,"libmobox_engine.so").isFile();
        boolean box64=false, wine=false;
        File runtimes=new File(context.getFilesDir(),"runtimes");
        File[] packages=runtimes.listFiles(File::isDirectory);
        if(packages!=null) {
            for(File pkg:packages) {
                File[] versions=pkg.listFiles(File::isDirectory);
                if(versions==null) continue;
                for(File version:versions) {
                    File root=new File(version,"root");
                    box64 |= hasAarch64(root,"usr/bin/box64")
                            || hasAarch64(root,"bin/box64");
                    wine |= hasWine(root,"usr/bin/wine")
                            || hasWine(root,"usr/bin/wine64")
                            || hasWine(root,"bin/wine");
                }
            }
        }
        String detail=(bridge?"JNI bridge file found; ":"JNI bridge missing; ")
                +(box64?"valid AArch64 Box64 ELF found; ":"valid AArch64 Box64 ELF missing; ")
                +(wine?"valid 64-bit Wine ELF found.":"valid 64-bit Wine ELF missing.");
        return new Report(bridge,box64,wine,detail);
    }

    private static boolean hasAarch64(File root,String relative) {
        return ElfBinaryInspector.isAarch64Executable(new File(root,relative));
    }

    private static boolean hasWine(File root,String relative) {
        return ElfBinaryInspector.isWineExecutable(new File(root,relative));
    }

    public static boolean isAvailable(Context context) { return inspect(context).ready(); }

    /** Retained for older call sites; engine availability requires a Context probe. */
    @Deprecated public static boolean isAvailable() { return false; }

    public static String message() {
        return "Wine/Box64 execution is disabled until the native bridge and verified runtime payloads are installed.";
    }
}
