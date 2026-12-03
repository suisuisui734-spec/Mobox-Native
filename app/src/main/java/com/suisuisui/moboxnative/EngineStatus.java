package com.suisuisui.moboxnative;

/** Explicit capability boundary until the native compatibility engine is integrated. */
public final class EngineStatus {
    private EngineStatus() {}
    public static boolean isAvailable() {
        return false;
    }
    public static String message() {
        return "Native Mobox/Wine/Box64 engine is not integrated in this build.";
    }
}
