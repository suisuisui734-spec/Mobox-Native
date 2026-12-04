package com.suisuisui.moboxnative;

import android.content.Context;
import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

/**
 * Starts a Wine process inside the ARM64 Box64 guest using PRoot bind mounts.
 * Prefix creation and physical-device compatibility remain separate validation gates.
 */
public final class WineProcessSupervisor {
    private WineProcessSupervisor() {}

    static List<String> buildGuestCommand(String guestExecutable) {
        if(guestExecutable==null || !guestExecutable.startsWith("/container/")
                || guestExecutable.contains("/../") || guestExecutable.endsWith("/..")
                || guestExecutable.indexOf('\\0')>=0)
            throw new IllegalArgumentException("Windows executable must be inside the container");
        return new ArrayList<>(Arrays.asList(
                "/usr/local/bin/box64",
                "/wine-rootfs/usr/lib/wine/wine64",
                guestExecutable));
    }

    public static Process start(Context context,ContainerConfig container,File executable) throws Exception {
        if(container==null) throw new IllegalArgumentException("Container is required");
        if(!RuntimeBundle.RUNTIME_ID.equals(container.runtimeId))
            throw new IllegalStateException("Container is not assigned to the Wine 11 composite runtime");
        if(executable==null || !executable.isFile()
                || !executable.getName().toLowerCase(java.util.Locale.ROOT).endsWith(".exe"))
            throw new IllegalArgumentException("Select a Windows .exe file");

        File containersRoot=new File(context.getFilesDir(),"containers").getCanonicalFile();
        File containerRoot=new File(containersRoot,container.id).getCanonicalFile();
        if(!containerRoot.getParentFile().equals(containersRoot) || !containerRoot.isDirectory())
            throw new SecurityException("Invalid container directory");
        File canonicalExecutable=executable.getCanonicalFile();
        if(!canonicalExecutable.toPath().startsWith(containerRoot.toPath()))
            throw new SecurityException("Game executable must be stored inside this container");

        if(!WinePrefixManager.STATE_READY.equals(WinePrefixManager.getState(context,container)))
            throw new IllegalStateException("Wine prefix has not been initialized");

        RuntimeBundle bundle=RuntimeBundle.find(context);
        if(bundle==null) throw new IllegalStateException("Verified composite runtime is not installed");
        if(!bundle.proot().canExecute() || !bundle.box64().canExecute() || !bundle.wine64().isFile())
            throw new IllegalStateException("Runtime executables are missing or not executable");

        String relative=containerRoot.toPath().relativize(canonicalExecutable.toPath())
                .toString().replace(File.separatorChar,'/');
        String guestExecutable="/container/"+relative;
        List<PRootLauncher.BindMount> binds=Arrays.asList(
                new PRootLauncher.BindMount(bundle.wineRoot(),"/wine-rootfs"),
                new PRootLauncher.BindMount(containerRoot,"/container"));
        List<String> command=PRootLauncher.buildCommand(bundle.proot(),bundle.linuxRoot(),
                "/container",binds,buildGuestCommand(guestExecutable));

        ProcessBuilder builder=new ProcessBuilder(command).redirectErrorStream(true);
        Map<String,String> env=builder.environment();
        env.put("HOME","/container/home");
        env.put("PATH","/wine-rootfs/usr/bin:/usr/bin:/bin");
        env.put("WINEPREFIX","/container/prefix");
        env.put("WINEARCH","win64");
        env.put("WINEDEBUG","-all");
        env.put("BOX64_LOG","0");
        env.put("BOX64_DYNAREC","1");
        env.put("BOX64_LD_LIBRARY_PATH",
                "/wine-rootfs/lib/x86_64-linux-gnu:/wine-rootfs/usr/lib/x86_64-linux-gnu"
                +":/wine-rootfs/usr/lib/wine/x86_64-unix:/wine-rootfs/usr/lib/wine");
        return builder.start();
    }
}
