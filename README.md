# SpendTide

[English](README.md) | [简体中文](README.zh-CN.md)

A local-first, offline Android expense tracker built with Kotlin and Jetpack Compose.

<p align="center">
  <img src="docs/branding/app-icon.png" width="96" height="96" alt="SpendTide app icon">
</p>

> **Project status:** Final 1.0.0 development snapshot. Expense tracking, direct record actions (swipe-to-delete with undo and long-press flagging), in-page category management, statistics, budgets, live search, Mine migration, SpendTide backup import/export, settings, privacy controls, accessibility checks, and the final visual polish are implemented. The earlier public preview tag **v0.1.0** contains a Stage 3 snapshot and does not include these final changes.

The `v1.0.0` release includes a signed release APK on the [GitHub Releases page](https://github.com/theThirdEar/SpendTide/releases/tag/v1.0.0). The earlier `v0.1.0` preview tag remains source-only. This repository tracks source and documentation; APKs are attached to releases rather than committed.

## Preview

<table>
  <tr>
    <td align="center"><img src="docs/screenshots/zh/bills-light.png" width="260" alt="Bills home in the light theme"><br><sub>Bills — light, Chinese</sub></td>
    <td align="center"><img src="docs/screenshots/en/editor-dark.png" width="260" alt="Record editor in the dark theme"><br><sub>Record editor — dark, English</sub></td>
  </tr>
  <tr>
    <td align="center"><img src="docs/screenshots/zh/search-light.png" width="260" alt="Search screen in the light theme"><br><sub>Search — light, Chinese</sub></td>
    <td align="center"><img src="docs/screenshots/zh/settings-dark.png" width="260" alt="Settings screen in the dark theme"><br><sub>Settings — dark, Chinese</sub></td>
  </tr>
  <tr>
    <td align="center"><img src="docs/screenshots/zh/categories-light.png" width="260" alt="Category management in the light theme"><br><sub>Categories — light, Chinese</sub></td>
    <td align="center"><img src="docs/screenshots/zh/stats-month-expense-light.png" width="260" alt="Monthly statistics in the light theme"><br><sub>Statistics — light, Chinese</sub></td>
  </tr>
  <tr>
    <td align="center"><img src="docs/screenshots/zh/backup-preview-light.png" width="260" alt="SpendTide backup import preview in the light theme"><br><sub>Backup preview — light, Chinese</sub></td>
    <td align="center"><img src="docs/screenshots/en/backup-mine-preview-light.png" width="260" alt="Mine backup migration preview in the light theme"><br><sub>Mine preview — light, English</sub></td>
  </tr>
  <tr>
    <td align="center"><img src="docs/screenshots/accessibility/zh/bills-light.png" width="260" alt="Bills screen at 200% font scale"><br><sub>Bills — 200% font scale, Chinese</sub></td>
    <td align="center"><img src="docs/screenshots/accessibility/en/settings-light.png" width="260" alt="Settings screen at 200% font scale"><br><sub>Settings — 200% font scale, English</sub></td>
  </tr>
</table>

There are 72 golden screenshots in [docs/screenshots](docs/screenshots/): 48 standard captures (12 screens × English/Simplified Chinese × light/dark) and 24 large-font accessibility captures (12 screens × English/Simplified Chinese at 200% font scale).

### Interaction previews

<p align="center">
  <img src="docs/animations/bills-hide-reveal-month.gif" width="250" alt="Bills: hide amounts, temporarily reveal, switch month, return to the current month">
  <img src="docs/animations/editor-keypad-validation-type.gif" width="250" alt="New record: empty-amount validation, keypad input, switch to income, choose salary category">
</p>
<p align="center">
  <img src="docs/animations/categories-reorder-archive.gif" width="230" alt="Categories: reorder, archive, and restore">
  <img src="docs/animations/stats-month-year-type.gif" width="230" alt="Statistics: switch type and period, inspect trends">
  <img src="docs/animations/backup-mine-import-export.gif" width="230" alt="Mine backup preview, import confirmation, and export">
</p>
<p align="center">
  <img src="docs/animations/bills-swipe-delete-undo.gif" width="220" alt="Bills: swipe left to delete a record and undo from the Snackbar">
  <img src="docs/animations/search-swipe-delete-undo.gif" width="220" alt="Search: swipe left to delete a result and undo from the Snackbar">
</p>
<p align="center">
  <img src="docs/animations/bills-longpress-mark-unmark.gif" width="220" alt="Bills: long-press a record to mark or unmark it">
  <img src="docs/animations/editor-category-sheet-add-rename.gif" width="220" alt="Record editor: open category management in place, add a category and rename a built-in default">
</p>

These nine step-state GIFs (matching MP4 versions are in [docs/animations/mp4](docs/animations/mp4/)) are generated from Robolectric + Compose interactions with real ViewModels and test fixtures. They are not real-device recordings, and their captions are in Simplified Chinese. The backup and category-management examples use test operations/repositories and do not open the system document picker. Details and capture limitations are in [docs/animations](docs/animations/).

## Features

- **Expense and income records** with built-in categories, amount, date/time, and optional note.
- **Custom numeric keypad** with digit, decimal, backspace, clear, and validation behavior.
- **Bills timeline** with month navigation, current-month shortcut, daily groups, empty state, and monthly and today summaries.
- **Monthly budget** with remaining budget calculated as budget minus the selected month's expenses.
- **Search** across notes and current category display names, with live matching while typing (bounded by a short debounce) and locally stored recent searches written only on explicit submit.
- **Edit and delete** records. The detail screen keeps a confirmation dialog; list rows support swipe-left deletion with a Snackbar undo and a long-press quick menu; search results use the same row actions.
- **Local record flags**: long-press a row to mark or unmark it; flags appear as a small flag beside the time. Flags are stored in Preferences DataStore and are not included in v1 backups or Mine migration.
- **Category management**: expense/income tabs, drag reordering plus accessible up/down controls, create, rename, icon changes, archive/restore, and delete rules. Built-in names localize; custom names stay unchanged. The same manager is reachable from the record editor in an in-page sheet; closing it preserves the draft and refreshes unavailable selections.
- **Statistics**: month/year and expense/income switching, totals, record counts, category donut chart and ranking, daily/monthly trends, text summaries, accessibility descriptions, and a hidden-amount privacy mode.
- **Import and export**: Mine legacy migration and SpendTide v1 backup import/export through Android's Storage Access Framework. Previews report new, merged, conflicting, and illegal category rows, record duplicates and conflicts, note truncation, and multiple account IDs. Imports do not overwrite existing data. Exports warn that backups are plaintext and write through a temporary file. Mine imports leave the current budget unchanged.
- **Theme and settings**: system/light/dark theme, Material You dynamic color on Android 12+, monthly budget, hidden amounts, category management, import/export, and about/privacy/license information.
- **Privacy controls**: hide all amounts and temporarily reveal them. The temporary reveal state is not persisted across process recreation.
- **English and Simplified Chinese** resources, with light/dark UI following the system theme.
- **Accessibility**: 48dp touch targets, 200% font-scale layouts, TalkBack labels, hidden-amount semantics, no orientation lock, Android 13+ predictive-back opt-in, and custom accessibility actions for direct row marking and deletion.
- **Self-drawn app icon**: an adaptive icon with round and monochrome (themed-icon) layers.
- **Local-first storage** using Room and Preferences DataStore.
- **No accounts, no ads, no analytics, and no network access.** The app declares no runtime permissions and has no `INTERNET` permission.

## Privacy

SpendTide is designed to work without an account and without a network connection:

- Ledger data is stored in a local Room database; preferences are stored in Preferences DataStore.
- Android backup is disabled (`android:allowBackup="false"`).
- The manifest declares no runtime permissions and no `INTERNET` permission.
- Amount visibility can be hidden globally. Temporary reveal state is deliberately not restored after process recreation.
- Backups are unencrypted JSON files stored only in the location you choose through the system document picker. Protect them accordingly.

The app is not a substitute for device-level security; protect access to your unlocked device and backups.

## Tech stack

| Area | Choice |
| --- | --- |
| Language | Kotlin |
| UI | Jetpack Compose, Material 3, Navigation Compose |
| State | ViewModel, StateFlow, Coroutines |
| Local storage | Room, Preferences DataStore |
| Dependency injection | Hilt |
| Serialization | kotlinx.serialization |
| Testing | JUnit, Robolectric, Compose UI Test, Turbine, Room Testing, Roborazzi |
| Build | Gradle 9.6.0, Android Gradle Plugin 9.5.3, Eclipse Temurin JDK 21.0.13.1+2, Java 17 bytecode target |

Dependency versions are pinned in [gradle/libs.versions.toml](gradle/libs.versions.toml), with Gradle dependency verification metadata and lockfiles.

## Architecture

SpendTide is a single-module Android app:

- `app/src/main/kotlin/com/spendtide/app/ui/` — Compose screens, ViewModels, navigation, theme, and shared components.
- `app/src/main/kotlin/com/spendtide/app/domain/` — pure Kotlin models and business rules.
- `app/src/main/kotlin/com/spendtide/app/data/` — Room, DataStore, and repository implementations.
- `app/src/main/kotlin/com/spendtide/app/di/` — Hilt bindings.
- `app/src/main/kotlin/com/spendtide/app/core/` — shared utilities.
- `docs/screenshots/` and `docs/animations/` — visual documentation and screenshot baselines.
- `docs/` — Mine migration, backup format, development, accessibility/limitations, and branding notes.
- `app/src/test/` — unit, repository, ViewModel, Compose UI, and screenshot tests.

## Documentation

- [Migrating from Mine](docs/MINE_MIGRATION.md) — backup location, export/import steps, preview, conflicts, and limits.
- [SpendTide backup format (v1)](docs/BACKUP_FORMAT.md) — fields, limits, matching/deduplication, budget behavior, and export lifecycle.
- [Development and build guide](docs/DEVELOPMENT.md) — actual toolchain versions, architecture, commands, and test/visual-baseline details.
- [Accessibility, behavior, and known limitations](docs/ACCESSIBILITY_AND_LIMITATIONS.md) — font scaling, touch targets, hidden-amount rules, privacy, and unverified areas.
- [App icon notes](docs/branding/README.md) — original icon design and adaptive-layer notes.
- [Interaction previews](docs/animations/README.md) — simulated GIF/MP4 animations and their capture limits.

## Backup, budget, and hidden-amount behavior

- SpendTide v1 backups are **unencrypted plaintext JSON** with suggested name `spendtide-backup-YYYYMMDD-HHmmss.json`, `formatVersion = 1`, and `currency = CNY`. They contain every category (including archived categories), every record, and the current global budget, but not theme, hidden-amount, search preferences, or local record flags.
- Export writes a complete temporary file first and then copies it to the SAF destination. Import shows a read-only preview before a single Room transaction writes accepted rows; the DataStore budget step is separate and reports failures with a retry.
- The monthly budget is global, with no per-month snapshots. Remaining budget is the budget minus the selected month's expenses; income does not change it.
- With hidden amounts enabled, amounts, budgets, percentages, chart values, and accessibility descriptions are all masked. The statistics donut, ranking values, and trend are replaced with neutral content; category names may remain visible without values or shares. Temporary reveal state is not persisted.
- The manifest declares no permissions, including `INTERNET`; Android backup is disabled; there are no analytics, advertising, crash-reporting, or auto-update SDKs; files are accessed only through the system document picker.

## Known limitations

- Automated validation, screenshots, and interaction previews use Robolectric/Compose simulations. Real-device behavior for the final direct-record-action and visual changes (gesture feel, TalkBack speech, OEM font scaling, system SAF providers, real Mine backups, tablet/wide layouts, predictive-back animation, and launcher icon masks) remains outside the committed automated evidence and should be checked on a device.
- The deletion Snackbar undo is transient: leaving the list or recreating the activity can remove the undo opportunity. Record flags are local preferences and are not included in v1 backups or Mine migration.
- Store distribution, cloud sync, multi-currency support, and encrypted backups are not included. Development builds are debug-signed; the 1.0.0 release APK is signed with the project release key and distributed through GitHub Releases.
- English import previews show localized reason categories and row numbers for illegal/reference-conflict rows; field-specific detailed messages are shown only in Simplified Chinese.
- The 200% font-scale captures use Compose's 2.0 font scale at a 360dp viewport; actual system font scaling and very large displays should be checked on a device.

## Build and run

### Requirements

- Eclipse Temurin JDK 21.0.13.1+2 (the CI workflow uses Eclipse Temurin 21; Java compilation targets Java 17).
- Android SDK Platform 37.1, Build-Tools 36.0.0, and platform-tools.
- The app supports Android 8.0 (API 26) and newer; the current target SDK is 37.
- Android Studio or the Android SDK command-line tools.
- Gradle wrapper 9.6.0 is included; no separate Gradle installation is needed.

Set `ANDROID_HOME` (or `ANDROID_SDK_ROOT`), or create a local, untracked `local.properties` containing your SDK path. `local.properties` is ignored by Git.

### Commands

```bash
# Run the same quality gate used by the GitHub Actions workflow
./gradlew --dependency-verification=strict \
  spotlessCheck detekt lintDebug testDebugUnitTest assembleDebug

# Compare rendered screenshots with the committed baselines
./gradlew --dependency-verification=strict :app:verifyRoborazziDebug
```

The debug APK is produced at `app/build/outputs/apk/debug/app-debug.apk`. The release-signed APK for 1.0.0 is attached to the [v1.0.0 GitHub Release](https://github.com/theThirdEar/SpendTide/releases/tag/v1.0.0). This repository tracks source only and does not commit APKs.

The [quality-gate workflow](.github/workflows/ci.yml) runs on pushes to `main` and pull requests. It runs static checks, JVM/Compose tests, the debug build, and an APK permission check.

### Screenshot baselines

Roborazzi writes and verifies the 72 PNG files in [docs/screenshots](docs/screenshots/), including the 24 large-font accessibility captures. Use `:app:recordRoborazziDebug` when intentionally updating them, and review the diff before committing. The CI workflow currently does not run image comparison because rendered text depends on the host font stack; run `verifyRoborazziDebug` locally in a consistent environment when changing UI. Screenshot tests pin the Robolectric runtime to SDK 36 (while the app still targets SDK 37) to avoid a known first-frame capture problem in the pinned Robolectric 4.18.1; see [docs/DEVELOPMENT.md](docs/DEVELOPMENT.md).

## Status and roadmap

Implemented in this snapshot:

- Add, edit, and delete expense/income records.
- Built-in category selection, amount keypad, date/time, and notes.
- Bills timeline, monthly and today summaries, and budget remaining.
- Direct record actions: tap opens details, swipe-left deletes with a Snackbar undo, and a long-press quick menu marks or deletes; search results share the same actions.
- Live search while typing, with recent searches written on explicit submit.
- Local record flags (not included in backups or Mine migration).
- Global hidden amounts with temporary reveal.
- Monthly budget and hide-amount settings.
- Category management with reordering, archive/restore, and localized built-in names, also reachable from the record editor in an in-page sheet.
- Monthly/yearly statistics with category charts, rankings, and trends.
- Mine legacy migration plus SpendTide v1 backup import/export.
- Theme selection, Android 12+ dynamic color, and about/privacy/license information.
- English/Simplified Chinese and system light/dark appearance.
- Self-drawn adaptive launcher icon with round and monochrome layers.
- Final visual polish: shared shape/typography tokens, hero surfaces, unified icon set, and refreshed app icon.
- Accessibility and large-font verification, touch-target checks, and final documentation.

Not included in this snapshot:

- Store distribution.
- Encrypted backups or cloud sync.

## Contributing

Please read [CONTRIBUTING.md](CONTRIBUTING.md) before opening an issue or pull request. This project follows the [Code of Conduct](CODE_OF_CONDUCT.md).

For security reports, use the private channels described in [SECURITY.md](SECURITY.md) instead of a public issue.

## References and attribution

SpendTide's UI/UX design and feature set were informed by [coderpage/Mine](https://github.com/coderpage/Mine), reviewed at commit `10b9d2b675d06e863110d0d729b2ee77d51c2b02`. The project was independently reimplemented in Kotlin and Jetpack Compose; **no Mine source code or assets were copied or adapted**. Compatibility with Mine's JSON backup format is implemented independently for SpendTide.

- At that commit, the upstream Mine repository had no `LICENSE`, `COPYING`, or `NOTICE` file. Because no Mine code or assets are reused, SpendTide does not rely on any license from Mine; attribution here documents the reference.
- SpendTide is a separate Kotlin/Jetpack Compose project, not a fork of Mine, and is not affiliated with or endorsed by it.
- No original Mine Java/XML source files, icons, fonts, text, or screenshots are bundled in this repository.
- The SpendTide launcher icon and interface icon paths are original drawings; Material Symbols is acknowledged as a visual-language reference under Apache-2.0. Details are in [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).
- For attribution corrections, please open an issue.

Third-party library and attribution details are summarized in [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).

## License

Copyright (C) 2026 theThirdEar.

SpendTide is free software: you can redistribute it and/or modify it under the terms of the **GNU General Public License v3.0 only (GPL-3.0-only)** as published by the Free Software Foundation. See [LICENSE](LICENSE) for the full license text.

Commercial use is permitted under GPL-3.0. If you distribute the app or a modified version, you must comply with GPL-3.0, including providing the corresponding source code under the same license. This software is provided without warranty; see the license for details.

## Credits

Built with Kotlin, Jetpack Compose, Material 3, Room, Hilt, DataStore, Robolectric, and Roborazzi, among other open-source libraries. Third-party libraries remain under their respective licenses.

See [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md) for the reference-project attribution and third-party component notes.
