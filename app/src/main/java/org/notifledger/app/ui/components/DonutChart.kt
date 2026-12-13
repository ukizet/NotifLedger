package org.notifledger.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.notifledger.app.R
import java.math.BigDecimal
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2

data class DonutSlice(
    val label: String,
    val value: BigDecimal,
    val amountText: String,
    /** The account stem a tap filters on, sub-accounts included; null for the merged "Other" slice. */
    val account: String? = null,
)

/** Widely separated hues, so neighbouring slices never look alike. */
private val SliceColors = listOf(
    Color(0xFF4FC3F7),
    Color(0xFFFFB74D),
    Color(0xFF81C784),
    Color(0xFFF06292),
    Color(0xFFBA68C8),
    Color(0xFFFFD54F),
)

private val OtherColor = Color(0xFF78909C)

private val DonutStroke = 28.dp

private const val DimmedAlpha = 0.3f

/** Test handle for the dial, the ring a finger selects a slice on. */
const val DONUT_DIAL_TAG = "donutDial"

@Composable
fun DonutChart(
    slices: List<DonutSlice>,
    centerValue: String,
    centerLabel: String,
    currency: String,
    onSliceClick: (DonutSlice) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (slices.isEmpty()) return

    val merged = slices.size > 6
    val prepared = if (merged) {
        val otherTotal = slices.drop(6).sumOf { it.value }
        slices.take(6) + DonutSlice(
            stringResource(R.string.stats_other),
            otherTotal,
            "${otherTotal.toPlainString()} $currency",
        )
    } else {
        slices
    }
    val colors = prepared.indices.map { if (merged && it == 6) OtherColor else SliceColors[it] }
    val total = prepared.sumOf { it.value }
    var pressedIndex by remember(prepared) { mutableStateOf<Int?>(null) }

    Column(modifier = modifier) {
        DonutDial(
            slices = prepared,
            colors = colors,
            total = total,
            centerValue = centerValue,
            centerLabel = centerLabel,
            pressedIndex = pressedIndex,
            onPressedChange = { pressedIndex = it },
        )

        Spacer(Modifier.height(12.dp))

        prepared.forEachIndexed { index, slice ->
            LegendRow(
                slice = slice,
                color = colors[index],
                percentText = formatPercent(slice.value, total),
                isPressed = index == pressedIndex,
                onClick = { onSliceClick(slice) },
            )
        }
    }
}

@Composable
private fun DonutDial(
    slices: List<DonutSlice>,
    colors: List<Color>,
    total: BigDecimal,
    centerValue: String,
    centerLabel: String,
    pressedIndex: Int?,
    onPressedChange: (Int?) -> Unit,
) {
    val stroke = with(LocalDensity.current) { DonutStroke.toPx() }
    val sweeps = remember(slices, total) { sliceSweeps(slices, total) }
    var dialSize by remember { mutableStateOf(Size.Zero) }
    val pressed = pressedIndex?.let { slices.getOrNull(it) }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(180.dp)
            .testTag(DONUT_DIAL_TAG)
            .onSizeChanged { dialSize = Size(it.width.toFloat(), it.height.toFloat()) }
            .pressPositions { position ->
                onPressedChange(
                    position?.let { donutSliceIndexAt(it, dialSize, stroke, sweeps) },
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            if (total <= BigDecimal.ZERO) return@Canvas
            val diameter = size.minDimension - stroke
            val topLeft = Offset((size.width - diameter) / 2f, (size.height - diameter) / 2f)
            var startAngle = -90f
            slices.forEachIndexed { index, _ ->
                val isPressed = index == pressedIndex
                drawArc(
                    color = colors[index].copy(
                        alpha = if (pressedIndex == null || isPressed) 1f else DimmedAlpha,
                    ),
                    startAngle = startAngle,
                    sweepAngle = sweeps[index],
                    useCenter = false,
                    topLeft = topLeft,
                    size = Size(diameter, diameter),
                    style = Stroke(
                        width = if (isPressed) stroke * 1.5f else stroke,
                        cap = StrokeCap.Butt,
                    ),
                )
                startAngle += sweeps[index]
            }
        }
        Column(
            modifier = Modifier.width(120.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = pressed?.label ?: centerValue,
                style = MaterialTheme.typography.titleLarge,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = pressed?.amountText ?: centerLabel,
                style = MaterialTheme.typography.bodySmall,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun LegendRow(
    slice: DonutSlice,
    color: Color,
    percentText: String,
    isPressed: Boolean,
    onClick: () -> Unit,
) {
    val highlight = if (isPressed) {
        Modifier.background(MaterialTheme.colorScheme.surfaceVariant)
    } else {
        Modifier
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.small)
            .then(highlight)
            .padding(horizontal = 4.dp, vertical = 6.dp)
            .clickable(enabled = slice.account != null, onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(12.dp).clip(CircleShape).background(color))
        Spacer(Modifier.width(8.dp))
        Text(
            text = slice.label,
            style = MaterialTheme.typography.bodyMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(8.dp))
        Text(text = slice.amountText, style = MaterialTheme.typography.bodyMedium)
        Spacer(Modifier.width(8.dp))
        Text(
            text = percentText,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/**
 * Index of the slice drawn at [position], or null when the touch misses the
 * ring. Angles start at the top and run clockwise like the arcs themselves.
 */
internal fun donutSliceIndexAt(
    position: Offset,
    size: Size,
    strokeWidth: Float,
    sweeps: List<Float>,
): Int? {
    if (sweeps.isEmpty() || size.minDimension <= strokeWidth) return null
    val center = Offset(size.width / 2f, size.height / 2f)
    val radius = size.minDimension / 2f - strokeWidth / 2f
    if (abs((position - center).getDistance() - radius) > strokeWidth) return null

    val degrees = (atan2(position.y - center.y, position.x - center.x) * 180f / PI.toFloat() + 90f + 360f) % 360f
    var start = 0f
    sweeps.forEachIndexed { index, sweep ->
        if (degrees < start + sweep) return index
        start += sweep
    }
    return sweeps.lastIndex
}

private fun sliceSweeps(slices: List<DonutSlice>, total: BigDecimal): List<Float> =
    if (total <= BigDecimal.ZERO) {
        List(slices.size) { 0f }
    } else {
        slices.map { it.value.toFloat() / total.toFloat() * 360f }
    }

private fun formatPercent(value: BigDecimal, total: BigDecimal): String {
    val percent = if (total > BigDecimal.ZERO) value.toFloat() / total.toFloat() * 100f else 0f
    return String.format(Locale.getDefault(), "%.1f%%", percent)
}
