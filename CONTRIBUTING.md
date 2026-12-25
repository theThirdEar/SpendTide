# Contributing to SpendTide

Thanks for taking the time to improve SpendTide. This is a small, early-stage
project; focused issues and pull requests are welcome.

## Reporting issues

- Search existing issues before opening a new one.
- Use the bug-report or feature-request issue template.
- Include steps to reproduce, expected/actual behavior, and your Android
  version and device when relevant.
- Remove personal or financial data from screenshots, notes, and logs before
  attaching them.
- Do **not** use a public issue for security problems. Follow
  [SECURITY.md](SECURITY.md) instead.

## Development setup

Requirements and build commands are documented in the
[README](README.md#build-and-run). In short:

```bash
./gradlew --dependency-verification=strict \
  spotlessCheck detekt lintDebug testDebugUnitTest assembleDebug
./gradlew --dependency-verification=strict :app:verifyRoborazziDebug
```

`local.properties`, build directories, and local SDK paths must not be
committed.

## Pull requests

- Open an issue first for a significant behavior change, so the approach can be
  discussed before implementation.
- Keep changes focused. Add or update tests for behavior changes.
- Run the quality gate above before requesting review.
- If a UI change affects a committed screenshot, update the goldens with
  `:app:recordRoborazziDebug` and review the resulting images. The 20 baselines
  live in [docs/screenshots](docs/screenshots/). Screenshot rendering depends on
  the host font environment, so do not update goldens as a side effect of an
  unrelated change.
- Update the README or other documentation when behavior or setup changes.
- Do not include secrets, signing material, local paths, or device identifiers.

Conventional-style commit subjects such as `feat:`, `fix:`, `test:`, and
`docs:` are preferred but not required.

## Code style

- Kotlin formatting is enforced by Spotless/ktlint.
- Static analysis is enforced by Detekt.
- Follow the existing package and MVVM/Compose structure.
- Avoid adding dependencies without a clear reason. Dependencies are pinned and
  covered by Gradle dependency verification; do not disable verification.

## License of contributions

SpendTide is licensed under the GNU General Public License v3.0 only
(GPL-3.0-only). By submitting a contribution, you agree that it is licensed
under the same terms. Do not submit code or assets that you cannot license
under GPL-3.0-only.

## Third-party material

- Do not copy code or assets unless their license permits it or you have
  permission from the copyright holder.
- The reference project [coderpage/Mine](https://github.com/coderpage/Mine) had
  no `LICENSE` file at the reviewed commit. Use it as a feature/format reference
  only; do not copy its source or assets without permission.
- Keep the attribution and license notices in
  [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md) accurate when adding or
  changing third-party components.

## Community

All participation is covered by the [Code of Conduct](CODE_OF_CONDUCT.md).
