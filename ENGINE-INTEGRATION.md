# Native engine integration status

## Integrated in the repository

- Android ARM64 app shell, runtime manager, container lifecycle, EXE selection and per-container Wine prefix workspace.
- Published composite Wine 11 + Box64 + Android PRoot runtime v0.1.0. The APK workflow downloads it and verifies the exact SHA-256 before the bundled build.
- Java PRoot argument-vector builder and bind-mount API.
- Wine prefix initializer invoking `wineboot -u`, checking its exit status and registry hive before marking a prefix.
- Windows EXE supervisor using PRoot → Box64 → Wine 11.
- Runtime CLI smoke test that attempts PRoot guest-shell, Box64 version, and Wine version commands on the installed device.
- JNI Vulkan loader probe enumerating Android physical-device properties and swapchain-extension visibility.
- Embedded X11/hosted graphics source from a recursively pinned GPL-3.0 submodule.
- Experimental `EmbeddedX11Display` lifecycle: app_process server, same-UID Binder startup handshake, per-session Xauthority cookie, X11 connection, Android `SurfaceView`, and basic touch/keyboard forwarding.
- Experimental `GameDisplayActivity` starts the X11 session before invoking Wine and binds the display socket/authority path into the PRoot guest.
- SAF game-folder importer copies nested game data/DLLs into a container with bounded size/entry count and lists discovered `.exe` files.
- Wine starts with the selected executable's directory as PRoot working directory; relative path traversal is rejected.
- Embedded X11 screen dimensions follow the container's configured resolution.
- Game display includes an optional basic overlay mapping WASD, E/Q, Space, Shift, Ctrl and Tab touch buttons to X11 keyboard events; active virtual keys are released on teardown.
- In-app open-source license notice display.

## Not yet proven or still missing

- No physical-device test result is recorded for the complete app_process → X11 → PRoot → Box64 → Wine chain.
- The runtime smoke test is a command-line diagnostic only; it does not initialize a Wine prefix or run a GUI game.
- Wine prefix initialization is implemented in source but not verified on the target phone.
- Embedded X11 server startup, Binder authentication, display number allocation, socket path, and Surface presentation need physical-device validation.
- The embedded X11 renderer is not Wine's Direct3D backend. There is no validated WineD3D/OpenGL or DXVK/Vulkan graphics translation path yet.
- VKD3D-Proton/Direct3D 12 support is not integrated.
- Audio routing, full gamepad/XInput/DirectInput axes and triggers, haptics, suspend/resume and robust process-tree shutdown are incomplete. The current overlay is keyboard emulation, not a virtual gamepad.
- No compatibility list, benchmark, FPS/frame-pacing, thermal, or memory results exist for the Infinix Hot 50 4G.

## Required validation gates

1. Install the bundled APK on physical ARM64 Android and inspect the PRoot, Box64 and Wine smoke-test logs.
2. Initialize a Wine prefix and confirm registry state persists across app restarts.
3. Start the embedded X server; verify its same-UID app_process context, Binder handshake, display allocation, socket and Xauthority files.
4. Launch a small X11 test client in the guest and confirm rendering to the app SurfaceView. Then test a simple Wine GUI program.
5. Verify the GPU and Vulkan extension set on the actual Mali device before selecting a Direct3D translation route.
6. Integrate an appropriate WineD3D/OpenGL or DXVK/Vulkan path for Direct3D 9/10/11. Only add VKD3D-Proton after a distinct Direct3D 12 validation.
7. Add audio output, touch/gamepad controls, window handling, crash logs and clean termination.
8. Run a repeatable game compatibility and performance matrix before describing the emulator as comparable to Winlator.

## Launch policy

A passing structural preflight or CLI smoke test must never be presented as `Engine Ready`. The game path is experimental until the display, graphics, input, audio and real game launch pass on the target device.
