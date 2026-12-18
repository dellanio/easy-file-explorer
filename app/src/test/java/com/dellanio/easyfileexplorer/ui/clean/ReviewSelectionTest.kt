package com.dellanio.easyfileexplorer.ui.clean

import com.dellanio.easyfileexplorer.data.clean.Candidate
import com.dellanio.easyfileexplorer.data.clean.CleanGroup
import org.junit.Assert.assertEquals
import org.junit.Test

class ReviewSelectionTest {
    private val temp = listOf(Candidate("/a.tmp", 1, CleanGroup.TEMP_FILES), Candidate("/b.tmp", 2, CleanGroup.TEMP_FILES))
    private val large = listOf(Candidate("/big.mkv", 200_000_000, CleanGroup.LARGE_FILES))

    @Test fun startingTheSameGroupAgainKeepsTheUsersChoices() {
        val s = ReviewSelection()
        s.start(CleanGroup.TEMP_FILES, temp)
        s.toggle("/a.tmp")
        s.start(CleanGroup.TEMP_FILES, temp) // screen recreated (rotation, theme, language)
        assertEquals(setOf("/b.tmp"), s.picked.value)
    }

    @Test fun anotherGroupStartsFromItsDefault() {
        val s = ReviewSelection()
        s.start(CleanGroup.TEMP_FILES, temp); s.toggle("/a.tmp")
        s.start(CleanGroup.LARGE_FILES, large)
        assertEquals(emptySet<String>(), s.picked.value)
    }

    @Test fun afterRemovingTheGroupStartsFresh() {
        val s = ReviewSelection()
        s.start(CleanGroup.TEMP_FILES, temp); s.toggle("/a.tmp")
        s.finish()
        s.start(CleanGroup.TEMP_FILES, temp)
        assertEquals(setOf("/a.tmp", "/b.tmp"), s.picked.value)
    }

    @Test fun keptDuplicateIsNeverPicked() {
        val d = listOf(Candidate("/k", 5, CleanGroup.DUPLICATES, duplicateSetId = "s", keep = true), Candidate("/x", 5, CleanGroup.DUPLICATES, duplicateSetId = "s"))
        val s = ReviewSelection(); s.start(CleanGroup.DUPLICATES, d)
        assertEquals(setOf("/x"), s.picked.value)
        s.selectAll(d, true)
        assertEquals(setOf("/x"), s.picked.value)
    }

    @Test fun oldDownloadsStartUnselected() {
        val old = listOf(Candidate("/s/Download/a.pdf", 5, CleanGroup.OLD_DOWNLOADS), Candidate("/s/Download/b.zip", 9, CleanGroup.OLD_DOWNLOADS))
        val s = ReviewSelection()
        s.start(CleanGroup.OLD_DOWNLOADS, old)
        assertEquals(emptySet<String>(), s.picked.value)
    }
}
