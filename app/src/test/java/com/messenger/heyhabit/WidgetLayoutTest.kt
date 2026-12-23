package com.messenger.heyhabit

import androidx.compose.ui.geometry.Offset
import com.messenger.heyhabit.data.WidgetEdge
import com.messenger.heyhabit.data.WidgetLayout
import com.messenger.heyhabit.data.WidgetPosition
import com.messenger.heyhabit.data.WidgetSize
import com.messenger.heyhabit.ui.WidgetResizeRange
import com.messenger.heyhabit.ui.widgetBounds
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WidgetLayoutTest {
    @Test
    fun fullWidthWidgetUsesFourColumnsAndMovesToNextPageWhenNeeded() {
        val fullPage = listOf(0, 2, 4).map { row ->
            WidgetPosition(page = 0, row = row, column = 0, size = WidgetSize.TWO_FOUR)
        }
        assertFalse(WidgetLayout.fits(WidgetPosition(0, 0, 1, WidgetSize.TWO_FOUR), emptyList()))
        assertEquals(
            WidgetPosition(1, 0, 0, WidgetSize.TWO_FOUR),
            WidgetLayout.firstAvailable(WidgetSize.TWO_FOUR, fullPage)
        )
    }

    @Test
    fun tilesMayShareAnEdgeButMayNotOverlap() {
        val vertical = WidgetPosition(0, 0, 1, WidgetSize.TWO_ONE)
        assertFalse(WidgetLayout.fits(WidgetPosition(0, 1, 0, WidgetSize.ONE_TWO), listOf(vertical)))
        assertTrue(WidgetLayout.fits(WidgetPosition(0, 2, 0, WidgetSize.ONE_TWO), listOf(vertical)))
        assertTrue(WidgetLayout.fits(WidgetPosition(0, 0, 2, WidgetSize.TWO_TWO), listOf(vertical)))
    }

    @Test
    fun resizingFromLeftOrTopKeepsTheOppositeEdgeInPlace() {
        val narrow = WidgetPosition(1, 2, 2, WidgetSize.TWO_ONE)
        assertEquals(
            WidgetPosition(1, 2, 1, WidgetSize.TWO_TWO),
            WidgetLayout.resizeFromEdge(narrow, WidgetEdge.LEFT, -0.8f, emptyList())
        )

        val short = WidgetPosition(1, 2, 1, WidgetSize.ONE_TWO)
        assertEquals(
            WidgetPosition(1, 1, 1, WidgetSize.TWO_TWO),
            WidgetLayout.resizeFromEdge(short, WidgetEdge.TOP, -0.8f, emptyList())
        )
    }

    @Test
    fun resizingSnapsToSupportedSizesAndRespectsGridOccupancy() {
        val square = WidgetPosition(0, 0, 0, WidgetSize.TWO_TWO)
        val neighbor = WidgetPosition(0, 1, 3, WidgetSize.ONE_ONE)
        assertEquals(
            square.copy(size = WidgetSize.TWO_FOUR),
            WidgetLayout.resizeFromEdge(square, WidgetEdge.RIGHT, 1.7f, emptyList())
        )
        assertEquals(square, WidgetLayout.resizeFromEdge(square, WidgetEdge.RIGHT, 1.7f, listOf(neighbor)))
        assertEquals(square, WidgetLayout.resizeFromEdge(square, WidgetEdge.LEFT, -1.7f, emptyList()))
    }

    @Test
    fun resizePreviewFollowsSubcellMovementAndSnapsWhenReleased() {
        val source = WidgetPosition(0, 2, 1, WidgetSize.ONE_TWO)
        val bounds = source.widgetBounds()
        val range = WidgetResizeRange(source, WidgetEdge.TOP, emptyList())

        val early = range.boundsAt(Offset(40f, -100f))
        assertEquals(bounds.copy(top = bounds.top - 100f), early)
        assertEquals(source, range.snap(early))

        val later = range.boundsAt(Offset(40f, -180f))
        assertEquals(bounds.copy(top = bounds.top - 180f), later)
        assertEquals(source.copy(row = 1, size = WidgetSize.TWO_TWO), range.snap(later))
    }

    @Test
    fun resizePreviewClampsToSpaceAvailableForSupportedSizes() {
        val source = WidgetPosition(0, 0, 0, WidgetSize.TWO_TWO)
        val neighbor = WidgetPosition(0, 1, 3, WidgetSize.ONE_ONE)
        val range = WidgetResizeRange(source, WidgetEdge.RIGHT, listOf(neighbor))

        assertEquals(source.widgetBounds(), range.boundsAt(Offset(560f, 0f)))
        assertEquals(
            source.copy(size = WidgetSize.TWO_ONE).widgetBounds(),
            range.boundsAt(Offset(-560f, 0f))
        )
    }
}
