# Native engine integration status

## Implemented in this milestone

- Android Gradle external-native-build configuration for the ARM64 target.
- A CMake-built JNI diagnostics library named libmobox_engine.so.
- JNI reports its build identifier and compile-time Android ABI.
- EngineStatus loads and interrogates the JNI library instead of treating a same-named file as proof of a working engine.
- The native bridge explicitly reports Windows process launching as unsupported.

## Not implemented

This bridge is a native build and diagnostics milestone, not a Wine/Box64 engine. It does not execute Windows programs, create a Wine prefix, translate x86_64 instructions, or initialize graphics. PRoot is only the rootless Linux guest launcher.

The runtime catalog remains empty until real package URLs, upstream revisions, redistribution licenses, exact sizes and SHA-256 digests are verified. The empty prefix workspace must not be described as an initialized Wine prefix.

## Next milestone

Integrate pinned, license-audited Box64 and Wine ARM64 sources, implement the JNI process-launch and prefix-initialization contracts, and test on ARM64/Mali hardware. Only then may the launcher capability be enabled.
