# Third-party notices and source provenance

Mobox-Native is an independent Android application. It does not package or invoke the Winlator APK. It integrates the following upstream source projects and runtime components.

## Box64

- Source: https://github.com/ptitSeb/box64
- Pinned revision: `76a690cf67ccdfd45900751873d972954001b12c`
- License: MIT
- Role: translates x86_64 Linux userspace code for the AArch64 glibc guest.
- The runtime guest includes the upstream license notice under its documentation directory.

## Wine 11

- Source: https://github.com/wine-mirror/wine
- Pinned revision: `db11d0fe6a169c457e23d007e20404643d067aa8`
- Version: Wine 11.0, WoW64 build supporting i386 and x86_64 PE applications.
- License: GNU LGPL 2.1 or later, as stated by the pinned Wine source tree.
- Role: Windows API compatibility and PE executable loader.
- The runtime guest contains Wine license/copyright texts under `/usr/share/doc/mobox-native/` (including the source-provided `COPYING.LIB` notice).

## PRoot

- Source: https://github.com/termux/proot
- Pinned revision: `c0b2d098469a64a88c0a7e240b1a1dc252988cdb`
- License: GNU GPL version 2, from the pinned upstream `COPYING` file.
- Role: rootless Linux guest filesystem and process namespace view on Android.
- The Android ARM64 runtime component must retain its upstream `COPYING` notice.

## Embedded X11 server and Android presentation

- Source: https://github.com/mekhontsev/magicdesk
- Pinned revision: `a7de3328e692d7da8fa3ad6bcc8db3ff21de41f5`
- Native X11 source: https://github.com/mekhontsev/magicdesk-x11
- Pinned native X11 revision: `0676518439b125cda7b4dd19a58f6763afbf81b2`
- License: GNU GPL version 3. The root `LICENSE` file and the in-app license screen carry the GPL text.
- Role: embedded X11 server, Android surface presentation, and basic X11 input transport.
- The application source is included as the recursively pinned Git submodule `third_party/magicdesk-source`; its upstream and nested dependency notices are retained in the submodule and packaged license assets.

## Keyboard data

- The XKB data asset is taken from the pinned MagicDesk source distribution (xkeyboard-config 2.48).
- It is used as keyboard layout data by the embedded X11 server.
- The complete originating source and its license metadata remain available through the pinned source submodule.

## Distribution and modification notes

- The embedded X11 integration makes this application distribution subject to GPL-3.0 obligations. The corresponding source tree and recursive source dependencies are pinned in this repository.
- Wine and PRoot carry separate LGPL/GPL obligations. Their exact upstream notices must remain with the runtime payload and any redistribution of that payload.
- Box64's MIT notice must remain with its runtime payload.
- Do not strip third-party notices from APKs or runtime archives.
- A successful compile does not establish that every binary has been audited for redistribution compliance. Check each component archive and nested dependency before making public releases.
