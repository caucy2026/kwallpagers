# 双 APK 架构

## 为什么必须拆分

KEMI S1 的 Launcher 在后台任务列表清理应用时，会对任务所属包执行 `force-stop`。Android 对动态壁纸包执行强停后，会注销当前 `WallpaperService` 并回退到系统静态壁纸。

因此“界面与服务只分进程”仍然不够：同一包的所有进程都会被强停。正式方案将两部分拆为两个 Android 包。

## 包职责

```text
com.kemi.dualwallpaper
  SettingsActivity
  32 张 360×480 轻量预览
  可显示在最近任务，可被用户正常清理
          │
          │ 平台签名权限 + 显式广播
          ▼
com.kemi.dualwallpaper.service
  ThemeChangeReceiver
  DualWallpaperService
  64 张 1920×1280 高清 D2/D0 素材（含视频兜底图）
  2 条完整 H.265 视频（仅同时解码当前主题），同帧拆分到两个显示器
  无 Launcher 入口，由 Android WallpaperManager 托管
```

界面包点击主题时完成三件事：

1. 更新界面选中状态。
2. 向服务包发送带签名权限的显式主题广播。
3. 首次使用时直接绑定独立服务包中的 `DualWallpaperService`。

服务包收到主题后先持久化选择，再通知当前两个 Wallpaper Engine 重绘。即使服务进程后续被系统正常回收，WallpaperManager 会重新绑定，并从服务包自己的偏好文件恢复主题。

## 双屏映射

- Display 2：上屏，读取 `setN_d2.png`
- Display 0：下屏，读取 `setN_d0.png`
- 每张正式素材：1920×1280
- 默认主题：Set 03“两种智慧”

## 横竖屏适配

渲染引擎依据每个 Wallpaper Surface 的实时宽高独立布局：

- 横屏：原始 1920×1280 素材等比居中显示。
- 竖屏：不创建旋转后的第二份 Bitmap，而是在 OpenGL 中按 Display 旋转方向旋转 ±90°，再按 1280×1920 等比适配。
- 非标准比例：使用完整显示策略，保留全部画面，不拉伸、不裁掉主体，剩余区域使用黑色背景。

系统旋转会触发 `onSurfaceChanged()`，两个 Display Engine 分别重绘，因此上下屏可以处于不同方向。

静态主题通过 OpenGL 绘制后立即释放解码 Bitmap 和纹理，不进行定时重绘。视频主题使用 MediaPlayer → SurfaceTexture → OpenGL，所有显示器共用一个完整视频解码器、SurfaceTexture、OpenGL 上下文和渲染线程。每次只获取一次新帧，再把同一纹理的上下半幅绘制到 D2/D0，并设置相同的计划显示时间。不存在独立播放进度或周期性 seek。最后一个视频显示器不可见、销毁或切换静态主题后释放播放器。所有素材离线且无音轨，播放器音量同时设为零。

性能调试默认关闭，选择应用只负责发送显式开关广播。开启后，壁纸服务从 `/proc/stat`、`/proc/self/stat` 和系统内存接口采样，在已有壁纸帧提交时把同一份数据绘制到两个桌面 Surface 的左上角。视频主题最多每秒更新一次采样值，但不增加视频帧率或独立定时器；静态主题只在系统要求壁纸重绘或用户点击信息卡时更新。点击卡片可在简要和详细信息间切换。

## 安全边界

- 两个 APK 都使用 KEMI 平台签名和 `android.uid.system`。
- `CHANGE_THEME` 是 `signature` 级权限。
- 广播显式指向服务包 Receiver。
- 服务 APK 没有 Launcher Activity，不会在后台任务列表出现。
- 不上传平台密钥、密码、设备数据或构建缓存。
