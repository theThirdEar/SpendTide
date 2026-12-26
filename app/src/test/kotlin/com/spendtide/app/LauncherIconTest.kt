package com.spendtide.app

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Path
import android.graphics.RectF
import android.graphics.drawable.AdaptiveIconDrawable
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class LauncherIconTest {
    @Test
    fun manifestDeclaresAdaptiveLauncherIcons() {
        val application = RuntimeEnvironment.getApplication()

        assertNotEquals(0, application.applicationInfo.icon)
        assertTrue(application.getDrawable(application.applicationInfo.icon) is AdaptiveIconDrawable)
    }

    @Test
    fun roundAndMonochromeLauncherLayersLoad() {
        val application = RuntimeEnvironment.getApplication()

        assertTrue(application.getDrawable(R.mipmap.ic_launcher_round) is AdaptiveIconDrawable)
        assertNotNull(application.getDrawable(R.drawable.ic_launcher_monochrome))
    }

    @Test
    fun rendersIconPreviewForVisualReview() {
        val application = RuntimeEnvironment.getApplication()
        val icon = requireNotNull(application.getDrawable(application.applicationInfo.icon))
        val bitmap = Bitmap.createBitmap(512, 512, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.clipPath(
            Path().apply {
                addRoundRect(
                    RectF(0f, 0f, 512f, 512f),
                    112f,
                    112f,
                    Path.Direction.CW,
                )
            },
        )
        icon.setBounds(0, 0, 512, 512)
        icon.draw(canvas)

        val output = File("build/outputs/icon/app-icon.png")
        output.parentFile?.mkdirs()
        FileOutputStream(output).use { stream ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
        }

        assertTrue(output.length() > 0L)
    }
}
