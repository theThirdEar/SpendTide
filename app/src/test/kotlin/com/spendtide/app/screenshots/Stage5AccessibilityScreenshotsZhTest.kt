package com.spendtide.app.screenshots

import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "zh-rCN-w360dp-h800dp-xhdpi")
internal class Stage5AccessibilityScreenshotsZhTest : Stage5AccessibilityScreenshotsTestBase() {
    override val localeFolder: String = "zh"
    override val english: Boolean = false
}
