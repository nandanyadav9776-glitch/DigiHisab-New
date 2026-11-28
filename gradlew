#!/usr/bin/env sh
# Gradle bootstrap script for DigiHisab.
set -eu
ROOT=$(CDPATH= cd -- "$(dirname -- "$0")" && pwd)
PROPS="$ROOT/gradle/wrapper/gradle-wrapper.properties"
[ -f "$PROPS" ] || { echo "Missing $PROPS" >&2; exit 1; }
URL=$(sed -n 's/^distributionUrl=//p' "$PROPS" | sed 's/\\\\:/:/g' | head -n 1)
[ -n "$URL" ] || { echo "distributionUrl not found in $PROPS" >&2; exit 1; }
DIST=$(basename "$URL" .zip)
# Gradle archives named gradle-X-bin.zip extract into gradle-X/, not gradle-X-bin/.
DIST_DIR=${DIST%-bin}
CACHE_ROOT="${GRADLE_USER_HOME:-$HOME/.gradle}/wrapper/dists/digihisab-bootstrap/$DIST"
GRADLE="$CACHE_ROOT/$DIST_DIR/bin/gradle"
if [ ! -x "$GRADLE" ]; then
  mkdir -p "$CACHE_ROOT"
  ZIP="$CACHE_ROOT/$DIST.zip"
  echo "Downloading $URL"
  if command -v curl >/dev/null 2>&1; then curl --fail --location --retry 3 "$URL" --output "$ZIP"
  elif command -v wget >/dev/null 2>&1; then wget -O "$ZIP" "$URL"
  else echo "curl or wget is required" >&2; exit 1; fi
  command -v unzip >/dev/null 2>&1 || { echo "unzip is required" >&2; exit 1; }
  unzip -q -o "$ZIP" -d "$CACHE_ROOT"
  rm -f "$ZIP"
fi
[ -x "$GRADLE" ] || { echo "Gradle executable not found: $GRADLE" >&2; exit 1; }
exec "$GRADLE" -p "$ROOT" "$@"
