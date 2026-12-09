#!/bin/bash
# Build unsigned macOS DMG + portable zip (must run on macOS — jpackage requirement).
# Produces arch-tagged names:
#   Anisurge-macos-arm64.dmg / Anisurge-macos-arm64-portable.zip  (Apple Silicon)
#   Anisurge-macos-x64.dmg   / Anisurge-macos-x64-portable.zip    (Intel x86_64)
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
cd "$SCRIPT_DIR"

if [[ "$OSTYPE" != darwin* ]]; then
  echo "macOS DMG builds require a Mac. Options:"
  echo "  1. Run this script on macOS"
  echo "  2. Push a tag and use GitHub Actions job: build-macos (matrix arm64 + x64)"
  exit 1
fi

VERSION_NAME="${1:-$(grep '^app-version' gradle/libs.versions.toml | sed 's/.*= *"\(.*\)"/\1/')}"
BUILD_NUMBER="${2:-$(grep '^app-buildNumber' gradle/libs.versions.toml | sed 's/.*= *"\(.*\)"/\1/')}"

HOST_ARCH="$(uname -m)"
case "$HOST_ARCH" in
  arm64|aarch64) ARCH_LABEL="arm64" ;;
  x86_64) ARCH_LABEL="x64" ;;
  *) ARCH_LABEL="$HOST_ARCH" ;;
esac

echo "Building Anisurge $VERSION_NAME+$BUILD_NUMBER for macOS ($ARCH_LABEL, host=$HOST_ARCH)..."
chmod +x gradlew
./gradlew :composeApp:packageDistributionForCurrentOS :composeApp:createPortableZip --no-daemon \
  -PappVersion="$VERSION_NAME" \
  -PappBuildNumber="$BUILD_NUMBER"

mkdir -p dist
DMG_FILE=$(find composeApp/build/compose/binaries/main/dmg -name '*.dmg' 2>/dev/null | head -n 1 || true)
ZIP_FILE=$(find composeApp/build/distributions -name '*.zip' 2>/dev/null | head -n 1 || true)

if [[ -n "$DMG_FILE" ]]; then
  cp "$DMG_FILE" "dist/Anisurge-macos-${ARCH_LABEL}.dmg"
  echo "DMG: dist/Anisurge-macos-${ARCH_LABEL}.dmg"
else
  echo "DMG: (not found)"
fi
if [[ -n "$ZIP_FILE" ]]; then
  cp "$ZIP_FILE" "dist/Anisurge-macos-${ARCH_LABEL}-portable.zip"
  echo "Portable zip: dist/Anisurge-macos-${ARCH_LABEL}-portable.zip"
else
  echo "Portable zip: (not found)"
fi

echo ""
echo "Note: CI builds BOTH arm64 and x64. Local run only produces the host arch ($ARCH_LABEL)."
echo "Intel Mac users need Anisurge-macos-x64.*; Apple Silicon needs Anisurge-macos-arm64.*"
