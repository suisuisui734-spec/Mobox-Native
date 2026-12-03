# Native engine integration status

## Implemented

- Android ARM64 app shell, JNI diagnostics library, runtime catalog/download verification, bounded ZIP/TAR.ZST extraction, and isolated container workspaces.
- Pinned component build workflows for Android-Bionic PRoot, AArch64 Linux/glibc Box64 with ARM DynaRec, and Wine 11 WoW64 x86_64.
- Manual composite-runtime workflow that waits for all three component builds, assembles one package, normalizes guest-root symlinks for the Android extractor, strips unsupported special files, and emits a SHA-256 checksum.
- RuntimeBundle and EngineStatus now require the single expected composite package layout and inspect the exact PRoot, Box64, and Wine ELF paths. Separate unrelated component packages can no longer make the engine appear complete.
- PRoot argument-vector launcher API and JVM tests; no shell interpolation is used.

## Still not implemented / not validated

- The composite runtime workflow has not yet completed a successful end-to-end run and produced its artifact.
- The runtime catalog remains empty; no permanent HTTPS release asset, verified size, or digest is published.
- PRoot execution from app-private storage has not been tested on physical Android. ptrace, SELinux, executable-mapping/noexec, process signals, and bind mounts remain device validation gates.
- Box64 and Wine 11 have not yet passed an Android PRoot smoke test together. A successful component build is not a successful Windows game launch.
- JNI process supervision, Wine prefix initialization, container launch UI, DXVK/VKD3D, Mali/Vulkan validation, and clean process shutdown are not implemented.
- The native bridge reports Windows launching as unsupported, so EngineStatus intentionally remains NOT READY.

## Required next gates

1. Complete the composite build and verify all ELF architectures, manifest paths, archive extraction, and SHA-256.
2. Publish the verified archive as a stable GitHub release asset, then add its exact URL, byte size, and digest to the catalog.
3. Install and execute PRoot on physical ARM64 Android; run Box64 and Wine smoke tests in the composite guest.
4. Implement real Wine prefix initialization and native process lifecycle supervision.
5. Enable Windows launch only after those tests pass, then validate graphics/input on Mali hardware.
