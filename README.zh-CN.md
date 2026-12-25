# SpendTide

[English](README.md) | 简体中文

一款本地优先、可离线运行的 Android 记账应用，使用 Kotlin 与 Jetpack Compose 构建。

> **项目状态：** 阶段四开发快照（尚未单独发布），正在持续开发中。目前已实现核心记账、分类管理、统计、预算、搜索、备份导入/导出、更多设置与隐私控制。初始预览版本 **v0.1.0** 包含更早的阶段三快照。

首个预览版本标记为 `v0.1.0`，仅包含源代码与文档，不附带预构建 APK。当前 `main` 包含未发布的阶段四修改，不在该 tag 中。

本文是 [README.md](README.md) 的中文版本；如中英文表述有差异，以英文版为准。

## 预览

<table>
  <tr>
    <td align="center"><img src="docs/screenshots/zh/bills-light.png" width="260" alt="账单首页（浅色）"><br><sub>账单 — 浅色，中文</sub></td>
    <td align="center"><img src="docs/screenshots/en/editor-dark.png" width="260" alt="记一笔（深色）"><br><sub>记一笔 — 深色，英文</sub></td>
  </tr>
  <tr>
    <td align="center"><img src="docs/screenshots/zh/search-light.png" width="260" alt="搜索（浅色）"><br><sub>搜索 — 浅色，中文</sub></td>
    <td align="center"><img src="docs/screenshots/zh/settings-dark.png" width="260" alt="设置（深色）"><br><sub>设置 — 深色，中文</sub></td>
  </tr>
  <tr>
    <td align="center"><img src="docs/screenshots/zh/categories-light.png" width="260" alt="分类管理（浅色）"><br><sub>分类管理 — 浅色，中文</sub></td>
    <td align="center"><img src="docs/screenshots/zh/stats-month-expense-light.png" width="260" alt="月度统计（浅色）"><br><sub>统计 — 浅色，中文</sub></td>
  </tr>
  <tr>
    <td align="center"><img src="docs/screenshots/zh/backup-preview-light.png" width="260" alt="SpendTide v1 备份导入预览（浅色）"><br><sub>备份预览 — 浅色，中文</sub></td>
    <td align="center"><img src="docs/screenshots/en/backup-mine-preview-light.png" width="260" alt="Mine 备份迁移预览（浅色）"><br><sub>Mine 预览 — 浅色，英文</sub></td>
  </tr>
</table>

全部 48 张截图（12 个页面 × 中/英文 × 浅/深色）位于 [docs/screenshots](docs/screenshots/)。

### 交互演示

<p align="center">
  <img src="docs/animations/bills-hide-reveal-month.gif" width="250" alt="账单首页：隐藏金额、临时显示、切换月份、回到本月">
  <img src="docs/animations/editor-keypad-validation-type.gif" width="250" alt="记一笔：空金额校验、键盘输入、切换收入、选择薪资分类">
</p>
<p align="center">
  <img src="docs/animations/categories-reorder-archive.gif" width="230" alt="分类：下移、归档、恢复">
  <img src="docs/animations/stats-month-year-type.gif" width="230" alt="统计：切换收支与周期、查看趋势">
  <img src="docs/animations/backup-mine-import-export.gif" width="230" alt="Mine 备份预览、确认导入与导出">
</p>

这些 GIF 是由 Robolectric + Compose 交互、真实 ViewModel 与测试夹具生成的步骤动画，**不是真机录屏**，字幕为简体中文。备份示例使用测试操作，不打开系统文件选择器。说明见 [docs/animations](docs/animations/)。

## 功能

- **支出与收入记账**：内置分类、金额、日期时间和可选备注。
- **自绘数字键盘**：数字、小数点、退格、清空与金额校验。
- **账单时间线**：左右切换月份、回到当前月、按日分组、空状态，以及月度与今日汇总。
- **每月预算**：预算剩余 = 预算 − 所选月份支出。
- **搜索**：按备注和分类当前显示名搜索，并在本地保存最近搜索。
- **编辑与删除**：删除前显示确认对话框。
- **分类管理**：支出/收入分栏、拖拽排序与无障碍上/下移、新增、重命名、换图标、归档/恢复与删除规则；内置分类本地化，自定义名称不随语言变化。
- **统计**：月/年与收支切换、总额/笔数、分类环形图与排行、日/月趋势、文字摘要、无障碍描述与隐藏金额隐私模式。
- **导入导出**：通过 Android Storage Access Framework 进行 Mine 旧备份迁移与 SpendTide v1 备份导入/导出。预览显示新建、合并、冲突与非法分类行，记录重复/冲突、备注截断与多账户 ID；导入不覆盖已有数据；导出提示明文并先写临时文件；Mine 导入不修改当前预算。
- **主题与设置**：系统/浅色/深色、Android 12+ 动态取色、预算、隐藏金额、分类管理、导入导出与关于/隐私/许可。
- **隐私控制**：隐藏所有金额并支持临时显示；临时显示状态不会跨进程恢复。
- **中英文**：随系统语言显示英文或简体中文；浅色/深色外观随系统主题切换。
- **本地优先存储**：Room 与 Preferences DataStore。
- **无账号、无广告、无统计、无网络访问**：不声明运行时权限，也没有 `INTERNET` 权限。

## 隐私

SpendTide 无需账号和网络即可使用：

- 账本数据存放在本地 Room 数据库，偏好设置存放在 Preferences DataStore。
- Android 备份已关闭（`android:allowBackup="false"`）。
- 清单不声明运行时权限，也没有 `INTERNET` 权限。
- 金额可全局隐藏；临时显示状态故意不会在进程重建后恢复。
- 备份是未加密的 JSON 文件，只会保存到用户通过系统文件选择器指定的位置；请妥善保护。

应用不能替代设备层面的安全保护；请保护好你的解锁设备与备份。

## 技术栈

| 方面 | 选择 |
| --- | --- |
| 语言 | Kotlin |
| UI | Jetpack Compose、Material 3、Navigation Compose |
| 状态 | ViewModel、StateFlow、Coroutines |
| 本地存储 | Room、Preferences DataStore |
| 依赖注入 | Hilt |
| 序列化 | kotlinx.serialization |
| 测试 | JUnit、Robolectric、Compose UI Test、Turbine、Room Testing、Roborazzi |
| 构建 | Gradle 9.6.0、Android Gradle Plugin 9.5.3、Java 21 工具链 |

依赖版本固定在 [gradle/libs.versions.toml](gradle/libs.versions.toml)，并带有 Gradle 依赖校验元数据与锁文件。

## 架构

SpendTide 是单模块 Android 应用：

- `app/src/main/kotlin/com/spendtide/app/ui/`：Compose 页面、ViewModel、导航、主题和共享组件。
- `app/src/main/kotlin/com/spendtide/app/domain/`：纯 Kotlin 模型和业务规则。
- `app/src/main/kotlin/com/spendtide/app/data/`：Room、DataStore 与仓库实现。
- `app/src/main/kotlin/com/spendtide/app/di/`：Hilt 绑定。
- `app/src/main/kotlin/com/spendtide/app/core/`：共享工具。
- `docs/screenshots/` 与 `docs/animations/`：视觉文档与截图基准。
- `app/src/test/`：单元、仓库、ViewModel、Compose UI 与截图测试。

## 构建与运行

### 环境要求

- JDK 21（CI 使用 Eclipse Temurin 21；Java 编译目标为 Java 17）。
- Android SDK Platform 37.1、Build-Tools 36.0.0 和 platform-tools。
- 支持 Android 8.0（API 26）及以上；当前目标 SDK 为 37。
- Android Studio 或 Android SDK 命令行工具。
- 已包含 Gradle wrapper 9.6.0，无需单独安装 Gradle。

设置 `ANDROID_HOME`（或 `ANDROID_SDK_ROOT`），或者创建不提交到 Git 的 `local.properties` 指向本地 SDK。`local.properties` 已被 Git 忽略。

### 命令

```bash
# 运行与 GitHub Actions 相同的质量门禁
./gradlew --dependency-verification=strict \
  spotlessCheck detekt lintDebug testDebugUnitTest assembleDebug

# 将当前渲染结果与已提交的截图基准比较
./gradlew --dependency-verification=strict :app:verifyRoborazziDebug
```

debug APK 生成在 `app/build/outputs/apk/debug/app-debug.apk`。本仓库不包含预构建 APK。

[quality-gate workflow](.github/workflows/ci.yml) 会在推送到 `main` 及 Pull Request 时运行静态检查、JVM/Compose 测试、debug 构建和 APK 权限检查。

### 截图基准

Roborazzi 读取并校验 [docs/screenshots](docs/screenshots/) 中的 48 张 PNG。仅在有意修改 UI 时使用 `:app:recordRoborazziDebug` 更新基准，并在提交前检查图片差异。由于文字渲染依赖宿主字体环境，CI 目前不运行图片比较；修改 UI 时请在一致的环境中本地运行 `verifyRoborazziDebug`。

## 状态与路线图

当前快照已实现：

- 新增、编辑、删除支出与收入记录。
- 内置分类选择、金额键盘、日期时间与备注。
- 账单时间线、月度与今日汇总、预算剩余。
- 搜索与最近搜索。
- 全局隐藏金额与临时显示。
- 每月预算与隐藏金额设置。
- 分类管理与排序、归档/恢复、内置名称本地化。
- 月/年统计、分类图表、排行与趋势。
- Mine 旧备份迁移与 SpendTide v1 备份导入/导出。
- 主题选择、Android 12+ 动态取色与关于/隐私/许可。
- 英文/简体中文及跟随系统的浅色/深色外观。

计划中，尚未实现：

- 应用图标。
- 最终视觉/无障碍打磨与发布打包。

## 贡献

提交 issue 或 Pull Request 前请阅读 [CONTRIBUTING.md](CONTRIBUTING.md)。本项目遵循 [行为准则](CODE_OF_CONDUCT.md)。

安全问题请使用 [SECURITY.md](SECURITY.md) 中的私密渠道，不要公开提交 issue。

## 参考与归属

SpendTide 的 UI/UX 设计与功能参考了 [coderpage/Mine](https://github.com/coderpage/Mine)（审查提交 `10b9d2b675d06e863110d0d729b2ee77d51c2b02`）。本项目在 Kotlin 与 Jetpack Compose 中独立重构实现，**没有复制或改编 Mine 的源码或资源**；对 Mine JSON 备份格式的兼容由本项目独立实现。

- 该上游仓库在审查提交没有 `LICENSE`、`COPYING` 或 `NOTICE` 文件。由于没有复用 Mine 的代码或资源，SpendTide 不依赖 Mine 的任何许可证；此处的署名用于记录参考来源。
- SpendTide 是独立项目，不是 Mine 的 fork，也不与其存在附属或背书关系。
- 本仓库不包含 Mine 的原始 Java/XML 源码、图标、字体、文案或截图。
- 如发现署名遗漏或不准确，请开 issue。

第三方组件与许可证摘要见 [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md)。

## 许可证

Copyright (C) 2026 theThirdEar.

SpendTide 是自由软件：你可以依据自由软件基金会发布的 **GNU 通用公共许可证第 3 版（GPL-3.0-only）** 重新分发和/或修改它。完整条款见 [LICENSE](LICENSE)。

GPL-3.0 允许商业使用；但分发本应用或修改版时，必须遵守 GPL-3.0，包括以相同许可证提供对应源码。本软件不提供任何担保；详见许可证。

## 致谢

本项目使用并感谢 Kotlin、Jetpack Compose、Material 3、Room、Hilt、DataStore、Robolectric、Roborazzi 等众多开源项目；各第三方组件保留其各自的许可证。参考项目与第三方组件说明见 [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md)。
