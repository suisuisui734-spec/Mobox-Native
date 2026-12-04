# Native engine integration status

## Implemented in source

- Android ARM64 application UI, runtime manager and isolated container workspaces.
- Published composite Wine 11 + Box64 + PRoot runtime package (release `v0.1.0`) and catalog entry with exact size and SHA-256.
- Runtime download/import verification, safe archive extraction and ELF architecture inspection.
- Java PRoot argument-vector builder with explicit bind mounts (no shell interpolation of paths).
- Wine prefix initializer that launches `wineboot -u`, waits with a timeout, checks the registry hive, and writes a readiness marker only after the command exits successfully.
- Windows EXE selection and process supervision code.
- `RuntimeSmokeTest`, which attempts PRoot guest-shell startup, Box64 `--version`, and Wine `--version` on the installed device.
- UI launch gate that distinguishes the runtime command smoke test from full game readiness.
- JNI Vulkan diagnostics that call Android's Vulkan loader, enumerate physical devices and report basic device/API/swapchain information; this does not load an alternate driver or validate DXVK.

## Not yet complete or proven

- The smoke test has not yet been reported as passing on a physical Infinix Hot 50 4G.
- A real Wine prefix has not yet been confirmed on that physical device.
- No Android-integrated X server/window surface is present; a Windows GUI game cannot yet be rendered in the app.
- No validated Mali-compatible graphics translation path is integrated. Android's Vulkan feature declaration is only a capability hint, not a DXVK/VKD3D test.
- No complete audio routing, touch controls/gamepad mapping, window focus, suspend/resume, process tree cleanup or per-game profile system.
- No benchmark or compatibility results for Windows games.
- Native JNI is currently a diagnostics bridge; it is not a replacement game launcher.

## Required gates

1. Run the command smoke test on physical ARM64 Android and retain the PRoot, Box64 and Wine logs.
2. Verify that `wineboot -u` creates a reusable prefix and that process environment/library lookup is correct.
3. Integrate and license-audit a standalone Android display server/window backend, with lifecycle and rendering connected to the app.
4. Probe the actual Vulkan physical device and extensions; choose a Mali-compatible graphics path based on evidence. Do not use Turnip as a generic Mali driver.
5. Integrate and validate the appropriate WineD3D/OpenGL or Vulkan + DXVK path; add VKD3D only for a tested Direct3D 12 path.
6. Add audio, touch/gamepad input, controller profiles, process supervision, crash reporting and per-game options.
7. Run a compatibility and performance test matrix on the target phone before claiming parity with Winlator.
