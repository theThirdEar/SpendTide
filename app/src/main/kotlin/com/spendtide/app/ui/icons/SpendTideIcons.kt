@file:Suppress("MagicNumber")

package com.spendtide.app.ui.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

internal object SpendTideIcons {
    val bills: ImageVector by lazy {
        strokeIcon("bills") {
            moveTo(6f, 3f)
            lineTo(18f, 3f)
            lineTo(18f, 21f)
            lineTo(6f, 21f)
            close()
            moveTo(9f, 8f)
            lineTo(15f, 8f)
            moveTo(9f, 12f)
            lineTo(15f, 12f)
            moveTo(9f, 16f)
            lineTo(13f, 16f)
        }
    }
    val stats: ImageVector by lazy {
        strokeIcon("stats", strokeWidth = 3f) {
            moveTo(6f, 19f)
            verticalLineTo(13f)
            moveTo(12f, 19f)
            verticalLineTo(6f)
            moveTo(18f, 19f)
            verticalLineTo(15f)
        }
    }
    val settings: ImageVector by lazy {
        strokeIcon("settings") {
            moveTo(4f, 6f)
            lineTo(20f, 6f)
            moveTo(4f, 12f)
            lineTo(20f, 12f)
            moveTo(4f, 18f)
            lineTo(20f, 18f)
            moveTo(9f, 4f)
            lineTo(9f, 8f)
            moveTo(15f, 10f)
            lineTo(15f, 14f)
            moveTo(11f, 16f)
            lineTo(11f, 20f)
        }
    }
    val search: ImageVector by lazy {
        strokeIcon("search") {
            moveTo(11f, 5f)
            curveTo(14.3f, 5f, 17f, 7.7f, 17f, 11f)
            curveTo(17f, 14.3f, 14.3f, 17f, 11f, 17f)
            curveTo(7.7f, 17f, 5f, 14.3f, 5f, 11f)
            curveTo(5f, 7.7f, 7.7f, 5f, 11f, 5f)
            close()
            moveTo(16f, 16f)
            lineTo(21f, 21f)
        }
    }
    val add: ImageVector by lazy {
        strokeIcon("add") {
            moveTo(12f, 5f)
            lineTo(12f, 19f)
            moveTo(5f, 12f)
            lineTo(19f, 12f)
        }
    }
    val visibility: ImageVector by lazy {
        strokeIcon("visibility") {
            moveTo(2f, 12f)
            quadTo(7f, 4f, 12f, 4f)
            quadTo(17f, 4f, 22f, 12f)
            quadTo(17f, 20f, 12f, 20f)
            quadTo(7f, 20f, 2f, 12f)
            close()
            moveTo(12f, 9f)
            quadTo(15f, 9f, 15f, 12f)
            quadTo(15f, 15f, 12f, 15f)
            quadTo(9f, 15f, 9f, 12f)
            quadTo(9f, 9f, 12f, 9f)
            close()
        }
    }
    val visibilityOff: ImageVector by lazy {
        strokeIcon("visibilityOff") {
            moveTo(2f, 12f)
            quadTo(7f, 4f, 12f, 4f)
            quadTo(17f, 4f, 22f, 12f)
            quadTo(17f, 20f, 12f, 20f)
            quadTo(7f, 20f, 2f, 12f)
            close()
            moveTo(12f, 9f)
            quadTo(15f, 9f, 15f, 12f)
            quadTo(15f, 15f, 12f, 15f)
            quadTo(9f, 15f, 9f, 12f)
            quadTo(9f, 9f, 12f, 9f)
            close()
            moveTo(4f, 4f)
            lineTo(20f, 20f)
        }
    }
    val chevronLeft: ImageVector by lazy {
        strokeIcon("chevronLeft") {
            moveTo(15f, 5f)
            lineTo(8f, 12f)
            lineTo(15f, 19f)
        }
    }
    val chevronRight: ImageVector by lazy {
        strokeIcon("chevronRight") {
            moveTo(9f, 5f)
            lineTo(16f, 12f)
            lineTo(9f, 19f)
        }
    }
    val arrowBack: ImageVector by lazy {
        strokeIcon("arrowBack") {
            moveTo(20f, 12f)
            lineTo(4f, 12f)
            moveTo(10f, 6f)
            lineTo(4f, 12f)
            lineTo(10f, 18f)
        }
    }
    val delete: ImageVector by lazy {
        strokeIcon("delete") {
            moveTo(4f, 7f)
            lineTo(20f, 7f)
            moveTo(9f, 7f)
            lineTo(9f, 4f)
            lineTo(15f, 4f)
            lineTo(15f, 7f)
            moveTo(6f, 7f)
            lineTo(7f, 20f)
            lineTo(17f, 20f)
            lineTo(18f, 7f)
            moveTo(10f, 10f)
            lineTo(10f, 17f)
            moveTo(14f, 10f)
            lineTo(14f, 17f)
        }
    }
    val edit: ImageVector by lazy {
        strokeIcon("edit") {
            moveTo(4f, 20f)
            lineTo(5f, 15f)
            lineTo(15f, 5f)
            lineTo(19f, 9f)
            lineTo(9f, 19f)
            close()
            moveTo(13f, 7f)
            lineTo(17f, 11f)
        }
    }
    val calendar: ImageVector by lazy {
        strokeIcon("calendar") {
            moveTo(4f, 6f)
            lineTo(20f, 6f)
            lineTo(20f, 20f)
            lineTo(4f, 20f)
            close()
            moveTo(4f, 10f)
            lineTo(20f, 10f)
            moveTo(8f, 4f)
            lineTo(8f, 8f)
            moveTo(16f, 4f)
            lineTo(16f, 8f)
        }
    }
    val clock: ImageVector by lazy {
        strokeIcon("clock") {
            moveTo(12f, 3f)
            curveTo(17f, 3f, 21f, 7f, 21f, 12f)
            curveTo(21f, 17f, 17f, 21f, 12f, 21f)
            curveTo(7f, 21f, 3f, 17f, 3f, 12f)
            curveTo(3f, 7f, 7f, 3f, 12f, 3f)
            close()
            moveTo(12f, 7f)
            lineTo(12f, 12f)
            lineTo(15f, 14f)
        }
    }
    val close: ImageVector by lazy {
        strokeIcon("close") {
            moveTo(6f, 6f)
            lineTo(18f, 18f)
            moveTo(18f, 6f)
            lineTo(6f, 18f)
        }
    }
    val backspace: ImageVector by lazy {
        strokeIcon("backspace") {
            moveTo(8f, 5f)
            lineTo(20f, 5f)
            lineTo(20f, 19f)
            lineTo(8f, 19f)
            lineTo(2f, 12f)
            close()
            moveTo(12f, 9f)
            lineTo(18f, 15f)
            moveTo(18f, 9f)
            lineTo(12f, 15f)
        }
    }
    val check: ImageVector by lazy {
        strokeIcon("check") {
            moveTo(5f, 12f)
            lineTo(10f, 17f)
            lineTo(19f, 8f)
        }
    }
    val flag: ImageVector by lazy {
        strokeIcon("flag") {
            moveTo(5f, 21f)
            lineTo(5f, 4f)
            lineTo(15f, 4f)
            lineTo(13.2f, 8f)
            lineTo(19f, 8f)
            lineTo(19f, 15f)
            lineTo(9.8f, 15f)
            lineTo(8f, 11f)
            lineTo(5f, 11f)
        }
    }
    val more: ImageVector by lazy {
        strokeIcon("more", strokeWidth = 3f) {
            moveTo(6f, 12f)
            lineTo(6.1f, 12f)
            moveTo(12f, 12f)
            lineTo(12.1f, 12f)
            moveTo(18f, 12f)
            lineTo(18.1f, 12f)
        }
    }
    val category: ImageVector by lazy {
        strokeIcon("category") {
            moveTo(4f, 4f)
            lineTo(10f, 4f)
            lineTo(10f, 10f)
            lineTo(4f, 10f)
            close()
            moveTo(14f, 4f)
            lineTo(20f, 4f)
            lineTo(20f, 10f)
            lineTo(14f, 10f)
            close()
            moveTo(4f, 14f)
            lineTo(10f, 14f)
            lineTo(10f, 20f)
            lineTo(4f, 20f)
            close()
            moveTo(14f, 14f)
            lineTo(20f, 14f)
            lineTo(20f, 20f)
            lineTo(14f, 20f)
            close()
        }
    }
    val transfer: ImageVector by lazy {
        strokeIcon("transfer") {
            moveTo(8f, 4f)
            lineTo(8f, 16f)
            moveTo(5f, 13f)
            lineTo(8f, 16f)
            lineTo(11f, 13f)
            moveTo(16f, 20f)
            lineTo(16f, 8f)
            moveTo(13f, 11f)
            lineTo(16f, 8f)
            lineTo(19f, 11f)
        }
    }
    val importData: ImageVector by lazy {
        strokeIcon("importData") {
            moveTo(4f, 16f)
            lineTo(4f, 20f)
            lineTo(20f, 20f)
            lineTo(20f, 16f)
            moveTo(12f, 4f)
            lineTo(12f, 15f)
            moveTo(8f, 11f)
            lineTo(12f, 15f)
            lineTo(16f, 11f)
        }
    }
    val exportData: ImageVector by lazy {
        strokeIcon("exportData") {
            moveTo(4f, 16f)
            lineTo(4f, 20f)
            lineTo(20f, 20f)
            lineTo(20f, 16f)
            moveTo(12f, 15f)
            lineTo(12f, 4f)
            moveTo(8f, 8f)
            lineTo(12f, 4f)
            lineTo(16f, 8f)
        }
    }
    val info: ImageVector by lazy {
        strokeIcon("info") {
            circle(12f, 12f, 9f)
            dot(12f, 8f)
            moveTo(12f, 11f)
            lineTo(12f, 16f)
        }
    }
    val archive: ImageVector by lazy {
        strokeIcon("archive") {
            moveTo(3f, 4f)
            lineTo(21f, 4f)
            lineTo(21f, 9f)
            lineTo(3f, 9f)
            close()
            moveTo(5f, 9f)
            lineTo(5f, 20f)
            lineTo(19f, 20f)
            lineTo(19f, 9f)
            moveTo(10f, 13f)
            lineTo(14f, 13f)
        }
    }
    val image: ImageVector by lazy {
        strokeIcon("image") {
            moveTo(4f, 5f)
            lineTo(20f, 5f)
            lineTo(20f, 19f)
            lineTo(4f, 19f)
            close()
            circle(8.5f, 9.5f, 1.4f)
            moveTo(5f, 18f)
            lineTo(10f, 13f)
            lineTo(13f, 16f)
            lineTo(16f, 12f)
            lineTo(20f, 17f)
        }
    }
    val refresh: ImageVector by lazy {
        strokeIcon("refresh") {
            moveTo(4f, 12f)
            curveTo(4f, 7.6f, 7.6f, 4f, 12f, 4f)
            curveTo(15.3f, 4f, 18.2f, 5.9f, 19.5f, 8.7f)
            moveTo(20f, 4f)
            lineTo(20f, 9f)
            lineTo(15f, 9f)
            moveTo(20f, 12f)
            curveTo(20f, 16.4f, 16.4f, 20f, 12f, 20f)
            curveTo(8.7f, 20f, 5.8f, 18.1f, 4.5f, 15.3f)
            moveTo(4f, 20f)
            lineTo(4f, 15f)
            lineTo(9f, 15f)
        }
    }
    val wallet: ImageVector by lazy {
        strokeIcon("wallet") {
            moveTo(4f, 7f)
            lineTo(20f, 7f)
            lineTo(20f, 19f)
            lineTo(4f, 19f)
            close()
            moveTo(4f, 7f)
            curveTo(4f, 5.3f, 5.3f, 4f, 7f, 4f)
            lineTo(17f, 4f)
            curveTo(18.7f, 4f, 20f, 5.3f, 20f, 7f)
            moveTo(15f, 12f)
            lineTo(20f, 12f)
            lineTo(20f, 15f)
            lineTo(15f, 15f)
            close()
        }
    }

    private fun strokeIcon(
        name: String,
        strokeWidth: Float = 2f,
        pathBuilder: PathBuilder.() -> Unit,
    ): ImageVector =
        ImageVector
            .Builder(
                name = name,
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 24f,
                viewportHeight = 24f,
            ).apply {
                path(
                    fill = null,
                    stroke = SolidColor(Color.Black),
                    strokeLineWidth = strokeWidth,
                    strokeLineCap = StrokeCap.Round,
                    strokeLineJoin = StrokeJoin.Round,
                    pathBuilder = pathBuilder,
                )
            }.build()

    private fun PathBuilder.circle(
        cx: Float,
        cy: Float,
        radius: Float,
    ) {
        moveTo(cx - radius, cy)
        curveTo(cx - radius, cy - radius * 0.5523f, cx - radius * 0.5523f, cy - radius, cx, cy - radius)
        curveTo(cx + radius * 0.5523f, cy - radius, cx + radius, cy - radius * 0.5523f, cx + radius, cy)
        curveTo(cx + radius, cy + radius * 0.5523f, cx + radius * 0.5523f, cy + radius, cx, cy + radius)
        curveTo(cx - radius * 0.5523f, cy + radius, cx - radius, cy + radius * 0.5523f, cx - radius, cy)
        close()
    }

    private fun PathBuilder.dot(
        x: Float,
        y: Float,
    ) {
        moveTo(x, y)
        lineTo(x + 0.1f, y)
    }
}
