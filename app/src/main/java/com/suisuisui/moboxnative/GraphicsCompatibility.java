package com.suisuisui.moboxnative;

import android.content.Context;
import android.content.pm.FeatureInfo;
import android.content.pm.PackageManager;

/**
 * Reports Android's declared Vulkan capability and the native loader's physical-device probe.
 * Enumeration is not proof that a graphics translation layer or Windows game will work.
 */
public final class GraphicsCompatibility {
    private GraphicsCompatibility() {}

    public static final class Report {
        public final boolean vulkanDeclared;
        public final boolean vulkanDeviceEnumerated;
        public final int hardwareLevel;
        public final int apiVersion;
        public final String nativeProbe;
        public final String detail;

        Report(boolean declared, boolean enumerated, int level, int version,
               String nativeProbe, String detail) {
            vulkanDeclared = declared;
            vulkanDeviceEnumerated = enumerated;
            hardwareLevel = level;
            apiVersion = version;
            this.nativeProbe = nativeProbe;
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

    public static Report inspect(Context context) {
        PackageManager pm = context.getPackageManager();
        boolean declared = pm.hasSystemFeature(PackageManager.FEATURE_VULKAN_HARDWARE_LEVEL);
        int level = featureVersion(pm, PackageManager.FEATURE_VULKAN_HARDWARE_LEVEL);
        int version = featureVersion(pm, PackageManager.FEATURE_VULKAN_HARDWARE_VERSION);
        String probe = NativeEngine.vulkanSummary();
        boolean enumerated = probe != null && probe.startsWith("Vulkan physical devices:");
        String detail;
        if (enumerated) {
            detail = "Native Vulkan loader enumerated a physical device. This confirms loader/device visibility only; "
                    + "Android surface presentation, driver correctness, shader translation, DXVK/VKD3D and Mali stability "
                    + "still require separate tests. " + probe;
        } else if (declared) {
            detail = "Android declares Vulkan hardware level " + level + " and version " + version
                    + ", but the native loader did not enumerate a physical device. " + probe;
        } else {
            detail = "Android does not declare Vulkan hardware support and no native physical device was enumerated. "
                    + probe;
        }
        return new Report(declared, enumerated, level, version, probe, detail);
    }
}
