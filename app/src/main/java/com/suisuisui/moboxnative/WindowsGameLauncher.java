package com.suisuisui.moboxnative;

import android.content.Context;
import java.io.File;

/**
 * Fail-closed Windows launch gate. A real launch is deliberately refused until the
 * native process supervisor, Wine prefix initializer, and physical-device smoke tests
 * are implemented. This prevents the UI from reporting a false successful launch.
 */
public final class WindowsGameLauncher {
    private WindowsGameLauncher() {}

    public static void validateLaunch(Context context,ContainerConfig container,File executable)
            throws Exception {
        if (container==null) throw new IllegalArgumentException("Container is required");
        if (executable==null || !executable.isFile() || !executable.getName().toLowerCase(java.util.Locale.ROOT).endsWith(".exe"))
            throw new IllegalArgumentException("Select a Windows .exe file");
        File base=new File(new File(context.getFilesDir(),"containers"),container.id).getCanonicalFile();
        File game=executable.getCanonicalFile();
        if (!game.toPath().startsWith(base.toPath()))
            throw new SecurityException("Game executable must be stored inside this container");
        EngineStatus.Report report=EngineStatus.inspect(context);
        if (!report.ready())
            throw new IllegalStateException("Windows launch is blocked until the engine is validated: "+report.detail);
        if (!WinePrefixManager.STATE_READY.equals(WinePrefixManager.getState(context,container)))
            throw new IllegalStateException("Wine prefix has not been initialized");
        throw new IllegalStateException("Native Windows process supervision is not implemented; launch remains disabled.");
    }
}
