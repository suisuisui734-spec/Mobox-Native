package com.suisuisui.moboxnative;

import org.junit.Test;
import static org.junit.Assert.*;

public class ContainerConfigTest {
    private static final String ID="12345678-1234-1234-1234-123456789abc";
    @Test public void acceptsDefaultContainerSettings() {
        ContainerConfig c=new ContainerConfig(ID,"My Game","","auto",1280,720);
        assertEquals(1280,c.width); assertEquals(720,c.height);
        assertEquals("pending_wine_initialization",c.toJson().optString("wine_prefix_state"));
    }
    @Test public void rejectsUnsafeName() {
        try { new ContainerConfig(ID,"../escape","","auto",1280,720); fail(); }
        catch(IllegalArgumentException expected) { }
    }
    @Test public void rejectsInvalidResolution() {
        try { new ContainerConfig(ID,"Test","","auto",320,200); fail(); }
        catch(IllegalArgumentException expected) { }
    }
    @Test public void rejectsUnknownGraphicsBackend() {
        try { new ContainerConfig(ID,"Test","","random",1280,720); fail(); }
        catch(IllegalArgumentException expected) { }
    }
}
