package com.dellanio.easyfileexplorer.data.clean

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class CleanCacheTest {
    @get:Rule val tmp = TemporaryFolder()
    private val day = 24L * 60 * 60 * 1000
    private val snap = CleanSnapshot(
        takenAt = 1_000_000L,
        roots = listOf("/storage/emulated/0"),
        candidates = listOf(
            Candidate("/storage/emulated/0/a.tmp", 10, CleanGroup.TEMP_FILES, modified = 5),
            Candidate("/storage/emulated/0/k.jpg", 99, CleanGroup.DUPLICATES, duplicateSetId = "set0", keep = true),
        ),
    )

    @Test fun roundTrip() {
        val c = CleanCache(tmp.root)
        c.save(snap)
        assertEquals(snap, c.load())
    }

    @Test fun missingOrCorruptIsNull() {
        val c = CleanCache(tmp.root)
        assertNull(c.load())
        File(tmp.root, "clean.json").writeText("{oops")
        assertNull(c.load())
    }

    @Test fun freshOnlyForSameVolumesWithinADay() {
        assertTrue(snap.isFresh(snap.takenAt + day - 1, listOf("/storage/emulated/0")))
        assertFalse(snap.isFresh(snap.takenAt + day + 1, listOf("/storage/emulated/0")))
        assertFalse(snap.isFresh(snap.takenAt + 10, listOf("/storage/emulated/0", "/storage/1234-ABCD")))
    }

    @Test fun cleanerRestoredFromSnapshotAnswersTheSame() {
        val root = tmp.newFolder("vol")
        File(root, "x.tmp").writeText("junk")
        val first = Cleaner(listOf(root), object : InstalledPackages { override fun versionOf(pkg: String): Long? = null }, { null })
        first.analyze()
        val restored = Cleaner(listOf(root), object : InstalledPackages { override fun versionOf(pkg: String): Long? = null }, { null })
        restored.restore(first.snapshot(takenAt = 1))
        assertEquals(first.estimate(), restored.estimate())
        assertEquals(first.candidates(CleanGroup.TEMP_FILES), restored.candidates(CleanGroup.TEMP_FILES))
        assertTrue(restored.analyzed)
    }
}
