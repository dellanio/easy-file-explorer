package com.dellanio.easyfileexplorer.data.fs

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class FileListerTest {
    @get:Rule val tmp = TemporaryFolder()
    private val lister = FileLister()

    private fun file(name: String, bytes: Int = 1, modified: Long = 1_000_000L) =
        File(tmp.root, name).apply { writeBytes(ByteArray(bytes)); setLastModified(modified) }

    private fun names(r: ListResult) = (r as ListResult.Ok).items.map { it.name }

    @Test fun foldersComeBeforeFiles() {
        file("a.txt"); File(tmp.root, "zfolder").mkdir()
        assertEquals(listOf("zfolder", "a.txt"), names(lister.list(tmp.root, SortOrder(SortKey.NAME, true), false)))
    }

    @Test fun nameSortIsCaseInsensitiveAndNatural() {
        file("img10.jpg"); file("IMG2.jpg"); file("Banana.txt"); file("apple.txt")
        assertEquals(listOf("apple.txt", "Banana.txt", "IMG2.jpg", "img10.jpg"),
            names(lister.list(tmp.root, SortOrder(SortKey.NAME, true), false)))
    }

    @Test fun sizeSortDescending() {
        file("small", 1); file("big", 100); file("mid", 10)
        assertEquals(listOf("big", "mid", "small"), names(lister.list(tmp.root, SortOrder(SortKey.SIZE, false), false)))
    }

    @Test fun dateSortAscending() {
        file("new", modified = 3_000_000L); file("old", modified = 1_000_000L)
        assertEquals(listOf("old", "new"), names(lister.list(tmp.root, SortOrder(SortKey.DATE, true), false)))
    }

    @Test fun hiddenFilesExcludedUnlessShown() {
        file(".nomedia"); file("visible")
        assertEquals(listOf("visible"), names(lister.list(tmp.root, SortOrder(SortKey.NAME, true), false)))
        assertEquals(listOf(".nomedia", "visible"), names(lister.list(tmp.root, SortOrder(SortKey.NAME, true), true)))
    }

    @Test fun folderReportsChildCount() {
        val d = File(tmp.root, "d").apply { mkdir() }
        File(d, "1").writeText("x"); File(d, "2").writeText("y")
        val item = (lister.list(tmp.root, SortOrder(SortKey.NAME, true), false) as ListResult.Ok).items.single()
        assertTrue(item.isDir); assertEquals(2, item.childCount); assertEquals(Category.FOLDER, item.category)
    }

    @Test fun missingFolderIsMissing() =
        assertEquals(ListResult.Missing, lister.list(File(tmp.root, "nope"), SortOrder(SortKey.NAME, true), false))

    @Test fun unreadableFolderIsLocked() {
        // listFiles() returns null for folders we cannot read (Android/data on Android 11+).
        val locked = object : File(tmp.root, "locked") {
            override fun exists() = true
            override fun isDirectory() = true
            override fun listFiles(): Array<File>? = null
        }
        assertEquals(ListResult.Locked, lister.list(locked, SortOrder(SortKey.NAME, true), false))
    }

    @Test fun androidDataThatShowsNothingIsLockedNotEmpty() {
        val data = File(tmp.root, "Android/data").apply { mkdirs() }
        val obb = File(tmp.root, "Android/obb").apply { mkdirs() }
        assertEquals(ListResult.Locked, lister.list(data, SortOrder(SortKey.NAME, true), false))
        assertEquals(ListResult.Locked, lister.list(obb, SortOrder(SortKey.NAME, true), false))
    }

    @Test fun anOrdinaryEmptyFolderIsStillEmpty() {
        val d = File(tmp.root, "Documents/data").apply { mkdirs() }
        assertEquals(ListResult.Ok(emptyList()), lister.list(d, SortOrder(SortKey.NAME, true), false))
    }
}
