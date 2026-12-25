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

internal object CategoryIcons {
    private val icons: Map<String, ImageVector> =
        mapOf(
            "other" to
                icon("category-other") {
                    circle(12f, 12f, 8f)
                    dot(8f, 12f)
                    dot(12f, 12f)
                    dot(16f, 12f)
                },
            "food" to
                icon("category-food") {
                    moveTo(7f, 3f)
                    lineTo(7f, 21f)
                    moveTo(4f, 3f)
                    lineTo(4f, 8f)
                    lineTo(10f, 8f)
                    lineTo(10f, 3f)
                    moveTo(16f, 3f)
                    lineTo(16f, 21f)
                    moveTo(16f, 3f)
                    quadTo(20f, 6f, 16f, 12f)
                },
            "transport" to
                icon("category-transport") {
                    moveTo(5f, 4f)
                    lineTo(19f, 4f)
                    lineTo(19f, 17f)
                    lineTo(5f, 17f)
                    close()
                    moveTo(5f, 11f)
                    lineTo(19f, 11f)
                    moveTo(8f, 7f)
                    lineTo(8f, 8f)
                    moveTo(16f, 7f)
                    lineTo(16f, 8f)
                    moveTo(8f, 17f)
                    lineTo(8f, 20f)
                    moveTo(16f, 17f)
                    lineTo(16f, 20f)
                },
            "shopping" to
                icon("category-shopping") {
                    moveTo(5f, 8f)
                    lineTo(19f, 8f)
                    lineTo(20f, 21f)
                    lineTo(4f, 21f)
                    close()
                    moveTo(8f, 8f)
                    curveTo(8f, 3f, 16f, 3f, 16f, 8f)
                },
            "clothing" to
                icon("category-clothing") {
                    moveTo(12f, 7f)
                    curveTo(12f, 5f, 15f, 4f, 15f, 6f)
                    moveTo(12f, 7f)
                    lineTo(3f, 16f)
                    lineTo(21f, 16f)
                    close()
                },
            "daily" to
                icon("category-daily") {
                    moveTo(9f, 3f)
                    lineTo(15f, 3f)
                    lineTo(15f, 6f)
                    lineTo(17f, 8f)
                    lineTo(17f, 21f)
                    lineTo(7f, 21f)
                    lineTo(7f, 8f)
                    lineTo(9f, 6f)
                    close()
                    moveTo(10f, 10f)
                    lineTo(14f, 10f)
                    moveTo(10f, 13f)
                    lineTo(14f, 13f)
                },
            "entertainment" to
                icon("category-entertainment") {
                    circle(12f, 12f, 9f)
                    moveTo(10f, 8f)
                    lineTo(16f, 12f)
                    lineTo(10f, 16f)
                    close()
                },
            "ingredients" to
                icon("category-ingredients") {
                    moveTo(5f, 19f)
                    curveTo(5f, 9f, 12f, 5f, 20f, 5f)
                    curveTo(20f, 14f, 15f, 19f, 5f, 19f)
                    close()
                    moveTo(5f, 19f)
                    lineTo(15f, 9f)
                },
            "snacks" to
                icon("category-snacks") {
                    circle(12f, 12f, 9f)
                    dot(9f, 10f)
                    dot(14f, 9f)
                    dot(12f, 14f)
                    dot(15f, 14f)
                },
            "drinks" to
                icon("category-drinks") {
                    moveTo(7f, 4f)
                    lineTo(17f, 4f)
                    lineTo(16f, 20f)
                    lineTo(8f, 20f)
                    close()
                    moveTo(7f, 8f)
                    lineTo(17f, 8f)
                },
            "education" to
                icon("category-education") {
                    moveTo(5f, 5f)
                    lineTo(12f, 5f)
                    lineTo(12f, 20f)
                    lineTo(5f, 20f)
                    close()
                    moveTo(12f, 5f)
                    lineTo(19f, 5f)
                    lineTo(19f, 20f)
                    lineTo(12f, 20f)
                    moveTo(7f, 8f)
                    lineTo(10f, 8f)
                    moveTo(7f, 11f)
                    lineTo(10f, 11f)
                    moveTo(14f, 8f)
                    lineTo(17f, 8f)
                    moveTo(14f, 11f)
                    lineTo(17f, 11f)
                },
            "medical" to
                icon("category-medical") {
                    circle(12f, 12f, 9f)
                    moveTo(12f, 7f)
                    lineTo(12f, 17f)
                    moveTo(7f, 12f)
                    lineTo(17f, 12f)
                },
            "housing" to
                icon("category-housing") {
                    moveTo(3f, 11f)
                    lineTo(12f, 4f)
                    lineTo(21f, 11f)
                    moveTo(5f, 10f)
                    lineTo(5f, 20f)
                    lineTo(19f, 20f)
                    lineTo(19f, 10f)
                    moveTo(10f, 20f)
                    lineTo(10f, 14f)
                    lineTo(14f, 14f)
                    lineTo(14f, 20f)
                },
            "utilities" to
                icon("category-utilities") {
                    moveTo(13f, 3f)
                    lineTo(6f, 13f)
                    lineTo(11f, 13f)
                    lineTo(10f, 21f)
                    lineTo(18f, 10f)
                    lineTo(13f, 10f)
                    close()
                },
            "communication" to
                icon("category-communication") {
                    moveTo(8f, 3f)
                    lineTo(16f, 3f)
                    lineTo(16f, 21f)
                    lineTo(8f, 21f)
                    close()
                    moveTo(10f, 6f)
                    lineTo(14f, 6f)
                    moveTo(10f, 18f)
                    lineTo(14f, 18f)
                },
            "gift" to
                icon("category-gift") {
                    moveTo(4f, 9f)
                    lineTo(20f, 9f)
                    lineTo(20f, 13f)
                    lineTo(4f, 13f)
                    close()
                    moveTo(6f, 13f)
                    lineTo(6f, 21f)
                    lineTo(18f, 21f)
                    lineTo(18f, 13f)
                    moveTo(12f, 9f)
                    lineTo(12f, 21f)
                    moveTo(12f, 9f)
                    curveTo(8f, 9f, 7f, 5f, 10f, 4f)
                    curveTo(12f, 4f, 12f, 7f, 12f, 9f)
                    moveTo(12f, 9f)
                    curveTo(16f, 9f, 17f, 5f, 14f, 4f)
                    curveTo(12f, 4f, 12f, 7f, 12f, 9f)
                },
            "salary" to
                icon("category-salary") {
                    moveTo(4f, 8f)
                    lineTo(20f, 8f)
                    lineTo(20f, 20f)
                    lineTo(4f, 20f)
                    close()
                    moveTo(9f, 8f)
                    lineTo(9f, 5f)
                    lineTo(15f, 5f)
                    lineTo(15f, 8f)
                    moveTo(4f, 13f)
                    lineTo(20f, 13f)
                    moveTo(12f, 12f)
                    lineTo(12f, 15f)
                },
            "bonus" to
                icon("category-bonus") {
                    circle(12f, 9f, 5f)
                    moveTo(9f, 13f)
                    lineTo(7f, 21f)
                    lineTo(12f, 18f)
                    lineTo(17f, 21f)
                    lineTo(15f, 13f)
                },
            "borrowing" to
                icon("category-borrowing") {
                    moveTo(12f, 4f)
                    lineTo(12f, 20f)
                    moveTo(7f, 15f)
                    lineTo(12f, 20f)
                    lineTo(17f, 15f)
                },
            "collection" to
                icon("category-collection") {
                    moveTo(12f, 20f)
                    lineTo(12f, 4f)
                    moveTo(7f, 9f)
                    lineTo(12f, 4f)
                    lineTo(17f, 9f)
                    moveTo(5f, 20f)
                    lineTo(19f, 20f)
                },
            "interest" to
                icon("category-interest") {
                    circle(8f, 7f, 2f)
                    circle(16f, 17f, 2f)
                    moveTo(6f, 18f)
                    lineTo(18f, 6f)
                },
            "investment_return" to
                icon("category-investment-return") {
                    moveTo(5f, 9f)
                    lineTo(15f, 9f)
                    curveTo(19f, 9f, 20f, 12f, 20f, 14f)
                    curveTo(20f, 17f, 18f, 19f, 15f, 19f)
                    lineTo(8f, 19f)
                    moveTo(8f, 5f)
                    lineTo(5f, 9f)
                    lineTo(9f, 12f)
                },
            "investment_income" to
                icon("category-investment-income") {
                    moveTo(4f, 19f)
                    lineTo(4f, 5f)
                    moveTo(4f, 19f)
                    lineTo(20f, 19f)
                    moveTo(7f, 15f)
                    lineTo(11f, 11f)
                    lineTo(14f, 13f)
                    lineTo(19f, 7f)
                    moveTo(15f, 7f)
                    lineTo(19f, 7f)
                    lineTo(19f, 11f)
                },
            "windfall" to
                icon("category-windfall") {
                    moveTo(12f, 3f)
                    quadTo(12f, 12f, 21f, 12f)
                    quadTo(12f, 12f, 12f, 21f)
                    quadTo(12f, 12f, 3f, 12f)
                    quadTo(12f, 12f, 12f, 3f)
                    close()
                },
            "card" to
                icon("category-card") {
                    moveTo(3f, 6f)
                    lineTo(21f, 6f)
                    lineTo(21f, 18f)
                    lineTo(3f, 18f)
                    close()
                    moveTo(3f, 10f)
                    lineTo(21f, 10f)
                    moveTo(6f, 15f)
                    lineTo(10f, 15f)
                },
            "parking" to
                icon("category-parking") {
                    moveTo(7f, 21f)
                    lineTo(7f, 4f)
                    lineTo(14f, 4f)
                    curveTo(18f, 4f, 19f, 7f, 19f, 10f)
                    curveTo(19f, 13f, 18f, 16f, 14f, 16f)
                    lineTo(7f, 16f)
                },
            "train" to
                icon("category-train") {
                    moveTo(6f, 4f)
                    lineTo(18f, 4f)
                    lineTo(18f, 17f)
                    lineTo(6f, 17f)
                    close()
                    moveTo(6f, 11f)
                    lineTo(18f, 11f)
                    moveTo(9f, 7f)
                    lineTo(9f, 8f)
                    moveTo(15f, 7f)
                    lineTo(15f, 8f)
                    moveTo(8f, 17f)
                    lineTo(6f, 20f)
                    moveTo(16f, 17f)
                    lineTo(18f, 20f)
                    moveTo(9f, 20f)
                    lineTo(15f, 20f)
                },
            "travel" to
                icon("category-travel") {
                    moveTo(3f, 11f)
                    lineTo(21f, 4f)
                    lineTo(14f, 21f)
                    lineTo(11f, 14f)
                    close()
                    moveTo(11f, 14f)
                    lineTo(21f, 4f)
                },
            "trend" to
                icon("category-trend") {
                    moveTo(3f, 17f)
                    lineTo(9f, 11f)
                    lineTo(13f, 15f)
                    lineTo(21f, 7f)
                    moveTo(16f, 7f)
                    lineTo(21f, 7f)
                    lineTo(21f, 12f)
                },
            "wine" to
                icon("category-wine") {
                    moveTo(7f, 3f)
                    lineTo(17f, 3f)
                    lineTo(17f, 9f)
                    curveTo(17f, 13f, 14f, 15f, 12f, 15f)
                    curveTo(10f, 15f, 7f, 13f, 7f, 9f)
                    close()
                    moveTo(12f, 15f)
                    lineTo(12f, 21f)
                    moveTo(8f, 21f)
                    lineTo(16f, 21f)
                },
        )

    fun forKey(iconKey: String): ImageVector = icons[iconKey] ?: icons.getValue("other")

    private fun icon(
        name: String,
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
                    strokeLineWidth = 2f,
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
