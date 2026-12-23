package com.messenger.heyhabit.data

import kotlin.math.abs

enum class WidgetSize(val rows: Int, val columns: Int) {
    ONE_ONE(1, 1),
    ONE_TWO(1, 2),
    TWO_ONE(2, 1),
    TWO_TWO(2, 2),
    TWO_FOUR(2, 4)
}

data class WidgetPosition(
    val page: Int,
    val row: Int,
    val column: Int,
    val size: WidgetSize
)

internal enum class WidgetEdge { LEFT, TOP, RIGHT, BOTTOM }

object WidgetLayout {
    const val ROWS = 6
    const val COLUMNS = 4

    fun fits(position: WidgetPosition, occupied: List<WidgetPosition>): Boolean {
        if (position.page < 0 ||
            position.row !in 0..ROWS - position.size.rows ||
            position.column !in 0..COLUMNS - position.size.columns
        ) {
            return false
        }
        return occupied.none { other ->
            position.page == other.page &&
                position.row < other.row + other.size.rows &&
                position.row + position.size.rows > other.row &&
                position.column < other.column + other.size.columns &&
                position.column + position.size.columns > other.column
        }
    }

    fun firstAvailable(
        size: WidgetSize,
        occupied: List<WidgetPosition>,
        firstPage: Int = 0
    ): WidgetPosition {
        val lastPage = maxOf(firstPage, (occupied.maxOfOrNull { it.page } ?: -1) + 1)
        for (page in firstPage..lastPage) {
            for (row in 0..ROWS - size.rows) {
                for (column in 0..COLUMNS - size.columns) {
                    val position = WidgetPosition(page, row, column, size)
                    if (fits(position, occupied)) return position
                }
            }
        }
        return WidgetPosition(lastPage + 1, 0, 0, size)
    }

    internal fun resizeFromEdge(
        position: WidgetPosition,
        edge: WidgetEdge,
        dragCells: Float,
        occupied: List<WidgetPosition>
    ): WidgetPosition {
        val horizontal = edge == WidgetEdge.LEFT || edge == WidgetEdge.RIGHT
        val startEdge = edge == WidgetEdge.LEFT || edge == WidgetEdge.TOP
        val current = position.size
        val currentSpan = if (horizontal) current.columns else current.rows
        val desiredSpan = currentSpan + if (startEdge) -dragCells else dragCells
        return resizeOptions(position, edge, occupied)
            .minByOrNull { abs((if (horizontal) it.size.columns else it.size.rows) - desiredSpan) }
            ?: position
    }

    internal fun resizeOptions(
        position: WidgetPosition,
        edge: WidgetEdge,
        occupied: List<WidgetPosition>
    ): List<WidgetPosition> {
        val horizontal = edge == WidgetEdge.LEFT || edge == WidgetEdge.RIGHT
        val current = position.size
        return WidgetSize.entries
            .filter { if (horizontal) it.rows == current.rows else it.columns == current.columns }
            .map { size ->
                position.copy(
                    row = if (edge == WidgetEdge.TOP) position.row + current.rows - size.rows else position.row,
                    column = if (edge == WidgetEdge.LEFT) position.column + current.columns - size.columns else position.column,
                    size = size
                )
            }
            .filter { fits(it, occupied) }
    }
}
