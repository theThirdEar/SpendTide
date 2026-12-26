# Screenshots

This directory contains 72 golden screenshots:

- 12 screens: Bills, Record editor, Detail, Search, Settings, Categories,
  Statistics (monthly view), Statistics (hidden amounts), About,
  Import & export, SpendTide v1 import preview, and Mine migration preview.
- 2 locales: `zh` (Simplified Chinese) and `en` (English).
- 2 themes: light and dark.
- 48 default screenshots: the 12 screens in both locales and both themes.
- 24 accessibility screenshots under `accessibility/`: the same 12 screens in
  both locales at 200% font scale, light theme.

The files are produced by the Robolectric + Compose + Roborazzi tests in
`app/src/test/kotlin/com/spendtide/app/screenshots/` using local test fixtures.
They are documentation and screenshot baselines, not real-device captures.

The test configuration points `spendtide.screenshotDir` at this directory.
Compare the current UI with these baselines using:

```bash
./gradlew --dependency-verification=strict :app:verifyRoborazziDebug
```

Regenerate them with `:app:recordRoborazziDebug` only when the UI change is
intentional, and review the image diff before committing. Text rendering depends
on the host font stack, so use a consistent environment for image verification.
