package com.suisuisui.moboxnative;

import android.content.Context;
import android.content.pm.FeatureInfo;
import android.content.pm.PackageManager;

/**
 * Reports Android Vulkan and host OpenGL ES capabilities.
 * These probes do not prove guest GLX, Direct3D translation, or game compatibility.
 */
public final class GraphicsCompatibility {
    private GraphicsCompatibility() {}

    public static final class Report {
        public final boolean vulkanDeclared;
        public final boolean vulkanDeviceEnumerated;
        public final int hardwareLevel;
        public final int apiVersion;
        public final String nativeProbe;
        public final HostOpenGlesProbe.Result hostGles;
        public final String detail;

        Report(boolean declared, boolean enumerated, int level, int version,
               String nativeProbe, HostOpenGlesProbe.Result hostGles, String detail) {
            vulkanDeclared = declared;
            vulkanDeviceEnumerated = enumerated;
            hardwareLevel = level;
            apiVersion = version;
            this.nativeProbe = nativeProbe;
            this.hostGles = hostGles;
            this.detail = detail;
        }
    }

    private static int featureVersion(PackageManager pm, String featureName) {
        FeatureInfo[] features = pm.getSystemAvailableFeatures();
        if (features == null) return 0;
        for (FeatureInfo feature : features) {
            if (feature != null && featureName.equals(feature.name)) return feature.version;
        }
        return 0;
    }

    static boolean hasEnumeratedPhysicalDevice(String summary) {
        if (summary == null) return false;
        String firstLine = summary.split("\\R", 2)[0].trim();
        String prefix = "Vulkan physical devices:";
        if (!firstLine.startsWith(prefix)) return false;
        String countText = firstLine.substring(prefix.length()).trim();
        try {
            return Integer.parseInt(countText) > 0;
        } catch (NumberFormatException ignored) {
            return false;
        }
    }

    public static Report inspect(Context context) {
        PackageManager pm = context.getPackageManager();
        boolean declared = pm.hasSystemFeature(PackageManager.FEATURE_VULKAN_HARDWARE_LEVEL);
        int level = featureVersion(pm, PackageManager.FEATURE_VULKAN_HARDWARE_LEVEL);
        int version = featureVersion(pm, PackageManager.FEATURE_VULKAN_HARDWARE_VERSION);
        String probe = NativeEngine.vulkanSummary();
        boolean enumerated = hasEnumeratedPhysicalDevice(probe);
        HostOpenGlesProbe.Result gles = HostOpenGlesProbe.inspect();
        String vulkanDetail;
        if (enumerated) {
            vulkanDetail = "Native Vulkan loader enumerated a physical device. This confirms loader/device visibility only; "
                    + "surface presentation, driver correctness, shader translation, DXVK/VKD3D and Mali stability "
                    + "still require separate tests. " + probe;
        } else if (declared) {
            vulkanDetail = "Android declares Vulkan hardware level " + level + " and version " + version
                    + ", but the native loader did not enumerate a physical device. " + probe;
        } else {
            vulkanDetail = "Android does not declare Vulkan hardware support and no native physical device was enumerated. "
                    + probe;
        }
        String detail = vulkanDetail + " Host GLES probe: " + gles.detail;
        return new Report(declared, enumerated, level, version, probe, gles, detail);
    }
}
