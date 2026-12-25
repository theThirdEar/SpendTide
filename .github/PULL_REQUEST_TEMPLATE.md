## Summary

<!-- What changed and why? -->

## Related issue

<!-- Link the issue, e.g. Closes #123. Remove if not applicable. -->

## Verification

- [ ] `./gradlew --dependency-verification=strict spotlessCheck detekt lintDebug testDebugUnitTest assembleDebug` passes.
- [ ] For UI changes, I reviewed the screenshot diff and ran `./gradlew --dependency-verification=strict :app:verifyRoborazziDebug` where the font environment matches.
- [ ] I reviewed the final diff and did not include secrets, local paths, or device identifiers.
- [ ] Documentation and the 20 screenshot baselines are updated when behavior or UI changed.

## Screenshots

<!-- For UI changes, include relevant before/after images or describe the changes. -->
