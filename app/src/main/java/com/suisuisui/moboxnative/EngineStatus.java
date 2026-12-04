package com.suisuisui.moboxnative;

import android.content.Context;

/**
 * Structural preflight for the Java ProcessBuilder -> PRoot -> Box64 -> Wine path.
 * This is not proof that a Windows program or game will run successfully.
 */
public final class EngineStatus {
    private EngineStatus() {}

    public static final class Report {
        /** Optional native diagnostics bridge; not required by the Java launcher. */
        public final boolean bridgePresent;
        public final boolean prootPresent;
        public final boolean box64Present;
        public final boolean winePresent;
        /** Wineboot is required to create a real prefix before desktop/game launch. */
        public final boolean winebootPresent;
        /** True only when all runtime files and directories needed by the Java path exist. */
        public final boolean launcherSupported;
        public final String detail;

        Report(boolean bridge, boolean proot, boolean box64, boolean wine,
               boolean wineboot, boolean launcher, String detail) {
            this.bridgePresent = bridge;
            this.prootPresent = proot;
            this.box64Present = box64;
            this.winePresent = wine;
            this.winebootPresent = wineboot;
            this.launcherSupported = launcher;
            this.detail = detail;
        }

        /**
         * Confirms that a launch attempt can be made with the Java process path.
         * It does not certify dynamic linking, Wine initialization, GPU support, or game compatibility.
         */
        public boolean ready() {
            return prootPresent && box64Present && winePresent && winebootPresent && launcherSupported;
        }
    }

    public static Report inspect(Context context) {
        String buildId = "";
        boolean bridge = false;
        try {
            bridge = NativeEngine.isLoaded()
                    && "arm64-v8a".equals(NativeEngine.targetAbi());
            if (bridge) {
                buildId = NativeEngine.buildId();
                bridge = !buildId.isEmpty();
            }
        } catch (LinkageError | RuntimeException ignored) {
            // Native diagnostics are optional; the Java launcher does not depend on JNI.
            bridge = false;
        }

        RuntimeBundle bundle = RuntimeBundle.find(context);
        boolean proot = bundle != null
                && bundle.proot().isFile()
                && bundle.proot().canRead()
                && bundle.proot().canExecute()
                && ElfBinaryInspector.isAarch64Executable(bundle.proot());
        boolean box64 = bundle != null
                && bundle.box64().isFile()
                && bundle.box64().canRead()
                && bundle.box64().canExecute()
                && ElfBinaryInspector.isAarch64Executable(bundle.box64());
        boolean wine = bundle != null
                && bundle.wine64().isFile()
                && bundle.wine64().canRead()
                && bundle.wine64().canExecute()
                && ElfBinaryInspector.isWineExecutable(bundle.wine64());
        boolean wineboot = bundle != null
                && bundle.wineboot().isFile()
                && bundle.wineboot().canRead()
                && ElfBinaryInspector.isPeX64Executable(bundle.wineboot());

        boolean launcher = bundle != null
                && bundle.linuxRoot().isDirectory()
                && bundle.wineRoot().isDirectory()
                && proot && box64 && wine && wineboot;

        String detail = (bridge
                ? "Optional JNI diagnostics bridge loaded (" + buildId + "); "
                : "Optional JNI diagnostics bridge unavailable (not required by the Java launcher); ")
                + (bundle == null
                    ? "complete composite runtime package missing; "
                    : "composite runtime layout found; ")
                + (proot ? "Android ARM64 PRoot ELF and execute permission valid; "
                         : "Android ARM64 PRoot missing, invalid, or not executable; ")
                + (box64 ? "Android/Bionic AArch64 Box64 ELF and execute permission valid; "
                         : "Android/Bionic AArch64 Box64 missing, invalid, or not executable; ")
                + (wine ? "Wine ELF and execute permission valid; "
                        : "Wine executable missing, invalid, or not executable; ")
                + (wineboot ? "Wineboot PE32+ x86_64 launcher valid; "
                            : "Wineboot PE32+ x86_64 launcher missing or invalid; ")
                + (launcher
                    ? "Java ProcessBuilder launch prerequisites are present; actual process and game execution still require device testing."
                    : "Java ProcessBuilder launch prerequisites are incomplete.");

        return new Report(bridge, proot, box64, wine, wineboot, launcher, detail);
    }

    public static boolean isAvailable(Context context) {
        return inspect(context).ready();
    }

    /** @deprecated Use isAvailable(Context) so the installed runtime is checked. */
    @Deprecated
    public static boolean isAvailable() {
        return false;
    }

    public static String message() {
        return "The Java ProcessBuilder launcher requires valid executable PRoot, Box64, Wine and Wineboot runtime files.";
    }
}
