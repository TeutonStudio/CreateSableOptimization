#!/usr/bin/env bash
set -euo pipefail
GRADLE_VERSION=9.2.1
GRADLE_SHA256=72f44c9f8ebcb1af43838f45ee5c4aa9c5444898b3468ab3f4af7b6076c5bc3f
GRADLE_USER_HOME_DIR="${GRADLE_USER_HOME:-$HOME/.gradle}"

# Reuse a verified distribution installed by Gradle's normal wrapper before trying to
# bootstrap another copy. This also keeps ./gradlew usable on machines that already have
# the version cached but are currently offline.
for EXISTING_BIN in "$GRADLE_USER_HOME_DIR"/wrapper/dists/gradle-"$GRADLE_VERSION"-bin/*/gradle-"$GRADLE_VERSION"/bin/gradle; do
  if [[ -x "$EXISTING_BIN" ]]; then
    exec "$EXISTING_BIN" "$@"
  fi
done

CACHE_ROOT="$GRADLE_USER_HOME_DIR/cso-bootstrap/gradle-${GRADLE_VERSION}"
ZIP="$CACHE_ROOT/gradle-${GRADLE_VERSION}-bin.zip"
HOME_DIR="$CACHE_ROOT/gradle-${GRADLE_VERSION}"
BIN="$HOME_DIR/bin/gradle"
if [[ ! -x "$BIN" ]]; then
  mkdir -p "$CACHE_ROOT"
  if [[ ! -f "$ZIP" ]]; then
    URL="https://services.gradle.org/distributions/gradle-${GRADLE_VERSION}-bin.zip"
    if command -v curl >/dev/null 2>&1; then curl --fail --location --retry 3 --output "$ZIP" "$URL"
    elif command -v wget >/dev/null 2>&1; then wget --tries=3 --output-document="$ZIP" "$URL"
    else echo "curl oder wget wird zum erstmaligen Laden von Gradle benötigt." >&2; exit 1; fi
  fi
  ACTUAL=$(sha256sum "$ZIP" | awk '{print $1}')
  if [[ "$ACTUAL" != "$GRADLE_SHA256" ]]; then echo "Ungültige Gradle-Prüfsumme: $ACTUAL" >&2; rm -f "$ZIP"; exit 1; fi
  rm -rf "$HOME_DIR"
  unzip -q "$ZIP" -d "$CACHE_ROOT"
fi
exec "$BIN" "$@"
