# Development and build guide

This document describes the toolchain, layout, and verification commands used
for the final 1.0.0 source snapshot of SpendTide.

## Actual toolchain

Dependency versions are pinned in [gradle/libs.versions.toml](../gradle/libs.versions.toml)
and verified by Gradle's dependency verification metadata and lockfiles.

| Component | Version / setting |
| --- | --- |
| Package / application ID | `com.spendtide.app` |
| App version | `versionName = 1.0.0`, `versionCode = 2` |
| minSdk / targetSdk / compileSdk | 26 / 37 / 37.1 |
| Android Build-Tools | 36.0.0 |
| JDK used for verification | Eclipse Temurin 21.0.13.1+2 |
| Java bytecode target | 17 |
| Gradle wrapper | 9.6.0 |
| Android Gradle Plugin | 9.5.3 |
| Kotlin | 2.4.10 |
| KSP | 2.3.16 |
| Jetpack Compose BOM | 2026.12.00 |
| Activity Compose | 1.13.1 |
| Navigation Compose | 2.10.2 |
| Lifecycle | 2.11.1 |
| Hilt | 2.61 |
| Hilt Navigation Compose | 1.4.0 |
| Room | 2.8.5 |
| Preferences DataStore | 1.3.0 |
| kotlinx.coroutines | 1.11.0 |
| kotlinx.serialization JSON | 1.13.0 |
| JUnit 4 | 4.13.2 |
| Robolectric | 4.18.1 |
| Roborazzi | 1.82.0 |
| Turbine | 1.2.1 |
| Detekt | 1.23.8 |
| Spotless / ktlint | 8.9.0 / 1.8.0 |

## Requirements

- JDK 21 with a Java 17 bytecode target.
- Android SDK Platform 37.1, Build-Tools 36.0.0, and platform-tools.
- Android Studio or Android SDK command-line tools for a local build.
- Gradle is supplied by the checked-in wrapper (9.6.0); no system Gradle is
  required.

Set `ANDROID_HOME` (or `ANDROID_SDK_ROOT`) or create a local, untracked
`local.properties` containing the SDK path. `local.properties` must not be
committed.

## Build and checks

```bash
# Full quality gate
./gradlew --dependency-verification=strict \
  spotlessCheck detekt lintDebug testDebugUnitTest assembleDebug

# Screenshot baselines (Robolectric + Roborazzi)
./gradlew --dependency-verification=strict :app:verifyRoborazziDebug
```

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`.
Release builds use the release variant and are signed with a project release
key that is not stored in this repository. The signed 1.0.0 APK is attached to
the [v1.0.0 GitHub Release](https://github.com/theThirdEar/SpendTide/releases/tag/v1.0.0).
Play Store/store distribution is outside the project scope.

The GitHub Actions workflow in [.github/workflows/ci.yml](../.github/workflows/ci.yml)
uses the same quality gate, verifies the APK digest, and asserts that the APK
declares no Android permissions. Image verification is run locally because
rendered text depends on the host font stack.

## Source layout

SpendTide is a single-module Android app:

- `app/src/main/kotlin/com/spendtide/app/ui/` — Compose screens, ViewModels,
  navigation, theme, components, and custom vector icons.
- `app/src/main/kotlin/com/spendtide/app/domain/` — pure Kotlin models and
  business rules, including categories, records, stats, search, and backup
  planning/contracts.
- `app/src/main/kotlin/com/spendtide/app/data/` — Room, DataStore, repositories,
  and the SAF/content-resolver backup adapters.
- `app/src/main/kotlin/com/spendtide/app/di/` — Hilt bindings.
- `app/src/main/kotlin/com/spendtide/app/core/` — shared utilities such as
  money formatting, date ranges, and UUID helpers.
- `app/src/test/` — JVM contract/unit/data tests, Robolectric Compose UI tests,
  accessibility/touch-target tests, and Roborazzi screenshot tests.
- `app/schemas/` — exported Room schema (v1).
- `docs/` — migration, backup, accessibility/limitations, development, and
  visual documentation.

## Data and network model

- Ledger data is stored in a local Room database. Schema v1 is exported under
  `app/schemas/`; no destructive migration is configured.
- Preferences (theme, dynamic color, hidden amounts, budget, recent searches,
  and local record flags) are stored in Preferences DataStore. These settings
  are intentionally not included in backups; Mine migration also does not touch
  record flags.
- Import and export use only Android's Storage Access Framework with
  user-selected documents. SpendTide declares no storage permission and no
  network permission.
- The application has no account system, cloud sync, analytics, advertising,
  crash-reporting, or auto-update SDK.
- Backups are unencrypted JSON; the app warns before export. See
  [BACKUP_FORMAT.md](BACKUP_FORMAT.md) and
  [MINE_MIGRATION.md](MINE_MIGRATION.md).

## Tests and visual baselines

The test suite includes:

- contract tests for Mine 0.5/0.6-style backups and SpendTide v1;
- pure JVM tests for money, dates/timezones, budgets, statistics, search, and
  record/category rules;
- Robolectric Room/DataStore tests, including import/export engines and
  transaction behavior;
- Compose UI tests for screens, keypad, dialogs, hidden-amount behavior,
  direct record row actions (swipe-to-delete with undo, long-press marking),
  in-page category management, navigation, and accessibility semantics;
- 48 default screenshot baselines (12 screens × Chinese/English × light/dark);
- 24 large-font accessibility baselines (the same 12 screens at 200% font scale,
  Chinese and English, light theme);
- touch-target checks using Compose's touch bounds (including minimum
  interaction expansion), and a test that the launcher activity is not
  orientation-locked.

The baselines are in [docs/screenshots](../docs/screenshots/). They are
generated by Robolectric + Compose + Roborazzi with local test fixtures and are
**not real-device captures**.

The screenshot tests pin the Robolectric runtime to SDK 36 while the app still
targets SDK 37. Robolectric 4.18.1 can drop a later first frame on API 37 in
this environment; SDK 36 avoids that capture issue. Robolectric downloads the
`org.robolectric:android-all-instrumented` SDK 36 test runtime on demand, so
the first screenshot run may need network access. Interaction previews in
[docs/animations](../docs/animations/) are separate step-state captures generated
from the same Robolectric/Compose harness; they are not real-device recordings.

## Versioning and scope

- The final snapshot uses version 1.0.0 (`versionCode 2`).
- The earlier public preview tag `v0.1.0` contains a Stage 3 source snapshot and
  predates this final source snapshot.
- Play Store/store packaging, cloud sync, multi-currency, bank imports, and
  encrypted backups are explicitly out of scope.
