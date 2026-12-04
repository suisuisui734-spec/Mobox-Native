package com.suisuisui.moboxnative;

import android.content.Context;
import org.json.JSONObject;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

/**
 * Installs and validates the small, APK-bundled Linux system core.
 * The build must place system-core.tar.zst in app/src/main/assets/.
 * Wine/Proton payloads are deliberately excluded from this package.
 */
public final class SystemCoreManager {
    public static final String ASSET_NAME = "system-core.tar.zst";
    private static final String CORE_DIR = "system/core";
    private SystemCoreManager() {}

    public static final class Report {
        public final boolean ready;
        public final String detail;
        Report(boolean ready, String detail) { this.ready=ready; this.detail=detail; }
    }

    public static File root(Context context) {
        return new File(context.getFilesDir(), CORE_DIR);
    }

    public static Report inspect(Context context) {
        File root=root(context);
        if (!root.isDirectory()) return new Report(false,"Bundled System Core has not been installed.");
        try {
            JSONObject manifest=readManifest(root);
            if (manifest.optInt("schema_version",-1)!=1
                    || !"mobox-system-core".equals(manifest.optString("system_id"))
                    || !"arm64-v8a".equals(manifest.optString("target_abi")))
                return new Report(false,"System Core manifest is incompatible.");
            File proot=new File(root,"bin/proot");
            File linuxRoot=new File(root,"linux-rootfs");
            File box64=new File(linuxRoot,"usr/local/bin/box64");
            File glibcLoader=new File(linuxRoot,"lib/ld-linux-aarch64.so.1");
            if (!glibcLoader.isFile())
                return new Report(false,"ARM64 glibc dynamic loader is missing from the bundled Linux rootfs.");
            if (!ElfBinaryInspector.isAarch64Executable(proot))
                return new Report(false,"Bundled Android ARM64 PRoot is missing or invalid.");
            if (!linuxRoot.isDirectory() || !ElfBinaryInspector.isAarch64Executable(box64))
                return new Report(false,"Bundled glibc rootfs or ARM64 Box64 is missing or invalid.");
            if (!new File(root,".system-core-ready").isFile())
                return new Report(false,"System Core validation marker is missing.");
            return new Report(true,"System Core ready: PRoot + ARM64 glibc rootfs + Box64.");
        } catch (Exception e) {
            return new Report(false,"System Core validation failed: "+e.getMessage());
        }
    }

    /** First-launch initialization. Safe to call repeatedly. */
    public static Report initialize(Context context) {
        Report current=inspect(context);
        if (current.ready) return current;
        File parent=root(context).getParentFile();
        if (!parent.isDirectory() && !parent.mkdirs())
            return new Report(false,"Cannot create private System Core directory.");
        File archive=new File(context.getCacheDir(),ASSET_NAME);
        try {
            if(root(context).exists()) deleteTree(root(context));
            try (InputStream in=context.getAssets().open(ASSET_NAME);
                 FileOutputStream out=new FileOutputStream(archive,false)) {
                byte[] buffer=new byte[65536]; int n;
                while ((n=in.read(buffer))!=-1) out.write(buffer,0,n);
                out.getFD().sync();
            }
            RuntimeArchiveExtractor.extractTarZstd(archive,root(context));
            File installed=root(context);
            JSONObject manifest=readManifest(installed);
            if (manifest.optInt("schema_version",-1)!=1
                    || !"mobox-system-core".equals(manifest.optString("system_id"))
                    || !"arm64-v8a".equals(manifest.optString("target_abi")))
                throw new IllegalStateException("Bundled System Core manifest is incompatible");
            File proot=new File(installed,"bin/proot");
            File box64=new File(installed,"linux-rootfs/usr/local/bin/box64");
            File glibcLoader=new File(installed,"linux-rootfs/lib/ld-linux-aarch64.so.1");
            if (!glibcLoader.isFile())
                throw new IllegalStateException("ARM64 glibc dynamic loader is missing from bundled Linux rootfs");
            if (!ElfBinaryInspector.isAarch64Executable(proot))
                throw new IllegalStateException("Bundled PRoot is not a valid Android ARM64 executable");
            if (!ElfBinaryInspector.isAarch64Executable(box64))
                throw new IllegalStateException("Bundled Box64 is not a valid AArch64 glibc executable");
            File marker=new File(installed,".system-core-ready");
            try (FileOutputStream out=new FileOutputStream(marker,false)) {
                out.write("mobox-system-core-v1\n".getBytes(StandardCharsets.UTF_8));
                out.getFD().sync();
            }
            return inspect(context);
        } catch (Exception e) {
            deleteTree(root(context));
            return new Report(false,"System Core initialization failed: "+e.getMessage());
        } finally {
            if (archive.exists()) archive.delete();
        }
    }

    private static JSONObject readManifest(File root) throws Exception {
        File file=new File(root,"manifest.json");
        if (!file.isFile() || file.length()<=0 || file.length()>65536)
            throw new IllegalStateException("System Core manifest is missing or too large");
        byte[] data=new byte[(int)file.length()];
        try (FileInputStream in=new FileInputStream(file)) {
            int offset=0,n;
            while(offset<data.length && (n=in.read(data,offset,data.length-offset))>0) offset+=n;
            if(offset!=data.length) throw new IllegalStateException("Cannot read complete manifest");
        }
        return new JSONObject(new String(data,StandardCharsets.UTF_8));
    }

    private static void deleteTree(File file) {
        if (file==null || !file.exists()) return;
        File[] children=file.listFiles();
        if(children!=null) for(File child:children) deleteTree(child);
        file.delete();
    }
}
