package com.suisuisui.moboxnative;

import org.junit.Test;
import static org.junit.Assert.*;

public class GraphicsBackendConfigTest {
    @Test public void exposesOnlyImplementedRendererChoices() {
        assertArrayEquals(new String[] {
                "Automatic (Wine default)", "WineD3D (built-in)"
        }, GraphicsBackendConfig.labels());
        assertTrue(GraphicsBackendConfig.isSupported(GraphicsBackendConfig.AUTO));
        assertTrue(GraphicsBackendConfig.isSupported(GraphicsBackendConfig.WINE_D3D));
        assertFalse(GraphicsBackendConfig.isSupported("dxvk"));
        assertFalse(GraphicsBackendConfig.isSupported("vkd3d"));
    }

    @Test public void wined3dForcesBuiltInD3dDlls() {
        assertEquals("d3d8,d3d9,d3d10,d3d10core,d3d11,dxgi=b",
                GraphicsBackendConfig.wineDllOverrides(GraphicsBackendConfig.WINE_D3D));
    }

    @Test public void automaticDoesNotOverridePrefixDllOrder() {
        assertEquals("", GraphicsBackendConfig.wineDllOverrides(GraphicsBackendConfig.AUTO));
    }

    @Test public void migratesObsoleteSoftwareAndPlaceholderChoicesToAutomatic() {
        for (String legacy : new String[] {"software", "turnip", "virgl", "system"}) {
            assertEquals(GraphicsBackendConfig.AUTO, GraphicsBackendConfig.normalize(legacy));
        }
    }

    @Test public void mapsSelectionAndLabels() {
        assertEquals(GraphicsBackendConfig.AUTO, GraphicsBackendConfig.idForSelection(0));
        assertEquals(GraphicsBackendConfig.WINE_D3D, GraphicsBackendConfig.idForSelection(1));
        assertEquals(1, GraphicsBackendConfig.selectionFor(GraphicsBackendConfig.WINE_D3D));
        assertEquals("WineD3D (built-in)",
                GraphicsBackendConfig.labelFor(GraphicsBackendConfig.WINE_D3D));
    }

    @Test(expected = IllegalArgumentException.class)
    public void rejectsUnimplementedBackend() {
        GraphicsBackendConfig.normalize("dxvk");
    }
}
