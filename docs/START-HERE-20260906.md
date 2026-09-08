# 双屏壁纸：开发接手必读与基线核验

> 本文件记录 1.0.1 接手基线。当前 1.0.5 新增主题、构建与验证请先读 [RELEASE-1.0.5.md](RELEASE-1.0.5.md)。

核验日期：2026-09-06。本文为外盘项目运维交接记录，不是新版发布说明；未更改应用源码、版本或正式产物。

## 先读与实际目录

- 项目总目录：`/Volumes/ORICO/kemi/kwallpagers`，本身没有 `.git`。
- 源码目录：`project/kemi-s1-20260825/live-wallpaper-app`，本身也没有 `.git`，不能在这里假定当前分支或执行 reset/pull。
- 按顺序阅读源码下 `README.md`、`docs/ARCHITECTURE.md`、`docs/BUILD.md`、`docs/INSTALL-AND-VERIFY.md`，以及本文件。
- 历史报告在 `project/kemi-s1-20260825/test-report`，三个报告版本为单 APK 1.1.0、1.1.1、1.1.2；不能作为当前双 APK 的回归通过证据。
- SDK：`/Volumes/ORICO/kemi/kwallpagers/android-sdk`。
- 正式交付目录：`/Volumes/ORICO/kemi/kwallpagers/bin`。
- 本轮已阅读全部 3 个应用 Java 源文件、两个 Manifest、全部 XML 资源、构建/安装脚本、上述文档与历史报告。

## GitHub 备份与更新历史

仓库：`https://github.com/caucy2026/kwallpagers`。
2026-09-06 实际查询的默认分支为 `main`，HEAD 为 `cd9b4bb3369bc094957cfd1d9ea49416042a01a4`。

历史（新到旧，2026-08-26）：

- `cd9b4bb`：横竖屏安全绘制，发布 1.0.1。
- `500b9c9`：补充双 APK 可复现构建与发布文档。
- `ae58d61`：设置 APP 与壁纸引擎拆为两个包。
- `d09631e`：优化并整理 1.0.0。
- `3b0ee7c`：早期 1.2.0。

本轮用远端 HEAD 的 Git tree blob ID 与外盘文件的 `git hash-object` 对比，56 个受跟踪文件全部一致。现有源码已在 GitHub 备份，无需重复推送。旧版本名与当前版本名存在重整，升级判断必须读取 APK versionCode，不能仅比较文件名中的语义版本。

后续编辑前在独立 Git checkout 中建立基线，或先完整备份外盘源码；保留用户未提交文件。禁止将完整构建目录、密钥、设备回读数据推到 GitHub。

## 当前正式产物（已实测）

两个包均为 `versionName=1.0.1`、`versionCode=10001`，minSdk 26，targetSdk 31。

| APK | 包名 | 字节数 | SHA-256 |
|---|---|---:|---|
| 双屏壁纸-v1.0.1-official.apk | com.kemi.dualwallpaper | 665137 | e4b9fff1d6bb0512d500603999e8730d7f3a8f62e6e6ef2d30c5999531fdb519 |
| 双屏壁纸服务-v1.0.1-official.apk | com.kemi.dualwallpaper.service | 59452341 | 0b2b5af294fbf6cb6cc271346a9bc457faeab50a36324f1ecfa508804c1ba090 |

`bin/双屏壁纸-v1.0.1-official.sha256` 包含两个包，计算结果完全一致。两包 APK Signature v2/v3 验证通过，证书 SHA-256 均为：

`c8a2e9bccf597c2fb6dc66bee293fc13f2fc47ec77bc6b2b0d52c11f51192ab8`

该证书与历史正式报告相同；本轮未连接设备，不能声称已经重新核对设备平台证书。
服务包内 22 张 PNG 全部为 1920×1280，22 个内容哈希各不相同。界面包仅包含预览，不含高清壁纸。

## 已验证的本机构建与验签方法

默认 shell 没有配置 Java Runtime，但实际 JDK 存在，必须显式设置：

```bash
export JAVA_HOME=/Users/newlink/jdk/jdk-17.0.19+10/Contents/Home
export PATH="$JAVA_HOME/bin:$PATH"
export ANDROID_SDK_ROOT=/Volumes/ORICO/kemi/kwallpagers/android-sdk
export PLATFORM_VERSION=31
export BUILD_TOOLS_VERSION=35.0.0
./build-local.sh
```

2026-09-06 在 `/private/tmp/kwallpagers-local-build-20260906` 复制源码，排除旧 build/release 后成功生成两个 local APK，均验签通过。把两包 ZIP 内所有非 META-INF 的有效文件与 bin 正式 APK 逐项比较，文件集合及每个文件的字节均完全一致，包括 classes.dex、Manifest、资源及素材。由此验证当前源码可重建正式版有效载荷；本轮没有重新使用正式私钥签名，也没有覆盖 bin。

本地调试签名不能安装到使用 android.uid.system 的正式设备。正式签名仍按源码 docs/BUILD.md 和 .env.example 注入内部密钥环境变量，不在文档中保存密码；构建后必须重新验签和计算哈希。发布变更遵循现有版本规则，递增唯一版本文件并同时生成两个包。

验签/元数据检查（对两个 APK 分别执行）：

```bash
"$ANDROID_SDK_ROOT/build-tools/35.0.0/apksigner" verify --verbose --print-certs /path/to/app.apk
"$ANDROID_SDK_ROOT/build-tools/35.0.0/aapt2" dump badging /path/to/app.apk
shasum -a 256 /path/to/app.apk
```

构建脚本与安装脚本已通过 bash -n。编译存在 Java 8 bootstrap classpath 和弃用 API 提示，本轮未出现构建错误。

## 设备验证边界及后续方法

本轮使用 `/Users/newlink/android-sdk/platform-tools/adb`（37.0.0）。目标 `192.168.3.63:5555` 在允许网络访问后仍连接超时，设备未安装、未强停、未切主题、未重启。因此当前双包的冷启动、系统入口、后台清理、横竖屏及实际双屏效果均仍待本轮真机回归。

设备恢复后先只读检查：

```bash
adb connect 192.168.3.63:5555
adb -s 192.168.3.63:5555 shell dumpsys package com.kemi.dualwallpaper
adb -s 192.168.3.63:5555 shell dumpsys package com.kemi.dualwallpaper.service
adb -s 192.168.3.63:5555 shell dumpsys wallpaper
```

记录现有版本、签名、主题、壁纸组件与业务状态后，按既有安装文档先服务包后界面包执行 install -r --no-streaming。不要清数据或卸载旧包作为普通升级步骤；不要重启正在执行业务的整机。当前 bin 的后缀为 official，源码 install-device.sh 默认查找 release，且查找位置是源码 release 目录；使用时核对真实路径，不能默认脚本会安装 bin。

回归应保存当前双 APK 对应的独立证据：11 套主题 D2/D0 截图、冷启动时间、横竖屏截图、系统动态壁纸“设置…”跳转、清理界面任务后绑定与画面、日志错误检查。测试后恢复原主题与设备状态。

## 源码审阅发现的待确认项

以下是源码风险线索，尚未修改或宣布真机复现：

1. 服务包 wallpaper.xml 的 settingsActivity 指向 UI 类名，但该 Activity 属于另一个包。必须实际验证系统壁纸选择器如何解析跨包入口；早期单包入口通过的报告不覆盖拆包后的行为。
2. UI 和服务的首次默认迁移逻辑会在缺少 product_default_v120_final 标记时写入主题 3，即使已有 selected_set；后续升级需保护用户原选择。
3. Receiver 提交 selected_set 后还显式 applyTheme，服务同时监听偏好变化，可能导致每次主题切换重复解码/绘制。用真机计数或性能证据确定后再优化。
4. 点击时 UI 先标记选中，再广播和绑定；服务缺失或绑定失败时缺少明确失败状态，回退系统预览也需实测。
5. 冷启动 <600ms 是文档目标，本轮只验证预览资源与构建，没有测出该指标。

后续任何修复先保留基线，完成双包构建和针对性验证，再更新版本、正式签名、交付记录和 GitHub 备份。
