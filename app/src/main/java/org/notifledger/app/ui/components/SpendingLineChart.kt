package org.notifledger.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.notifledger.app.R
import org.notifledger.app.stats.PeriodTotal
import kotlin.math.roundToInt

/** Exchange-chart green, the one colour that reads as "price line" on black. */
private val LineColor = Color(0xFF0ECB81)

@Composable
fun SpendingLineChart(
    periods: List<PeriodTotal>,
    currency: String,
    modifier: Modifier = Modifier,
) {
    if (periods.isEmpty()) return

    var pressedIndex by remember(periods) { mutableStateOf<Int?>(null) }
    var chartSize by remember { mutableStateOf(Size.Zero) }
    val values = remember(periods) { periods.map { it.total.toFloat() } }
    val selected = pressedIndex?.let { periods.getOrNull(it) }
    val guideColor = MaterialTheme.colorScheme.outline

    Column(modifier = modifier) {
        ChartReadout(selected = selected, currency = currency)

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(180.dp)
                .onSizeChanged { chartSize = Size(it.width.toFloat(), it.height.toFloat()) }
                .pressPositions { position ->
                    pressedIndex = position?.let { nearestPointIndex(it.x, chartSize.width, periods.size) }
                },
        ) {
            val points = lineChartPoints(values, size)
            drawPath(
                path = areaPath(points, size.height),
                brush = Brush.verticalGradient(
                    listOf(LineColor.copy(alpha = 0.35f), Color.Transparent),
                ),
            )
            drawPath(
                path = Path().apply {
                    moveTo(points.first().x, points.first().y)
                    points.drop(1).forEach { lineTo(it.x, it.y) }
                },
                color = LineColor,
                style = Stroke(
                    width = 2.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round,
                ),
            )

            pressedIndex?.let { index ->
                points.getOrNull(index)?.let { point ->
                    val dashed = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 6.dp.toPx()))
                    drawLine(
                        color = guideColor,
                        start = Offset(point.x, 0f),
                        end = Offset(point.x, size.height),
                        strokeWidth = 1.dp.toPx(),
                        pathEffect = dashed,
                    )
                    drawLine(
                        color = guideColor,
                        start = Offset(0f, point.y),
                        end = Offset(size.width, point.y),
                        strokeWidth = 1.dp.toPx(),
                        pathEffect = dashed,
                    )
                    drawCircle(color = LineColor, radius = 5.dp.toPx(), center = point)
                    drawCircle(color = Color.White, radius = 2.dp.toPx(), center = point)
                }
            }
        }

        ChartAxis(periods = periods)
    }
}

@Composable
private fun ChartReadout(selected: PeriodTotal?, currency: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        if (selected == null) {
            Text(
                text = stringResource(R.string.stats_chart_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            Text(
                text = periodReadoutLabel(selected.label),
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(
                text = "${selected.total.toPlainString()} $currency",
                style = MaterialTheme.typography.titleSmall,
            )
        }
    }
}

@Composable
private fun ChartAxis(periods: List<PeriodTotal>) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        AxisLabel(periods.first().label)
        if (periods.size >= 3) AxisLabel(periods[periods.size / 2].label)
        if (periods.size >= 2) AxisLabel(periods.last().label)
    }
}

@Composable
private fun AxisLabel(period: String) {
    Text(
        text = shortPeriodLabel(period),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Clip,
    )
}

/** Index of the point nearest [x] in a chart [width] wide carrying [count] evenly spaced points. */
internal fun nearestPointIndex(x: Float, width: Float, count: Int): Int {
    if (count <= 1 || width <= 0f) return 0
    val slot = width / (count - 1)
    return (x / slot).roundToInt().coerceIn(0, count - 1)
}

/**
 * The points the line is drawn through: evenly spaced from left to right, the
 * largest value near the top. A window that spent nothing lies on the floor.
 */
internal fun lineChartPoints(values: List<Float>, size: Size): List<Offset> {
    if (values.isEmpty()) return emptyList()
    val max = maxOf(0f, values.max())
    val top = size.height * 0.08f
    val floor = size.height * 0.96f
    return values.mapIndexed { index, value ->
        val x = if (values.size > 1) size.width * index / (values.size - 1) else size.width / 2f
        val y = if (max <= 0f) floor else floor - value / max * (floor - top)
        Offset(x, y)
    }
}

private fun areaPath(points: List<Offset>, floor: Float): Path {
    val path = Path()
    if (points.isEmpty()) return path
    path.moveTo(points.first().x, floor)
    points.forEach { path.lineTo(it.x, it.y) }
    path.lineTo(points.last().x, floor)
    path.close()
    return path
}
