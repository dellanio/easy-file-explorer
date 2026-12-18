package com.dellanio.easyfileexplorer.data.clean

import com.dellanio.easyfileexplorer.data.trash.TrashStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class CleanerTest {
    @get:Rule val tmp = TemporaryFolder()
    private val now = 1_000_000_000_000L
    private val day = 24L * 60 * 60 * 1000
    private fun file(rel: String, bytes: Int = 10, modified: Long = now) =
        File(tmp.root, rel).apply { parentFile!!.mkdirs(); writeBytes(ByteArray(bytes) { (rel.hashCode() + it).toByte() }); setLastModified(modified) }

    private fun cleaner() = Cleaner(
        roots = listOf(tmp.root),
        installed = object : InstalledPackages { override fun versionOf(pkg: String) = if (pkg == "x.y") 5L else null },
        apkReader = { f -> if (f.name == "old.apk") ApkInfo("x.y", 5) else ApkInfo("new.pkg", 1) },
        clock = { now },
    )

    @Test fun groupsAreFound() {
        file("Download/old.pdf", modified = now - 100 * day)
        file("Download/fresh.pdf")
        file("a.tmp", modified = now - day) // a day untouched: no longer being written
        file("DCIM/.thumbnails/t1.jpg", 2000)
        File(tmp.root, "hollow/in").mkdirs()
        file("Download/old.apk", 2000)
        file("Download/new.apk", 2000)
        val dup = ByteArray(4000) { 3 }
        File(tmp.root, "d1.bin").writeBytes(dup); File(tmp.root, "d2.bin").writeBytes(dup)

        val c = cleaner().also { it.analyze() }
        fun names(g: CleanGroup) = c.candidates(g).map { File(it.path).name }.sorted()
        assertEquals(listOf("old.pdf"), names(CleanGroup.OLD_DOWNLOADS))
        assertEquals(listOf("a.tmp"), names(CleanGroup.TEMP_FILES))
        assertEquals(listOf(".thumbnails"), names(CleanGroup.THUMBNAILS))
        assertEquals(listOf("hollow"), names(CleanGroup.EMPTY_FOLDERS))
        assertEquals(listOf("old.apk"), names(CleanGroup.INSTALLED_APKS))
        assertEquals(listOf("d1.bin", "d2.bin"), names(CleanGroup.DUPLICATES))
        assertEquals(1, c.candidates(CleanGroup.DUPLICATES).count { it.keep })
    }

    @Test fun estimateSumsSelectableCandidatesOnce() {
        file("a.tmp", 100, modified = now - day); file("Download/b.part", 50, modified = now - 100 * day)
        val c = cleaner().also { it.analyze() }
        // b.part is both temp and old download: counted once.
        assertEquals(150L, c.estimate())
    }

    @Test fun trashFolderIsIgnored() {
        file(".EasyTrash/abc", 10); file(".EasyTrash/x.tmp", 10)
        val c = cleaner().also { it.analyze() }
        assertTrue(c.candidates(CleanGroup.TEMP_FILES).isEmpty())
    }

    @Test fun removeMovesToTrashByDefault() {
        val f = file("a.tmp", 100, modified = now - day)
        val c = cleaner().also { it.analyze() }
        c.remove(c.candidates(CleanGroup.TEMP_FILES), permanent = false)
        assertFalse(f.exists())
        assertEquals(1, TrashStore(tmp.root).list().size)
        assertTrue(c.candidates(CleanGroup.TEMP_FILES).isEmpty())
    }

    @Test fun removePermanentlyDeletes() {
        val f = file("a.tmp", 100, modified = now - day)
        val c = cleaner().also { it.analyze() }
        c.remove(c.candidates(CleanGroup.TEMP_FILES), permanent = true)
        assertFalse(f.exists())
        assertTrue(TrashStore(tmp.root).list().isEmpty())
    }

    @Test fun emptyFolderThatGotAFileIsNotRemoved() {
        File(tmp.root, "hollow/in").mkdirs()
        val c = cleaner().also { it.analyze() }
        File(tmp.root, "hollow/in/new.txt").writeText("arrived later")
        c.remove(c.candidates(CleanGroup.EMPTY_FOLDERS), permanent = true)
        assertEquals("arrived later", File(tmp.root, "hollow/in/new.txt").readText())
        c.remove(c.candidates(CleanGroup.EMPTY_FOLDERS), permanent = false)
        assertTrue(File(tmp.root, "hollow/in/new.txt").exists())
    }

    @Test fun duplicateIsKeptWhenTheKeptCopyIsGone() {
        val dup = ByteArray(4000) { 3 }
        val older = File(tmp.root, "d1.bin").apply { writeBytes(dup); setLastModified(now - 10_000) }
        val newer = File(tmp.root, "d2.bin").apply { writeBytes(dup); setLastModified(now) }
        val c = cleaner().also { it.analyze() }
        older.delete()
        c.remove(c.candidates(CleanGroup.DUPLICATES).filterNot { it.keep }, permanent = true)
        assertTrue(newer.exists())
    }

    @Test fun duplicateIsKeptWhenTheKeptCopyChanged() {
        val dup = ByteArray(4000) { 3 }
        val older = File(tmp.root, "d1.bin").apply { writeBytes(dup); setLastModified(now - 10_000) }
        val newer = File(tmp.root, "d2.bin").apply { writeBytes(dup); setLastModified(now) }
        val c = cleaner().also { it.analyze() }
        older.writeBytes(ByteArray(4000) { 9 })
        c.remove(c.candidates(CleanGroup.DUPLICATES).filterNot { it.keep }, permanent = false)
        assertTrue(newer.exists())
    }
}
