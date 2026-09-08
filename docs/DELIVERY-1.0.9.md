# 1.0.9 交付与验证汇总

本记录整理2026-09-08已交付的版本，不另行更改APK内容或版本。详细历史见[CHANGELOG](../CHANGELOG.md)。

## 产物

| 包 | 版本 | 大小（字节） | SHA-256 |
|---|---|---:|---|
| 双屏壁纸 | 1.0.9 / 10009 | 2730851 | d1dee53a64bc3273bac9cecb6e83edcdc8a77a46a959dc7a567649347a465ccf |
| 双屏壁纸服务 | 1.0.9 / 10009 | 196078221 | 1b147567d9dfc4c5980dfe283a788b2465dc553ae93449f1d7d78a8603433405 |

包元数据见[VALIDATION-1.0.9.json](VALIDATION-1.0.9.json)。正式APK保存在本地项目的`release/`与项目总目录`bin/`，不放入Git历史；平台签名密钥、密码和构建缓存不进入仓库。

## 已执行的验证

- 30组目录编号、非法编号回退、60张PNG唯一性与1920×1280规格、30张JPG预览360×480规格。
- 54组资源完整性、30个标题及数量占位符；Android设备上的逐语言配置上下文验证，包含印度尼西亚语、希伯来语兼容代码与RTL配置。
- 四个标准旋转方向布局计算，scale=1、完整画面；非标准比例等比显示。此项为布局测试，不是本轮物理翻屏录像。
- 正式双包v2/v3平台签名通过，证书SHA-256为`c8a2e9bccf597c2fb6dc66bee293fc13f2fc47ec77bc6b2b0d52c11f51192ab8`。
- APK内每个壁纸和预览资源与源码assets逐字节一致。
- 63设备上两个包的最终版本与SHA-256匹配；D2/D0恢复绑定独立壁纸服务，当前为主题22南宫婉；临时语言检查工具已移除。

设备原始回读JSON、截图与日志留在本地，仅将本汇总进入Git。没有在本轮更改设备系统语言。翻译没有全部经过母语审校；角色脸模不保证与每一集所有微调完全一致。

## 从仓库复查

```bash
python3 tools/verify-assets.py
python3 tools/verify-locales.py
mkdir -p build/check
javac -d build/check src/com/kemi/dualwallpaper/ThemeCatalog.java src/com/kemi/dualwallpaper/WallpaperLayout.java tools/CatalogCheck.java tools/LayoutCheck.java
java -cp build/check CatalogCheck
java -cp build/check LayoutCheck
```

Android原生语言检查源码保存在`tools/android-locale-check/`。本地构建和正式签名注入方法见[BUILD.md](BUILD.md)，正式安装先服务包后界面包。旧版本发布文档与哈希记录作为历史资料保留，当前交付以本页及version.properties为准。
