#!/usr/bin/env bash
# Builds self-contained macOS / Linux deliverables of Nova Striker (no Java needed by players).
#
# Produces in dist/:
#   macOS:  NovaStriker-<ver>-macos-<arch>.zip     NovaStriker.app (bundled runtime)
#           NovaStriker-<ver>-macos-<arch>.dmg     disk image          (with --installer)
#   Linux:  NovaStriker-<ver>-linux-<arch>.tar.gz  portable folder, run NovaStriker/bin/NovaStriker
#           novastriker_<ver>_<arch>.deb / .rpm    packages            (with --installer, if tools exist)
#   both:   NovaStriker-<ver>.jar                  plain jar for anyone with Java 17+
#
# Usage: packaging/build.sh [--version 1.2.0] [--installer]
# Requires a JDK 17+ (with jpackage) on PATH or in JAVA_HOME.
set -euo pipefail

NAME=NovaStriker
VERSION=1.0.0
INSTALLER=0
while [ $# -gt 0 ]; do
  case "$1" in
    --version) VERSION="$2"; shift 2 ;;
    --installer) INSTALLER=1; shift ;;
    -h|--help) sed -n '2,14p' "$0"; exit 0 ;;
    *) echo "unknown option: $1" >&2; exit 2 ;;
  esac
done

cd "$(dirname "$0")/.."

tool() {
  if [ -n "${JAVA_HOME:-}" ] && [ -x "$JAVA_HOME/bin/$1" ]; then echo "$JAVA_HOME/bin/$1"
  elif command -v "$1" >/dev/null 2>&1; then command -v "$1"
  else echo "$1 not found. Install a JDK 17+ (e.g. Eclipse Temurin) and put it on PATH or set JAVA_HOME." >&2; exit 1
  fi
}
JAVAC=$(tool javac); JAR=$(tool jar); JPACKAGE=$(tool jpackage)

case "$(uname -s)" in
  Darwin) PLATFORM=macos; ICON=packaging/icons/icon.icns ;;
  Linux)  PLATFORM=linux; ICON=packaging/icons/icon.png ;;
  *) echo "Unsupported OS $(uname -s). On Windows use packaging/build.ps1." >&2; exit 1 ;;
esac
case "$(uname -m)" in
  x86_64|amd64) ARCH=x64 ;;
  arm64|aarch64) ARCH=arm64 ;;
  *) ARCH=$(uname -m) ;;
esac

echo "== Nova Striker $VERSION for $PLATFORM-$ARCH"
rm -rf build
mkdir -p build/classes build/jar build/image dist

echo "-- compiling"
find src -name '*.java' > build/sources.txt
"$JAVAC" --release 17 -encoding UTF-8 -d build/classes @build/sources.txt

echo "-- packaging jar"
"$JAR" --create --file "build/jar/$NAME.jar" --main-class novastriker.Main -C build/classes .
cp "build/jar/$NAME.jar" "dist/$NAME-$VERSION.jar"

echo "-- bundling runtime (jpackage app-image)"
COMMON=(--name "$NAME" --app-version "$VERSION" --vendor "Nova Striker")
EXTRA=()
[ "$PLATFORM" = macos ] && EXTRA+=(--mac-package-name "Nova Striker" --mac-package-identifier io.novastriker.game)
"$JPACKAGE" --type app-image "${COMMON[@]}" "${EXTRA[@]}" \
  --description "An 8-bit vertical scrolling shooter" \
  --input build/jar --main-jar "$NAME.jar" --main-class novastriker.Main \
  --add-modules java.desktop --icon "$ICON" --dest build/image

if [ "$PLATFORM" = macos ]; then
  OUT="dist/$NAME-$VERSION-macos-$ARCH.zip"
  rm -f "$OUT"
  ditto -c -k --keepParent "build/image/$NAME.app" "$OUT"
  echo "   -> $OUT"
  if [ $INSTALLER = 1 ]; then
    echo "-- building dmg"
    "$JPACKAGE" --type dmg --app-image "build/image/$NAME.app" "${COMMON[@]}" --dest build/installer
    mv build/installer/*.dmg "dist/$NAME-$VERSION-macos-$ARCH.dmg"
  fi
else
  OUT="dist/$NAME-$VERSION-linux-$ARCH.tar.gz"
  tar -C build/image -czf "$OUT" "$NAME"
  echo "   -> $OUT"
  if [ $INSTALLER = 1 ]; then
    LINUX_OPTS=(--linux-package-name novastriker --linux-shortcut --linux-menu-group Game)
    if command -v dpkg-deb >/dev/null 2>&1 && command -v fakeroot >/dev/null 2>&1; then
      echo "-- building deb"
      "$JPACKAGE" --type deb --app-image "build/image/$NAME" "${COMMON[@]}" "${LINUX_OPTS[@]}" --dest dist
    else echo "   (skipping .deb: needs dpkg-deb and fakeroot)"; fi
    if command -v rpmbuild >/dev/null 2>&1; then
      echo "-- building rpm"
      "$JPACKAGE" --type rpm --app-image "build/image/$NAME" "${COMMON[@]}" "${LINUX_OPTS[@]}" --dest dist
    else echo "   (skipping .rpm: needs rpmbuild)"; fi
  fi
fi
echo "== done. Deliverables in $(pwd)/dist"
ls -la dist
