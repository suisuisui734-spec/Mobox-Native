#!/usr/bin/env bash
set -euo pipefail

SOURCE_DIR="${1:-upstream/wine}"
ROOTFS="${2:-dist/wine-rootfs}"
OUTPUT="${3:-dist/mobox-wine11-wow64-x86_64.tar.zst}"
EXPECTED_COMMIT="db11d0fe6a169c457e23d007e20404643d067aa8"

if [[ "$(uname -m)" != "x86_64" ]]; then
  echo "Wine 11 WoW64 build must run on native x86_64 Linux." >&2
  exit 2
fi
for tool in make gcc debootstrap chroot tar zstd sha256sum; do command -v "$tool" >/dev/null; done
[[ -f "$SOURCE_DIR/configure" ]] || { echo "Wine source not found: $SOURCE_DIR" >&2; exit 2; }
ACTUAL_COMMIT="$(git -C "$SOURCE_DIR" rev-parse HEAD)"
[[ "$ACTUAL_COMMIT" == "$EXPECTED_COMMIT" ]] || { echo "Unexpected Wine source revision: $ACTUAL_COMMIT" >&2; exit 3; }

mkdir -p "$(dirname "$ROOTFS")" "$(dirname "$OUTPUT")"
SOURCE_DIR="$(realpath "$SOURCE_DIR")"
ROOTFS="$(realpath -m "$ROOTFS")"
OUTPUT="$(realpath -m "$OUTPUT")"
if [[ ! -x "$ROOTFS/bin/sh" ]]; then
  debootstrap --arch=amd64 --variant=minbase --components=main,universe noble "$ROOTFS" http://archive.ubuntu.com/ubuntu
fi

# Install the distro's Wine runtime dependency closure into the guest rootfs.
# The pinned Wine 11 build is installed over the distro package afterwards.
# Keep the guest runtime's ELF dependency closure explicit. Wine's Unix
# ntdll module needs libunwind.so.8; relying on transitive package metadata
# made the first composite build fail during Wine's install-time checks.
chroot "$ROOTFS" /bin/sh -c 'export DEBIAN_FRONTEND=noninteractive; apt-get update; apt-get install -y --no-install-recommends wine64 libunwind8 ca-certificates; apt-get clean; rm -rf /var/lib/apt/lists/*; ldconfig'
test -e "$ROOTFS/lib/x86_64-linux-gnu/libunwind.so.8" -o -e "$ROOTFS/usr/lib/x86_64-linux-gnu/libunwind.so.8" || {
  echo "Wine rootfs is missing libunwind.so.8 after dependency installation" >&2
  exit 4
}

# Wine's install helper may execute the freshly built Unix loader.
# Resolve and preload the host libunwind explicitly so the loader does not
# depend on an ambient ld.so search path under sudo/CI.
UNWIND_LIB="$(ldconfig -p | awk '$1 == "libunwind.so.8" && $2 ~ /x86-64/ { print $NF; exit }')"
if [[ -z "$UNWIND_LIB" || ! -r "$UNWIND_LIB" ]]; then
  echo "Host libunwind.so.8 is not visible to the Wine build process" >&2
  ldconfig -p | grep -i unwind >&2 || true
  exit 5
fi
export LD_PRELOAD="$UNWIND_LIB${LD_PRELOAD:+:$LD_PRELOAD}"

mkdir -p build/wine11
(
  cd build/wine11
  "$SOURCE_DIR/configure" --enable-archs=i386,x86_64 --disable-tests --prefix=/usr
  make -j"${BUILD_JOBS:-2}"
  make install DESTDIR="$ROOTFS"
)

install -d "$ROOTFS/usr/share/doc/mobox-native"
for notice in COPYING COPYING.LIB LICENSE; do
  if [[ -f "$SOURCE_DIR/$notice" ]]; then install -m 0644 "$SOURCE_DIR/$notice" "$ROOTFS/usr/share/doc/mobox-native/WINE-$notice"; fi
done
printf '%s\n' "$EXPECTED_COMMIT" > "$ROOTFS/usr/share/doc/mobox-native/WINE-UPSTREAM-COMMIT.txt"
cat > "$ROOTFS/mobox-runtime.json" <<'EOF'
{
  "schema_version": 1,
  "runtime_id": "wine11-wow64",
  "runtime_version": "11.0",
  "target_abi": "arm64-v8a",
  "guest_abi": "x86_64-linux-gnu",
  "wine_architectures": ["i386", "x86_64"],
  "wine_included": true
}
EOF
{
  echo "Component: Wine 11.0 WoW64"
  echo "Upstream: wine-mirror/wine@$EXPECTED_COMMIT"
  echo "Target: x86_64 Linux/glibc"
  echo "PE architectures: i386 + x86_64 (WoW64)"
  echo "Build: --enable-archs=i386,x86_64 --disable-tests"
  echo "This is a Wine userspace component; it requires Box64 and an ARM64 Linux userspace for Android execution."
} > "$ROOTFS/usr/share/doc/mobox-native/BUILD-INFO.txt"

chroot "$ROOTFS" /usr/bin/wine --version
# Normalize only absolute symlinks that resolve inside the Wine guest root.
# Remove device nodes from /dev; Android PRoot supplies virtual devices at runtime.
python3 - "$ROOTFS" <<'PY'
import os,pathlib,stat,sys,shutil
root=pathlib.Path(sys.argv[1]).resolve()
dev=root/'dev'
if dev.is_symlink() or (dev.exists() and not dev.is_dir()): dev.unlink()
if dev.exists():
    for child in dev.iterdir():
        shutil.rmtree(child) if child.is_dir() and not child.is_symlink() else child.unlink()
dev.mkdir(exist_ok=True)
for current,dirs,files in os.walk(root,followlinks=False):
    for name in dirs+files:
        p=pathlib.Path(current)/name
        if p.is_symlink():
            target=os.readlink(p)
            candidate=pathlib.Path(os.path.normpath(os.fspath(root/target.lstrip('/')))) if target.startswith('/') else os.path.normpath(os.fspath(p.parent/target)))
            if candidate!=root and root not in candidate.parents: raise SystemExit(f"symlink escapes Wine root: {p} -> {target}")
            if target.startswith('/'):
                p.unlink(); p.symlink_to(os.path.relpath(candidate,p.parent))
        elif not (stat.S_ISDIR(p.lstat().st_mode) or stat.S_ISREG(p.lstat().st_mode)):
            p.unlink()
PY

(
  cd "$ROOTFS"
  find . -mindepth 1 -printf '%P\\0' |
    tar --null -T - --zstd --hard-dereference --numeric-owner --owner=0 --group=0 -cf "$OUTPUT"
)
sha256sum "$OUTPUT" | tee "$OUTPUT.sha256"
printf 'Package: %s\n' "$OUTPUT"
printf 'Size: %s bytes\n' "$(stat -c '%s' "$OUTPUT")"
