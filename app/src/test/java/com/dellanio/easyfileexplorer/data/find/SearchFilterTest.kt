package com.dellanio.easyfileexplorer.data.find

import com.dellanio.easyfileexplorer.data.fs.Category
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchFilterTest {
    private val day = 24L * 60 * 60 * 1000
    private val now = 400 * day
    private val mb = 1_000_000L
    private val idx = NameIndex(listOf(
        IndexedFile("/s/Movies/trip.mp4", "trip.mp4", 300 * mb, now - 2 * day),
        IndexedFile("/s/Movies/old trip.mkv", "old trip.mkv", 2_000 * mb, now - 200 * day),
        IndexedFile("/s/DCIM/trip.jpg", "trip.jpg", 4 * mb, now - 1),
        IndexedFile("/s/Download/trip.pdf", "trip.pdf", 20 * mb, now - 40 * day),
    ))

    @Test fun categoryFromTheNameIsIndexed() {
        assertEquals(Category.VIDEO, IndexedFile("/a/b.mkv", "b.mkv", 1, 1).category)
        assertEquals(Category.IMAGE, IndexedFile("/a/b", "b", 1, 1, Category.IMAGE).category)
    }

    @Test fun noFilterIsInactive() {
        assertFalse(SearchFilter().isActive)
        assertTrue(SearchFilter(size = SizeFilter.OVER_10MB).isActive)
    }

    @Test fun typeFilterNarrowsANameSearch() =
        assertEquals(listOf("trip.mp4", "old trip.mkv"), idx.find("trip", SearchFilter(category = Category.VIDEO), now).map { it.name })

    @Test fun filtersAloneListMatchesNewestFirst() =
        assertEquals(listOf("trip.jpg", "trip.mp4", "trip.pdf", "old trip.mkv"), idx.find("", SearchFilter(age = AgeFilter.YEAR), now).map { it.name })

    @Test fun sizeAndAgeCombine() =
        assertEquals(listOf("trip.mp4"), idx.find("", SearchFilter(category = Category.VIDEO, size = SizeFilter.OVER_100MB, age = AgeFilter.MONTH), now).map { it.name })

    @Test fun sizeThresholdsAreInclusive() {
        assertTrue(SizeFilter.OVER_1GB.accepts(1_000 * mb))
        assertFalse(SizeFilter.OVER_1GB.accepts(1_000 * mb - 1))
    }

    @Test fun blankQueryWithoutFiltersStillFindsNothing() = assertEquals(emptyList<IndexedFile>(), idx.find("", SearchFilter(), now))
}
