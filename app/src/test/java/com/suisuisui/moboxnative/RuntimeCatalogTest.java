package com.suisuisui.moboxnative;

import org.junit.Test;
import java.net.URL;
import static org.junit.Assert.*;

public class RuntimeCatalogTest {
    private RuntimeCatalog.PackageEntry valid() throws Exception {
        return new RuntimeCatalog.PackageEntry("wine-arm64","11.0","Wine ARM64","arm64-v8a",
            new URL("https://downloads.example.org/wine.zip"),
            "0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef",1024L,"zip");
    }
    @Test public void acceptsPinnedHttpsArm64Zip() throws Exception {
        RuntimeCatalog.PackageEntry e=valid(); assertEquals("wine-arm64",e.id); assertEquals("zip",e.archiveFormat);
    }
    @Test public void rejectsHttp() throws Exception {
        try { new RuntimeCatalog.PackageEntry("x","1","X","arm64-v8a",new URL("http://example.org/x.zip"),
            "0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef",1024,"zip"); fail(); }
        catch(IllegalArgumentException expected) { }
    }
    @Test public void rejectsUnsupportedAbi() throws Exception {
        try { new RuntimeCatalog.PackageEntry("x","1","X","x86_64",new URL("https://example.org/x.zip"),
            "0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef",1024,"zip"); fail(); }
        catch(IllegalArgumentException expected) { }
    }
    @Test public void rejectsPathLikeId() throws Exception {
        try { new RuntimeCatalog.PackageEntry("../escape","1","X","arm64-v8a",new URL("https://example.org/x.zip"),
            "0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef",1024,"zip"); fail(); }
        catch(IllegalArgumentException expected) { }
    }
    @Test public void rejectsInvalidDigest() throws Exception {
        try { new RuntimeCatalog.PackageEntry("x","1","X","arm64-v8a",new URL("https://example.org/x.zip"),"bad",1024,"zip"); fail(); }
        catch(IllegalArgumentException expected) { }
    }
    @Test public void rejectsNonZipArchive() throws Exception {
        try { new RuntimeCatalog.PackageEntry("x","1","X","arm64-v8a",new URL("https://example.org/x.tar.zst"),
            "0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef",1024,"tar.zst"); fail(); }
        catch(IllegalArgumentException expected) { }
    }
}
