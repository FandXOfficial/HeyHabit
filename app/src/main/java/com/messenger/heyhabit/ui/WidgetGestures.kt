package com.messenger.heyhabit.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.systemGestureExclusion
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.platform.LocalDensity
import com.messenger.heyhabit.data.WidgetEdge
import com.messenger.heyhabit.data.WidgetLayout
import com.messenger.heyhabit.data.WidgetPosition
import com.messenger.heyhabit.data.WidgetSize
import kotlin.math.abs
import kotlin.math.roundToInt

internal const val WidgetGridX = 80
internal const val WidgetGridY = 430
internal const val WidgetCellSize = 220
internal const val WidgetCellStep = 280
internal const val WidgetGridWidth = (WidgetLayout.COLUMNS - 1) * WidgetCellStep + WidgetCellSize
internal const val WidgetGridHeight = (WidgetLayout.ROWS - 1) * WidgetCellStep + WidgetCellSize
private const val OutlineGap = 10f
private const val HandleTouchDistance = 48f
private const val PageEdgeWidth = 56f

internal val WidgetSize.widgetWidth: Int get() = (columns - 1) * WidgetCellStep + WidgetCellSize
internal val WidgetSize.widgetHeight: Int get() = (rows - 1) * WidgetCellStep + WidgetCellSize
internal val WidgetSize.widgetRadius: Int get() = if (rows == 2 && columns >= 2) 100 else 75

internal fun WidgetPosition.widgetBounds(): Rect {
    val x = WidgetGridX + column * WidgetCellStep
    val y = WidgetGridY + row * WidgetCellStep
    return Rect(x.toFloat(), y.toFloat(), (x + size.widgetWidth).toFloat(), (y + size.widgetHeight).toFloat())
}

internal class WidgetResizeRange(
    private val source: WidgetPosition,
    private val edge: WidgetEdge,
    private val occupied: List<WidgetPosition>
) {
    private val horizontal = edge == WidgetEdge.LEFT || edge == WidgetEdge.RIGHT
    private val original = source.widgetBounds()
    private val start = coordinate(original)
    private val stops = WidgetLayout.resizeOptions(source, edge, occupied).map { coordinate(it.widgetBounds()) } + start
    private val limits = stops.min()..stops.max()

    fun boundsAt(delta: Offset): Rect {
        val travel = if (horizontal) delta.x else delta.y
        val position = (start + travel).coerceIn(limits)
        return when (edge) {
            WidgetEdge.LEFT -> original.copy(left = position)
            WidgetEdge.TOP -> original.copy(top = position)
            WidgetEdge.RIGHT -> original.copy(right = position)
            WidgetEdge.BOTTOM -> original.copy(bottom = position)
        }
    }

    fun snap(bounds: Rect): WidgetPosition =
        WidgetLayout.resizeFromEdge(source, edge, (coordinate(bounds) - start) / WidgetCellStep, occupied)

    private fun coordinate(bounds: Rect): Float = when (edge) {
        WidgetEdge.LEFT -> bounds.left
        WidgetEdge.TOP -> bounds.top
        WidgetEdge.RIGHT -> bounds.right
        WidgetEdge.BOTTOM -> bounds.bottom
    }
}

internal data class WidgetDrag(
    val id: Long,
    val source: WidgetPosition,
    val grip: Offset,
    val pointer: Offset,
    val moving: Boolean = false
) {
    val topLeft: Offset get() = pointer - grip

    fun destination(page: Int): WidgetPosition? {
        if (pointer.x !in WidgetGridX.toFloat()..(WidgetGridX + WidgetGridWidth).toFloat() ||
            pointer.y !in WidgetGridY.toFloat()..(WidgetGridY + WidgetGridHeight).toFloat()
        ) return null

        return source.copy(
            page = page,
            row = ((topLeft.y - WidgetGridY) / WidgetCellStep).roundToInt()
                .coerceIn(0, WidgetLayout.ROWS - source.size.rows),
            column = ((topLeft.x - WidgetGridX) / WidgetCellStep).roundToInt()
                .coerceIn(0, WidgetLayout.COLUMNS - source.size.columns)
        )
    }

    fun pageDirection(): Int {
        if (!moving || pointer.y !in WidgetGridY.toFloat()..(WidgetGridY + WidgetGridHeight).toFloat()) return 0
        return when {
            pointer.x <= WidgetGridX + PageEdgeWidth -> -1
            pointer.x >= WidgetGridX + WidgetGridWidth - PageEdgeWidth -> 1
            else -> 0
        }
    }
}

internal fun Rect.resizeEdgeAt(pointer: Offset): WidgetEdge? {
    val outline = inflate(OutlineGap)
    if (!outline.inflate(HandleTouchDistance).contains(pointer)) return null
    return listOf(
        WidgetEdge.LEFT to abs(pointer.x - outline.left),
        WidgetEdge.TOP to abs(pointer.y - outline.top),
        WidgetEdge.RIGHT to abs(pointer.x - outline.right),
        WidgetEdge.BOTTOM to abs(pointer.y - outline.bottom)
    ).minBy { it.second }.takeIf { it.second <= HandleTouchDistance }?.first
}

@Composable
internal fun WidgetResizeOutline(
    bounds: Rect,
    radius: Float,
    scale: ReferenceScale,
    interactive: Boolean,
    opacity: Float,
    modifier: Modifier
) {
    val outline = bounds.inflate(OutlineGap)
    val unit = with(LocalDensity.current) { scale.unit.toPx() }
    val leftEdge = Rect(
        (outline.left - HandleTouchDistance) * unit,
        (outline.top - HandleTouchDistance) * unit,
        (outline.left + HandleTouchDistance) * unit,
        (outline.bottom + HandleTouchDistance) * unit
    )
    val gestureExclusion = if (interactive) {
        Modifier.systemGestureExclusion { leftEdge }
            .systemGestureExclusion { leftEdge.translate(Offset(outline.width * unit, 0f)) }
    } else Modifier
    val color = palette.border.copy(alpha = opacity)
    Canvas(modifier.then(gestureExclusion)) {
        drawRoundRect(
            color,
            topLeft = outline.topLeft * unit,
            size = Size(outline.width * unit, outline.height * unit),
            cornerRadius = CornerRadius((radius + OutlineGap) * unit),
            style = Stroke(scale.dp(2).toPx())
        )
        val handles = listOf(
            Offset(outline.left, outline.center.y),
            Offset(outline.center.x, outline.top),
            Offset(outline.right, outline.center.y),
            Offset(outline.center.x, outline.bottom)
        )
        for (center in handles) {
            drawCircle(color, radius = scale.dp(9).toPx(), center = center * unit)
        }
    }
}

internal suspend fun AwaitPointerEventScope.awaitWidgetPress(
    down: PointerInputChange,
    capture: Boolean
): PointerInputChange? {
    while (true) {
        val change = nextWidgetPointer(down.id) ?: return null
        if (capture) change.consume()
        if (!change.pressed || (change.position - down.position).getDistance() > viewConfiguration.touchSlop) {
            return change
        }
    }
}

internal suspend fun AwaitPointerEventScope.trackWidgetPointer(
    id: PointerId,
    onMove: (Offset) -> Unit
): Offset? {
    while (true) {
        val change = nextWidgetPointer(id) ?: return null
        change.consume()
        if (!change.pressed) return change.position
        onMove(change.position)
    }
}

private suspend fun AwaitPointerEventScope.nextWidgetPointer(id: PointerId): PointerInputChange? {
    // The parent claims an established widget gesture before the pager sees it.
    val event = awaitPointerEvent(PointerEventPass.Initial)
    if (event.changes.any { it.id != id && it.pressed }) return null
    return event.changes.firstOrNull { it.id == id && !it.isConsumed }
}
