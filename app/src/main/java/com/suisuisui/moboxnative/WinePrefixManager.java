package com.suisuisui.moboxnative;

import android.content.Context;
import java.io.File;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;

/**
 * Prefix lifecycle gate. A directory created by ContainerManager is only a workspace;
 * it becomes a Wine prefix only after a real engine bridge successfully initializes it.
 */
public final class WinePrefixManager {
    private WinePrefixManager() {}

    public static final String STATE_PENDING="pending_wine_initialization";
    public static final String STATE_READY="ready";

    public static File prefixDirectory(Context context, ContainerConfig config) throws Exception {
        File base=new File(new File(context.getFilesDir(),"containers"),config.id).getCanonicalFile();
        File prefix=new File(base,"prefix").getCanonicalFile();
        if(!prefix.getParentFile().equals(base) || !prefix.isDirectory())
            throw new IllegalArgumentException("Container prefix workspace is missing");
        return prefix;
    }

    public static String getState(Context context, ContainerConfig config) throws Exception {
        File marker=new File(prefixDirectory(context,config),".wine-prefix-ready");
        return marker.isFile()?STATE_READY:STATE_PENDING;
    }

    /**
     * Fails closed until a JNI initializer is actually shipped. Does not create a fake
     * system.reg or claim that an empty directory is a valid Wine prefix.
     */
    public static void initialize(Context context, ContainerConfig config) throws Exception {
        EngineStatus.Report report=EngineStatus.inspect(context);
        if(!report.ready())
            throw new IllegalStateException("Cannot initialize Wine prefix: "+report.detail);
        throw new IllegalStateException("Native Wine prefix initializer is not implemented in this build.");
    }

    static void markReadyForNativeInitializer(File prefix) throws Exception {
        File marker=new File(prefix,".wine-prefix-ready");
        try(FileOutputStream out=new FileOutputStream(marker,false)) {
            out.write("wine-prefix-v1\n".getBytes(StandardCharsets.UTF_8));
            out.getFD().sync();
        }
    }
}
