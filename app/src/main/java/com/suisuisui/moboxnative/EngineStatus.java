package com.suisuisui.moboxnative;

import android.content.Context;
import java.io.File;

/** Runtime capability gate. Never reports engine readiness based on downloaded archives alone. */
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
        // Runtime catalog is intentionally empty until upstream binaries are sourced,
        // license-audited, pinned and validated for the target ABI.
        boolean box64=false, wine=false;
        File runtimes=new File(context.getFilesDir(),"runtimes");
        File[] packages=runtimes.listFiles(File::isDirectory);
        if(packages!=null) {
            for(File pkg:packages) {
                File[] versions=pkg.listFiles(File::isDirectory);
                if(versions==null) continue;
                for(File version:versions) {
                    File root=new File(version,"root");
                    box64 |= new File(root,"usr/bin/box64").isFile()
                            || new File(root,"bin/box64").isFile();
                    wine |= new File(root,"usr/bin/wine").isFile()
                            || new File(root,"usr/bin/wine64").isFile()
                            || new File(root,"bin/wine").isFile();
                }
            }
        }
        String detail=(bridge?"JNI bridge found; ":"JNI bridge missing; ")
                +(box64?"Box64 payload found; ":"Box64 payload missing; ")
                +(wine?"Wine payload found.":"Wine payload missing.");
        return new Report(bridge,box64,wine,detail);
    }

    public static boolean isAvailable(Context context) { return inspect(context).ready(); }

    /** Retained for older call sites; the engine is not assumed available without a Context probe. */
    @Deprecated public static boolean isAvailable() { return false; }

    public static String message() {
        return "Wine/Box64 execution is disabled until the native bridge and verified runtime payloads are installed.";
    }
}
