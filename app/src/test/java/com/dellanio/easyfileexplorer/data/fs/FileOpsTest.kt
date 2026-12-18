package com.dellanio.easyfileexplorer.data.fs

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class FileOpsTest {
    @get:Rule val tmp = TemporaryFolder()
    private val ops = FileOps(bufferSize = 4)

    private fun src(name: String, text: String = "hello") = File(tmp.root, "src/$name").apply { parentFile!!.mkdirs(); writeText(text) }
    private fun dest() = File(tmp.root, "dest").apply { mkdirs() }
    private val never = { _: File -> Resolution.SKIP }

    @Test fun copiesFileByteIdentical() {
        val a = src("a.bin", "0123456789")
        val r = ops.copy(listOf(a), dest(), never, {}, { false })
        assertTrue(r is OpResult.Done)
        assertArrayEquals(a.readBytes(), File(dest(), "a.bin").readBytes())
    }

    @Test fun copiesFolderTree() {
        src("tree/x.txt", "x"); src("tree/sub/y.txt", "y")
        ops.copy(listOf(File(tmp.root, "src/tree")), dest(), never, {}, { false })
        assertEquals("y", File(dest(), "tree/sub/y.txt").readText())
        assertEquals("x", File(dest(), "tree/x.txt").readText())
    }

    @Test fun keepBothAddsNumberedName() {
        val a = src("a.txt", "new"); File(dest(), "a.txt").writeText("old")
        ops.copy(listOf(a), dest(), { Resolution.KEEP_BOTH }, {}, { false })
        assertEquals("old", File(dest(), "a.txt").readText())
        assertEquals("new", File(dest(), "a (1).txt").readText())
    }

    @Test fun skipLeavesTargetUntouched() {
        val a = src("a.txt", "new"); File(dest(), "a.txt").writeText("old")
        ops.copy(listOf(a), dest(), { Resolution.SKIP }, {}, { false })
        assertEquals("old", File(dest(), "a.txt").readText())
    }

    @Test fun replaceOverwrites() {
        val a = src("a.txt", "new"); File(dest(), "a.txt").writeText("old")
        ops.copy(listOf(a), dest(), { Resolution.REPLACE }, {}, { false })
        assertEquals("new", File(dest(), "a.txt").readText())
    }

    @Test fun moveRemovesSourceAndKeepsContent() {
        val a = src("a.txt", "data")
        val r = ops.move(listOf(a), dest(), never, {}, { false })
        assertTrue(r is OpResult.Done)
        assertFalse(a.exists())
        assertEquals("data", File(dest(), "a.txt").readText())
    }

    @Test fun moveFolderIntoItsOwnChildIsRefused() {
        src("tree/sub/y.txt", "y")
        val tree = File(tmp.root, "src/tree")
        val r = ops.move(listOf(tree), File(tree, "sub"), never, {}, { false })
        assertTrue(r is OpResult.Failed && r.reason == FailReason.INTO_ITSELF)
        assertTrue(File(tree, "sub/y.txt").exists())
    }

    @Test fun cancelMidCopyLeavesNoPartialFile() {
        val a = src("big.bin", "x".repeat(100))
        var calls = 0
        val r = ops.copy(listOf(a), dest(), never, { calls++ }, { calls > 3 })
        assertTrue(r is OpResult.Cancelled)
        assertFalse(File(dest(), "big.bin").exists())
        assertTrue(dest().listFiles()!!.isEmpty())
    }

    @Test fun vanishedSourceFailsWithoutPartialOutput() {
        val ghost = File(tmp.root, "src/ghost.txt")
        val r = ops.copy(listOf(ghost), dest(), never, {}, { false })
        assertTrue(r is OpResult.Failed && r.reason == FailReason.SOURCE_MISSING)
        assertTrue(dest().listFiles()!!.isEmpty())
    }

    @Test fun renameToExistingNameFails() {
        val a = src("a.txt"); src("b.txt")
        assertTrue(ops.rename(a, "b.txt").isFailure)
        assertTrue(a.exists())
    }

    @Test fun renameWithSlashFails() = assertTrue(ops.rename(src("a.txt"), "x/y").isFailure)

    @Test fun renameWorks() {
        val r = ops.rename(src("a.txt", "k"), "c.txt")
        assertEquals("k", r.getOrThrow().readText())
    }

    @Test fun createFolderRefusesExisting() {
        assertTrue(ops.createFolder(dest(), "n").isSuccess)
        assertTrue(ops.createFolder(dest(), "n").isFailure)
    }

    @Test fun uniqueNameCountsUp() {
        File(dest(), "a.txt").writeText(""); File(dest(), "a (1).txt").writeText("")
        assertEquals("a (2).txt", uniqueName(dest(), "a.txt"))
        File(dest(), "folder").mkdir()
        assertEquals("folder (1)", uniqueName(dest(), "folder"))
    }

    // A move that merges into an existing folder must never delete what it did not move.
    private fun mergeSetup(): Pair<File, File> {
        src("Camera/a.jpg", "src-a"); src("Camera/b.jpg", "src-b"); src("Camera/c.jpg", "src-c")
        val destCam = File(dest(), "Camera").apply { mkdirs() }
        File(destCam, "a.jpg").writeText("dest-a"); File(destCam, "b.jpg").writeText("dest-b")
        return File(tmp.root, "src/Camera") to destCam
    }

    @Test fun mergeMoveKeepsSkippedSourceFiles() {
        val (cam, destCam) = mergeSetup()
        val r = ops.move(listOf(cam), dest(), { f -> if (f.name == "Camera") Resolution.REPLACE else Resolution.SKIP }, {}, { false })
        assertTrue(r is OpResult.Done)
        assertEquals("src-a", File(cam, "a.jpg").readText())
        assertEquals("src-b", File(cam, "b.jpg").readText())
        assertFalse(File(cam, "c.jpg").exists())
        assertEquals("src-c", File(destCam, "c.jpg").readText())
        assertEquals("dest-a", File(destCam, "a.jpg").readText())
    }

    @Test fun mergeMoveWithReplaceRemovesEmptiedSource() {
        val (cam, destCam) = mergeSetup()
        ops.move(listOf(cam), dest(), { Resolution.REPLACE }, {}, { false })
        assertFalse(cam.exists())
        assertEquals("src-a", File(destCam, "a.jpg").readText())
        assertEquals("src-c", File(destCam, "c.jpg").readText())
    }

    @Test fun mergeMoveCancelledViaConflictKeepsSource() {
        val (cam, _) = mergeSetup()
        var cancelled = false
        val r = ops.move(listOf(cam), dest(), { f -> if (f.name == "Camera") Resolution.REPLACE else { cancelled = true; Resolution.SKIP } }, {}, { cancelled })
        assertTrue(r is OpResult.Cancelled)
        assertTrue(File(cam, "a.jpg").exists()); assertTrue(File(cam, "b.jpg").exists())
    }

    @Test fun mergeMoveOfEmptyFilesHonoursCancel() {
        src("Box/x.txt", ""); src("Box/y.txt", "")
        File(dest(), "Box").mkdirs()
        var n = 0
        val r = ops.move(listOf(File(tmp.root, "src/Box")), dest(), { Resolution.REPLACE }, {}, { ++n > 1 })
        assertTrue(r is OpResult.Cancelled)
        assertTrue(File(tmp.root, "src/Box").listFiles()!!.isNotEmpty())
    }

    @Test fun cancelledFolderCopyLeavesNothingBehind() {
        src("Album/1.jpg", "one"); src("Album/2.jpg", "two"); src("Album/3.jpg", "three")
        var files = 0
        val r = ops.copy(listOf(File(tmp.root, "src/Album")), dest(), { Resolution.SKIP }, { files++ }, { files >= 2 })
        assertTrue(r is OpResult.Cancelled)
        assertFalse(File(dest(), "Album").exists())
        assertEquals(3, File(tmp.root, "src/Album").list()!!.size)
    }

    @Test fun cancelledMergeCopyKeepsWhatWasAlreadyThere() {
        src("Album/1.jpg", "one"); src("Album/2.jpg", "two")
        File(dest(), "Album").mkdirs(); File(dest(), "Album/old.jpg").writeText("old")
        var n = 0
        val r = ops.copy(listOf(File(tmp.root, "src/Album")), dest(), { Resolution.REPLACE }, { n++ }, { n >= 1 })
        assertTrue(r is OpResult.Cancelled)
        assertEquals(listOf("old.jpg"), File(dest(), "Album").list()!!.toList())
    }
}
