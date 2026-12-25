# 个性化番茄钟（Pomodoro Paper）

暖纸风格的离线番茄钟 Android 应用：专注计时、环境音混音、应用封锁、任务库与统计。完全本地运行，**不申请网络权限**，无广告、无统计、无崩溃上报 SDK。

![平台](https://img.shields.io/badge/Android-10%2B-3DDC84?logo=android&logoColor=white)
![语言](https://img.shields.io/badge/Kotlin-2.0.21-7F52FF?logo=kotlin&logoColor=white)
![UI](https://img.shields.io/badge/Jetpack%20Compose-Material3-4285F4)
![协议](https://img.shields.io/badge/License-MIT-yellow)

## 截图（Android 模拟器）

| 首页 | 专注中 | 环境音混音 | 专注完成 |
| --- | --- | --- | --- |
| <img src="docs/screenshots/02-home.png" width="200"/> | <img src="docs/screenshots/04-focus.png" width="200"/> | <img src="docs/screenshots/03-sound-picker.png" width="200"/> | <img src="docs/screenshots/06-focus-complete.png" width="200"/> |

| 应用封锁遮罩 | 休息中 | 统计概览 | 任务库 |
| --- | --- | --- | --- |
| <img src="docs/screenshots/05-block-overlay.png" width="200"/> | <img src="docs/screenshots/07-break.png" width="200"/> | <img src="docs/screenshots/08-stats-overview.png" width="200"/> | <img src="docs/screenshots/10-tasks.png" width="200"/> |

| 设置（深色） | 权限检查 | 首次引导 | 历史明细 |
| --- | --- | --- | --- |
| <img src="docs/screenshots/12-settings-dark.png" width="200"/> | <img src="docs/screenshots/13-permission-center.png" width="200"/> | <img src="docs/screenshots/01-onboarding.png" width="200"/> | <img src="docs/screenshots/09-stats-history.png" width="200"/> |

## 功能特性

- **专注计时**：25 / 45 / 60 分钟预设与 1–180 分钟自定义；短休、长休（默认 4 轮后长休 15 分钟）；支持本轮临时配置；圆环 + 数字 / 纯数字极简两种时钟样式；专注时保持屏幕常亮。
- **严格模式**：隐藏暂停按钮、通知栏不提供暂停/继续、放弃需长按 3 秒（仅作用于专注段）。
- **结束提醒**：到点淡出环境音 + 提示音 + 两短一长震动；高优先级通知 + 全屏提醒页，锁屏/息屏下可直接弹出；待选择状态持久化，重开仍回到结束页。
- **环境音**：12 种程序合成原创音效（白噪音、雨声、雷雨、咖啡店、森林鸟鸣、海浪、溪流、篝火、键盘敲击、翻书声、风声、夜晚虫鸣），最多 3 轨混音、独立音量、默认 60%、淡入淡出；支持保存/应用/删除组合（最多 8 个）；休息音轨默认静音，可单选单音轨或组合；提示音支持 3 种内置与系统铃声。
- **应用封锁**：白名单 / 黑名单两种模式；白名单模式下仅强制放行项（电话、短信、闹钟、当前输入法、本应用与系统 UI）与放行名单可用；切到非放行应用 1 秒内展示暖黑全屏遮罩，记录离开次数与时长；锁屏/暂停/休息/放弃/结束不检测、不计数；严格模式与权限缺失降级提示。
- **任务库**：新建/编辑/归档/软删除/拖拽排序/搜索；任务可单独设置默认计时配置与默认环境音；从首页开始但未保存的任务自动入库；历史记录保留已删除任务的名称快照。
- **统计**：今日概览四卡、近 12 周热力图（7×12，五档色阶，点击查看当日详情）、本周/本月趋势柱状图、按任务汇总（本周/本月/全部）、历史明细分页（每页 30 条，长按删除并联动重算）。
- **数据与隐私**：全部数据保存在本机（Room + DataStore）；支持导出 JSON 全量备份（任务、组合、设置、历史、名单）、导出 CSV 历史（UTF-8 BOM）、导入 JSON（校验 + 二次确认 + 全量覆盖）、清空历史；`allowBackup=false`，不参与系统云备份；**无 `INTERNET` 权限**。
- **外观**：暖纸主题（浅色 / 深色 / 跟随系统）、6 组预设主色与自定义 HEX 取色，接近背景色的主色会自动调整到对比度 ≥ 3:1；衬线大数字 + 系统无衬线正文。

## 技术栈

| 项目 | 版本 / 说明 |
| --- | --- |
| 语言 | Kotlin 2.0.21 |
| UI | Jetpack Compose（BOM 2024.12.01）+ Material 3 |
| 架构 | 单模块 MVVM 风格：`SessionManager` 状态机 + 前台 `Service` + Room + DataStore |
| 持久化 | Room 2.6.1（KSP 2.0.21-1.0.28）、DataStore Preferences 1.1.1 |
| 序列化 | kotlinx.serialization 1.7.3 |
| 音频 | `MediaPlayer` 多轨循环 + `AudioFocus` + `ACTION_AUDIO_BECOMING_NOISY` |
| 提醒 | 前台服务常驻通知、高优先级 `fullScreenIntent`、`AlarmManager.setExactAndAllowWhileIdle` |
| 封锁 | `UsageStatsManager`（`queryEvents` + `queryUsageStats`，500ms 轮询）+ `TYPE_APPLICATION_OVERLAY` 悬浮窗 |
| 构建 | Gradle 8.10.2、AGP 8.7.3、build-tools 35.0.0、compileSdk 36 / targetSdk 35 / minSdk 29、JDK 17 |

## 项目结构

```text
.
├── android/                     # Android 应用工程
│   ├── app/src/main/java/com/pomodoro/paper/
│   │   ├── MainActivity.kt      # 入口：锁屏全屏提醒、常亮、Intent 路由
│   │   ├── PomodoroApp.kt       # 应用容器（DB / Prefs / Repository / SessionManager）
│   │   ├── data/                # Room 实体、DAO、数据库、DataStore、Repository
│   │   ├── domain/              # 纯逻辑：计时规则、统计聚合、格式化、对比度、备份/CSV
│   │   ├── service/             # SessionManager、PomodoroService、BlockerEngine、AudioEngine、OverlayController、通知与闹钟
│   │   └── ui/                  # Compose 页面与组件（首页、专注/休息、结束页、任务库、统计、设置、引导、权限、应用选择）
│   ├── app/src/test/            # JVM 单元测试（30 项）
│   ├── app/src/main/res/        # 图标、12 条环境音 + 3 条提示音（raw）、主题资源
│   ├── gradle/libs.versions.toml
│   └── tools/build.ps1          # 构建入口脚本（见下）
├── assets/                      # 高保真原型样式与脚本（theme-a/b/c、pomo-core/ui）
├── index.html                   # 原型总览页
├── 原型A-暖纸.html / 原型B-墨夜.html / 原型C-格物.html
├── 番茄钟-PRD.md                # 产品需求文档
├── design.md                    # 设计规范与视觉基准
├── docs/screenshots/            # README 使用的应用截图
└── LICENSE                      # MIT
```

## 构建与运行

环境要求：JDK 17、Android SDK（platform `android-36`、build-tools `35.0.0`）。

```bash
cd android

# 构建调试 APK（Windows 用 gradlew.bat）
./gradlew assembleDebug
# 产物：android/app/build/outputs/apk/debug/app-debug.apk

# 运行 JVM 单元测试（30 项：计时规则 / 格式化与对比度 / 统计口径 / 备份与 CSV）
./gradlew testDebugUnitTest

# 安装到已连接的设备
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Windows 下也可使用脚本（若工程位于含中文的路径，JVM 单测的测试进程可能无法加载中文 classpath，脚本会自动通过 ASCII junction 进入构建，源码位置不变）：

```powershell
powershell -File android/tools/build.ps1 testDebugUnitTest assembleDebug
```

## 权限说明

| 权限 | 用途 |
| --- | --- |
| 通知（POST_NOTIFICATIONS） | 前台服务常驻计时通知与结束提醒 |
| 全屏通知（USE_FULL_SCREEN_INTENT） | 锁屏或其他应用上弹出结束提醒页 |
| 显示在其他应用上层（SYSTEM_ALERT_WINDOW） | 专注中展示应用封锁遮罩 |
| 使用情况访问（PACKAGE_USAGE_STATS） | 读取当前前台应用，判断是否放行 |
| 精确闹钟（SCHEDULE_EXACT_ALARM） | 到点兜底触发提醒 |
| 查询已安装应用（QUERY_ALL_PACKAGES） | 名单设置页展示已安装应用列表 |
| 前台服务 / 震动 / 唤醒锁 | 保持计时、环境音与封锁运行，震动提醒 |
| 后台弹出界面 / 自启动 / 省电策略无限制（HyperOS） | 后台弹出遮罩与结束页、被清理后恢复服务、避免被休眠（部分系统项需手动确认，应用内提供路径引导与跳转） |

**不申请 `INTERNET` 权限**；无第三方统计、广告或崩溃上报 SDK。

## 已知边界

以下系统行为不做拦截（个人自律工具，不做无法解除的硬锁）：下拉/使用通知栏与控制中心、关机或重启、进入系统设置关闭权限或强停应用、分屏/小窗、系统弹窗与系统级界面。

## 设计与原型

- 产品需求：[番茄钟-PRD.md](番茄钟-PRD.md)
- 设计规范：[design.md](design.md)
- 高保真原型：[index.html](index.html)（[原型A-暖纸](原型A-暖纸.html) / [原型B-墨夜](原型B-墨夜.html) / [原型C-格物](原型C-格物.html)）

## 许可

[MIT](LICENSE) © 2026 sincere359

环境音与提示音均为程序合成原创素材（见 `android/app/src/main/assets/audio_credits.json`）。
