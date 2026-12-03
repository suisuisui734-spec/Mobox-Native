#include <jni.h>

#ifndef MOBOX_TARGET_ABI
#define MOBOX_TARGET_ABI "unknown"
#endif

namespace {
constexpr const char* kBuildId = "mobox-native-bridge-scaffold-1";
constexpr bool kWindowsLaunchImplemented = false;
}

extern "C" JNIEXPORT jstring JNICALL
Java_com_suisuisui_moboxnative_NativeEngine_nativeBuildId(JNIEnv* env, jclass) {
    return env->NewStringUTF(kBuildId);
}

extern "C" JNIEXPORT jstring JNICALL
Java_com_suisuisui_moboxnative_NativeEngine_nativeTargetAbi(JNIEnv* env, jclass) {
    return env->NewStringUTF(MOBOX_TARGET_ABI);
}

extern "C" JNIEXPORT jboolean JNICALL
Java_com_suisuisui_moboxnative_NativeEngine_nativeWindowsLaunchSupported(JNIEnv*, jclass) {
    return kWindowsLaunchImplemented ? JNI_TRUE : JNI_FALSE;
}
