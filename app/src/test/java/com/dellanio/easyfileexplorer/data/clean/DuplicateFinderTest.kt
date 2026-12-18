package com.dellanio.easyfileexplorer.data.clean

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import kotlin.random.Random

class DuplicateFinderTest {
    @get:Rule val tmp = TemporaryFolder()
    private fun file(name: String, bytes: ByteArray, modified: Long = 1_000_000L) =
        File(tmp.root, name).apply { parentFile!!.mkdirs(); writeBytes(bytes); setLastModified(modified) }

    @Test fun sameSizeDifferentContentNotGrouped() {
        val a = Random(1).nextBytes(100_000); val b = a.copyOf().also { it[99_999] = (it[99_999] + 1).toByte() }
        assertTrue(DuplicateFinder().find(listOf(file("a", a), file("b", b))).isEmpty())
    }

    @Test fun differInFirstBlockOnly() {
        val a = Random(2).nextBytes(100_000); val b = a.copyOf().also { it[0] = (it[0] + 1).toByte() }
        assertTrue(DuplicateFinder().find(listOf(file("a", a), file("b", b))).isEmpty())
    }

    @Test fun threeIdenticalFormOneSetOldestFirst() {
        val bytes = Random(3).nextBytes(5_000)
        val set = DuplicateFinder().find(listOf(
            file("new", bytes, 3_000_000L), file("old", bytes, 1_000_000L), file("mid", bytes, 2_000_000L), file("other", Random(4).nextBytes(5_000)),
        ))
        assertEquals(1, set.size)
        assertEquals(listOf("old", "mid", "new"), set[0].map { it.name })
    }

    @Test fun filesUnder1KbIgnored() {
        val bytes = ByteArray(1023) { 7 }
        assertTrue(DuplicateFinder().find(listOf(file("a", bytes), file("b", bytes))).isEmpty())
    }
}
