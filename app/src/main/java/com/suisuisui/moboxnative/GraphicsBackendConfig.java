package com.suisuisui.moboxnative;

/**
 * Graphics choices that are actually implemented by the bundled Wine runtime.
 *
 * DXVK and VKD3D are intentionally not selectable here: Android host Vulkan
 * visibility alone does not provide a guest x86_64 Vulkan loader/driver bridge.
 */
public final class GraphicsBackendConfig {
    public static final String AUTO = "auto";
    public static final String WINE_D3D = "wined3d";

    private static final String[] LABELS = {
            "Automatic (Wine default)",
            "WineD3D (built-in)"
    };

    private GraphicsBackendConfig() {}

    /** Migrates obsolete placeholder renderer IDs without pretending they worked. */
    public static String normalize(String value) {
        if (value == null || value.isEmpty()
                || "software".equals(value)
                || "turnip".equals(value)
                || "virgl".equals(value)
                || "system".equals(value)) {
            return AUTO;
        }
        if (AUTO.equals(value) || WINE_D3D.equals(value)) return value;
        throw new IllegalArgumentException("Unsupported graphics backend: " + value);
    }

    public static boolean isSupported(String value) {
        return AUTO.equals(value) || WINE_D3D.equals(value);
    }

    public static String[] labels() {
        return LABELS.clone();
    }

    public static String idForSelection(int selection) {
        if (selection == 0) return AUTO;
        if (selection == 1) return WINE_D3D;
        throw new IllegalArgumentException("Unknown graphics selection: " + selection);
    }

    public static int selectionFor(String value) {
        return WINE_D3D.equals(normalize(value)) ? 1 : 0;
    }

    public static String labelFor(String value) {
        return WINE_D3D.equals(normalize(value)) ? LABELS[1] : LABELS[0];
    }

    /**
     * Forces Wine's built-in Direct3D DLLs for this container.
     * The built-in WineD3D path remains dependent on guest OpenGL support.
     */
    public static String wineDllOverrides(String value) {
        if (!WINE_D3D.equals(normalize(value))) return "";
        return "d3d8,d3d9,d3d10,d3d10core,d3d11,dxgi=b";
    }

    public static String descriptionFor(String value) {
        if (WINE_D3D.equals(normalize(value))) {
            return "Forces Wine's built-in Direct3D DLLs (WineD3D). It uses the guest display/OpenGL path; it does not enable Vulkan or guarantee 3D acceleration.";
        }
        return "Leaves Wine's prefix DLL load order unchanged. DXVK and VKD3D are not enabled.";
    }
}
