# Online Runtime Manager

The Android app reads `runtime-catalog.json` from this repository's raw HTTPS endpoint. Each catalog item must include:

- `id`: stable package identifier (letters, digits, dot, underscore, hyphen)
- `version`: package version using the same safe identifier rules
- `name`: display name
- `abi`: currently `arm64-v8a`
- `url`: direct HTTPS download URL (redirects are intentionally rejected)
- `size_bytes`: exact archive size
- `sha256`: trusted 64-character SHA-256 digest

Example item (documentation only; not a real package and must not be copied as a release):
```json
{
  "id": "example-runtime",
  "version": "1.0.0",
  "name": "Example ARM64 runtime",
  "abi": "arm64-v8a",
  "url": "https://downloads.example.invalid/runtime.tar.zst",
  "size_bytes": 123456,
  "sha256": "aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa"
}
```

Downloads are stored in the app-private directory `files/runtimes/<id>/<version>/package.verified`.
The app enforces HTTPS, exact size, a 4 GiB per-package upper bound, and SHA-256 verification. It rejects redirects and removes partial files after errors.

**Important limitations:** this phase does not extract archives, execute downloaded binaries, install Wine/Box64, create Wine prefixes, or launch Windows games. Those steps require a separately reviewed archive extractor and a real, license-compatible ARM64 runtime package with a verified release digest. The catalog is intentionally empty until such a package is published and checked.
