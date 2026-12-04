package com.suisuisui.moboxnative;

import android.content.Context;
import org.json.JSONObject;
import java.io.FileInputStream;
import java.nio.charset.StandardCharsets;
import java.io.File;

/**
 * Transaction-like installer for a catalogued runtime. A package is not considered
 * installed until download digest verification, extraction, and layout validation pass.
 */
public final class RuntimeInstaller {
    private RuntimeInstaller() {}

    public static File install(Context context, RuntimeCatalog.PackageEntry entry) throws Exception {
        File archive=RuntimeManager.downloadAndVerify(context,entry);
        File root=RuntimeManager.extractVerified(context,entry);
        try {
        if (WineRuntimeManager.RUNTIME_ID.equals(entry.id)) {
            File wine=new File(root,"usr/lib/wine/wine64");
            File manifest=new File(root,"mobox-runtime.json");
            if (!manifest.isFile() || manifest.length()>65536 || !ElfBinaryInspector.isElf64(wine,ElfBinaryInspector.EM_X86_64))
                throw new IllegalStateException("Wine runtime layout or ELF validation failed");
            byte[] bytes=new byte[(int)manifest.length()];
            try(FileInputStream in=new FileInputStream(manifest)) {
                int offset=0,n;
                while(offset<bytes.length && (n=in.read(bytes,offset,bytes.length-offset))>0) offset+=n;
                if(offset!=bytes.length) throw new IllegalStateException("Cannot read Wine runtime manifest");
            }
            JSONObject metadata=new JSONObject(new String(bytes,StandardCharsets.UTF_8));
            if(metadata.optInt("schema_version",-1)!=1
                    || !WineRuntimeManager.RUNTIME_ID.equals(metadata.optString("runtime_id"))
                    || !entry.version.equals(metadata.optString("runtime_version"))
                    || !"arm64-v8a".equals(metadata.optString("target_abi")))
                throw new IllegalStateException("Wine runtime manifest does not match the catalog entry");
        }
        if (RuntimeBundle.RUNTIME_ID.equals(entry.id)) {
            RuntimeBundle bundle=RuntimeBundle.find(context);
            if (bundle==null || !bundle.root().getCanonicalFile().equals(root.getCanonicalFile())) {
                throw new IllegalStateException("Composite runtime layout validation failed");
            }
            if (!ElfBinaryInspector.isAarch64Executable(bundle.proot())
                    || !ElfBinaryInspector.isAarch64Executable(bundle.box64())
                    || !ElfBinaryInspector.isWineExecutable(bundle.wine64())) {
                throw new IllegalStateException("Runtime ELF architecture validation failed");
            }
        }
        } catch(Exception validationError) {
            deleteTree(root);
            throw validationError;
        }
        File marker=new File(root,".mobox-installed");
        if (!marker.createNewFile() && !marker.isFile())
            throw new IllegalStateException("Cannot finalize runtime installation");
        return root;
    }

    private static void deleteTree(File file) {
        if(file==null || !file.exists()) return;
        File[] children=file.listFiles();
        if(children!=null) for(File child:children) deleteTree(child);
        file.delete();
    }

    public static boolean isInstalled(Context context, RuntimeCatalog.PackageEntry entry) {
        File root=new File(new File(new File(new File(context.getFilesDir(),"runtimes"),entry.id),entry.version),"root");
        return new File(root,".mobox-installed").isFile();
    }
}
