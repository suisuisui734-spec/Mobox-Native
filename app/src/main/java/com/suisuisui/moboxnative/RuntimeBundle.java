package com.suisuisui.moboxnative;

import android.content.Context;
import org.json.JSONObject;
import java.io.File;
import java.io.FileInputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Comparator;

/** Resolves the composite runtime layout produced by build-full-runtime.yml. */
public final class RuntimeBundle {
    public static final String RUNTIME_ID = "mobox-native-full";
    private final File root;

    private RuntimeBundle(File root) { this.root=root; }
    public File root() { return root; }
    public File proot() { return new File(root,"bin/proot"); }
    public File linuxRoot() { return new File(root,"linux-rootfs"); }
    public File wineRoot() { return new File(root,"wine-rootfs"); }
    public File box64() { return new File(linuxRoot(),"usr/local/bin/box64"); }
    public File wine64() { return new File(wineRoot(),"usr/lib/wine/wine64"); }

    public static RuntimeBundle find(Context context) {
        File versions=new File(new File(context.getFilesDir(),"runtimes"),RUNTIME_ID);
        File[] candidates=versions.listFiles(File::isDirectory);
        if(candidates==null) return null;
        Arrays.sort(candidates,Comparator.comparing(File::getName).reversed());
        for(File version:candidates) {
            RuntimeBundle bundle=new RuntimeBundle(new File(version,"root"));
            if(bundle.isCompleteLayout()) return bundle;
        }
        return null;
    }

    private boolean isCompleteLayout() {
        try {
            File manifest=new File(root,"manifest.json");
            if(!root.isDirectory() || !manifest.isFile() || manifest.length()>65536) return false;
            byte[] bytes=new byte[(int)manifest.length()];
            try(FileInputStream in=new FileInputStream(manifest)) {
                int offset=0,n;
                while(offset<bytes.length && (n=in.read(bytes,offset,bytes.length-offset))>0) offset+=n;
                if(offset!=bytes.length) return false;
            }
            JSONObject json=new JSONObject(new String(bytes,StandardCharsets.UTF_8));
            return json.optInt("schema_version",-1)==1
                    && RUNTIME_ID.equals(json.optString("runtime_id"))
                    && "arm64-v8a".equals(json.optString("target_abi"))
                    && proot().isFile() && linuxRoot().isDirectory()
                    && box64().isFile() && wineRoot().isDirectory() && wine64().isFile();
        } catch(Exception ignored) { return false; }
    }
}
