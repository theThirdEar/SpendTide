# SpendTide

[English](README.md) | 简体中文

一款本地优先、可离线运行的 Android 记账应用，使用 Kotlin 与 Jetpack Compose 构建。

<p align="center">
  <img src="docs/branding/app-icon.png" width="96" height="96" alt="SpendTide 应用图标">
</p>

> **项目状态：** 最终 1.0.0 开发快照。已实现记账、记录行直接操作（左滑删除/撤销、长按标记）、记一笔页内分类管理、统计、预算、实时搜索、Mine 迁移、SpendTide 备份导入/导出、设置、隐私控制、无障碍检查与最终视觉打磨。更早的公开预览 tag **v0.1.0** 包含阶段三快照，不包含这些最终修改。

`v1.0.0` Release 附带已签名的 release APK，见 [GitHub Releases 页面](https://github.com/theThirdEar/SpendTide/releases/tag/v1.0.0)。更早的 `v0.1.0` 预览 tag 仍仅含源码。本仓库跟踪源码与文档，APK 作为 Release 附件分发，不提交到仓库。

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
  <tr>
    <td align="center"><img src="docs/screenshots/accessibility/zh/bills-light.png" width="260" alt="200% 字号账单页"><br><sub>账单 — 200% 字号，中文</sub></td>
    <td align="center"><img src="docs/screenshots/accessibility/en/settings-light.png" width="260" alt="200% 字号设置页"><br><sub>设置 — 200% 字号，英文</sub></td>
  </tr>
</table>

[docs/screenshots](docs/screenshots/) 共 72 张截图：48 张标准截图（12 个页面 × 中/英文 × 浅/深色）与 24 张大字号无障碍截图（12 个页面 × 中/英文、200% 字号）。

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
<p align="center">
  <img src="docs/animations/bills-swipe-delete-undo.gif" width="220" alt="账单：左滑删除记录，并从 Snackbar 撤销">
  <img src="docs/animations/search-swipe-delete-undo.gif" width="220" alt="搜索：左滑删除结果，并从 Snackbar 撤销">
</p>
<p align="center">
  <img src="docs/animations/bills-longpress-mark-unmark.gif" width="220" alt="账单：长按记录进行标记/取消标记">
  <img src="docs/animations/editor-category-sheet-add-rename.gif" width="220" alt="记一笔：同页打开分类管理，新建分类并重命名内置默认分类">
</p>

这 9 个步骤 GIF（同内容的 MP4 版本见 [docs/animations/mp4](docs/animations/mp4/)）由 Robolectric + Compose 交互、真实 ViewModel 与测试夹具生成，**不是真机录屏**，字幕为简体中文。备份与分类管理示例使用测试操作/测试仓库，不打开系统文件选择器。捕获方式、差异与限制见 [docs/animations](docs/animations/)。

## 功能

- **支出与收入记账**：内置分类、金额、日期时间和可选备注。
- **自绘数字键盘**：数字、小数点、退格、清空与金额校验。
- **账单时间线**：左右切换月份、回到当前月、按日分组、空状态，以及月度与今日汇总。
- **每月预算**：预算剩余 = 预算 − 所选月份支出。
- **搜索**：按备注和分类当前显示名搜索；输入时经短暂防抖实时匹配，最近搜索只在显式提交时写入本地。
- **编辑与删除**：详情页保留删除确认对话框；记录行支持左滑删除并在 Snackbar 中撤销，长按弹出快捷菜单；搜索结果使用同一套行操作。
- **本机记录标记**：长按记录行可标记/取消标记；已标记记录在时间旁显示小旗标。标记保存在本机 Preferences DataStore，不进入 v1 备份或 Mine 迁移。
- **分类管理**：支出/收入分栏、拖拽排序与无障碍上/下移、新增、重命名、换图标、归档/恢复与删除规则；内置分类本地化，自定义名称不随语言变化。同一个管理器也可在记一笔页内通过 sheet 打开；关闭后保留草稿，并刷新已不可用的选择。
- **统计**：月/年与收支切换、总额/笔数、分类环形图与排行、日/月趋势、文字摘要、无障碍描述与隐藏金额隐私模式。
- **导入导出**：通过 Android Storage Access Framework 进行 Mine 旧备份迁移与 SpendTide v1 备份导入/导出。预览显示新建、合并、冲突与非法分类行，记录重复/冲突、备注截断与多账户 ID；导入不覆盖已有数据；导出提示明文并先写临时文件；Mine 导入不修改当前预算。
- **主题与设置**：系统/浅色/深色、Android 12+ 动态取色、预算、隐藏金额、分类管理、导入导出与关于/隐私/许可。
- **隐私控制**：隐藏所有金额并支持临时显示；临时显示状态不会跨进程恢复。
- **中英文**：随系统语言显示英文或简体中文；浅色/深色外观随系统主题切换。
- **无障碍**：48dp 触控目标、200% 字号布局、TalkBack 语义、隐藏金额语义、不锁竖屏、Android 13+ 预测返回 opt-in，以及用于记录行标记/删除的自定义无障碍动作。
- **自绘应用图标**：自适应图标，含圆形图标与单色主题图标层。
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
| 构建 | Gradle 9.6.0、Android Gradle Plugin 9.5.3、Eclipse Temurin JDK 21.0.13.1+2、Java 17 字节码目标 |

依赖版本固定在 [gradle/libs.versions.toml](gradle/libs.versions.toml)，并带有 Gradle 依赖校验元数据与锁文件。

## 架构

SpendTide 是单模块 Android 应用：

- `app/src/main/kotlin/com/spendtide/app/ui/`：Compose 页面、ViewModel、导航、主题和共享组件。
- `app/src/main/kotlin/com/spendtide/app/domain/`：纯 Kotlin 模型和业务规则。
- `app/src/main/kotlin/com/spendtide/app/data/`：Room、DataStore 与仓库实现。
- `app/src/main/kotlin/com/spendtide/app/di/`：Hilt 绑定。
- `app/src/main/kotlin/com/spendtide/app/core/`：共享工具。
- `docs/screenshots/` 与 `docs/animations/`：视觉文档与截图基准。
- `docs/`：Mine 迁移、备份格式、开发构建、无障碍/限制与品牌说明。
- `app/src/test/`：单元、仓库、ViewModel、Compose UI 与截图测试。

## 文档

- [从 Mine 迁移](docs/MINE_MIGRATION.md)（英文）— 备份位置、导出/导入步骤、预览、冲突与限制。
- [SpendTide 备份格式 v1](docs/BACKUP_FORMAT.md)（英文）— 字段、限制、匹配/去重、预算与导出流程。
- [开发与构建指南](docs/DEVELOPMENT.md)（英文）— 实际工具链版本、架构、命令与测试/截图基准。
- [无障碍、行为与已知限制](docs/ACCESSIBILITY_AND_LIMITATIONS.md)（英文）— 字号、触控、隐藏金额、隐私与未验证项。
- [应用图标说明](docs/branding/README.md)（英文）— 自绘图标设计与自适应图层。
- [交互动画预览](docs/animations/README.md)（英文）— 仿真 GIF/MP4 动画及捕获限制。

## Mine 迁移与备份

1. 在 Mine 设置/备份入口执行“导出数据”（Mine 自身可能需要存储权限）。
2. Mine 0.6.2 的备份通常位于 `/storage/emulated/0/com.coderpage.mine/backup/`，文件名为 `backup_yyyy-MM-dd HH:mm:ss.json`；文件管理器可能显示为“内部存储 → com.coderpage.mine → backup”。若系统选择器看不到该目录，先把 JSON 复制到“下载”。
3. 在 SpendTide 打开“设置 → 导入与导出 → 选择 Mine 备份文件”，先核对预览，再确认导入。预览会报告可导入、文件内重复、库内已存在、引用冲突、非法行、分类新建/合并/冲突、多 accountId 与警告；旧备份不含预算，导入不会修改当前预算。
4. 重复导入同一未改动文件保持幂等；冲突不覆盖已有数据。导入后可在设置中单独设置每月预算。
5. 限制：UTF-8 JSON 对象、20 MiB、最多 200,000 条记录；结构错误或读取失败会中止导入。

完整字段、去重规则与细节见 [Mine 迁移](docs/MINE_MIGRATION.md) 和 [备份格式](docs/BACKUP_FORMAT.md)。

## 备份格式与行为规则

- SpendTide v1 备份是**未加密的明文 JSON**，建议文件名 `spendtide-backup-YYYYMMDD-HHmmss.json`，`formatVersion` 为 1、`currency` 仅接受 `CNY`。备份包含全部分类（含归档）、记录与当前全局预算，不包含主题、隐藏金额、搜索历史或本机记录标记。
- 导出先写应用缓存临时文件，再复制到通过 SAF 选择的位置；失败会提示并尽力删除半成品。导入先显示只读预览，确认后才在单个 Room 事务中写入分类与记录；预算属于 DataStore，失败时单独报告并允许重试。
- 预算为全局“每月预算”，没有逐月快照；修改后所有月份随之变化。预算剩余 = 预算 − 所选月份支出；收入不影响预算剩余。
- 隐藏金额开启后，金额、预算、百分比、图表数值与无障碍描述全部掩码；统计页环形图、排行与趋势图替换为中性内容，分类名称仍可显示但不能携带金额/比例。临时显示状态不跨进程恢复。
- Manifest 不声明任何权限（含 `INTERNET`）；`allowBackup=false`；不使用统计、广告、崩溃上报或自动更新 SDK；文件只通过系统文件选择器访问。

## 已知限制

- 自动验证、截图与交互预览基于 Robolectric/Compose 仿真。最终直接操作与视觉改动在真机上的行为（手势手感、TalkBack 播报、OEM 字号、真实系统 SAF、真实 Mine 备份、平板/宽屏、预测返回动画与 launcher 图标遮罩）不在已提交的自动化证据内，建议在设备上复核。
- 删除 Snackbar 的撤销是临时的：离开列表或 Activity 重建可能使撤销入口消失。记录标记是本机偏好，不包含在 v1 备份或 Mine 迁移中。
- 不包含商店上架、云同步、多币种或加密备份。开发构建使用 debug 签名；1.0.0 的 release APK 使用项目 release 密钥签名，并通过 GitHub Releases 分发。
- 英文界面的导入行级非法/引用冲突原因显示为本地化类别加行号；更细的字段级原因只在中文界面显示。
- 200% 字号截图使用 Compose 的 2.0 字号倍率与 360dp 视口；实际系统字号与超大屏行为需在设备上复核。

## 构建与运行

### 环境要求

- Eclipse Temurin JDK 21.0.13.1+2（CI 使用 Eclipse Temurin 21；Java 编译目标为 Java 17）。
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

debug APK 生成在 `app/build/outputs/apk/debug/app-debug.apk`。1.0.0 的 release 签名 APK 附在 [GitHub Release](https://github.com/theThirdEar/SpendTide/releases/tag/v1.0.0)；本仓库只跟踪源码，不提交 APK。

[quality-gate workflow](.github/workflows/ci.yml) 会在推送到 `main` 及 Pull Request 时运行静态检查、JVM/Compose 测试、debug 构建和 APK 权限检查。

### 截图基准

Roborazzi 读取并校验 [docs/screenshots](docs/screenshots/) 中的 72 张 PNG（含 24 张大字号无障碍截图）。仅在有意修改 UI 时使用 `:app:recordRoborazziDebug` 更新基准，并在提交前检查图片差异。由于文字渲染依赖宿主字体环境，CI 目前不运行图片比较；修改 UI 时请在一致的环境中本地运行 `verifyRoborazziDebug`。截图测试将 Robolectric 运行时固定为 SDK 36（应用仍 target SDK 37），以避开固定版本 Robolectric 4.18.1 的已知首帧捕获问题；说明见 [docs/DEVELOPMENT.md](docs/DEVELOPMENT.md)。

## 状态与路线图

当前快照已实现：

- 新增、编辑、删除支出与收入记录。
- 内置分类选择、金额键盘、日期时间与备注。
- 账单时间线、月度与今日汇总、预算剩余。
- 直接记录操作：点击进入详情、左滑删除并可撤销、长按快捷菜单标记/删除；搜索结果共用同一套操作。
- 输入即匹配的实时搜索，最近搜索只在显式提交时保存。
- 本机记录标记（不进入备份或 Mine 迁移）。
- 全局隐藏金额与临时显示。
- 每月预算与隐藏金额设置。
- 分类管理与排序、归档/恢复、内置名称本地化，并可在记一笔页内打开分类管理 sheet。
- 月/年统计、分类图表、排行与趋势。
- Mine 旧备份迁移与 SpendTide v1 备份导入/导出。
- 主题选择、Android 12+ 动态取色与关于/隐私/许可。
- 英文/简体中文及跟随系统的浅色/深色外观。
- 自绘自适应应用图标（含圆形与单色层）。
- 最终视觉打磨：统一圆角/字体 token、hero 表面、图标体系与应用图标刷新。
- 无障碍/大字号验证、48dp 触控检查与最终文档。

不在本快照范围：

- 商店上架。
- 加密备份或云同步。

## 贡献

提交 issue 或 Pull Request 前请阅读 [CONTRIBUTING.md](CONTRIBUTING.md)。本项目遵循 [行为准则](CODE_OF_CONDUCT.md)。

安全问题请使用 [SECURITY.md](SECURITY.md) 中的私密渠道，不要公开提交 issue。

## 参考与归属

SpendTide 的 UI/UX 设计与功能参考了 [coderpage/Mine](https://github.com/coderpage/Mine)（审查提交 `10b9d2b675d06e863110d0d729b2ee77d51c2b02`）。本项目在 Kotlin 与 Jetpack Compose 中独立重构实现，**没有复制或改编 Mine 的源码或资源**；对 Mine JSON 备份格式的兼容由本项目独立实现。

- 该上游仓库在审查提交没有 `LICENSE`、`COPYING` 或 `NOTICE` 文件。由于没有复用 Mine 的代码或资源，SpendTide 不依赖 Mine 的任何许可证；此处的署名用于记录参考来源。
- SpendTide 是独立项目，不是 Mine 的 fork，也不与其存在附属或背书关系。
- 本仓库不包含 Mine 的原始 Java/XML 源码、图标、字体、文案或截图。
- SpendTide 的应用图标与界面图标路径均为自绘原创；Material Symbols 作为视觉语言参考，按 Apache-2.0 许可致谢。详见 [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md)。
- 如发现署名遗漏或不准确，请开 issue。

第三方组件与许可证摘要见 [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md)。

## 许可证

Copyright (C) 2026 theThirdEar.

SpendTide 是自由软件：你可以依据自由软件基金会发布的 **GNU 通用公共许可证第 3 版（GPL-3.0-only）** 重新分发和/或修改它。完整条款见 [LICENSE](LICENSE)。

GPL-3.0 允许商业使用；但分发本应用或修改版时，必须遵守 GPL-3.0，包括以相同许可证提供对应源码。本软件不提供任何担保；详见许可证。

## 致谢

本项目使用并感谢 Kotlin、Jetpack Compose、Material 3、Room、Hilt、DataStore、Robolectric、Roborazzi 等众多开源项目；各第三方组件保留其各自的许可证。参考项目与第三方组件说明见 [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md)。
