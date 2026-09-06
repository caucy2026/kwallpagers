#!/usr/bin/env bash
set -euo pipefail
APP_DIR="$(cd "$(dirname "$0")/.." && pwd)"
[[ $# == 2 ]] || { echo 'Usage: tools/import-wallpaper.sh <3:4-master.png> <new-theme-id>' >&2; exit 1; }
SOURCE="$1"
THEME="$2"
[[ "$THEME" =~ ^[1-9][0-9]*$ ]] || { echo 'Theme ID must be positive' >&2; exit 1; }
for asset in "set${THEME}_d2.png" "set${THEME}_d0.png" "preview_set${THEME}.jpg"; do
  [[ ! -e "$APP_DIR/assets/$asset" ]] || { echo "Refusing to replace existing $asset" >&2; exit 1; }
done
read -r WIDTH HEIGHT < <(sips -g pixelWidth -g pixelHeight "$SOURCE" | awk '/pixelWidth/{w=$2} /pixelHeight/{print w, $2}')
[[ "$WIDTH" =~ ^[0-9]+$ && "$HEIGHT" =~ ^[0-9]+$ ]] || { echo 'Cannot read source size' >&2; exit 1; }
(( WIDTH * 4 == HEIGHT * 3 )) || { echo 'Master must have exact 3:4 aspect ratio' >&2; exit 1; }
STAGE="$APP_DIR/build/artwork/set$THEME"
mkdir -p "$STAGE"
# Packaging only: normalize 3:4 master to the established size, then split at y=1280.
sips --resampleHeightWidth 2560 1920 "$SOURCE" --out "$STAGE/master.png" >/dev/null
CLANG_MODULE_CACHE_PATH="${CLANG_MODULE_CACHE_PATH:-$APP_DIR/build/swift-cache}" \
  swift "$APP_DIR/tools/crop-wallpaper.swift" "$STAGE/master.png" \
  "$APP_DIR/assets/set${THEME}_d2.png" "$APP_DIR/assets/set${THEME}_d0.png"
sips --resampleHeightWidth 480 360 -s format jpeg -s formatOptions 88 \
  "$STAGE/master.png" --out "$APP_DIR/assets/preview_set${THEME}.jpg" >/dev/null
echo "Imported theme $THEME: D2/D0 1920x1280 PNG, preview 360x480 JPG"
