package com.suisuisui.moboxnative;

import org.junit.Test;
import org.json.JSONObject;
import static org.junit.Assert.*;

public class ContainerConfigTest {
    private static final String ID="12345678-1234-1234-1234-123456789abc";
    @Test public void acceptsDefaultContainerSettings() {
        ContainerConfig c=new ContainerConfig(ID,"My Game","","auto",1280,720);
        assertEquals(1280,c.width); assertEquals(720,c.height);
        assertEquals("My Game",c.name);
        assertEquals("auto",c.graphicsBackend);
    }
    @Test public void rejectsUnsafeName() {
        try { new ContainerConfig(ID,"../escape","","auto",1280,720); fail(); }
        catch(IllegalArgumentException expected) { }
    }
    @Test public void rejectsInvalidResolution() {
        try { new ContainerConfig(ID,"Test","","auto",320,200); fail(); }
        catch(IllegalArgumentException expected) { }
    }
    @Test public void rejectsUnimplementedGraphicsBackends() {
        for (String backend : new String[]{"random", "turnip", "virgl", "system"}) {
            try {
                new ContainerConfig(ID, "Test", "", backend, 1280, 720);
                fail("Expected unsupported backend to be rejected: " + backend);
            } catch (IllegalArgumentException expected) { }
        }
    }

    @Test public void migratesLegacyGraphicsPlaceholdersToAuto() throws Exception {
        JSONObject json = new JSONObject();
        json.put("schema_version", 1);
        json.put("id", ID);
        json.put("name", "Legacy container");
        json.put("runtime_id", "");
        json.put("graphics_backend", "turnip");
        json.put("width", 1280);
        json.put("height", 720);
        ContainerConfig migrated = ContainerConfig.fromJson(json);
        assertEquals("auto", migrated.graphicsBackend);
    }
}
