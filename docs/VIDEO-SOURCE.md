# 第 31 套视频素材来源与处理

来源：https://www.toutiao.com/video/7677191822266875906/

保存时最高可获取 720×1280、30fps、237 帧视频。保留上方 720×960，使用 Real-ESRGAN 进行四倍超分辨率，再等比缩放为 1920×2560；保持人物比例并移除所有音轨。没有生成新背景。

模型项目：https://github.com/xinntao/Real-ESRGAN

权重：https://github.com/xinntao/Real-ESRGAN/releases/download/v0.2.5.0/realesr-general-x4v3.pth

当前 APK 的 assets/set31_video.mp4 为顺时针旋转存储的 2560×1920 H.265 文件，渲染时还原 1920×2560，并从同一帧截取上下两屏。详情见 RELEASE-1.0.12.md。APK 构建无需安装 AI 推理依赖；素材已包含在仓库。

处理参数及模型哈希：

```json
{
  "model": "Real-ESRGAN realesr-general-x4v3",
  "weights_sha256": "8dc7edb9ac80ccdc30c3a5dca6616509367f05fbc184ad95b731f05bece96292",
  "source_crop": [
    0,
    0,
    720,
    960
  ],
  "ai_scale": 4,
  "output": [
    1920,
    2560
  ],
  "frames": 237,
  "fps": 30,
  "audio": false,
  "seconds": 179.72956204414368
}
```

## 第 32 套

来源：https://www.toutiao.com/video/7658473047720771624/ 。最终为 AI 增强、等比例全屏、无声 H.265，795 帧 / 30fps / 26.5 秒。已移除原片末尾渐暗和黑帧，并将首尾平滑衔接。详见 RELEASE-1.0.19.md 和 artwork/video-1.0.19。
