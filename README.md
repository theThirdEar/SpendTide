# SpendTide

[English](README.md) | [简体中文](README.zh-CN.md)

A local-first, offline Android expense tracker built with Kotlin and Jetpack Compose.

> **Project status:** Early MVP (Stage 3 snapshot), initial preview release **v0.1.0**, under active development. Core expense tracking, budgets, search, and privacy controls are implemented. Category management, statistics, import/export, additional settings, and an app icon are planned and not yet implemented.

The first preview is tagged `v0.1.0` and contains source and documentation only; no prebuilt APK is attached.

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
</table>

All 20 screenshots (5 screens × English/Simplified Chinese × light/dark) are in [docs/screenshots](docs/screenshots/).

### Interaction previews

<p align="center">
  <img src="docs/animations/bills-hide-reveal-month.gif" width="250" alt="Bills: hide amounts, temporarily reveal, switch month, return to the current month">
  <img src="docs/animations/editor-keypad-validation-type.gif" width="250" alt="New record: empty-amount validation, keypad input, switch to income, choose salary category">
</p>

These GIFs are step-state animations generated from Robolectric + Compose interactions. They are not real-device recordings, and their captions are in Simplified Chinese. Details are in [docs/animations](docs/animations/).

## Features

- **Expense and income records** with built-in categories, amount, date/time, and optional note.
- **Custom numeric keypad** with digit, decimal, backspace, clear, and validation behavior.
- **Bills timeline** with month navigation, current-month shortcut, daily groups, empty state, and monthly and today summaries.
- **Monthly budget** with remaining budget calculated as budget minus the selected month's expenses.
- **Search** across notes and current category display names, with locally stored recent searches.
- **Edit and delete** records, with confirmation before deletion.
- **Privacy controls**: hide all amounts and temporarily reveal them. The temporary reveal state is not persisted across process recreation.
- **Settings** for the monthly budget and hidden amounts.
- **English and Simplified Chinese** resources, with light/dark UI following the system theme.
- **Local-first storage** using Room and Preferences DataStore.
- **No accounts, no ads, no analytics, and no network access.** The app declares no runtime permissions and has no `INTERNET` permission.

## Privacy

SpendTide is designed to work without an account and without a network connection:

- Ledger data is stored in a local Room database; preferences are stored in Preferences DataStore.
- Android backup is disabled (`android:allowBackup="false"`).
- The manifest declares no runtime permissions and no `INTERNET` permission.
- Amount visibility can be hidden globally. Temporary reveal state is deliberately not restored after process recreation.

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
| Build | Gradle 9.6.0, Android Gradle Plugin 9.5.3, Java 21 toolchain |

Dependency versions are pinned in [gradle/libs.versions.toml](gradle/libs.versions.toml), with Gradle dependency verification metadata and lockfiles.

## Architecture

SpendTide is a single-module Android app:

- `app/src/main/kotlin/com/spendtide/app/ui/` — Compose screens, ViewModels, navigation, theme, and shared components.
- `app/src/main/kotlin/com/spendtide/app/domain/` — pure Kotlin models and business rules.
- `app/src/main/kotlin/com/spendtide/app/data/` — Room, DataStore, and repository implementations.
- `app/src/main/kotlin/com/spendtide/app/di/` — Hilt bindings.
- `app/src/main/kotlin/com/spendtide/app/core/` — shared utilities.
- `docs/screenshots/` and `docs/animations/` — visual documentation and screenshot baselines.
- `app/src/test/` — unit, repository, ViewModel, Compose UI, and screenshot tests.

## Build and run

### Requirements

- JDK 21 (the CI workflow uses Eclipse Temurin 21; Java compilation targets Java 17).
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

The debug APK is produced at `app/build/outputs/apk/debug/app-debug.apk`. No prebuilt APK is included in this repository.

The [quality-gate workflow](.github/workflows/ci.yml) runs on pushes to `main` and pull requests. It runs static checks, JVM/Compose tests, the debug build, and an APK permission check.

### Screenshot baselines

Roborazzi writes and verifies the 20 PNG files in [docs/screenshots](docs/screenshots/). Use `:app:recordRoborazziDebug` when intentionally updating them, and review the diff before committing. The CI workflow currently does not run image comparison because rendered text depends on the host font stack; run `verifyRoborazziDebug` locally in a consistent environment when changing UI.

## Status and roadmap

Implemented in this snapshot:

- Add, edit, and delete expense/income records.
- Built-in category selection, amount keypad, date/time, and notes.
- Bills timeline, monthly and today summaries, and budget remaining.
- Search with recent searches.
- Global hidden amounts with temporary reveal.
- Monthly budget and hide-amount settings.
- English/Simplified Chinese and system light/dark appearance.

Planned, not implemented yet:

- User-managed categories.
- Statistics and charts.
- Import/export UI.
- Additional settings and appearance options.
- App icon.
- Legacy data migration.

## Contributing

Please read [CONTRIBUTING.md](CONTRIBUTING.md) before opening an issue or pull request. This project follows the [Code of Conduct](CODE_OF_CONDUCT.md).

For security reports, use the private channels described in [SECURITY.md](SECURITY.md) instead of a public issue.

## References and attribution

SpendTide's UI/UX design and feature set were informed by [coderpage/Mine](https://github.com/coderpage/Mine), reviewed at commit `10b9d2b675d06e863110d0d729b2ee77d51c2b02`. The project was independently reimplemented in Kotlin and Jetpack Compose; **no Mine source code or assets were copied or adapted**. Compatibility with Mine's JSON backup format is implemented independently for SpendTide.

- At that commit, the upstream Mine repository had no `LICENSE`, `COPYING`, or `NOTICE` file. Because no Mine code or assets are reused, SpendTide does not rely on any license from Mine; attribution here documents the reference.
- SpendTide is a separate Kotlin/Jetpack Compose project, not a fork of Mine, and is not affiliated with or endorsed by it.
- No original Mine Java/XML source files, icons, fonts, text, or screenshots are bundled in this repository.
- For attribution corrections, please open an issue.

Third-party library and attribution details are summarized in [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).

## License

Copyright (C) 2026 theThirdEar.

SpendTide is free software: you can redistribute it and/or modify it under the terms of the **GNU General Public License v3.0 only (GPL-3.0-only)** as published by the Free Software Foundation. See [LICENSE](LICENSE) for the full license text.

Commercial use is permitted under GPL-3.0. If you distribute the app or a modified version, you must comply with GPL-3.0, including providing the corresponding source code under the same license. This software is provided without warranty; see the license for details.

## Credits

Built with Kotlin, Jetpack Compose, Material 3, Room, Hilt, DataStore, Robolectric, and Roborazzi, among other open-source libraries. Third-party libraries remain under their respective licenses.

See [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md) for the reference-project attribution and third-party component notes.
