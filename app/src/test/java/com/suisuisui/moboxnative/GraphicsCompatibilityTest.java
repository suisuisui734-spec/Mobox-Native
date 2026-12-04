package com.suisuisui.moboxnative;

import org.junit.Test;
import static org.junit.Assert.*;

public class GraphicsCompatibilityTest {
    @Test public void reportsPositivePhysicalDeviceCount() {
        assertTrue(GraphicsCompatibility.hasEnumeratedPhysicalDevice(
                "Vulkan physical devices: 1\\nGPU[0]: Mali-G57"));
        assertTrue(GraphicsCompatibility.hasEnumeratedPhysicalDevice(
                "Vulkan physical devices: 2"));
    }

    @Test public void rejectsZeroPhysicalDevices() {
        assertFalse(GraphicsCompatibility.hasEnumeratedPhysicalDevice(
                "Vulkan physical devices: 0"));
    }

    @Test public void rejectsMalformedOrUnavailableProbe() {
        assertFalse(GraphicsCompatibility.hasEnumeratedPhysicalDevice(null));
        assertFalse(GraphicsCompatibility.hasEnumeratedPhysicalDevice(""));
        assertFalse(GraphicsCompatibility.hasEnumeratedPhysicalDevice(
                "Native diagnostics bridge unavailable"));
        assertFalse(GraphicsCompatibility.hasEnumeratedPhysicalDevice(
                "Vulkan physical devices: unknown"));
    }
}
