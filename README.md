# 双屏壁纸

面向 KEMI S1 双屏设备的多显示壁纸服务，支持静态主题和无声循环视频。系统会为 D2、D0 分别创建壁纸引擎，两块 1920×1280 屏幕显示同一主题的不同画面。

## 同事快速开始

```bash
git clone --branch codex/wallpapers-locales-v1.0.9 https://github.com/caucy2026/kwallpagers.git
cd kwallpagers
export ANDROID_SDK_ROOT=/path/to/android-sdk
./build-local.sh
```

本地构建会自动生成仅供编译验证的调试密钥，一次输出两个同版本 APK。KEMI 真机使用 `android.uid.system`，安装到真机必须改用内部平台签名执行 `build-release.sh`，不能使用本地调试签名。

当前交付版本：**1.0.19 (10019)**。新增第 32 套 AI 增强双屏动态壁纸，保留此前全部主题。

详细说明：

- [改动记录](CHANGELOG.md)
- [1.0.19 新增动态壁纸](docs/RELEASE-1.0.19.md)
- [1.0.15 人物与构图修订](docs/RELEASE-1.0.15.md)
- [角色动作重构预览](artwork/distinct-heroines-1.0.15/index.html)
- [1.0.14 经典场景与验证](docs/RELEASE-1.0.14.md)
- [经典场景壁纸预览](artwork/classic-scenes-1.0.14/index.html)
- [1.0.13 壁纸修订与验证](docs/RELEASE-1.0.13.md)
- [新版女主角壁纸预览](artwork/soft-heroines-1.0.13/index.html)
- [1.0.9 交付与验证汇总](docs/DELIVERY-1.0.9.md)
- [鲜亮版壁纸对比](artwork/vivid-1.0.8/gallery.html)
- [本机接手基线](docs/START-HERE-20260906.md)
- [1.0.9 新增壁纸与验证](docs/RELEASE-1.0.9.md)
- [构建指南](docs/BUILD.md)
- [双 APK 架构](docs/ARCHITECTURE.md)
- [安装、验证与发布检查](docs/INSTALL-AND-VERIFY.md)

## 多语言

界面内置54种语言/地区资源，跟随系统语言，未支持的语言回退英文；简体/繁体中文分别提供。人物及作品名称使用中文或固定罗马字/国际名称，避免把专名误译。长名称换行，支持RTL文本。语言清单见 docs/LOCALES.json。

## 功能

- 顶部退出按钮关闭选择页并移除该任务，独立壁纸服务继续运行；按钮文字支持全部54种语言/地区。

- [1.0.12 同帧双屏拼接](docs/RELEASE-1.0.12.md)
- [1.0.11 AI 视频处理与验证](docs/RELEASE-1.0.11.md)
- 内置 31 套双屏主题，保留全部原有素材，默认使用第 3 套“两种智慧”。
- D2 使用 `setN_d2.png`，D0 使用 `setN_d0.png`，保留无损画质。
- 每张素材均为 1920×1280，点对点居中绘制。
- 横屏按原始方向等比完整显示；竖屏自动按系统旋转方向转为 1280×1920 并等比适配，不拉伸、不裁切主体。
- 前 30 套保持静态渲染；第 31、32 套为 AI 超分辨率视频，H.265、30fps、无音轨。两屏各 1920×1280，使用同一解码器的同一帧纹理，隐藏时释放播放器；没有网络权限。
- 静态 PNG 以 RGB_565 临时解码，通过 OpenGL 绘制后释放 Bitmap 和纹理。静态、视频共用同一个 Surface 渲染方式，避免切换时生产者冲突。
- 壁纸设置页采用浅色产品化设计，以横向滑动卡片查看 32 套真实双屏预览。
- 选择页只解码 32 张 360×480 专用预览图，不再在首启主线程解码、合成 64 张全尺寸 PNG。
- 设置界面与壁纸渲染拆分为两个独立 APK 包：界面 APP 可正常出现在后台列表并被清理，隐藏的壁纸服务包继续由 Android 壁纸系统托管。
- 两个 APK 使用系统签名权限传递主题，不开放普通应用调用，也不需要写入 `/system`。
- Android 系统动态壁纸列表显示专属双屏缩略图，并通过系统“设置…”入口进入主题选择页。
- 使用系统签名与系统 UID；首次轻点即可直接绑定壁纸服务，之后每次轻点都即时同步到两块屏幕，全程无需确认页。
- 使用与 KEMI 应用生态协调的蓝底自适应图标，应用名称统一为“**双屏壁纸**”。
- 安装后会在应用列表显示“**双屏壁纸**”，无需从系统隐藏的动态壁纸入口寻找。
- `android:supportsMultipleDisplays="true"`，让 Android 为两块物理屏幕分别创建 Engine。

## 目录

```text
AndroidManifest.xml              # 可清理的主题选择 APP
AndroidManifest-service.xml      # 独立、无桌面入口的壁纸服务
assets/                         # 31 套 D2/D0 壁纸素材
assets/preview_setN.jpg         # 首启专用轻量双屏预览
res/xml/wallpaper.xml           # 多显示与设置页声明
src/com/kemi/dualwallpaper/
  DualWallpaperService.java     # 按 Display ID 加载不同素材
  SettingsActivity.java         # 31 套主题及双屏预览选择页
  ThemeCatalog.java            # UI/服务共用的31套主题目录及编号范围
  ThemeChangeReceiver.java      # 跨进程即时通知壁纸引擎
build-release.sh                # 无 Gradle 的可复现构建脚本
build-local.sh                  # 自动生成调试签名并一键编译
install-device.sh               # 按正确顺序安装两个 APK
version.properties              # 两个 APK 唯一版本来源
.env.example                    # 正式构建环境变量模板（不含密钥）
docs/                           # 构建、架构、测试和发布文档
```

## 构建

需要 JDK、Android SDK Platform 31+、Android Build Tools 和 `zip`。仅验证编译可直接运行：

```bash
export ANDROID_SDK_ROOT=/path/to/android-sdk
./build-local.sh
```

正式构建通过环境变量提供 KEMI 平台签名信息：

```bash
export ANDROID_SDK_ROOT=/path/to/android-sdk
export KEMI_WALLPAPER_KEYSTORE=/path/to/release.keystore
export KEMI_WALLPAPER_STORE_PASSWORD='***'
export KEMI_WALLPAPER_KEY_ALIAS=androiddebugkey
export KEMI_WALLPAPER_KEY_PASSWORD='***'
./build-release.sh
```

两个 APK 从 `version.properties` 读取同一版本，构建脚本不会分别维护版本号。任何代码、资源或文档对应的发布内容更新，都必须先升级该文件。当前正式版本统一为 `1.0.19 (10019)`。

产物位于：

- `release/双屏壁纸-v1.0.19-release.apk`：主题选择 APP。
- `release/双屏壁纸服务-v1.0.19-release.apk`：独立壁纸服务。

## 安装与打开

```bash
adb install -r --no-streaming release/双屏壁纸服务-v1.0.19-release.apk
adb install -r --no-streaming release/双屏壁纸-v1.0.19-release.apk
```

也可以使用：

```bash
./install-device.sh 192.168.3.63:5555 release
```

安装完成后，在系统应用列表中找到并打开“**双屏壁纸**”：

1. 左右滑动选择一套主题（默认第 3 套“两种智慧”）。
2. 轻点任意主题，立即同步到两块屏幕，无需按钮或二次确认。

也可以从命令行直接打开选择页：

```bash
adb shell am start -n com.kemi.dualwallpaper/.SettingsActivity
```

本应用只注册独立的壁纸服务与设置入口，不替换 Launcher，也不修改 Office、浏览器等业务应用。

## 设备映射

当前 KEMI S1 真机映射：

- Display 2：上屏
- Display 0：下屏

如果后续硬件 Display ID 改变，需要同步调整 `DualWallpaperService.updateAssetForDisplay()`。
