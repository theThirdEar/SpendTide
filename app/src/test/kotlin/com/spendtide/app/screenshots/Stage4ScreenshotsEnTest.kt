package com.spendtide.app.screenshots

import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "en-rUS-w360dp-h800dp-xhdpi")
internal class Stage4ScreenshotsEnTest : Stage4ScreenshotTestBase() {
    override val localeFolder: String = "en"
    override val english: Boolean = true
}
