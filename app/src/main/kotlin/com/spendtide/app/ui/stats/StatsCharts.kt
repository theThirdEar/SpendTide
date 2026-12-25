@file:Suppress("FunctionNaming", "MagicNumber", "LongParameterList")

package com.spendtide.app.ui.stats

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import com.spendtide.app.R
import com.spendtide.app.domain.stats.StatsCategorySlice
import com.spendtide.app.domain.stats.StatsInterval
import com.spendtide.app.domain.stats.StatsTrendPoint
import java.text.NumberFormat
import java.time.Month
import java.time.format.TextStyle
import java.util.Locale

@Composable
internal fun statsChartColors(): List<Color> =
    listOf(
        MaterialTheme.colorScheme.primary,
        MaterialTheme.colorScheme.tertiary,
        MaterialTheme.colorScheme.secondary,
        MaterialTheme.colorScheme.error,
        MaterialTheme.colorScheme.inversePrimary,
        MaterialTheme.colorScheme.outline,
        MaterialTheme.colorScheme.primaryContainer,
        MaterialTheme.colorScheme.secondaryContainer,
        MaterialTheme.colorScheme.tertiaryContainer,
        MaterialTheme.colorScheme.errorContainer,
    )

internal fun formatSharePercent(
    shareBasisPoints: Int,
    locale: Locale,
): String {
    val formatter = NumberFormat.getPercentInstance(locale)
    formatter.minimumFractionDigits = 0
    formatter.maximumFractionDigits = 1
    return formatter.format(shareBasisPoints / 10_000.0)
}

@Composable
internal fun StatsDonutChart(
    slices: List<StatsCategorySlice>,
    totalMinor: Long,
    colors: List<Color>,
    contentDescription: String,
    modifier: Modifier = Modifier,
) {
    val ringBackground = MaterialTheme.colorScheme.surfaceVariant
    Box(
        modifier = modifier.testTag("stats-donut"),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .fillMaxHeight()
                    .clearAndSetSemantics { this.contentDescription = contentDescription },
        ) {
            val strokeWidth = 24.dp.toPx()
            val diameter = size.minDimension - strokeWidth
            if (diameter <= 0f) return@Canvas
            val topLeft =
                Offset(
                    x = (size.width - diameter) / 2f,
                    y = (size.height - diameter) / 2f,
                )
            val arcSize = Size(diameter, diameter)
            drawArc(
                color = ringBackground,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Butt),
            )
            if (totalMinor <= 0L) return@Canvas
            var startAngle = -90f
            slices.forEachIndexed { index, slice ->
                val sweep = (slice.amountMinor.toDouble() / totalMinor.toDouble() * 360.0).toFloat()
                drawArc(
                    color = colors[index % colors.size],
                    startAngle = startAngle,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Butt),
                )
                startAngle += sweep
            }
        }
    }
}

@Composable
internal fun StatsTrendChart(
    trend: List<StatsTrendPoint>,
    interval: StatsInterval,
    locale: Locale,
    color: Color,
    contentDescription: String,
    modifier: Modifier = Modifier,
) {
    if (trend.isEmpty()) return
    val max = trend.maxOfOrNull { it.amountMinor }?.coerceAtLeast(1L) ?: 1L
    Column(modifier = modifier.testTag("stats-trend-chart")) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(120.dp)
                    .clearAndSetSemantics { this.contentDescription = contentDescription },
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(1.dp),
        ) {
            trend.forEach { point ->
                Box(
                    modifier =
                        Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                    contentAlignment = Alignment.BottomCenter,
                ) {
                    Box(
                        modifier =
                            Modifier
                                .fillMaxWidth(0.65f)
                                .fillMaxHeight((point.amountMinor.toFloat() / max).coerceIn(0f, 1f))
                                .background(
                                    color = color,
                                    shape = RoundedCornerShape(topStart = 2.dp, topEnd = 2.dp),
                                ),
                    )
                }
            }
        }
        Spacer(Modifier.height(4.dp))
        TrendAxisLabels(
            trend = trend,
            interval = interval,
            locale = locale,
        )
    }
}

@Composable
private fun TrendAxisLabels(
    trend: List<StatsTrendPoint>,
    interval: StatsInterval,
    locale: Locale,
) {
    val labelIndexes =
        listOf(0, (trend.size - 1) / 2, trend.lastIndex)
            .distinct()
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        labelIndexes.forEach { index ->
            Text(
                text =
                    if (interval == StatsInterval.MONTH) {
                        stringResource(R.string.stats_day_of_month, index + 1)
                    } else {
                        Month.of(index + 1).getDisplayName(TextStyle.SHORT, locale)
                    },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
