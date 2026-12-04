# Mobox Native

Mobox-Native is an independent Android ARM64 Windows-compatibility environment. It is built from source and upstream components; it does **not** copy, repackage, or require the Winlator APK.

## Current status

The project now integrates an Android application shell, container/runtime management, a Wine 11 + Box64 + PRoot runtime, a command smoke test, native Vulkan diagnostics, and an embedded X11 source module with an Android `SurfaceView` session.

It is still an **experimental emulator integration**, not a finished emulator equivalent to Winlator. There is no recorded physical-device test proving that the PRoot → Box64 → Wine → X11 process chain successfully launches and displays a Windows game on the Infinix Hot 50 4G.

## Runtime

The composite runtime is published as release `v0.1.0`:

- Asset: `mobox-native-full-arm64-wine11.tar.zst`
- Size: 745,447,674 bytes
- SHA-256: `5f368114a033800502fa39ba23f09f450faabcef93f863b6d441721307f14f1f`
- Components: Android ARM64 PRoot, Ubuntu ARM64/glibc guest, Box64 ARM64, Wine 11 WoW64 x86_64.
- Release: https://github.com/suisuisui734-spec/Mobox-Native/releases/tag/v0.1.0

The APK pipeline verifies the published runtime digest. The existing Wine 11 runtime is reused; ordinary app builds do not rebuild the Wine toolchain. 

The container model accepts only the `auto` graphics profile until a real backend has been integrated; old placeholder values (`turnip`, `virgl`, `system`) migrate to `auto`.

## Implemented in source

- Native Android dashboard, runtime manager, container workspace lifecycle, complete Windows game-folder import (including nested data/DLL files), EXE selection, and container-sized X11 output.
- Winlator-inspired container-first navigation: container list with run/context actions, game library and settings sections.
- Container setup wizard with per-container display resolution, available renderer profile and Box64 preset; tabbed General, Graphics, Advanced and Games configuration pages.
- Runtime smoke test is optional diagnostics in Settings; it is not a user-facing prerequisite for opening the game list. Android emulator instrumentation is not part of the CI workflow.
- Online and bundled APK variants.
- Runtime archive download/import, digest verification, bounded extraction, manifest and ELF checks.
- Java PRoot argument-vector builder, Wine prefix initialization flow and Wine process supervisor.
- Device-side command smoke test attempting PRoot guest shell, Box64 `--version`, and Wine `--version`.
- JNI Vulkan physical-device enumeration (GPU identity, API/driver version, graphics-queue visibility, BC/ETC2/ASTC texture-compression features, and swapchain-extension visibility).
- Android host EGL/OpenGL ES pbuffer probe (vendor, renderer and GLES version); this does not claim guest desktop OpenGL/GLX support.
- Bounded process-tree termination for the PRoot game process and embedded X11 app_process session.
- Embedded X11 server source integration from a pinned GPL-3.0 source submodule.
- Experimental X11 session bridge: app_process launch, session/authentication handshake, X11 connection, Android `SurfaceView`, per-container resolution, Xauthority/socket bind mounts, direct touch/keyboard forwarding, a basic optional on-screen WASD/action-key overlay, and a basic physical gamepad-to-keyboard fallback (left stick/D-pad plus common face/shoulder buttons). This is not XInput/DirectInput emulation.
- Game EXEs launch with the containing folder as Wine's working directory, so relative DLL and game-data lookups have the correct base path.
- In-app display of open-source license notices.

## Remaining blockers before claiming game compatibility

- PRoot, Box64, Wine prefix initialization, and the embedded X11 server have not been proven together on the target physical Android device.
- The X11 server's Android process startup, Unix socket, Binder handshake, and Vulkan/software surface presentation still require device testing.
- The embedded X11 renderer is not a Direct3D translation layer. WineD3D/OpenGL or DXVK/Vulkan must be integrated and validated separately.
- VKD3D-Proton/Direct3D 12 has not been integrated or validated.
- The Mali Vulkan driver and required extensions must be measured on the target phone. Turnip is not a generic Mali driver.
- Audio routing, native XInput/DirectInput gamepad interfaces, controller configuration, haptics, and robust window focus management remain incomplete. Basic physical controllers can be mapped to keyboard events for games that support keyboard controls.
- Frame pacing, memory pressure, thermal behavior, and a real Windows game compatibility matrix have not been measured.

The app keeps game launching experimental and requires runtime preflight. A successful APK build, Vulkan enumeration, or runtime command smoke test is not a successful game test.

## Build

GitHub Actions builds:
- `onlineDebug`: application with runtime downloaded through the verified catalog/release.
- `bundledDebug`: application with the pinned Wine 11 runtime embedded in the APK.

The bundled APK is large because the compressed runtime itself is about 711 MiB.

## Source and licenses

The embedded X11 source is included as a recursively pinned submodule under `third_party/magicdesk-source`. It is GPL-3.0; the corresponding source, root license, third-party notices, and in-app license screen are provided. Wine is LGPL-2.1-or-later, PRoot is GPL-2.0, and Box64 is MIT. See [THIRD-PARTY-NOTICES.md](THIRD-PARTY-NOTICES.md).

