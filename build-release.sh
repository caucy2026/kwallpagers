#!/usr/bin/env bash
set -euo pipefail

if [[ -z "${ANDROID_SDK_ROOT:-}" ]]; then
  ANDROID_SDK_ROOT="${ANDROID_HOME:-}"
fi
: "${ANDROID_SDK_ROOT:?Set ANDROID_SDK_ROOT or ANDROID_HOME}"
: "${KEMI_WALLPAPER_KEYSTORE:?Set KEMI_WALLPAPER_KEYSTORE}"
: "${KEMI_WALLPAPER_STORE_PASSWORD:?Set KEMI_WALLPAPER_STORE_PASSWORD}"
: "${KEMI_WALLPAPER_KEY_ALIAS:?Set KEMI_WALLPAPER_KEY_ALIAS}"
: "${KEMI_WALLPAPER_KEY_PASSWORD:?Set KEMI_WALLPAPER_KEY_PASSWORD}"

APP_DIR="$(cd "$(dirname "$0")" && pwd)"
source "$APP_DIR/version.properties"
BUILD_TOOLS_VERSION="${BUILD_TOOLS_VERSION:-$(find "$ANDROID_SDK_ROOT/build-tools" -mindepth 1 -maxdepth 1 -type d -exec basename {} \; | sort | tail -1)}"
PLATFORM_VERSION="${PLATFORM_VERSION:-$(find "$ANDROID_SDK_ROOT/platforms" -mindepth 1 -maxdepth 1 -type d -name 'android-*' -exec basename {} \; | sed 's/android-//' | sort -n | tail -1)}"
BUILD_TOOLS="$ANDROID_SDK_ROOT/build-tools/$BUILD_TOOLS_VERSION"
ANDROID_JAR="$ANDROID_SDK_ROOT/platforms/android-$PLATFORM_VERSION/android.jar"
BUILD_DIR="$APP_DIR/build/release"
OUTPUT_DIR="$APP_DIR/release"
APP_VERSION_NAME="${APP_VERSION_NAME:-$KEMI_VERSION_NAME}"
APP_VERSION_CODE="${APP_VERSION_CODE:-$KEMI_VERSION_CODE}"
OUTPUT_SUFFIX="${OUTPUT_SUFFIX:-release}"
UI_APK="$OUTPUT_DIR/双屏壁纸-v${APP_VERSION_NAME}-${OUTPUT_SUFFIX}.apk"
SERVICE_APK="$OUTPUT_DIR/双屏壁纸服务-v${APP_VERSION_NAME}-${OUTPUT_SUFFIX}.apk"

for tool in javac zip; do
  command -v "$tool" >/dev/null || { echo "Missing command: $tool" >&2; exit 1; }
done
for file in "$ANDROID_JAR" "$BUILD_TOOLS/aapt2" "$BUILD_TOOLS/d8" \
  "$BUILD_TOOLS/zipalign" "$BUILD_TOOLS/apksigner" "$KEMI_WALLPAPER_KEYSTORE"; do
  [[ -e "$file" ]] || { echo "Missing build dependency: $file" >&2; exit 1; }
done

rm -rf "$BUILD_DIR"
mkdir -p \
  "$BUILD_DIR/ui/classes" "$BUILD_DIR/ui/dex" "$BUILD_DIR/ui/assets" \
  "$BUILD_DIR/service/classes" "$BUILD_DIR/service/dex" \
  "$OUTPUT_DIR"

cp "$APP_DIR"/assets/preview_set*.jpg "$BUILD_DIR/ui/assets/"

javac -source 8 -target 8 \
  -classpath "$ANDROID_JAR" \
  -d "$BUILD_DIR/ui/classes" \
  "$APP_DIR/src/com/kemi/dualwallpaper/SettingsActivity.java" \
  "$APP_DIR/src/com/kemi/dualwallpaper/ThemeCatalog.java"

"$BUILD_TOOLS/d8" \
  --min-api 26 \
  --output "$BUILD_DIR/ui/dex" \
  $(find "$BUILD_DIR/ui/classes" -name '*.class' -print)

javac -source 8 -target 8 \
  -classpath "$ANDROID_JAR" \
  -d "$BUILD_DIR/service/classes" \
  "$APP_DIR/src/com/kemi/dualwallpaper/DualWallpaperService.java" \
  "$APP_DIR/src/com/kemi/dualwallpaper/WallpaperLayout.java" \
  "$APP_DIR/src/com/kemi/dualwallpaper/WallpaperRenderer.java" \
  "$APP_DIR/src/com/kemi/dualwallpaper/VideoFrameLayout.java" \
  "$APP_DIR/src/com/kemi/dualwallpaper/ThemeChangeReceiver.java" \
  "$APP_DIR/src/com/kemi/dualwallpaper/PerformanceSampler.java" \
  "$APP_DIR/src/com/kemi/dualwallpaper/ThemeCatalog.java"

"$BUILD_TOOLS/d8" \
  --min-api 26 \
  --output "$BUILD_DIR/service/dex" \
  $(find "$BUILD_DIR/service/classes" -name '*.class' -print)

"$BUILD_TOOLS/aapt2" compile \
  --dir "$APP_DIR/res" \
  -o "$BUILD_DIR/resources.zip"

"$BUILD_TOOLS/aapt2" link \
  -o "$BUILD_DIR/ui/unsigned.apk" \
  -I "$ANDROID_JAR" \
  --manifest "$APP_DIR/AndroidManifest.xml" \
  --min-sdk-version 26 \
  --target-sdk-version 31 \
  --version-code "$APP_VERSION_CODE" \
  --version-name "$APP_VERSION_NAME" \
  -A "$BUILD_DIR/ui/assets" \
  "$BUILD_DIR/resources.zip"

"$BUILD_TOOLS/aapt2" link \
  -o "$BUILD_DIR/service/unsigned.apk" \
  -I "$ANDROID_JAR" \
  --manifest "$APP_DIR/AndroidManifest-service.xml" \
  --min-sdk-version 26 \
  --target-sdk-version 31 \
  --version-code "$APP_VERSION_CODE" \
  --version-name "$APP_VERSION_NAME" \
  -0 mp4 \
  -A "$APP_DIR/assets" \
  "$BUILD_DIR/resources.zip"

(cd "$BUILD_DIR/ui/dex" && zip -q -j "$BUILD_DIR/ui/unsigned.apk" classes.dex)
(cd "$BUILD_DIR/service/dex" && zip -q -j "$BUILD_DIR/service/unsigned.apk" classes.dex)
"$BUILD_TOOLS/zipalign" -f 4 "$BUILD_DIR/ui/unsigned.apk" "$BUILD_DIR/ui/aligned.apk"
"$BUILD_TOOLS/zipalign" -f 4 "$BUILD_DIR/service/unsigned.apk" "$BUILD_DIR/service/aligned.apk"

"$BUILD_TOOLS/apksigner" sign \
  --ks "$KEMI_WALLPAPER_KEYSTORE" \
  --ks-key-alias "$KEMI_WALLPAPER_KEY_ALIAS" \
  --ks-pass "pass:$KEMI_WALLPAPER_STORE_PASSWORD" \
  --key-pass "pass:$KEMI_WALLPAPER_KEY_PASSWORD" \
  --out "$UI_APK" \
  "$BUILD_DIR/ui/aligned.apk"

"$BUILD_TOOLS/apksigner" sign \
  --ks "$KEMI_WALLPAPER_KEYSTORE" \
  --ks-key-alias "$KEMI_WALLPAPER_KEY_ALIAS" \
  --ks-pass "pass:$KEMI_WALLPAPER_STORE_PASSWORD" \
  --key-pass "pass:$KEMI_WALLPAPER_KEY_PASSWORD" \
  --out "$SERVICE_APK" \
  "$BUILD_DIR/service/aligned.apk"

"$BUILD_TOOLS/apksigner" verify --verbose --print-certs "$UI_APK"
"$BUILD_TOOLS/apksigner" verify --verbose --print-certs "$SERVICE_APK"
echo "Built UI: $UI_APK"
echo "Built service: $SERVICE_APK"
