# Engine architecture decision

## Target

Mobox-Native is an Android ARM64 application shell for a self-contained Linux userspace and Windows compatibility stack. The app must not require the user to install or configure Termux. Large executable runtime payloads remain separate, downloadable `.tzst` packages so the APK stays small.

## Chosen execution model

The initial target is a **glibc-based AArch64 Linux userspace** stored inside the app-private runtime directory.

1. Android UI and lifecycle remain Java/Kotlin on `arm64-v8a`.
2. The JNI layer will own process supervision, environment construction, signals, logs, and lifecycle cleanup. The current JNI library is diagnostics-only.
3. A glibc AArch64 root filesystem provides the Linux userspace ABI and runtime libraries required by the engine stack.
4. Box64 is built as an AArch64 Linux executable with its ARM64 dynamic recompiler enabled. It translates x86_64 Linux ELF execution and bridges selected host libraries.
5. The x86_64 Wine userspace runs under Box64. Wine loads Windows PE programs and implements Windows APIs. Box64 does **not** directly load Windows PE files.
6. Graphics translation (for example DXVK or VKD3D-Proton) is a later, separately versioned layer. It must use the host's supported Vulkan path and be validated on the target Mali device.

This separation is important: Box64 is a Linux x86_64 userspace emulator, while Wine is the Windows API compatibility layer. A Windows game is not made runnable merely by placing an AArch64 Box64 binary beside an ARM64 Wine binary.

## Explicit exclusions for the first execution milestone

- No ARM64EC-first design.
- No claim that native ARM64 Wine alone can execute arbitrary x86_64 Windows games.
- No assumption that Android NDK output is interchangeable with a glibc Linux userspace binary.
- No arbitrary prebuilt runtime archives or mixed third-party forks.
- No automatic enablement of the launch button until the complete process chain is present and tested.

## Runtime package boundaries

The app shell and runtime payload are versioned independently.

A future runtime package should identify, at minimum:

- unique runtime ID and semantic version;
- target ABI and userspace ABI (AArch64 + glibc);
- exact archive format and compressed/uncompressed size limits;
- upstream repository and immutable source revision for each component;
- component versions and build configuration;
- license identifiers and bundled license/notice files;
- HTTPS download URL and SHA-256 digest;
- required companion package IDs and compatibility constraints.

The runtime catalog must remain empty until these values are independently verified. Installation must stage, validate, and atomically promote the payload; a successful download alone must not mark a runtime usable.

## Build and validation gates

### Gate A — source and toolchain

- Box64 source pin for the first ARM64 build: `ptitSeb/box64@76a690cf67ccdfd45900751873d972954001b12c` (official upstream `main` snapshot observed 2026-12-03). Its upstream repository declares the MIT license; the build artifact carries the upstream LICENSE file.
- The separate `Build pinned Box64 ARM64 runtime component` workflow builds this source on native AArch64 Linux/glibc with ARM DynaRec enabled and validates the resulting ELF architecture.
- Wine 11.0 baseline source pin: `wine-mirror/wine@db11d0fe6a169c457e23d007e20404643d067aa8` (annotated upstream tag `wine-11.0`). This is a source pin only; it is not a built Android runtime. Audit per-file licensing and build dependencies before redistribution.
- Audit each component and every redistributed dependency's license.
- Build Box64 for AArch64 Linux/glibc, not as an Android-Bionic executable.
- Build the x86_64 Wine userspace and its required x86_64 libraries for execution through Box64.
- Preserve upstream notices and make corresponding source available where the license requires it.

### Gate B — runtime correctness

- Verify ELF class, endianness, machine type, interpreter, and dynamic dependencies.
- Verify the Box64 binary is AArch64 Linux/glibc and the Wine loader is x86_64 Linux.
- Run Box64 self-tests and a Wine initialization smoke test in the packaged root filesystem.
- Create a real prefix only through the real Wine initializer; never synthesize registry files or a ready marker.

### Gate C — Android integration

- Launch and supervise the Linux userspace process from the app's private storage.
- Validate Android process permissions, executable mappings, signal handling, shared memory, sockets, and filesystem behavior.
- Test on physical ARM64/Mali hardware before advertising compatibility.
- Add graphics translation only after the CPU/userspace launch path is stable.

## Current implementation status

The current APK has a native Android shell, runtime catalog/download verification, archive extraction, container workspaces, ELF inspection, and a JNI diagnostics bridge. The repository now contains a reproducible source-build workflow for a pinned Box64 ARM64/glibc component. A successful component build is not yet an installable runtime: it still needs a compatible glibc root filesystem, dependency closure, Wine x86_64 userspace, runtime packaging, JNI process supervision, and physical-device validation. Wine, graphics translation, real prefix initialization, and Windows process launching are not integrated. The engine readiness gate therefore remains closed.

## Upstream references

- Box64 official project: https://github.com/ptitSeb/box64
- Box64 compilation guidance: https://github.com/ptitSeb/box64/blob/main/docs/COMPILE.md
- WineHQ: https://www.winehq.org/
- Wine 11.0 release announcement and source reference: https://list.winehq.org/hyperkitty/list/wine-releases%40list.winehq.org/message/UL6L2GJ55VYUJ5KUMBZ3TZSXRFJ52QG6/
- Wine source mirror and LGPL notice: https://github.com/wine-mirror/wine

These references are discovery references, not immutable source pins. The build must record exact commit/tag identifiers before producing redistributable binaries.

## Box64 build pipeline

The repository workflow `.github/workflows/build-box64.yml` builds the pinned upstream revision on a native AArch64 Linux runner. The helper script refuses non-AArch64 hosts, enables ARM DynaRec, builds the Box64 target, verifies the ELF machine and interpreter, and places the upstream MIT license and build metadata beside the binary.

The resulting CI artifact is a **component build for engineering validation only**. It is not a complete runtime package and is not yet wired into Runtime Manager. The dynamic dependencies shown in `BUILD-INFO.txt` must be resolved inside the eventual glibc root filesystem before the binary can be used on Android. The build workflow result must be checked before treating the artifact as produced.
