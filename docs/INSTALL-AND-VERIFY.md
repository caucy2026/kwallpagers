# 安装、验证与发布检查

## 安装顺序

服务 APK 定义跨包签名权限，应先安装服务，再安装界面 APP：

```bash
adb connect 192.168.3.63:5555
adb -s 192.168.3.63:5555 install -r --no-streaming release/双屏壁纸服务-v1.0.19-release.apk
adb -s 192.168.3.63:5555 install -r --no-streaming release/双屏壁纸-v1.0.19-release.apk
```

或使用：

```bash
./install-device.sh 192.168.3.63:5555 release
```

## 基础验证

打开界面并选择主题：

```bash
adb -s 192.168.3.63:5555 shell am start --display 0 \
  -n com.kemi.dualwallpaper/.SettingsActivity
```

确认两个包版本一致：

```bash
adb -s 192.168.3.63:5555 shell dumpsys package com.kemi.dualwallpaper | grep -E 'versionCode|versionName'
adb -s 192.168.3.63:5555 shell dumpsys package com.kemi.dualwallpaper.service | grep -E 'versionCode|versionName'
```

确认当前系统绑定的是独立服务包：

```bash
adb -s 192.168.3.63:5555 shell dumpsys wallpaper | \
  grep 'com.kemi.dualwallpaper.service/com.kemi.dualwallpaper.DualWallpaperService'
```

## 后台清理回归测试

1. 打开“**双屏壁纸**”并选择 Set 03。
2. 进入系统后台 APP 列表。
3. 删除“**双屏壁纸**”任务或点击全部清理。
4. 确认上下屏壁纸没有回退。
5. 再次运行上面的 `dumpsys wallpaper` 命令，组件仍应属于 `com.kemi.dualwallpaper.service`。

日志中允许出现：

```text
Force stopping com.kemi.dualwallpaper
```

不应出现：

```text
Force stopping com.kemi.dualwallpaper.service
Wallpaper uninstalled, removing: ComponentInfo{com.kemi.dualwallpaper.service/...}
```

## 发布检查表

- [ ] 两个 APK 的 `versionName`、`versionCode` 完全一致。
- [ ] 两个 APK 的平台证书 SHA-256 一致并与目标系统一致。
- [ ] 默认 Set 03，D2/D0 显示不同且方向正确。
- [ ] D2、D0 分别切换横屏和竖屏，画面完整、比例正确且无拉伸。
- [ ] 点击主题无需二次确认，也没有成功 Toast。
- [ ] 界面 APP 冷启动目标小于 600ms。
- [ ] 清理界面 APP 后壁纸服务与画面保持。
- [ ] 日志无 FATAL、ANR、OOM。
- [ ] `bin` 同时包含界面 APK、服务 APK与 SHA-256 文件。
