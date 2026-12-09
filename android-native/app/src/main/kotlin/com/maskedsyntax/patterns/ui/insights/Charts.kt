package com.maskedsyntax.patterns.ui.insights

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.maskedsyntax.patterns.data.analytics.DashboardPoint
import com.maskedsyntax.patterns.ui.Dates
import com.maskedsyntax.patterns.ui.Numbers
import com.maskedsyntax.patterns.ui.LocalStrings
import com.maskedsyntax.patterns.ui.rememberDates
import com.maskedsyntax.patterns.ui.theme.drawIn
import com.maskedsyntax.patterns.ui.theme.LocalReveal

/** TalkBack reads a chart as its title and every point: "Mood over time. Recorded points: Nov 4: 5.0, …". */
@Composable
private fun chartDescription(title: String, points: List<DashboardPoint>, dates: Dates, value: (Double) -> String): String {
    val strings = LocalStrings.current
    val values = points.joinToString(", ") {
        strings.string("insightsChartPoint", "date" to dates.monthDay(it.date.toLocalDate()), "value" to value(it.value))
    }
    return strings.string("insightsChartSummary", "title" to title, "values" to values)
}

/** The concept's axes: the range's ends on the left, the first and last dates below. */
@Composable
private fun Axes(
    show: Boolean,
    top: String,
    bottom: String,
    points: List<DashboardPoint>,
    dates: Dates,
    height: Dp,
    plot: @Composable (Modifier) -> Unit,
) {
    if (!show || points.isEmpty()) {
        plot(Modifier.fillMaxWidth().height(height))
        return
    }
    val muted = LocalContentColor.current.copy(alpha = 0.75f)
    val style = MaterialTheme.typography.labelMedium
    Column {
        Row(Modifier.height(height)) {
            Column(Modifier.padding(end = 8.dp)) {
                Text(top, style = style, color = muted)
                Spacer(Modifier.weight(1f))
                Text(bottom, style = style, color = muted)
            }
            plot(Modifier.weight(1f).height(height))
        }
        Row(Modifier.fillMaxWidth().padding(top = 6.dp)) {
            Text(dates.monthDay(points.first().date.toLocalDate()), style = style, color = muted)
            Spacer(Modifier.weight(1f))
            Text(dates.monthDay(points.last().date.toLocalDate()), style = style, color = muted)
        }
    }
}

/** `_MiniLineChart`: the concept's line with dots over three faint grid lines. */
@Composable
internal fun TrendChart(
    title: String,
    points: List<DashboardPoint>,
    range: ClosedFloatingPointRange<Double>,
    numbers: Numbers,
    lineColor: Color = MaterialTheme.colorScheme.primary,
    height: Dp = 140.dp,
    showAxes: Boolean = true,
) {
    val dates = rememberDates()
    val description = chartDescription(title, points, dates, numbers::oneDecimal)
    val grid = LocalContentColor.current.copy(alpha = 0.2f)
    Axes(
        showAxes,
        numbers.integer(range.endInclusive),
        numbers.integer(range.start),
        points,
        dates,
        height,
    ) { modifier ->
        Canvas(modifier.padding(vertical = 6.dp).drawIn(LocalReveal.current).clearAndSetSemantics { contentDescription = description }) {
            val stroke = 1.dp.toPx()
            for (i in 0..2) {
                val y = size.height * i / 2
                drawLine(grid, Offset(0f, y), Offset(size.width, y), stroke)
            }
            if (points.isEmpty()) return@Canvas
            val inset = 5.dp.toPx()
            val span = (range.endInclusive - range.start).takeIf { it > 0 } ?: 1.0
            val offsets = points.mapIndexed { i, p ->
                val x = if (points.size == 1) size.width / 2 else inset + (size.width - 2 * inset) * i / (points.size - 1)
                val fraction = ((p.value - range.start) / span).coerceIn(0.0, 1.0)
                Offset(x, size.height - (size.height * fraction).toFloat())
            }
            val path = Path().apply {
                moveTo(offsets.first().x, offsets.first().y)
                offsets.drop(1).forEach { lineTo(it.x, it.y) }
            }
            drawPath(path, lineColor, style = Stroke(2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
            offsets.forEach { drawCircle(lineColor, 4.dp.toPx(), it) }
        }
    }
}

/** `_MiniBarChart`: one rounded bar per bucket. */
@Composable
internal fun BarChart(title: String, points: List<DashboardPoint>, numbers: Numbers, height: Dp, showAxes: Boolean) {
    val dates = rememberDates()
    val description = chartDescription(title, points, dates) { numbers.integer(it.toInt()) }
    val max = (points.maxOfOrNull { it.value } ?: 0.0).coerceAtLeast(1.0)
    val bar = MaterialTheme.colorScheme.primary
    val track = LocalContentColor.current.copy(alpha = 0.12f)
    Axes(showAxes, numbers.integer(max.toInt()), numbers.integer(0), points, dates, height) { modifier ->
        Canvas(modifier.drawIn(LocalReveal.current).clearAndSetSemantics { contentDescription = description }) {
            if (points.isEmpty()) return@Canvas
            val slot = size.width / points.size
            val width = (slot * 0.56f).coerceAtMost(28.dp.toPx())
            val radius = CornerRadius(4.dp.toPx())
            points.forEachIndexed { i, p ->
                val left = slot * i + (slot - width) / 2
                drawRoundRect(track, Offset(left, 0f), Size(width, size.height), radius)
                val h = (size.height * (p.value / max)).toFloat()
                if (h > 0f) drawRoundRect(bar, Offset(left, size.height - h), Size(width, h), radius)
            }
        }
    }
}
