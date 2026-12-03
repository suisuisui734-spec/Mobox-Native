# Online Runtime Manager

The Android app reads `runtime-catalog.json` from this repository's raw HTTPS endpoint. Each catalog item must include:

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

**Important limitations:** the catalog remains empty until a real package and its digest are published. TAR.ZST extraction does not make a Linux userspace runnable: this app still does not execute extracted binaries, install Wine/Box64, create Wine prefixes, or launch Windows games. Hard links, device nodes and FIFOs are deliberately rejected.
