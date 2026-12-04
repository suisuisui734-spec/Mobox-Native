package com.suisuisui.moboxnative;

import android.content.Context;
import android.content.pm.FeatureInfo;
import android.content.pm.PackageManager;

/**
 * Reports Android's Vulkan capability declaration. This is a capability probe only;
 * it does not certify Mali driver correctness or DXVK/VKD3D compatibility.
 */
public final class GraphicsCompatibility {
    private GraphicsCompatibility() {}

    public static final class Report {
        public final boolean vulkanDeclared;
        public final int hardwareLevel;
        public final int apiVersion;
        public final String detail;

        Report(boolean declared,int level,int version,String detail) {
            vulkanDeclared=declared; hardwareLevel=level; apiVersion=version; this.detail=detail;
        }
    }

    private static int featureVersion(PackageManager pm,String featureName) {
        FeatureInfo[] features=pm.getSystemAvailableFeatures();
        if(features==null) return 0;
        for(FeatureInfo feature:features) {
            if(feature!=null && featureName.equals(feature.name)) return feature.version;
        }
        return 0;
    }

    public static Report inspect(Context context) {
        PackageManager pm=context.getPackageManager();
        boolean declared=pm.hasSystemFeature(PackageManager.FEATURE_VULKAN_HARDWARE_LEVEL);
        int level=featureVersion(pm,PackageManager.FEATURE_VULKAN_HARDWARE_LEVEL);
        int version=featureVersion(pm,PackageManager.FEATURE_VULKAN_HARDWARE_VERSION);
        String detail=declared
                ? "Android reports Vulkan hardware level "+level+" and version "+version+
                  ". Mali driver, surface presentation, shader translation and DXVK/VKD3D still require on-device tests."
                : "Android does not declare Vulkan hardware support. Vulkan translation is unavailable or unverified.";
        return new Report(declared,level,version,detail);
    }
}
