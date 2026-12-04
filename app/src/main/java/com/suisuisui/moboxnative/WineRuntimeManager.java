package com.suisuisui.moboxnative;

import android.content.Context;
import java.io.File;
import java.util.Arrays;
import java.util.Comparator;

/** Locates a separately installed Wine 11 userspace inside the app-private runtime store. */
public final class WineRuntimeManager {
    public static final String RUNTIME_ID="wine11-wow64";
    private WineRuntimeManager() {}

    public static File find(Context context) {
        File versions=new File(new File(new File(context.getFilesDir(),"runtimes"),RUNTIME_ID),"");
        File[] dirs=versions.listFiles(File::isDirectory);
        if(dirs==null) return null;
        Arrays.sort(dirs,Comparator.comparing(File::getName).reversed());
        for(File version:dirs) {
            File root=new File(version,"root");
            File wine=new File(root,"usr/lib/wine/wine64");
            if(new File(root,".mobox-installed").isFile()
                    && ElfBinaryInspector.isElf64(wine,ElfBinaryInspector.EM_X86_64)) return root;
        }
        return null;
    }

    public static File wine64(Context context) {
        File root=find(context);
        return root==null?null:new File(root,"usr/lib/wine/wine64");
    }
}
