#!/usr/bin/env bash
set -euo pipefail

APP_DIR="$(cd "$(dirname "$0")" && pwd)"
LOCAL_KEYSTORE="$APP_DIR/build/local-signing/debug.keystore"

command -v keytool >/dev/null || {
  echo "Missing keytool. Install a JDK and retry." >&2
  exit 1
}

if [[ ! -f "$LOCAL_KEYSTORE" ]]; then
  mkdir -p "$(dirname "$LOCAL_KEYSTORE")"
  keytool -genkeypair -v \
    -keystore "$LOCAL_KEYSTORE" \
    -storepass android \
    -alias androiddebugkey \
    -keypass android \
    -dname "CN=Android Debug,O=KEMI,C=CN" \
    -keyalg RSA -keysize 2048 -validity 10000
fi

KEMI_WALLPAPER_KEYSTORE="$LOCAL_KEYSTORE" \
KEMI_WALLPAPER_STORE_PASSWORD=android \
KEMI_WALLPAPER_KEY_ALIAS=androiddebugkey \
KEMI_WALLPAPER_KEY_PASSWORD=android \
OUTPUT_SUFFIX=local \
exec "$APP_DIR/build-release.sh"
