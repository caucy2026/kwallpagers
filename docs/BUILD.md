# 构建指南

本文档用于让新同事从 GitHub 克隆仓库后，无需 Gradle 即可生成完整的双 APK 产物。

## 1. 环境要求

- macOS 或 Linux
- JDK 8 或更新版本，命令行包含 `javac`、`keytool`
- Android SDK Platform 31 或更新版本
- Android Build Tools，包含 `aapt2`、`d8`、`zipalign`、`apksigner`
- `zip`

设置 Android SDK：

```bash
export ANDROID_SDK_ROOT=/path/to/android-sdk
```

脚本会自动选择 SDK 中版本最高的 Platform 和 Build Tools。也可通过 `PLATFORM_VERSION`、`BUILD_TOOLS_VERSION` 固定版本。

## 2. 克隆与本地编译

```bash
git clone https://github.com/caucy2026/kwallpagers.git
cd kwallpagers
export ANDROID_SDK_ROOT=/path/to/android-sdk
./build-local.sh
```

首次运行会在忽略提交的 `build/local-signing/` 下生成调试密钥。输出：

```text
release/双屏壁纸-v1.0.19-local.apk
release/双屏壁纸服务-v1.0.19-local.apk
```

本地 APK 用于编译和静态检查。KEMI 真机要求平台证书，因为两个包都声明了 `android.uid.system`；调试签名 APK 不能覆盖或安装到正式设备。

## 3. 正式编译

复制环境变量模板并在终端加载，不要提交真实密钥或密码：

```bash
cp .env.example .env
set -a
source .env
set +a
./build-release.sh
```

必要变量：

```text
KEMI_WALLPAPER_KEYSTORE
KEMI_WALLPAPER_STORE_PASSWORD
KEMI_WALLPAPER_KEY_ALIAS
KEMI_WALLPAPER_KEY_PASSWORD
```

正式输出：

```text
release/双屏壁纸-v1.0.19-release.apk
release/双屏壁纸服务-v1.0.19-release.apk
```

构建结束会分别执行 `apksigner verify`。任何一个 APK 编译、对齐、签名或验签失败，脚本都会立即退出。

## 4. 统一版本号

界面 APP 与服务 APK 必须始终同版本。发布前只修改仓库根目录的唯一版本文件：

```text
KEMI_VERSION_NAME=1.0.19
KEMI_VERSION_CODE=10015
```

然后运行 `./build-release.sh`。CI 如需临时覆盖，可传入 `APP_VERSION_NAME` 和 `APP_VERSION_CODE`，但正式提交必须同步更新 `version.properties`。

版本规则建议：

- `1.0.0` → `10000`
- `1.0.1` → `10001`
- `1.0.19` → `10015`
- `1.1.0` → `10100`
- `2.0.0` → `20000`

不要分别修改两个 Manifest；版本仅由 `version.properties` 经构建脚本注入。

每次发布内容发生变化——包括代码、壁纸资源、图标、配置或交付文档变化——都必须递增版本号和版本代码，并重新生成两个 APK，禁止用同一版本覆盖不同内容。

## 5. 常见问题

`Missing build dependency`：确认 SDK 已安装 Platform 与 Build Tools，或显式设置对应版本变量。

`INSTALL_FAILED_SHARED_USER_INCOMPATIBLE`：APK 没有使用设备平台证书，改用正式签名重新构建。

界面 APK 只有约 2.60 MiB、服务 APK 约 187.00 MiB 属于正常现象：高清壁纸仅存放在独立服务 APK，界面 APK 只包含轻量预览。
