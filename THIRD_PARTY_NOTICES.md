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
  `NOTICE` file at the reviewed commit. No open-source license from that
  project is asserted or relied on here; copyright in Mine's original source
  and assets remains with its author.
- **Relation to SpendTide:** SpendTide's feature scope, interaction concepts,
  and compatibility with Mine's JSON backup format were informed by Mine.
  SpendTide is a separate Kotlin/Jetpack Compose project, not a fork of Mine,
  and is not affiliated with or endorsed by it.
- **Material included here:** No original Mine Java/XML source files, icons,
  fonts, text, or screenshots are bundled in this repository. The Mine-format
  backup parser is implemented in Kotlin for SpendTide.
- **Corrections:** If you believe material in this repository is derived from
  your work, please open an issue so we can review and correct the attribution
  or usage.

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
