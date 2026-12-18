package com.dellanio.easyfileexplorer.ui.live

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HoneycombTest {
    @Test fun rowsAlternateBetweenFullAndOffset() {
        // 4 bubbles in even rows, 3 in odd rows shifted half a cell.
        assertEquals(Cell(0, 0, false), Honeycomb.cell(0, 4))
        assertEquals(Cell(0, 3, false), Honeycomb.cell(3, 4))
        assertEquals(Cell(1, 0, true), Honeycomb.cell(4, 4))
        assertEquals(Cell(1, 2, true), Honeycomb.cell(6, 4))
        assertEquals(Cell(2, 0, false), Honeycomb.cell(7, 4))
    }

    @Test fun rowCountCoversAllItems() {
        assertEquals(0, Honeycomb.rows(0, 4))
        assertEquals(1, Honeycomb.rows(4, 4))
        assertEquals(2, Honeycomb.rows(5, 4))
        assertEquals(3, Honeycomb.rows(8, 4))
        assertEquals(Honeycomb.rangeOfRow(2, 4), 7 until 11)
    }

    @Test fun bubblesShrinkTowardTheEdges() {
        assertEquals(1f, Honeycomb.scale(0f), 0.0001f)
        assertTrue(Honeycomb.scale(0.5f) < 1f)
        assertTrue(Honeycomb.scale(1f) < Honeycomb.scale(0.5f))
        assertTrue(Honeycomb.scale(2f) >= Honeycomb.MIN_SCALE)
    }
}
