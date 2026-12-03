package com.suisuisui.moboxnative;

import android.content.Context;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.security.MessageDigest;

/** Downloads and verifies catalogued runtime archives into private app storage. */
public final class RuntimeManager {
    private static final int CONNECT_TIMEOUT_MS=15000, READ_TIMEOUT_MS=30000;
    private RuntimeManager() {}

    public static File downloadAndVerify(Context context, RuntimeCatalog.PackageEntry entry) throws Exception {
        File dir = new File(new File(new File(context.getFilesDir(),"runtimes"),entry.id),entry.version);
        if (!dir.exists() && !dir.mkdirs()) throw new IllegalStateException("Cannot create runtime directory");
        File part=new File(dir,"package.part"), ready=new File(dir,"package.verified");
        HttpURLConnection c=(HttpURLConnection)new URL(entry.downloadUrl.toExternalForm()).openConnection();
        c.setConnectTimeout(CONNECT_TIMEOUT_MS); c.setReadTimeout(READ_TIMEOUT_MS);
        c.setInstanceFollowRedirects(false);
        c.setRequestProperty("User-Agent","MoboxNative/0.2");
        try {
            if (c.getResponseCode()!=HttpURLConnection.HTTP_OK)
                throw new IllegalStateException("Download failed: HTTP "+c.getResponseCode());
            long declared=c.getContentLengthLong();
            if (declared>=0 && declared!=entry.sizeBytes) throw new IllegalStateException("Content length mismatch");
            MessageDigest md=MessageDigest.getInstance("SHA-256");
            long total=0;
            try (InputStream in=c.getInputStream(); FileOutputStream out=new FileOutputStream(part,false)) {
                byte[] buf=new byte[65536]; int n;
                while ((n=in.read(buf))!=-1) {
                    total+=n;
                    if (total>entry.sizeBytes) throw new IllegalStateException("Package exceeds declared size");
                    md.update(buf,0,n); out.write(buf,0,n);
                }
                out.getFD().sync();
            }
            if (total!=entry.sizeBytes) throw new IllegalStateException("Downloaded size mismatch");
            StringBuilder hex=new StringBuilder();
            for(byte b:md.digest()) hex.append(String.format(java.util.Locale.ROOT,"%02x",b&255));
            if(!hex.toString().equals(entry.sha256)) throw new SecurityException("SHA-256 mismatch");
            if(ready.exists() && !ready.delete()) throw new IllegalStateException("Cannot replace verified package");
            if(!part.renameTo(ready)) throw new IllegalStateException("Cannot finalize package");
            return ready;
        } catch(Exception ex) {
            // Never leave an unverified partial download available as an installed runtime.
            //noinspection ResultOfMethodCallIgnored
            part.delete();
            throw ex;
        } finally { c.disconnect(); }
    }

    public static boolean isInstalled(Context context, RuntimeCatalog.PackageEntry entry) {
        File f=new File(new File(new File(new File(context.getFilesDir(),"runtimes"),entry.id),entry.version),"package.verified");
        return f.isFile() && f.length()==entry.sizeBytes;
    }
}
