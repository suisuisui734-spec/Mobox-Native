# Native engine integration status

The Android app shell and container workspace manager are not yet a Windows execution environment.

## Required components before launching a Windows program

1. A licensed, reproducible ARM64 native engine/JNI bridge named `libmobox_engine.so`.
2. A Box64 ARM64 build, with source revision, build flags, ABI and SHA-256 pinned.
3. A Wine ARM64 userspace compatible with the chosen Box64/guest architecture strategy.
4. A real Wine prefix initializer invoked through the JNI bridge; an empty `prefix/` folder is not a Wine prefix.
5. A graphics backend selected only after device/driver capability checks.

## Current guardrails

- `EngineStatus.inspect(Context)` checks for the native bridge and expected Box64/Wine payload paths. Merely downloading an archive does not mark the engine ready.
- `WinePrefixManager.initialize(...)` fails closed while the native initializer is absent. It will not create fake registry files or label an empty directory as initialized.
- The runtime catalog remains empty until package URLs, exact sizes, SHA-256 digests, upstream revisions and redistribution licenses are verified.
- Do not use arbitrary third-party prebuilt binaries or mix unrelated forks without auditing provenance and licenses.

## Next engineering milestone

Build and test the native bridge and ARM64 Box64/Wine payloads from pinned upstream source revisions. Then implement prefix initialization in native code, add device-specific graphics probing, and test container lifecycle on real ARM64/Mali hardware. No Windows-game launch is supported by this scaffold yet.
