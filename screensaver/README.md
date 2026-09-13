# 双屏动态屏保（独立应用）

2026-09-13：基于壁纸 1.0.19 / `12bb59f` 新增，原壁纸源码、32 套内容及默认主题 03 均保留。
本目录使用独立包名和版本，原壁纸构建脚本、目录和选择记录不变。

- `com.kemi.dualscreensaver`：两张内容卡片、启用、立即运行、系统设置、退出。
- `com.kemi.dualscreensaver.service`：Android `DreamService`，D0 主窗口和 D2 Presentation。
- A 银饰人像：从原第 32 套逐字节复制视频、预览、D2/D0 封面。
- B 运动人像 · 抖音 AI：预留独立内容 ID 2；当前源视频尚未取得，卡片标记待导入且禁用。没有冒用 A 作为 B 的预览或素材。

这不是普通壁纸。选择通过签名权限保护的显式有序广播交给服务，服务成功持久化后才更新界面。
启用屏保会设置系统屏保组件、允许休眠时启动并启用屏保；设置写入失败会回滚本次已改键。
立即运行调用系统 DreamManager，关闭选择页任务后由系统托管屏保。触摸任一屏幕可退出。
不修改系统休眠时长、壁纸设置或任何显示器旋转设置。

## 渲染

复用原单 MediaPlayer / SurfaceTexture / GL 线程方案，新增应用使用独立渲染器。
只有 D2/D0 都有可见 Surface 时开始解码，每次只调用一次 updateTexImage，再顺序提交 D2 D0 同一纹理与计划显示时间。
切换内容时在同一渲染线程整体切换所有 Target，释放旧解码器并显示对应封面。
逻辑 1920×2560，上下半幅各 1920×1280；视频顺时针存储为 2560×1920。
屏保停止、退出、屏幕移除时释放渲染目标和解码器。

## 构建

JDK 17、Android Platform 31 / Build Tools 35、Python 3.9+、zip。
环境变量沿用原工程 `KEMI_WALLPAPER_KEYSTORE`、`KEMI_WALLPAPER_STORE_PASSWORD`、
`KEMI_WALLPAPER_KEY_PASSWORD`、`KEMI_WALLPAPER_KEY_ALIAS`，通过获授权的安全流程注入。
脚本不会读取本机口令文档。产物校验证书必须为历史平台证书 c8a2e9bc…51192ab8。

```sh
export JAVA_HOME=/path/to/jdk
export ANDROID_SDK_ROOT=/path/to/android-sdk
./screensaver/build.sh
```

默认完整构建要求 A、B 的视频、双屏封面及预览齐全。缺失即失败。
当前可检查草稿：`SIGN_APKS=0 ALLOW_INCOMPLETE=1 ./screensaver/build.sh`。
草稿版本名含 `-draft`；未签名文件名含 `-unsigned`，不能安装到正式设备。
可再生成产物默认位于 `/Volumes/ORICO/kemi-build-cache/kwallpagers-douyin-screensaver-20260913`；
APK 在本目录 `release/`，不提交 APK、缓存、密钥或设备回读。
54 种语言在 `res/`；`tools/verify.py` 检查完整性、独立入口和素材。
`tools/verify-apks.py` 检查版本、包名、签名、媒体未压缩和与源素材逐字节一致。

## 待完成的交付项

当前仅完成 A 的媒体检查和新应用未签名编译，未宣称完成整体验收。
需要取得指定抖音原视频后，按场景与运动裁切、使用既有 Real-ESRGAN 流程、生成 B 成片及同源封面/预览，记录原生尺寸和哈希。
B 资产名为 `douyin_video.mp4`、`douyin_d2.png`、`douyin_d0.png`、`preview_douyin.jpg`。
必须完整解码、验证 H.265 Main / hvc1 / yuv420p / 30fps / 无音轨、黑帧、首尾衔接并在实机逐套验证。
第 32 套保持原构图，近景镜头中的脸部可能穿过物理中缝；不能宣称所有镜头接缝都避脸。

指定设备仅为 `192.168.3.63:5555`。设备连接恢复且完成正式签名后，先服务包后界面包安装，不卸载或清数据。
必须记录原 D0/D2 旋转与屏保配置，从真实 UI 启用、逐套运行，退出到正常界面。
保存每套 D2/D0 截图、多个循环日志 `targets=D2 D0`、CPU/内存快照，恢复两屏原旋转设置。
这些实机步骤目前未执行，截图与单帧同步实机证据均尚缺。
