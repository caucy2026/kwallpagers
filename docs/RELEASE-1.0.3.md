# 1.0.3 轩辕剑、仙剑与点对点布局

2026-09-06，统一版本 `1.0.3 (10003)`；基于上版提交 `8df00f6ac95486e88d0fc4391e60e8e44051ab6b`。

- Set 20：轩辕剑 · 天之痕。上屏陈靖仇与青铜古剑、金色云海；下屏于小雪、拓跋玉儿与蓝色月夜。
- Set 21：仙剑奇侠传 · 初缘。上屏李逍遥与蜀山晨光；下屏赵灵儿与仙灵岛荷塘。
- 两套均通过内置 imagegen 生成同人插画，再通过图像编辑工具加强前景明暗、冷暖对照和人物背景分离。原有 19 套素材不覆盖。
- 共 21 套、42 张 `1920×1280 PNG`，21 张 `360×480 JPG` 双屏预览。默认主题仍为 3，已有选择保留。

## 点对点与翻转

`WallpaperLayout.java` 为运行时实际使用的独立布局计算类。原有旋转布局规则保留，增加可直接运行的验证：

| 系统方向 | Surface 尺寸 | 应用画布旋转 | 缩放 |
|---|---|---|---|
| 0° | 1920×1280 | 0° | 1 |
| 90° | 1280×1920 | +90° | 1 |
| 180° | 1920×1280 | 0°，系统已转向 Surface | 1 |
| 270° | 1280×1920 | -90° | 1 |

四种方向完整覆盖，无裁切、无黑边。非标准宽高比继续等比完整显示，不拉伸；可能保留黑边。PNG 解码显式 `inScaled=false`；scale=1 时关闭 Bitmap 过滤插值。使用 RGB_565 临时解码及提交后释放，维持原低内存策略。点对点指空间像素映射，不代表 RGB_565 与 RGB888 在颜色位深上完全相同。

`tools/LayoutCheck.java` 测试四方向及非标准尺寸，`tools/CatalogCheck.java` 测试 21 个合法编号和非法编号回退。模拟查看全部主题：`artwork/rotation-preview.html`，不是设备截图。

```bash
mkdir -p build/layout-check
javac -d build/layout-check src/com/kemi/dualwallpaper/WallpaperLayout.java tools/LayoutCheck.java
java -cp build/layout-check LayoutCheck
python3 tools/verify-assets.py
```

## 制图和质量边界

使用的生成及对比度编辑提示词保存在 `artwork/prompts.json`；最终母图为 `artwork/masters/set20.png`、`set21.png`。生成工具返回尺寸以 `docs/VALIDATION-1.0.3.json` 记录为准，再按既有 `tools/import-wallpaper.sh` 归一化、分屏和生成轻量预览。导出文件满足每屏 1920×1280，不将尺寸归一化宣传为新增了原生图像细节。

色彩取向：上屏暖金色高光与蓝青暗部对照；下屏银白/青碧人物与深蓝背景对照，保留衣物纹理和远近层次。已视觉检查最终母图及导入预览；实际显示器亮度、色温和对比度仍需设备上确认。

## 构建、签名和交付

继承 `docs/RELEASE-1.0.2.md` 的 JDK 17、SDK 31、Build Tools 35.0.0、正式签名路径与安全注入方法。本轮执行 `OUTPUT_SUFFIX=official ./build-release.sh`，输出两个 1.0.3 APK。平台证书 SHA-256 应为：

`c8a2e9bccf597c2fb6dc66bee293fc13f2fc47ec77bc6b2b0d52c11f51192ab8`

正式产物复制到项目 bin，保留旧版，源码同步前创建独立 tar.gz 备份，开发分支为 `codex/xuanyuan-paladin-wallpapers-v1.0.3`。签名、包内素材、版本与哈希结果见 `docs/VALIDATION-1.0.3.json`。

上轮 192.168.3.63:5555 连接超时；本轮不将布局单元测试当作真机翻转验收。没有安装或重启设备。待设备可达后，分别测试两块屏幕的四方向实际画面、冷启动、清理 UI 后保持，保留原业务状态和主题。
