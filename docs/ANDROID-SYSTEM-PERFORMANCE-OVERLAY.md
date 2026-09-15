# Android 系统性能信息显示方案

## 1. 目标与适用范围

本文档描述 KEMI 双屏壁纸中的系统性能调试功能，并给出可移植到其他 Android 系统项目的实现方法。它适用于平台签名、运行在系统权限域、需要在桌面或其他长期运行界面低成本显示 CPU 和内存信息的应用。

当前产品约束：

- 调试功能默认关闭。
- 只有开启调试后才采样和显示。
- 每 3 秒更新一次统计结果。
- KEMI S1 只在 D2 显示，D0 不显示。
- 折叠卡显示整机 CPU、8 个核心、每核最高频率和内存。
- 点击折叠卡后分页显示完整 App、系统服务、原生进程和内核线程明细。
- 关闭调试后停止周期任务，不新增后台轮询。

## 2. 权限与运行条件

完整统计不能按普通 Android App 的权限模型实现。Android 12 会限制跨 UID 读取 `/proc/[pid]`，即使文件权限看起来可读，普通应用也可能漏掉其他 App。

本方案要求：

1. APK 使用设备平台证书签名。
2. 服务使用 `android:sharedUserId="android.uid.system"`，或由系统镜像赋予等价权限。
3. 进程实际运行在允许读取系统 CPU 节点的 SELinux 域，例如 `u:r:system_app:s0`。
4. Manifest 至少声明产品所需的系统权限；KEMI 当前还声明了 `DUMP` 和 `PACKAGE_USAGE_STATS`。

移植后必须检查日志中是否出现相关 `avc: denied`。平台签名本身不自动覆盖 SELinux 限制，量产版本应为目标域添加最小访问规则。

本实现不调用 `su`、`nlsu` 或外部 `top` 进程。所有统计均在应用进程中读取系统接口并计算。

## 3. 采样时序

统计值均为时间区间内的变化量，不能从单次快照得到 CPU 百分比。

```text
调试关闭
  └─ 不创建刷新循环，不扫描进程，不采集明细

调试开启
  ├─ T0：保存系统、UID 和 PID 的累计 CPU 计数
  ├─ T0 + 3 秒：读取第二次计数，计算百分比并显示
  └─ 之后每 3 秒重复
```

第一次采样没有前值时，CPU 显示 `--`；内存可以立即显示。不得把第一次采样误显示为 `0%`。

动态内容继续按原帧率渲染，但统计器通过 3 秒最小间隔返回缓存结果，不逐帧读取系统文件。静态内容只在调试开启时每 3 秒重绘调试卡。

应使用 `SystemClock.elapsedRealtime()` 计算采样间隔，避免系统时间或时区变化影响结果。

## 4. 整机 CPU 算法

数据来自 `/proc/stat`：

```text
cpu  user nice system idle iowait irq softirq steal guest guest_nice
cpu0 ...
cpu1 ...
...
```

每行累计值的定义：

```text
total = user + nice + system + idle + iowait + irq + softirq + steal + guest + guest_nice
idleTotal = idle + iowait
busyDelta = (total2 - total1) - (idleTotal2 - idleTotal1)
```

单核占用率：

```text
corePercent = busyDelta / totalDelta × 100
```

单核范围是 `0%–100%`。

整机采用与设备 `adb shell top` 相同的多核合计口径：

```text
totalCpuPercent = busyDelta / totalDelta × 100 × onlineCpuCount
```

8 核设备范围是 `0%–800%`。顶部整机值应近似等于 8 个单核百分比之和。若其他项目希望显示用户更熟悉的 `0%–100%` 平均值，应明确标为“CPU 平均”，不能拿它和 `top` 的多核合计值直接比较。

当前 KEMI S1 核心数为 8。通用实现应读取 `/sys/devices/system/cpu/online` 或枚举 `/proc/stat` 的 `cpuN` 行，不应硬编码核心数。

## 5. CPU 最高频率

每核最高频率按以下顺序读取：

1. `/sys/devices/system/cpu/cpuN/cpufreq/cpuinfo_max_freq`
2. 若不存在，回退到 `/sys/devices/system/cpu/cpuN/cpufreq/scaling_max_freq`

节点单位通常为 kHz，显示 GHz 的换算为：

```text
GHz = kHz / 1,000,000
```

`cpuinfo_max_freq` 是硬件或驱动报告的最高能力；`scaling_max_freq` 是当前策略允许的最高频率。两者都不是当前实时频率。若产品要显示实时频率，应另读 `scaling_cur_freq` 并明确标注。

## 6. 普通 App CPU 算法

Android 12 上逐 PID 扫描普通 App 容易受跨 UID `/proc` 限制。系统应用应读取：

```text
/proc/uid_cputime/show_uid_stat
```

每行包含 UID 的累计用户态和内核态 CPU 时间，单位为微秒：

```text
uid: userTimeUs systemTimeUs
```

同一 UID 在 3 秒窗口内的 App CPU 百分比：

```text
deltaCpuUs = (user2 + system2) - (user1 + system1)
intervalUs = elapsedRealtimeMsDelta × 1000
appCpuPercent = deltaCpuUs / intervalUs × 100
```

代码中的等价形式是：

```text
appCpuPercent = deltaCpuUs / (10 × intervalMs)
```

该结果采用多核合计口径，所以多线程 App 可以超过 `100%`。例如 `157%` 表示采样期间平均占用了约 1.57 个 CPU 核心。

按 UID 统计会自然汇总一个 App 的主进程和全部 `:service`、`:push` 等子进程，符合“每个 App 占用”的产品含义。通过 `PackageManager.getPackagesForUid(uid)` 将 UID 映射到包名；共享 UID 必须单独处理。

## 7. 系统服务、原生进程和内核线程

多个平台应用可能共享 UID 1000。如果直接按 UID 汇总，KEMI 壁纸、系统服务和其他平台应用会被错误合并。因此：

- UID 大于等于 10000 的普通 App 按 UID 统计。
- 系统 UID、原生服务和内核线程按 PID 统计。

PID CPU 数据来自 `/proc/[pid]/stat` 的：

- `utime`：字段 14；
- `stime`：字段 15。

先通过 `Os.sysconf(OsConstants._SC_CLK_TCK)` 获取每秒 tick 数：

```text
processCpuPercent = delta(utime + stime) × 100,000
                    / (CLK_TCK × intervalMs)
```

解析 `/proc/[pid]/stat` 时必须先找到进程名结尾的最后一个 `") "`，再取后续字段。不能直接按空格拆整行，因为进程名自身可能包含空格或括号。

进程启动、退出或 PID 复用时，如果没有对应的上一周期计数，本周期显示 `--`，下一周期再产生有效百分比。若累计值倒退，应丢弃该差值。

## 8. 顶部与详情合计

整机 CPU 还包含难以归属到用户进程的中断、软中断、驱动活动和采样边界误差。因此详情增加补差项：

```text
assigned = Σ 所有已显示 App 和进程 CPU
unattributed = max(0, totalCpuPercent - assigned)
```

当补差大于最小显示阈值时，显示：

```text
system/irq/unattributed
```

这样详情所有 CPU 行的合计与顶部整机 CPU 在同一个采样窗口、同一种多核口径下对应。

注意：补差项是会计平衡项，不能用来断言某一个具体驱动有问题。若 `assigned` 偶尔略大于顶部总数，不应创建负补差；这通常来自 UID 与 PID 文件的读取并非原子快照。可以在 UI 中容忍小幅瞬时误差，或在采样实现中缩短读取时间。

## 9. 内存算法与口径

整机内存使用 `ActivityManager.MemoryInfo`：

```text
usedMemory = totalMem - availMem
```

`availMem` 比简单读取“空闲内存”更适合 Android，因为它考虑了系统可回收缓存。

App 内存优先使用：

```java
ActivityManager.getProcessMemoryInfo(pids)[i].getTotalPss()
```

同一普通 App 的所有进程 PSS 按 UID 相加。PSS 会按共享页面比例分摊，比 RSS 更适合比较 App 实际内存压力。

系统原生进程或无法从 `ActivityManager` 获得 PSS 的条目，回退读取 `/proc/[pid]/status` 的 `VmRSS`。由于一张详情表可能混合 PSS 与 RSS，界面标题使用通用的 `MEM`；若要求严格可审计，应给每行增加 `PSS` 或 `RSS` 类型字段。

不能把详情的 PSS/RSS 简单相加后与整机已用内存比较：共享页面、内核内存、图形缓冲、缓存及统计口径不同，二者不会严格相等。

## 10. UI 与交互规范

KEMI S1 当前布局：

- 左上角 400 px 宽的竖向卡片。
- 半透明深色背景，浅色细体文字，使用 `sans-serif-light`，不加粗。
- 第一行显示整机多核合计 CPU。
- 8 个核心分 4 行，每行 2 个，格式为 `CPU0 30.8% 1.80G`。
- 下一行显示已用内存和总内存。
- 点击卡片展开详情，每页 18 行，按 CPU 降序，其次按内存降序。
- 继续点击切换下一页，最后一页后折叠。
- 旋转屏幕时触摸坐标必须转换到壁纸渲染坐标；KEMI S1 的 D2 可能为 180 度旋转。

多语言项目不应把 `CPU`、`MEM`、单位和数字格式全部写死。`CPU`、`GHz`、`GB` 可保留行业缩写，“采集中”“系统中断/未归属”“页码”等文案应放入资源文件。

## 11. 性能控制

为了使调试功能本身不显著改变被测负载：

- 调试关闭时清空明细基线并停止刷新任务。
- 调试折叠时不扫描全部 PID，也不读取所有 App PSS。
- 只有详情展开时才采集 App 和进程明细。
- 统计结果至少缓存 3 秒；同一周期内的多次视频帧绘制复用缓存。
- 使用一个既有渲染线程执行采样，避免新增高频线程。
- 静态壁纸仅在调试开启时按 3 秒周期重绘调试卡。
- 不启动 shell、`top`、`dumpsys` 或提权子进程。
- 文件读取失败时跳过单项，不能阻塞壁纸渲染或导致服务崩溃。

建议记录一次调试关闭和一次调试开启后的服务 CPU，用 ADB 比较增量。若详情展开后采样耗时明显，应将系统快照读取放到独立低优先级工作线程，再把不可变结果交给渲染线程。

## 12. 与 ADB 的正确对照方法

建议使用 3 秒窗口：

```sh
adb -s DEVICE top -b -n 2 -d 3 \
  -o PID,USER,PR,NI,VIRT,RES,SHR,S,%CPU,%MEM,ARGS -m 30
```

核对规则：

1. 使用第二份 `top` 快照，第一份可能是启动以来或不稳定窗口。
2. 在壁纸一次 3 秒刷新完成后立即截图。
3. 顶部 CPU 对照 `800%cpu` 行中的非 idle 合计，或用 `800 - idle`。
4. 单核值应与 `/proc/stat` 相同窗口的 `cpuN` 差分对照。
5. 普通 App 的 UID 汇总值要与 `top` 中该 App 所有子进程相加后比较。
6. 系统/原生进程按 PID 与 `top` 单行比较。
7. 允许由窗口起止时间不完全同步产生的小幅差异；负载剧烈变化时应连续采集多组。

不要拿 `dumpsys cpuinfo` 的默认输出直接和 3 秒瞬时值比较。该服务可能展示约 5 分钟的历史窗口，适合趋势诊断，不代表当前 3 秒负载。

## 13. 移植检查清单

- [ ] 动态探测 CPU 核心数。
- [ ] 确认平台签名、系统 UID 和 SELinux 域。
- [ ] 确认 `/proc/stat`、`/proc/uid_cputime/show_uid_stat` 和 cpufreq 节点可读。
- [ ] 普通 App 按 UID，系统共享 UID 按 PID。
- [ ] CPU 全部使用同一 3 秒 `elapsedRealtime` 窗口。
- [ ] 第一周期显示 `--`，不显示虚假的 `0%`。
- [ ] 顶部使用的平均或多核合计口径有明确标注。
- [ ] 详情包含中断/未归属补差项。
- [ ] PSS 与 RSS 在 UI 或文档中说明。
- [ ] 调试关闭后没有 Handler 周期消息、全 PID 扫描或额外重绘。
- [ ] 用多线程高负载 App 验证 CPU 可以超过 100%。
- [ ] 用包含子进程的 App 验证 UID 汇总。
- [ ] 用共享 UID 1000 的多个系统 App 验证不会合并误标。
- [ ] 完成旋转、D0/D2 和分页触控验证。

## 14. KEMI 当前实现位置与状态

核心实现：

- `src/com/kemi/dualwallpaper/PerformanceSampler.java`
- `src/com/kemi/dualwallpaper/WallpaperRenderer.java`
- `AndroidManifest-service.xml`

版本状态：

- 1.0.37 已在 63 设备安装并验证顶部 8 核合计口径。
- 1.0.38 已完成编译和平台签名，增加完整系统进程及未归属补差；因 63 当时网络和 ADB 5555 端口无响应，尚未完成该版本的设备安装验证。
- 对应代码提交为 `aed67cc`。

其他项目复制算法时，应以本文所述口径和目标设备实测为准，不应只复制 UI 代码。不同 SoC、Android 版本和 SELinux 策略可能提供不同的 UID CPU 节点，需要在设备适配层增加可用性检测和明确降级策略。
