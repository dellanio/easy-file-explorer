package com.dellanio.easyfileexplorer.data.scan

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class ScanCacheTest {
    @get:Rule val tmp = TemporaryFolder()
    private val result = ScanResult("/storage/emulated/0", 1_000L, DirNode("/storage/emulated/0", 42, 1, emptyList()), listOf(FileStat("/a", 42, 0)), listOf("/x"))

    @Test fun roundTrip() {
        val c = ScanCache(tmp.root)
        c.save("primary", result)
        assertEquals(result, ScanCache(tmp.root).load("primary"))
    }

    @Test fun missingIsNull() = assertNull(ScanCache(tmp.root).load("nope"))

    @Test fun volumeIdsWithOddCharactersAreSafe() {
        val c = ScanCache(tmp.root)
        c.save("../../evil", result)
        assertEquals(result, c.load("../../evil"))
        assertTrue(tmp.root.listFiles()!!.all { it.parentFile == tmp.root })
    }

    @Test fun staleAfter24h() {
        val day = 24L * 60 * 60 * 1000
        assertFalse(ScanCache.isStale(result, now = 1_000L + day - 1))
        assertTrue(ScanCache.isStale(result, now = 1_000L + day + 1))
    }

    @Test fun corruptFileIsNull() {
        val c = ScanCache(tmp.root); c.save("primary", result)
        tmp.root.listFiles()!!.first().writeText("{bad")
        assertNull(c.load("primary"))
    }
}
