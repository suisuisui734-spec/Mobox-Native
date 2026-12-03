# Mobox Native

An Android-native application shell for a standalone Mobox-style Windows compatibility environment.

## Current status
This repository is an initial Android application scaffold. It does **not** yet contain the Mobox runtime, Wine, Box64, graphics drivers, or a working Windows-game execution engine. No Termux dependency is included in the app shell.

## Goals
- Native Android UI; no user-facing Termux setup.
- Runtime catalog and verified package download/install workflow.
- Container/prefix management.
- Native input and file selection.
- A separately maintained ARM64 userspace and compatibility-engine integration.

## Build
Open this project in Android Studio with JDK 17 and Android SDK 35, then build the `app` module.

## Architecture
- `app/src/main/java/.../MainActivity.java`: native entry point and dashboard.
- `RuntimeCatalog.java`: runtime metadata model.
- `RuntimeManager.java`: safe runtime package download, SHA-256 verification, and private app storage.
- `native/`: reserved for a future JNI bridge and native engine.

## Important
The runtime manager deliberately installs only packages described by a trusted catalog with a pinned SHA-256. Do not ship arbitrary executable payloads or download unverified binaries. Mobox and its components retain their respective licenses and notices; audit upstream licenses and redistribution terms before bundling anything.
