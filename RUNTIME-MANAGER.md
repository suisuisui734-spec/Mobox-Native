# Online Runtime Manager

The Android app reads `runtime-catalog.json` from this repository's raw HTTPS endpoint. Each catalog item must include:

- `id`: stable package identifier (letters, digits, dot, underscore, hyphen)
- `version`: package version using the same safe identifier rules
- `name`: display name
- `abi`: currently `arm64-v8a`
- `url`: direct HTTPS download URL (redirects are intentionally rejected)
- `size_bytes`: exact archive size
- `sha256`: trusted 64-character SHA-256 digest
- `archive_format`: currently only `zip`

The downloader stores the package under the app-private directory `files/runtimes/<id>/<version>/package.verified`. It enforces HTTPS, exact size, a 4 GiB package ceiling, and SHA-256 verification. Redirects are rejected.

ZIP extraction re-hashes the stored archive, rejects absolute paths, traversal components, backslashes, duplicate entries, and expansion beyond configured limits. It extracts to a staging directory and only renames it into place after successful completion. ZIP metadata is not allowed to create symlinks or restore permissions.

**Important limitations:** the catalog remains empty until a real package and its digest are published. This version supports ZIP only; it does not extract `.tar.zst`, `.tzst`, or other archive formats. It does not execute extracted binaries, install Wine/Box64, create Wine prefixes, or launch Windows games. Linux runtime executable permissions and the full Mobox userspace still require a separately reviewed integration.
