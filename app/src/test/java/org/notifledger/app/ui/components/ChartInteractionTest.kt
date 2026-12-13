package org.notifledger.app.ui.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ChartInteractionTest {

    // An 180dp dial: the ring runs from 48 to 104, centred on a radius of 76.
    private val dialSize = Size(180f, 180f)
    private val stroke = 28f
    private val quarters = listOf(90f, 90f, 90f, 90f)

    @Test
    fun `donut slices run clockwise from the top`() {
        assertEquals(0, donutSliceIndexAt(Offset(90f, 14f), dialSize, stroke, quarters))
        assertEquals(1, donutSliceIndexAt(Offset(166f, 90f), dialSize, stroke, quarters))
        assertEquals(2, donutSliceIndexAt(Offset(90f, 166f), dialSize, stroke, quarters))
        assertEquals(3, donutSliceIndexAt(Offset(14f, 90f), dialSize, stroke, quarters))
    }

    @Test
    fun `donut slices split on their sweep boundaries`() {
        val thirds = listOf(120f, 120f, 120f)

        assertEquals(0, donutSliceIndexAt(Offset(90f, 14f), dialSize, stroke, thirds))
        assertEquals(1, donutSliceIndexAt(Offset(90f, 166f), dialSize, stroke, thirds))
        assertEquals(2, donutSliceIndexAt(Offset(14f, 90f), dialSize, stroke, thirds))
    }

    @Test
    fun `a touch off the ring selects nothing`() {
        assertNull(donutSliceIndexAt(Offset(90f, 90f), dialSize, stroke, quarters))
        assertNull(donutSliceIndexAt(Offset(2f, 2f), dialSize, stroke, quarters))
        assertNull(donutSliceIndexAt(Offset(90f, 90f), Size(0f, 0f), stroke, quarters))
        assertNull(donutSliceIndexAt(Offset(90f, 90f), dialSize, stroke, emptyList()))
    }

    @Test
    fun `the nearest chart point follows the touch across the width`() {
        assertEquals(0, nearestPointIndex(x = 0f, width = 100f, count = 3))
        assertEquals(1, nearestPointIndex(x = 50f, width = 100f, count = 3))
        assertEquals(2, nearestPointIndex(x = 100f, width = 100f, count = 3))
        assertEquals(2, nearestPointIndex(x = 500f, width = 100f, count = 3))
        assertEquals(0, nearestPointIndex(x = -50f, width = 100f, count = 3))
        assertEquals(0, nearestPointIndex(x = 50f, width = 100f, count = 1))
    }

    @Test
    fun `the line chart spreads points across the width and scales them to the largest value`() {
        val points = lineChartPoints(listOf(0f, 50f, 100f), Size(100f, 100f))

        assertEquals(listOf(0f, 50f, 100f), points.map { it.x })
        assertEquals(96f, points.first().y, 0.001f)
        assertEquals(8f, points.last().y, 0.001f)
        assertEquals(52f, points[1].y, 0.001f)
    }

    @Test
    fun `a window without spending is drawn flat`() {
        val points = lineChartPoints(listOf(0f, 0f), Size(100f, 100f))

        assertEquals(listOf(96f, 96f), points.map { it.y })
    }

    @Test
    fun `a window of refunds is drawn flat instead of off the top`() {
        val points = lineChartPoints(listOf(-30f, -10f), Size(100f, 100f))

        assertEquals(listOf(96f, 96f), points.map { it.y })
    }
}
