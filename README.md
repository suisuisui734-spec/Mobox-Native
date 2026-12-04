# Mobox Native

An Android-native application shell for a standalone Mobox-style Windows compatibility environment.

## Current status

Mobox-Native is an independent Android ARM64 compatibility-environment project. It is **not yet a finished Windows-game emulator and is not currently equivalent to Winlator**.

The Wine 11 + Box64 + Android PRoot runtime is published as release `v0.1.0`. The package is 745,447,674 bytes and its published SHA-256 is `5f368114a033800502fa39ba23f09f450faabcef93f863b6d441721307f14f1f`. The APK build pipeline verifies this digest before producing the bundled variant.

The app now contains a Java process path and a device-side command smoke test that attempts PRoot, Box64 `--version`, and Wine `--version`. **A passing command smoke test still does not mean a game can be displayed or played.** No physical-device result is recorded in this repository.

## Implemented

- Android dashboard, app icon, runtime status and container management UI.
- Online and bundled runtime APK variants; the bundled variant imports and extracts the pinned composite runtime.
- Runtime download integrity checks, catalog metadata, SHA-256 verification and bounded TAR.ZST/ZIP extraction.
- Container workspaces and per-container Wine prefix directories.
- Java PRoot argument-vector construction, Wine prefix initialization code, Windows EXE selection and process supervision code.
- Structural runtime checks, a command smoke test for PRoot/Box64/Wine, and a JNI Vulkan physical-device probe (GPU name, Vulkan API/driver version, and swapchain-extension visibility).
- Source-pinned build workflows for PRoot, Box64/glibc and Wine 11 WoW64.

## Known blockers before game support

- **No Android X display/window backend is integrated.** The app cannot yet show a Windows game window.
- **No complete graphics translation stack is integrated.** Vulkan capability reporting does not mean DXVK, VKD3D-Proton or a Mali-compatible driver works.
- Audio output, touch/gamepad input mapping, focus/window lifecycle and clean game-session shutdown are incomplete.
- Wine prefix creation and the PRoot → Box64 → Wine chain still require successful tests on physical ARM64 Android.
- Mali/Vulkan compatibility, frame pacing, memory use, thermal behavior and real game compatibility have not been measured.

Game launch is deliberately gated in the app while the display backend is absent. The runtime command smoke test is diagnostic only; it must not be presented as a game-compatibility test.

## Build and artifacts

GitHub Actions builds:
- `onlineDebug`: small app shell; runtime is installed from the verified release/catalog.
- `bundledDebug`: app plus the pinned Wine 11 runtime payload.

The bundled artifact is large because the runtime is approximately 711 MiB. The source repository and release are the authoritative sources for APK and runtime artifact metadata.

## Security and licensing

The runtime manager accepts only catalog entries with HTTPS URLs, bounded package sizes, and pinned SHA-256 digests. Keep the catalog empty until a real package has been sourced, license-audited, and its exact size and digest independently verified. Do not bundle arbitrary executable payloads. Preserve upstream notices and comply with each component's redistribution/source obligations.
