# Mobox Native

An Android-native application shell for a standalone Mobox-style Windows compatibility environment.

## Current status

The Android shell includes an online runtime catalog, SHA-256-verified archive downloads, safe ZIP/TAR.ZST extraction, and an app-private container workspace manager. It does **not** yet contain a working Mobox engine, Wine, Box64, graphics drivers, or Windows-game execution support. No user-facing Termux setup is required by the app shell.

## Available in the current scaffold

- Native Android dashboard and online runtime catalog.
- Runtime package download with HTTPS, declared-size, and SHA-256 validation.
- ZIP and TAR.ZST extraction with path and archive-entry safety checks.
- Create, list, inspect, and delete isolated container workspaces.
- Per-container metadata for resolution, graphics-backend preference, and runtime assignment.
- Private prefix directory reserved for later Wine initialization.

**Prefix status:** the manager currently creates an empty prefix workspace only. It does not initialize a Wine prefix until a genuine Wine ARM64 runtime and initialization runner are integrated.

## Build

Open this project in Android Studio with JDK 17 and Android SDK 35, then build the `app` module. CI runs unit tests and assembles a debug APK.

## Architecture

- `MainActivity.java`: native dashboard, container UI, and runtime manager.
- `ContainerConfig.java` / `ContainerManager.java`: validated per-container metadata and private storage lifecycle.
- `RuntimeCatalog.java` / `RuntimeRepository.java`: catalog schema and online metadata.
- `RuntimeManager.java`: package download, digest verification, and extraction.
- `RuntimeArchiveExtractor.java`: bounded ZIP/TAR.ZST extraction.
- Native engine/JNI bridge: future work; no game execution is available yet.

## Security and licensing

The runtime manager accepts only catalog entries with HTTPS URLs, bounded package sizes, and pinned SHA-256 digests. Keep the catalog empty until a real package has been sourced, license-audited, and its exact size and digest independently verified. Do not bundle arbitrary executable payloads. Mobox and its components retain their respective licenses and notices; audit upstream licenses and redistribution terms before bundling anything.
