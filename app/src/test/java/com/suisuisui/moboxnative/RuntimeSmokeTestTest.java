package com.suisuisui.moboxnative;

import org.junit.Test;
import java.util.List;
import static org.junit.Assert.*;

public class RuntimeSmokeTestTest {
    @Test public void prootSmokeChecksExpectedGuestLayout() {
        List<String> command = RuntimeSmokeTest.prootSmokeCommand();
        assertEquals("/bin/sh", command.get(0));
        assertEquals("-c", command.get(1));
        assertTrue(command.get(2).contains("/usr/local/bin/box64"));
        assertTrue(command.get(2).contains("/wine-rootfs/usr/lib/wine/wine64"));
    }

    @Test public void box64SmokeUsesNativeGuestBinary() {
        List<String> command = RuntimeSmokeTest.box64SmokeCommand();
        assertEquals("/usr/local/bin/box64", command.get(0));
        assertEquals("--version", command.get(1));
    }

    @Test public void wineSmokeRunsThroughBox64() {
        List<String> command = RuntimeSmokeTest.wineSmokeCommand();
        assertEquals("/usr/local/bin/box64", command.get(0));
        assertEquals("/wine-rootfs/usr/lib/wine/wine64", command.get(1));
        assertEquals("--version", command.get(2));
    }
}
