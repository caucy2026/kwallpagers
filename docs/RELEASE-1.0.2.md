# 1.0.2 动漫与游戏双屏壁纸

日期：2026-09-06。版本统一为 `1.0.2 (10002)`。基于从 GitHub 同步的 `main@cd9b4bb3369bc094957cfd1d9ea49416042a01a4`。

## 新增主题

保留 Set 01–11 所有原始 PNG/JPG 字节、ID 和默认主题 03，在其后追加：

| ID | 作品主题 | D2 上屏 | D0 下屏 |
|---|---|---|---|
| 12 | 海贼王 · 逐梦航路 | 路飞、朝阳与航船 | 索隆、月色与海岛 |
| 13 | 火影忍者 · 羁绊 | 鸣人、木叶晨光 | 佐助、月下山谷 |
| 14 | 鬼灭之刃 · 花与水 | 炭治郎、水之呼吸 | 祢豆子、紫藤月色 |
| 15 | 黑神话 · 云起齐天 | 悟空、金色云海 | 神龙、古寺雷云 |
| 16 | 魔兽世界 · 双阵营 | 联盟、蓝金圣骑士 | 部落、赤黑兽人 |
| 17 | 英雄联盟 · 风与火 | 亚索、艾欧尼亚长风 | 金克丝、祖安霓虹 |
| 18 | 我的世界 · 方块奇境 | 史蒂夫、地表村落 | 艾利克斯、紫晶洞穴 |
| 19 | 原神 · 雷与风 | 雷电将军、稻妻 | 温迪、蒙德 |

这些图是本轮使用内置 imagegen 生成的同人主题插画，非官方原画或游戏截图。完整生成提示词在 `artwork/prompts.json`，原始生成母图在 `artwork/masters/set12.png` 至 `set19.png`。

选题参考用户明确指定的魔兽，以及知名系列。参考公开资料（只用于选题，未下载其图片）：

- [Crunchyroll 2026 获奖作品](https://www.crunchyroll.com/news/latest/2026/5/22/anime-awards-2026-winners-list)：海贼王、鬼灭之刃。
- [魔兽世界 Midnight 官方消息](https://worldofwarcraft.blizzard.com/en-gb/news/24243639/world-of-warcraft-midnight%E2%84%A2-goes-live-march-2)。
- [英雄联盟 2026 赛季玩法](https://www.leagueoflegends.com/en-us/news/dev/dev-2026-season-one-gameplay-preview/)。
- [Minecraft 2026 春季更新](https://www.minecraft.net/en-us/updates/tiny-takeover-drop)。

## 素材规格和复用流程

- 应用内共 19 套、38 张独立壁纸，全部 1920×1280 PNG；每对 D2/D0 内容不同。
- 19 张双屏预览为 360×480 JPG，只预览两屏实际画面。
- 内置生成工具实际返回母图为 1086×1448。本轮按旧项目规格使用 sips 高质量重采样到 1920×2560，再使用原有 Swift 裁切算法从 y=0/y=1280 提取两屏；这是尺寸归一化，不能表述为原生生成了 1920×2560 细节。
- 原母图和生成提示词留在 artwork，不打包进 APK。APK 的 assets 只使用屏幕 PNG 和轻量预览。
- 查看所有新增组合：`artwork/gallery.html`。

已有脚本可供后续新增主题复用（macOS，需 sips 和 Swift）：

```bash
./tools/import-wallpaper.sh /path/to/new-3x4-master.png 20
```

先在 ThemeCatalog 中追加同一 ID 的名称和简介，再运行素材校验。导入脚本拒绝覆盖任何已存在的该编号壁纸或预览；不要重新运行已有编号来覆盖正式资源。

```bash
python3 tools/verify-assets.py
```

校验项：名称/简介数量、编号连续、PNG 尺寸、每张图片唯一性、JPG 预览尺寸、额外/缺失素材。

## 实现

- 新增 `ThemeCatalog.java`，界面、Receiver、服务共同使用同一主题数量，避免 Set 12–19 被旧的最大值 11 拒绝。
- 两个 APK 的构建分别编译同一个目录类；UI 展示 19 套真实预览。
- 原有主题标题字号保留，新主题较长名称用 13sp，卡片布局和点击即应用方式沿用原实现。
- 升级时保留已经存在的 selected_set，只有没有任何选择记录时才初始化默认主题 3，避免旧迁移标记缺失时覆盖用户选择。
- 两包分离、平台权限、D2/D0 映射、横竖屏绘制、静态提交后释放 Bitmap 均保留。

## 本机构建与正式签名

```bash
export JAVA_HOME=/Users/newlink/jdk/jdk-17.0.19+10/Contents/Home
export PATH="$JAVA_HOME/bin:$PATH"
export ANDROID_SDK_ROOT=/Volumes/ORICO/kemi/kwallpagers/android-sdk
export PLATFORM_VERSION=31
export BUILD_TOOLS_VERSION=35.0.0
# 按内部 xtqx.md 9.1 获取正式签名输入，密码只放进进程环境，不写入仓库。
export KEMI_WALLPAPER_KEYSTORE=/Users/newlink/kemi/keystore/debug.keystore
export KEMI_WALLPAPER_KEY_ALIAS=androiddebugkey
# 另行设置 KEMI_WALLPAPER_STORE_PASSWORD 与 KEMI_WALLPAPER_KEY_PASSWORD。
OUTPUT_SUFFIX=official ./build-release.sh
```

该密钥的 debug 文件名为历史命名，证书身份以指纹为准，不能混用 `/Users/newlink/kemi/priv/debug.keystore`。正式升级链证书 SHA-256：

`c8a2e9bccf597c2fb6dc66bee293fc13f2fc47ec77bc6b2b0d52c11f51192ab8`

输出位于 release 下的 `双屏壁纸-v1.0.2-official.apk` 和 `双屏壁纸服务-v1.0.2-official.apk`，交付副本在项目 bin。先服务包后界面包安装：

```bash
./install-device.sh 192.168.3.63:5555 official
```

## 本轮验证边界

素材静态校验、原素材逐字节保留、构建、签名/版本及包内资源检查的实测结果见 `docs/VALIDATION-1.0.2.json`。

本轮再次尝试 192.168.3.63:5555，20 秒连接超时；没有向真机安装、切换主题、强停包或重启。新增壁纸真机显示、升级安装、冷启动时间、系统入口和后台清理后保持尚待设备恢复后回归，不能写成已通过。

新增预览延续原轻量 JPG 方案；额外 8 张 RGB_565 预览的理论像素内存约 2.64 MiB。真实启动时间没有测量，不宣称满足 <600ms。静态壁纸服务仍只在绘制时解码当前屏幕 PNG，无常驻新壁纸缓存。
