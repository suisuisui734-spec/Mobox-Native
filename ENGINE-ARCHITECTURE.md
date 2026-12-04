# Engine architecture decision

## Target

Mobox-Native is an Android ARM64 application shell for a self-contained Linux userspace and Windows compatibility stack. The app must not require the user to install or configure Termux. Large executable runtime payloads remain separate, downloadable `.tzst` packages so the APK stays small.

## Chosen execution model

The target distribution is one APK with an embedded System Core. On first launch, the app extracts the APK-bundled Android-Bionic PRoot and ARM64/glibc Linux userspace with Box64 into app-private storage. Wine 11 remains a separately downloaded runtime package. Android does not grant ordinary apps permission to call `chroot`, so the intended unprivileged launch path is an Android-Bionic PRoot executable supervising the Linux guest through ptrace.

1. Android UI and lifecycle remain Java/Kotlin on `arm64-v8a`.
2. An Android-Bionic PRoot binary provides the rootless guest filesystem view. Its source is pinned to the Termux-maintained PRoot project; it is a standalone native component, not a requirement to install the Termux application.
3. The glibc AArch64 root filesystem provides the Linux userspace ABI and runtime libraries required by the engine stack.
4. Box64 is built as an AArch64 Linux executable with its ARM64 dynamic recompiler enabled. It translates x86_64 Linux ELF execution and bridges selected host libraries.
5. The x86_64 Wine userspace runs under Box64. Wine loads Windows PE programs and implements Windows APIs. Box64 does **not** directly load Windows PE files.
6. Graphics translation (for example DXVK or VKD3D-Proton) is a later, separately versioned layer. It must use the host's supported Vulkan path and be validated on the target Mali device.

This separation is important: PRoot is the rootless Linux userspace launcher, Box64 is the Linux x86_64 userspace emulator, and Wine is the Windows API compatibility layer. A Windows game is not made runnable merely by placing these binaries side by side.

## Explicit exclusions for the first execution milestone

- No ARM64EC-first design.
- No claim that native ARM64 Wine alone can execute arbitrary x86_64 Windows games.
- No assumption that Android NDK output is interchangeable with a glibc Linux userspace binary.
- No arbitrary prebuilt runtime archives or mixed third-party forks.
- No automatic enablement of the launch button until the complete process chain is present and tested.

## Runtime package boundaries

The app shell and runtime payload are versioned independently. A future combined runtime must identify its unique ID and semantic version, target ABI and userspace ABI, archive format and size limits, upstream revisions, component versions, licenses, HTTPS URL, SHA-256 digest, and companion-package constraints.

The catalog must remain empty until the complete combined runtime has been independently verified. Installation must stage, validate, and atomically promote the payload; a successful download alone must not mark a runtime usable.

## Build and validation gates

### Gate A — source and toolchain

- Box64: `ptitSeb/box64@76a690cf67ccdfd45900751873d972954001b12c`; built on native AArch64 Linux/glibc with ARM DynaRec enabled.
- PRoot: `termux/proot@c0b2d098469a64a88c0a7e240b1a1dc252988cdb`; built for Android Bionic ARM64 using Android NDK 27.2.12479018 and static talloc 2.5.0.
- Wine 11.0: `wine-mirror/wine@db11d0fe6a169c457e23d007e20404643d067aa8`; build target is x86_64 Linux/glibc with i386 + x86_64 WoW64 PE support.
- Audit each component and every redistributed dependency's license.
- Build Box64 for AArch64 Linux/glibc, not as an Android-Bionic executable.
- Build the x86_64 Wine userspace and its required x86_64 libraries for execution through Box64.
- Preserve upstream notices and make corresponding source available where the license requires it.

### Gate B — runtime correctness

- Verify ELF class, endianness, machine type, interpreter, and dynamic dependencies.
- Verify the Android PRoot executable is Bionic ARM64, Box64 is glibc AArch64, and the Wine loader is x86_64 Linux.
- Run PRoot on a physical Android device with the target kernel/SELinux policy.
- Run Box64 self-tests and a Wine initialization smoke test inside the packaged rootfs.
- Create a real prefix only through the real Wine initializer; never synthesize registry files or a ready marker.

### Gate C — Android integration

- Launch and supervise the Linux userspace process from app-private storage.
- Validate Android process permissions, ptrace behavior, executable mappings, signals, shared memory, sockets, and filesystem behavior.
- Test on physical ARM64/Mali hardware before advertising compatibility.
- Add graphics translation only after the CPU/userspace launch path is stable.

## Current implementation status

The Android shell, online runtime catalog/download verification, archive extraction, container workspaces, ELF inspection, and JNI diagnostics bridge are implemented. Reproducible build workflows exist for pinned Box64, an Ubuntu Noble ARM64 glibc rootfs, Android PRoot, and Wine 11 WoW64. The component packages are not yet combined or wired into the app, Wine prefix initialization and Android process supervision are not implemented, and Windows process launching remains disabled. Physical-device validation is required before calling the engine functional.

## Upstream references

- Box64: https://github.com/ptitSeb/box64
- Box64 compilation: https://github.com/ptitSeb/box64/blob/main/docs/COMPILE.md
- Termux-maintained PRoot: https://github.com/termux/proot
- WineHQ: https://www.winehq.org/
- Wine source mirror: https://github.com/wine-mirror/wine
