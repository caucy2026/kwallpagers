#!/usr/bin/env bash
set -euo pipefail

if [[ $# -lt 1 || $# -gt 2 ]]; then
  echo "Usage: $0 <adb-host:port|serial> [release|local]" >&2
  exit 1
fi

APP_DIR="$(cd "$(dirname "$0")" && pwd)"
source "$APP_DIR/version.properties"
TARGET="$1"
VARIANT="${2:-release}"
APP_VERSION_NAME="${APP_VERSION_NAME:-$KEMI_VERSION_NAME}"
ADB="${ADB:-${ANDROID_SDK_ROOT:-${ANDROID_HOME:-}}/platform-tools/adb}"
if [[ ! -x "$ADB" ]]; then
  ADB="$(command -v adb || true)"
fi
[[ -x "$ADB" ]] || { echo "adb not found" >&2; exit 1; }

UI_APK="$APP_DIR/release/双屏壁纸-v${APP_VERSION_NAME}-${VARIANT}.apk"
SERVICE_APK="$APP_DIR/release/双屏壁纸服务-v${APP_VERSION_NAME}-${VARIANT}.apk"
[[ -f "$UI_APK" && -f "$SERVICE_APK" ]] || {
  echo "Build both APKs first. Missing release artifacts." >&2
  exit 1
}

if [[ "$TARGET" == *:* ]]; then
  "$ADB" connect "$TARGET" >/dev/null
fi
"$ADB" -s "$TARGET" install -r --no-streaming "$SERVICE_APK"
"$ADB" -s "$TARGET" install -r --no-streaming "$UI_APK"
"$ADB" -s "$TARGET" shell am start --display 0 \
  -n com.kemi.dualwallpaper/.SettingsActivity
