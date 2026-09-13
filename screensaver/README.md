# 双屏动态屏保（独立应用）

当前草稿版本 1.0.1 / 10001，基于壁纸 1.0.19 的提交 `12bb59f` 新建。
原壁纸工程及其 32 套素材、默认主题 03 全部保留。新源码位于正式源码同父目录的新目录。

## 行为

应用包 `com.kemi.dualscreensaver` 显示 A/B 两套预览、自动播放规则、启用、立即运行、系统设置和退出按钮。
服务包 `com.kemi.dualscreensaver.service` 使用 Android DreamService；它是独立屏保，不是 WallpaperService，也没有壁纸主题广播或选择记录。

- A：原第 32 套银饰人像，视频、上下屏封面和预览均按原字节复制。沿用此前 Real-ESRGAN 结果，不重复增强已增强画面。
- B：指定抖音作品的 AI 高清版本。当前源视频尚未取得，无替代视频、无假预览。
- 每次会话启动时，共享 GL 线程上的唯一 PlaybackSequence 只随机一次，决定 A 或 B 首播。
- 每段完整播放至 MediaPlayer 完成事件后才切换另一段，此后严格 A/B 交替，切换时不重新随机。
- 两屏共用会话 ID、播放列表、取得的帧序号和媒体时间轴。每次取得一份纹理，再按同一计划显示时间提交 D2 D0。
- 同时最多一个 MediaPlayer/解码器。下一段开始前先释放旧解码器；准备下一段期间保留两屏已有画面，不主动清黑。实际切换延迟和黑闪情况仍需真机验证。
- 缺少任一视频时，UI 禁用启用/运行，DreamService 也拒绝启动，避免把单视频草稿冒充完整双视频交付。

## 任意屏触摸退出

D0 Dream 窗口及 D2 Presentation 的触摸统一调用同一 requestExit；原子标记拒绝重复退出。
幂等 stopPanels 停止会话、等待共享渲染线程释放播放器、SurfaceTexture、EGL 目标与上下文，关闭 D2 窗口，再由 DreamService.finish 移除主屏屏保窗口。
显示移除、Dream 停止、窗口分离和服务销毁均复用同一清理路径。退出后旧回调不能推进播放列表或继续提交帧。
日志记录触摸来源、会话、双屏目标、实际解码器释放结果与清理耗时；超时不会伪报成功。
未在 63 真机执行触摸验收，不能把此设计说明当成双屏桌面已恢复的证据。

## 媒体与渲染

逻辑 1920×2560，D2 上半幅、D0 下半幅各 1920×1280；顺时针存储为 2560×1920 HEVC Main / hvc1 / yuv420p，30fps、无音轨。
A 已重新完整解码 795 帧并检测黑帧、音轨及首尾差异，报告位于 docs。
A 保持原近景构图，部分镜头脸部跨过物理中缝，不宣称所有镜头均避脸。
B 必须在取得源视频后检查镜头和人物运动，再裁切、Real-ESRGAN 增强、制作循环和同源海报；不得仅放大分辨率后宣称原生高清。
B 资产名：douyin_video.mp4、douyin_d2.png、douyin_d0.png、preview_douyin.jpg。

## 构建与检查

JDK 17、Android Platform 31 / Build Tools 35、Python 3.9+、zip。
设置 JAVA_HOME、ANDROID_SDK_ROOT；正式签名通过获授权的安全流程注入原工程使用的四个 KEMI_WALLPAPER_* 签名变量。
构建脚本本身不读取口令文档，也不保存或输出口令。

```sh
./screensaver/build.sh
# 仅检查缺少 B 的未签名草稿：
SIGN_APKS=0 ALLOW_INCOMPLETE=1 ./screensaver/build.sh
```

默认完整构建缺任一视频或海报/预览即失败。未签名文件名含 unsigned，版本名含 draft，不可安装。
外盘缓存默认 /Volumes/ORICO/kemi-build-cache/kwallpagers-douyin-screensaver-20260913；APK 在本目录 release/，均不提交。
verify.py 检查 54 种语言、素材与独立入口；verify-apks.py 检查包名、版本、签名身份、视频未压缩及资产字节一致性。
PlaybackSequenceCheck 覆盖两种首播、各 100 次交替、随机调用次数、跨片段帧序号/时间轴、重复完成事件和退出后回调。
CatalogCheck、LayoutCheck、VideoFrameCheck 验证独立 ID、旋转几何及逐像素拼接关系。

## 设备验收门槛

唯一指定设备：192.168.3.63:5555；本次连接仍超时。
正式签名及 B 媒体完成后先服务、后界面安装，不卸载或清数据；先记录两个显示器的原旋转和屏保配置。
从真实 UI 多次启动，捕获 A 首播和 B 首播，观察至少四次完整片段切换。
分别在不同会话触摸 D0、D2，检查两屏恢复正常桌面、没有残留窗口/播放器/解码，并分别截图。
保存播放时和退出后的 D2/D0 实机图、原始日志、CPU/内存快照；检查并恢复两个屏幕原旋转设置。
使用 `python3 screensaver/tools/verify-device-log.py /path/to/real-logcat.txt` 检查真实日志。
该脚本不会生成模拟证据；日志不能替代截图、现场视觉检查或面板扫描同步测量。
当前签名、安装、随机首播实机观察、交替切换黑闪、两种触摸退出实机截图与恢复验收均未完成。
