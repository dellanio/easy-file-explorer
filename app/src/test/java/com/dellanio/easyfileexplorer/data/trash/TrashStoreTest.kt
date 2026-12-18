package com.dellanio.easyfileexplorer.data.trash

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class TrashStoreTest {
    @get:Rule val tmp = TemporaryFolder()
    private var now = 1_000_000_000_000L
    private val day = 24L * 60 * 60 * 1000
    private fun store() = TrashStore(tmp.root, { now })
    private fun file(rel: String, text: String = "x") = File(tmp.root, rel).apply { parentFile!!.mkdirs(); writeText(text) }

    @Test fun trashMovesFileAndRecordsIt() {
        val f = file("docs/a.txt", "hello")
        val e = store().trash(listOf(f)).single()
        assertFalse(f.exists())
        assertEquals(f.absolutePath, e.originalPath)
        assertEquals(5L, e.size)
        assertEquals(listOf(e), store().list())
    }

    @Test fun restorePutsItBack() {
        val f = file("docs/a.txt", "hello")
        val s = store(); val e = s.trash(listOf(f)).single()
        assertEquals(f.absolutePath, s.restore(e).getOrThrow().absolutePath)
        assertEquals("hello", f.readText())
        assertTrue(s.list().isEmpty())
    }

    @Test fun restoreWhenNameTakenUsesNumberedName() {
        val f = file("docs/a.txt", "old")
        val s = store(); val e = s.trash(listOf(f)).single()
        file("docs/a.txt", "new one")
        val restored = s.restore(e).getOrThrow()
        assertEquals("a (1).txt", restored.name)
        assertEquals("old", restored.readText())
    }

    @Test fun restoreRecreatesMissingParents() {
        val f = file("deep/er/a.txt", "k")
        val s = store(); val e = s.trash(listOf(f)).single()
        File(tmp.root, "deep").deleteRecursively()
        assertEquals("k", s.restore(e).getOrThrow().readText())
    }

    @Test fun trashesFolders() {
        file("box/in.txt", "i")
        val s = store(); val e = s.trash(listOf(File(tmp.root, "box"))).single()
        assertTrue(e.isDir)
        s.restore(e)
        assertEquals("i", File(tmp.root, "box/in.txt").readText())
    }

    @Test fun purgeRemovesOnlyOldEntries() {
        val s = store()
        val old = s.trash(listOf(file("old.txt"))).single()
        now += 31 * day
        val fresh = s.trash(listOf(file("fresh.txt"))).single()
        assertEquals(1, s.purgeOlderThan(30))
        assertEquals(listOf(fresh), s.list())
        assertFalse(File(tmp.root, ".EasyTrash/${old.id}").exists())
    }

    @Test fun deletePermanentlyRemovesPayload() {
        val s = store(); val e = s.trash(listOf(file("a.txt"))).single()
        s.deletePermanently(e)
        assertTrue(s.list().isEmpty())
        assertFalse(File(tmp.root, ".EasyTrash/${e.id}").exists())
    }

    @Test fun emptyClearsEverything() {
        val s = store(); s.trash(listOf(file("a.txt"), file("b.txt")))
        s.empty()
        assertTrue(s.list().isEmpty())
        assertEquals(listOf("index.json"), File(tmp.root, ".EasyTrash").list()!!.filter { it != ".nomedia" })
    }

    @Test fun corruptedIndexIsBackedUpAndPayloadsRecovered() {
        val s1 = store(); s1.trash(listOf(file("a.txt", "keep me")))
        File(tmp.root, ".EasyTrash/index.json").writeText("{not json")
        val list = store().list()
        assertEquals(1, list.size)
        assertEquals(7L, list[0].size)
        assertTrue(File(tmp.root, ".EasyTrash").list()!!.any { it.startsWith("index.json.corrupt") })
        // The recovered entry can still be restored.
        assertTrue(store().restore(list[0]).isSuccess)
    }

    @Test fun failingMoveDoesNotCrashOrHideFiles() {
        val a = file("a.txt"); val bad = file("bad.txt"); val c = file("c.txt")
        val s = TrashStore(tmp.root, { now }) { from, to -> if (from.name == "bad.txt") throw java.io.IOException("unreadable") else from.renameTo(to) }
        val added = s.trash(listOf(a, bad, c))
        assertEquals(listOf("a.txt", "c.txt"), added.map { it.name }.sorted())
        assertTrue(bad.exists())
        assertEquals(2, s.list().size)
        // No payload without an index entry.
        val payloads = File(tmp.root, ".EasyTrash").list()!!.filter { !it.startsWith("index") && it != ".nomedia" }
        assertEquals(s.list().map { it.id }.sorted(), payloads.sorted())
    }

    @Test fun concurrentStoresDoNotLoseEntries() {
        val files = (0 until 80).map { file("f$it.txt") }
        val threads = files.chunked(20).map { chunk -> Thread { chunk.forEach { f -> TrashStore(tmp.root, { now }).trash(listOf(f)) } } }
        threads.forEach { it.start() }; threads.forEach { it.join() }
        assertEquals(80, store().list().size)
    }

    @Test fun totalSizeSumsEntries() {
        val s = store(); s.trash(listOf(file("a.txt", "12345"), file("b.txt", "123")))
        assertEquals(8L, s.totalSize())
    }
}
