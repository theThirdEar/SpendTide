# Third-party notices and attribution

SpendTide is licensed under the GNU General Public License v3.0 only
(GPL-3.0-only); see [LICENSE](LICENSE). This file records reference projects and
third-party components that informed or are used by SpendTide. It is not a
substitute for the full license texts of those projects.

## Reference project: coderpage/Mine

- **Project:** [coderpage/Mine](https://github.com/coderpage/Mine)
- **Author:** coderpage
- **Reviewed commit:** `10b9d2b675d06e863110d0d729b2ee77d51c2b02` (2019-05-23)
- **License status:** The upstream repository had no `LICENSE`, `COPYING`, or
  `NOTICE` file at the reviewed commit.
- **Relation to SpendTide:** SpendTide's UI/UX design and feature set were
  informed by Mine. SpendTide was independently reimplemented in
  Kotlin/Jetpack Compose; no Mine source code or assets were copied or adapted.
  Compatibility with Mine's JSON backup format is implemented independently
  for SpendTide. SpendTide is not a fork of Mine and is not affiliated with or
  endorsed by it.
- **License relevance:** Because no Mine code or assets are reused, SpendTide
  does not rely on any license from Mine; attribution here documents the
  reference.
- **Material included here:** No original Mine Java/XML source files, icons,
  fonts, text, or screenshots are bundled in this repository.
- **Corrections:** If attribution is missing or needs correction, please open
  an issue so we can review it.

## Libraries and build tools

SpendTide resolves its third-party dependencies through Gradle rather than
vendoring library source. The main components include:

| Component | License |
| --- | --- |
| AndroidX / Jetpack Compose / Material 3 | Apache-2.0 |
| Kotlin, kotlinx.coroutines, kotlinx.serialization | Apache-2.0 |
| Room, DataStore, Navigation, Lifecycle | Apache-2.0 |
| Hilt / Dagger | Apache-2.0 |
| Robolectric | MIT |
| Roborazzi, Turbine | Apache-2.0 |
| JUnit 4 | EPL-2.0 |
| Detekt, Spotless, ktlint, Gradle, Android Gradle Plugin | Apache-2.0 |

The exact dependencies and versions are declared in
[gradle/libs.versions.toml](gradle/libs.versions.toml) and are resolved with
Gradle's dependency verification metadata. Each artifact retains its own
license and notice files. This table is a summary, not an exhaustive license
bundle for every transitive dependency; redistributing a binary should retain
the applicable license and notice material supplied by those artifacts.
