MPV Native Libraries Required
=============================

Desktop playback uses libmpv. Without it the player shows an install hint
(and nothing will stream).

Windows (required for shipping)
-------------------------------
Place **one** player DLL under resources before packaging (gitignored; ~110 MB):

  mpv-2.dll

Do **not** ship both `mpv-2.dll` and `libmpv-2.dll` (that doubles package size).
CI renames/keeps only `mpv-2.dll`. Gradle inject puts it next to AniSurgeX.exe
for MSI, setup.exe, and portable zip.

Download (libmpv Windows builds / shinchiro or zhongfly mpv-dev):
  https://sourceforge.net/projects/mpv-player-windows/files/libmpv/

Extract the archive and copy the player DLL as:

  composeApp/src/desktopMain/resources/native/mpv-2.dll

Linux (required for shipping — same idea as Windows mpv-2.dll)
--------------------------------------------------------------
CI runs scripts/bundle-linux-libmpv.sh into:

  composeApp/src/desktopMain/resources/native/linux/

That directory is gitignored. Local packaging without it fails unless you pass
-PallowMissingLibmpv=true (debug only).

  # Fedora
  sudo dnf install mpv-libs patchelf
  ./scripts/bundle-linux-libmpv.sh

  # Debian/Ubuntu
  sudo apt install libmpv2 patchelf
  ./scripts/bundle-linux-libmpv.sh

Gradle prepareLinuxAppResources + injectLinuxNativeLibs put the tree at
lib/mpv/ and lib/app/resources/mpv/ inside deb/rpm/AppImage/portable zip, and
wrap the jpackage binary launcher so LD_LIBRARY_PATH includes lib/mpv.

A correct Linux package is typically 250MB+ (not ~150MB). If the player says
"Video player unavailable" / dnf install mpv-libs, the build was shipped without
the bundle — rebuild with the steps above.

Windows (DLL is NOT packed into the app JAR — keeps Linux packages small)
------------------------------------------------------------------------
Ship mpv-2.dll with the Windows portable / installer instead:

  From Linux/Fedora (cross-build portable zip + Temurin JRE + skiko-windows):
    ./gradlew :composeApp:createWindowsPortableZip \
      -PappVersion=0.18.5 -PappBuildNumber=143

  On Windows (native jpackage .exe + host portable zip):
    gradlew packageExe createPortableZip \
      -PappVersion=0.18.5 -PappBuildNumber=143

The app probes at runtime:
  - next to AniSurgeX.bat / AniSurgeX.exe / portable zip root
  - app/ and app/native/ (portable layout)
  - app/ and app/lib/ (jpackage layout)
  - PATH / bundled extract under temp

Without this DLL on Windows, video playback cannot start.

Linux
-----
Release packages (deb / rpm / AppImage / portable) ship a bundled tree at:

  <app>/lib/mpv/libmpv.so.2   (+ codec deps)

Built on CI via:

  scripts/bundle-linux-libmpv.sh composeApp/src/desktopMain/resources/native/linux

Gradle injects that folder into the jpackage image and launchers set
LD_LIBRARY_PATH so deps resolve (same idea as Windows mpv-2.dll).

Local packaging (from a machine with libmpv installed):

  # Fedora
  sudo dnf install mpv-libs patchelf
  # Debian/Ubuntu
  sudo apt install libmpv2 patchelf

  ./scripts/bundle-linux-libmpv.sh
  ./gradlew :composeApp:createPortableZip

Fallback if the bundle is missing: install the distro package and the app
still probes /usr/lib64/libmpv.so.2 etc.

  Fedora:  sudo dnf install mpv-libs
  Debian:  sudo apt install libmpv2
  Arch:    sudo pacman -S mpv

macOS
-----
  brew install mpv

The loader probes Homebrew paths:
  /opt/homebrew/lib/libmpv.dylib
  /usr/local/lib/libmpv.dylib

FFmpeg (downloads / remux)
--------------------------
Optional bundled tools for download remux:

  Windows:  native/ffmpeg.exe
  Linux:    native/ffmpeg

If missing, the app falls back to system ffmpeg / JAVE when available.

Desktop limitations
-------------------
- No iframe/WebView embed player (Megaplay / Aniko embed etc. auto-skipped).
- No in-app Cloudflare challenge UI (opens system browser only).
- DASH (.mpd) episode downloads are not supported yet.

Notes
-----
- Prefer shipping a new portable ZIP/MSI after player or shell fixes.
- EV code signing reduces Windows SmartScreen false positives (see signing/WINDOWS_SIGNING.md).
