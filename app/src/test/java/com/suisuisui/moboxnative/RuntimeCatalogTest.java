package com.suisuisui.moboxnative;

import org.junit.Test;
import java.net.URL;
import static org.junit.Assert.*;

public class RuntimeCatalogTest {
    private RuntimeCatalog.PackageEntry valid() throws Exception {
        return new RuntimeCatalog.PackageEntry(
            "wine-arm64", "11.0", "Wine ARM64", "arm64-v8a",
            new URL("https://downloads.example.org/wine.zip"),
            "0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef",
            1024L
        );
    }

    @Test public void acceptsPinnedHttpsArm64Package() throws Exception {
        RuntimeCatalog.PackageEntry e = valid();
        assertEquals("wine-arm64", e.id);
        assertEquals("arm64-v8a", e.abi);
        assertEquals(1024L, e.sizeBytes);
    }

    @Test public void rejectsHttpUrl() throws Exception {
        try {
            new RuntimeCatalog.PackageEntry("x","1","X","arm64-v8a",
                new URL("http://downloads.example.org/x.zip"),
                "0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef",1024);
            fail("HTTP must be rejected");
        } catch (IllegalArgumentException expected) { }
    }

    @Test public void rejectsUnsupportedAbi() throws Exception {
        try {
            new RuntimeCatalog.PackageEntry("x","1","X","x86_64",
                new URL("https://downloads.example.org/x.zip"),
                "0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef",1024);
            fail("Unsupported ABI must be rejected");
        } catch (IllegalArgumentException expected) { }
    }

    @Test public void rejectsPathLikeRuntimeIds() throws Exception {
        try {
            new RuntimeCatalog.PackageEntry("../escape","1","X","arm64-v8a",
                new URL("https://downloads.example.org/x.zip"),
                "0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef",1024);
            fail("Path traversal token must be rejected");
        } catch (IllegalArgumentException expected) { }
    }

    @Test public void rejectsMissingDigest() throws Exception {
        try {
            new RuntimeCatalog.PackageEntry("x","1","X","arm64-v8a",
                new URL("https://downloads.example.org/x.zip"),"not-a-digest",1024);
            fail("Invalid digest must be rejected");
        } catch (IllegalArgumentException expected) { }
    }
}
