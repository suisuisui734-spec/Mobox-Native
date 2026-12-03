package com.suisuisui.moboxnative;

/** JNI diagnostics only; this build does not implement Windows process launching. */
public final class NativeEngine {
    private static final boolean LOADED;
    static {
        boolean loaded;
        try {
            System.loadLibrary("mobox_engine");
            loaded=true;
        } catch (UnsatisfiedLinkError | SecurityException error) {
            loaded=false;
        }
        LOADED=loaded;
    }

    private NativeEngine() {}

    private static native String nativeBuildId();
    private static native String nativeTargetAbi();
    private static native boolean nativeWindowsLaunchSupported();

    public static boolean isLoaded() { return LOADED; }
    public static String buildId() { return LOADED ? nativeBuildId() : ""; }
    public static String targetAbi() { return LOADED ? nativeTargetAbi() : ""; }
    public static boolean windowsLaunchSupported() {
        return LOADED && nativeWindowsLaunchSupported();
    }
}
