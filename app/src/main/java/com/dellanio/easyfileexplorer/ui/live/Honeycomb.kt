package com.dellanio.easyfileexplorer.ui.live

import kotlin.math.abs

data class Cell(val row: Int, val col: Int, val offset: Boolean)

/**
 * Bubble layout of Live mode: rows alternate between [columns] bubbles and [columns] − 1 bubbles shifted
 * half a cell, like the watch's app grid; bubbles shrink as they get away from the middle of the screen.
 */
object Honeycomb {
    const val MIN_SCALE = 0.35f

    private fun pair(columns: Int) = 2 * columns - 1

    fun cell(index: Int, columns: Int): Cell {
        val p = index / pair(columns); val r = index % pair(columns)
        return if (r < columns) Cell(2 * p, r, false) else Cell(2 * p + 1, r - columns, true)
    }

    fun rangeOfRow(row: Int, columns: Int): IntRange {
        val start = (row / 2) * pair(columns) + if (row % 2 == 1) columns else 0
        return start until start + if (row % 2 == 1) columns - 1 else columns
    }

    fun rows(count: Int, columns: Int): Int {
        if (count <= 0) return 0
        return cell(count - 1, columns).row + 1
    }

    /** [distance] is the bubble's distance from the screen's centre in half-screens (0 = centre, 1 = edge). */
    fun scale(distance: Float): Float = (1f - 0.55f * distance * distance).coerceAtLeast(MIN_SCALE).let { if (distance == 0f) 1f else it }

    fun distance(center: Float, half: Float, pos: Float): Float = if (half <= 0f) 0f else abs(pos - center) / half
}
