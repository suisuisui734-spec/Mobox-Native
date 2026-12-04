package com.suisuisui.moboxnative;

import android.content.Context;
import org.json.JSONObject;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/** App-private container metadata and isolated prefix directories. */
public final class ContainerManager {
    private static final String ROOT_NAME="containers";
    private ContainerManager() {}

    private static File root(Context c) {
        File root=new File(c.getFilesDir(),ROOT_NAME);
        if (!root.exists() && !root.mkdirs()) throw new IllegalStateException("Cannot create container storage");
        return root;
    }
    private static File configFile(File dir) { return new File(dir,"container.json"); }

    public static synchronized ContainerConfig create(Context c,String name) throws Exception {
        return create(c, name, 1280, 720, "auto", Box64PresetConfig.PERFORMANCE);
    }

    /** Creates a container using the values selected in the Winlator-style setup screen. */
    public static synchronized ContainerConfig create(Context c, String name,
                                                       int width, int height,
                                                       String graphicsBackend,
                                                       String box64Preset) throws Exception {
        String id=UUID.randomUUID().toString();
        ContainerConfig cfg=new ContainerConfig(id,name,
                RuntimeBundle.find(c)!=null?RuntimeBundle.RUNTIME_ID:"",
                graphicsBackend,width,height,box64Preset,"");
        File dir=new File(root(c),id);
        if (!dir.mkdir()) throw new IllegalStateException("Cannot create container directory");
        boolean ok=false;
        try {
            File prefix=new File(dir,"prefix");
            if (!prefix.mkdir()) throw new IllegalStateException("Cannot create prefix directory");
            // This is an empty prefix workspace, not an initialized Wine prefix.
            writeConfig(configFile(dir),cfg);
            ok=true;
            return cfg;
        } finally { if (!ok) deleteTree(dir); }
    }

    /** Reopens a persisted container by its validated identifier. */
    public static synchronized ContainerConfig open(Context c,String id) throws Exception {
        if(id==null || !id.matches("[a-f0-9-]{36}"))
            throw new IllegalArgumentException("Invalid container ID");
        for(ContainerConfig cfg:list(c)) if(cfg.id.equals(id)) return cfg;
        throw new IllegalArgumentException("Container does not exist");
    }

    public static synchronized List<ContainerConfig> list(Context c) throws Exception {
        File[] dirs=root(c).listFiles(File::isDirectory);
        List<ContainerConfig> result=new ArrayList<>();
        if (dirs==null) return result;
        for(File dir:dirs) {
            File f=configFile(dir);
            if (!f.isFile()) continue;
            try(FileInputStream in=new FileInputStream(f)) {
                byte[] b=new byte[(int)Math.min(f.length(),65536)];
                int n=in.read(b);
                if(n>0) result.add(ContainerConfig.fromJson(new JSONObject(
                    new String(b,0,n,StandardCharsets.UTF_8))));
            }
        }
        Collections.sort(result,Comparator.comparing(x->x.name.toLowerCase(java.util.Locale.ROOT)));
        return result;
    }

    public static synchronized ContainerConfig assignFullRuntime(Context c,ContainerConfig cfg) throws Exception {
        RuntimeBundle bundle=RuntimeBundle.find(c);
        if(bundle==null) throw new IllegalStateException("Verified mobox-native-full runtime is not installed");
        ContainerConfig updated=cfg.withRuntime(RuntimeBundle.RUNTIME_ID);
        update(c,updated);
        return updated;
    }

    public static synchronized void update(Context c,ContainerConfig cfg) throws Exception {
        File dir=new File(root(c),cfg.id);
        if (!dir.isDirectory() || !dir.getCanonicalFile().getParentFile().equals(root(c).getCanonicalFile()))
            throw new IllegalArgumentException("Container does not exist");
        writeConfig(configFile(dir),cfg);
    }

    public static synchronized boolean delete(Context c,String id) throws Exception {
        if(id==null || !id.matches("[a-f0-9-]{36}")) throw new IllegalArgumentException("Invalid container ID");
        File base=root(c).getCanonicalFile();
        File target=new File(base,id).getCanonicalFile();
        if(!target.getParentFile().equals(base)) throw new SecurityException("Invalid container path");
        if(!target.exists()) return false;
        return deleteTree(target);
    }

    private static void writeConfig(File file,ContainerConfig cfg) throws Exception {
        File tmp=new File(file.getParentFile(),"container.json.tmp");
        byte[] data=cfg.toJson().toString(2).getBytes(StandardCharsets.UTF_8);
        try(FileOutputStream out=new FileOutputStream(tmp)) { out.write(data); out.getFD().sync(); }
        if(file.exists() && !file.delete()) throw new IllegalStateException("Cannot replace container config");
        if(!tmp.renameTo(file)) throw new IllegalStateException("Cannot commit container config");
    }

    private static boolean deleteTree(File f) {
        File[] children=f.listFiles();
        if(children!=null) for(File child:children) if(!deleteTree(child)) return false;
        return !f.exists() || f.delete();
    }
}
