package com.suisuisui.moboxnative;

import android.content.Context;
import java.io.File;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.TimeUnit;

/** Initializes and tracks a real Wine prefix using Wine 11's wineboot command. */
public final class WinePrefixManager {
    private WinePrefixManager() {}

    public static final String STATE_PENDING="pending_wine_initialization";
    public static final String STATE_READY="ready";
    private static final long INITIALIZATION_TIMEOUT_SECONDS=180;

    public static File prefixDirectory(Context context,ContainerConfig config) throws Exception {
        File base=new File(new File(context.getFilesDir(),"containers"),config.id).getCanonicalFile();
        File prefix=new File(base,"prefix").getCanonicalFile();
        if(!prefix.getParentFile().equals(base) || !prefix.isDirectory())
            throw new IllegalArgumentException("Container prefix workspace is missing");
        return prefix;
    }

    public static String getState(Context context,ContainerConfig config) throws Exception {
        File marker=new File(prefixDirectory(context,config),".wine-prefix-ready");
        return marker.isFile()?STATE_READY:STATE_PENDING;
    }

    /** Runs Box64 -> Wine 11 -> wineboot -u and verifies the registry hive before marking ready. */
    public static synchronized void initialize(Context context,ContainerConfig config) throws Exception {
        if(config==null) throw new IllegalArgumentException("Container is required");
        if(!RuntimeBundle.RUNTIME_ID.equals(config.runtimeId))
            throw new IllegalStateException("Assign the verified Wine 11 runtime before initializing a prefix");
        File prefix=prefixDirectory(context,config);
        if(STATE_READY.equals(getState(context,config))) return;

        RuntimeBundle bundle=RuntimeBundle.find(context);
        if(bundle==null || !bundle.proot().canExecute() || !bundle.box64().canExecute()
                || !bundle.wine64().isFile())
            throw new IllegalStateException("Verified PRoot, Box64 and Wine 11 runtime files are required");

        File logs=new File(prefix.getParentFile(),"logs");
        if(!logs.isDirectory() && !logs.mkdirs())
            throw new IllegalStateException("Cannot create container log directory");
        File log=new File(logs,"wineboot-init.log");

        List<String> args=Arrays.asList("wineboot","-u");
        Process process=WineProcessSupervisor.startWineCommand(context,config,args,log);
        boolean finished;
        try {
            finished=process.waitFor(INITIALIZATION_TIMEOUT_SECONDS,TimeUnit.SECONDS);
        } catch(InterruptedException interrupted) {
            ProcessTreeTerminator.terminate(process, 750L);
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Wine prefix initialization was interrupted",interrupted);
        }
        if(!finished) {
            ProcessTreeTerminator.terminate(process, 750L);
            throw new IllegalStateException("Wine prefix initialization timed out; log: "+log.getAbsolutePath());
        }
        if(process.exitValue()!=0)
            throw new IllegalStateException("wineboot exited with code "+process.exitValue()
                    +"; log: "+log.getAbsolutePath());
        if(!new File(prefix,"system.reg").isFile())
            throw new IllegalStateException("wineboot finished without creating system.reg; log: "+log.getAbsolutePath());

        markReadyForNativeInitializer(prefix);
    }

    static void markReadyForNativeInitializer(File prefix) throws Exception {
        File marker=new File(prefix,".wine-prefix-ready");
        try(java.io.FileOutputStream out=new java.io.FileOutputStream(marker,false)) {
            out.write("wine-prefix-v1\n".getBytes(java.nio.charset.StandardCharsets.UTF_8));
            out.getFD().sync();
        }
    }
}
