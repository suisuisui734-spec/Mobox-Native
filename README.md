# Mobox Native

Mobox Native is a standalone Android ARM64 Windows-compatibility project. The distribution target is **one APK**, not separate Online and Bundle APK variants.

## Single-APK architecture

- **Bundled in the APK:** System Core containing Android-Bionic ARM64 PRoot, an ARM64/glibc Linux userspace and Box64. The first-launch System Initialization extracts and validates this payload in app-private storage.
- **Downloaded separately:** Wine 11 runtime packages (and Proton only after a compatible, verified build is available).
- **Component Manager:** built-in defaults are reported separately from downloadable alternatives. A component is never shown as installed until its payload and ABI are verified.
- **Container Manager:** isolated per-container configuration and Wine-prefix workspace. A prefix is not ready until a real Wine initialization succeeds.

The build workflow assembles System Core from pinned PRoot and Box64/rootfs artifacts, embeds it as `app/src/main/assets/system-core.tar.zst`, and builds a single APK. Wine 11 is built as a separate `.tar.zst` package.

## Current implementation status

Implemented in source:
- First-launch System Initialization and System Core manifest/ELF validation.
- Separate Wine runtime discovery and container runtime assignment.
- Wine 11 runtime archive identity manifest.
- Runtime download verification and safe ZIP/TAR.ZST extraction.
- CI pipeline that packages System Core into the one APK and emits Wine 11 separately.

Not yet verified:
- The CI pipeline has not yet completed successfully for this branch.
- The APK artifact has not yet been produced or installed on a physical phone.
- A permanent Wine 11 release URL, exact package size and SHA-256 have not yet been published in `runtime-catalog.json`; the catalog therefore remains empty.
- PRoot execution, Box64/Wine smoke tests, real Wine-prefix initialization, process supervision, Vulkan/Mali graphics and Windows game launching remain validation gates.

**Do not treat an empty prefix workspace or a valid ELF file as proof that Windows games can launch.** The launcher remains fail-closed until the complete execution chain passes physical-device tests.

## Build

The GitHub Actions workflow **Assemble complete Mobox Native runtime** builds the pinned PRoot, Box64/glibc rootfs and Wine 11 components. Its final job packages the System Core into the APK and uploads the standalone Wine 11 package separately.

## Security and licensing

All runtime catalog entries require HTTPS, exact byte size, pinned SHA-256, compatible ABI/layout and audited redistribution licenses. The catalog must remain empty until a real immutable package URL and digest are available. Preserve upstream notices and comply with each component's source and redistribution obligations.
