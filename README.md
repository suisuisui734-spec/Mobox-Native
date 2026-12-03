# Mobox Native

An Android-native application shell for a standalone Mobox-style Windows compatibility environment.

## Current status

The app now has a **composite runtime build pipeline** that assembles pinned Android ARM64 PRoot, an Ubuntu Noble ARM64/glibc root filesystem with Box64, and a separate x86_64/glibc Wine 11 WoW64 userspace into one `.tar.zst` package. The app's engine diagnostics recognize only this expected composite layout, rather than accidentally treating unrelated component packages as a complete runtime.

This is still an integration milestone, not a finished Windows-game emulator. The composite build must pass, the runtime must be published with verified size/SHA-256 metadata, PRoot must execute from app-private storage on physical Android, and Box64/Wine smoke tests plus Wine prefix initialization and process supervision must be completed before Windows launching can be enabled.

## Available in the current scaffold

- Native Android dashboard and online runtime catalog.
- Runtime package download with HTTPS, declared-size, and SHA-256 validation.
- ZIP and TAR.ZST extraction with path and archive-entry safety checks.
- Create, list, inspect, and delete isolated container workspaces.
- Per-container metadata for resolution, graphics-backend preference, and runtime assignment.
- Composite runtime layout detection for `mobox-native-full`.
- Reproducible source-pinned component workflows and a manual composite-runtime assembly workflow.

**Prefix status:** the manager currently creates an empty prefix workspace only. It does not initialize a Wine prefix until a real Wine initializer is implemented and tested.

## Build and runtime pipeline

- Build Android PRoot launcher: Android-Bionic ARM64 PRoot.
- Build Box64 glibc ARM64 userspace package: AArch64 glibc rootfs + Box64 ARM DynaRec.
- Build Wine 11 WoW64 x86_64 userspace: x86_64 glibc Wine 11.
- Assemble complete Mobox Native runtime: manually combines the three component artifacts into `mobox-native-full`.

Run the composite workflow from GitHub Actions using **Assemble complete Mobox Native runtime**. It is intentionally manual while the large upstream builds and package layout are validated. The generated Actions artifact is not yet a permanent download URL, so `runtime-catalog.json` remains empty.

## Architecture

- `MainActivity.java`: native dashboard, container UI, and runtime manager.
- `ContainerConfig.java` / `ContainerManager.java`: validated per-container metadata and private storage lifecycle.
- `RuntimeCatalog.java` / `RuntimeRepository.java`: catalog schema and online metadata.
- `RuntimeManager.java`: package download, digest verification, and extraction.
- `RuntimeArchiveExtractor.java`: bounded ZIP/TAR.ZST extraction.
- `RuntimeBundle.java` / `EngineStatus.java`: composite package layout and ELF readiness checks.
- `scripts/assemble-runtime-bundle.sh`: validates and assembles the separate component payloads.

## Remaining gates

- Publish a verified release asset and only then populate the online catalog with exact size and SHA-256.
- Execute PRoot from the app sandbox on physical ARM64 Android and validate ptrace/SELinux/noexec behavior.
- Validate Box64 and Wine 11 under the packaged guest rootfs; the current Wine/Box64 package layout is not yet a passing game-launch test.
- Implement native process supervision, real Wine prefix initialization, container launch UI, and clean shutdown.
- Validate Mali/Vulkan graphics translation and input before advertising game compatibility.

## Security and licensing

The runtime manager accepts only catalog entries with HTTPS URLs, bounded package sizes, and pinned SHA-256 digests. Keep the catalog empty until a real package has been sourced, license-audited, and its exact size and digest independently verified. Do not bundle arbitrary executable payloads. Preserve upstream notices and comply with each component's redistribution/source obligations.
