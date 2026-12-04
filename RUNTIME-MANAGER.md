# Runtime and Component Manager

The Android app reads the versioned JSON catalog from this repository's raw HTTPS endpoint. The APK-bundled System Core is not downloaded by this manager. Wine 11 is a separate runtime package and is installed under the app-private runtime store. Each catalog item must include:

- `id`: stable package identifier (letters, digits, dot, underscore, hyphen)
- `version`: package version using the same safe identifier rules
- `name`: display name
- `abi`: currently `arm64-v8a`
- `url`: direct HTTPS download URL (redirects are intentionally rejected)
- `size_bytes`: exact archive size
- `sha256`: trusted 64-character SHA-256 digest
- `archive_format`: `zip`, `tar.zst`, or `tzst`

The downloader stores the package under the app-private directory `files/runtimes/<id>/<version>/package.verified`. It enforces HTTPS, exact size, a 4 GiB package ceiling, and SHA-256 verification. Redirects are rejected.

Extraction re-hashes the stored archive and uses a staging directory promoted only after successful completion. ZIP rejects unsafe paths, duplicate entries and excessive expansion. TAR.ZST uses Apache Commons Compress with the Android Zstandard JNI AAR; it rejects unsafe paths, hard links and special device/FIFO entries, allows only relative symlinks contained within the runtime root, preserves executable bits and enforces entry/expansion limits.

## Reproducible component packaging

The workflow `.github/workflows/build-box64-rootfs.yml` builds pinned Box64 for native AArch64 Linux/glibc, bootstraps an Ubuntu Noble ARM64 glibc userspace, installs and resolves Box64's shared-library dependencies inside that userspace, runs Box64's version and dynamic-linker smoke checks, and emits a `.tar.zst` component package with a SHA-256 sidecar and upstream license notice.

This package is a **Linux userspace + Box64 component only**. It does not contain Wine, DXVK/VKD3D, Android process supervision, or a usable Windows-game launcher. The Box32 option is compiled in but remains experimental. Do not publish this component in the production catalog as a complete Windows runtime.

## Current limitations

The build workflow reuses the already-published `v0.1.0` composite runtime release (`mobox-native-full-arm64-wine11.tar.zst`), verifies its pinned size and SHA-256, then extracts only `wine-rootfs`. The old composite payload predates the per-component `mobox-runtime.json` manifest, so CI first verifies the composite manifest and the pinned Wine build information, then writes the small component manifest required by the installer. It repackages the existing Wine 11 payload as a standalone runtime; Wine is not compiled again. Before packaging, CI converts repeated hard-linked files into safe relative symlinks so data is stored once; TAR hard-link entries are unsupported by the Android extractor. Packaging emits root-relative TAR paths without `.`/`./` entries because the Android extractor rejects dot path components. CI also rejects a Wine package above 1 GiB or an expanded regular-file payload above the extractor's 8 GiB limit, rather than publishing an unusably large runtime. A manual workflow run on `main` publishes the standalone package as a versioned GitHub Release asset and commits its exact URL, size and SHA-256 to `runtime-catalog.json`. A temporary Actions artifact is never used as a production runtime URL. TAR.ZST extraction does not make a Linux userspace runnable: this app still does not execute extracted binaries, initialize Wine prefixes, or launch Windows games. Hard links, device nodes and FIFOs are deliberately rejected.

## System Core versus runtime packages

System Core is embedded in the single APK and initialized on first launch. It contains Android ARM64 PRoot, the ARM64/glibc Linux userspace and Box64. Wine 11 is excluded from System Core and installed separately. The CI workflow reuses the existing verified Wine 11 payload rather than rebuilding Wine from source. Alternative Box64, DXVK, VKD3D and Proton packages must be added to a verified component catalog before the UI offers them as downloadable choices.
