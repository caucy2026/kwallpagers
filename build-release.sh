#!/usr/bin/env bash
set -euo pipefail

: "${ANDROID_SDK_ROOT:?Set ANDROID_SDK_ROOT}"
: "${KEMI_WALLPAPER_KEYSTORE:?Set KEMI_WALLPAPER_KEYSTORE}"
: "${KEMI_WALLPAPER_STORE_PASSWORD:?Set KEMI_WALLPAPER_STORE_PASSWORD}"
: "${KEMI_WALLPAPER_KEY_ALIAS:?Set KEMI_WALLPAPER_KEY_ALIAS}"
: "${KEMI_WALLPAPER_KEY_PASSWORD:?Set KEMI_WALLPAPER_KEY_PASSWORD}"

APP_DIR="$(cd "$(dirname "$0")" && pwd)"
BUILD_TOOLS_VERSION="${BUILD_TOOLS_VERSION:-35.0.0}"
PLATFORM_VERSION="${PLATFORM_VERSION:-31}"
BUILD_TOOLS="$ANDROID_SDK_ROOT/build-tools/$BUILD_TOOLS_VERSION"
ANDROID_JAR="$ANDROID_SDK_ROOT/platforms/android-$PLATFORM_VERSION/android.jar"
BUILD_DIR="$APP_DIR/build/release"
OUTPUT_DIR="$APP_DIR/release"
UI_APK="$OUTPUT_DIR/双屏壁纸-v1.0.0-release.apk"
SERVICE_APK="$OUTPUT_DIR/双屏壁纸服务-v1.0.0-release.apk"

rm -rf "$BUILD_DIR"
mkdir -p \
  "$BUILD_DIR/ui/classes" "$BUILD_DIR/ui/dex" "$BUILD_DIR/ui/assets" \
  "$BUILD_DIR/service/classes" "$BUILD_DIR/service/dex" \
  "$OUTPUT_DIR"

cp "$APP_DIR"/assets/preview_set*.jpg "$BUILD_DIR/ui/assets/"

javac -source 8 -target 8 \
  -classpath "$ANDROID_JAR" \
  -d "$BUILD_DIR/ui/classes" \
  "$APP_DIR/src/com/kemi/dualwallpaper/SettingsActivity.java"

"$BUILD_TOOLS/d8" \
  --min-api 26 \
  --output "$BUILD_DIR/ui/dex" \
  $(find "$BUILD_DIR/ui/classes" -name '*.class' -print)

javac -source 8 -target 8 \
  -classpath "$ANDROID_JAR" \
  -d "$BUILD_DIR/service/classes" \
  "$APP_DIR/src/com/kemi/dualwallpaper/DualWallpaperService.java" \
  "$APP_DIR/src/com/kemi/dualwallpaper/ThemeChangeReceiver.java"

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
  --version-code 10000 \
  --version-name 1.0.0 \
  -A "$BUILD_DIR/ui/assets" \
  "$BUILD_DIR/resources.zip"

"$BUILD_TOOLS/aapt2" link \
  -o "$BUILD_DIR/service/unsigned.apk" \
  -I "$ANDROID_JAR" \
  --manifest "$APP_DIR/AndroidManifest-service.xml" \
  --min-sdk-version 26 \
  --target-sdk-version 31 \
  --version-code 10000 \
  --version-name 1.0.0 \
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
