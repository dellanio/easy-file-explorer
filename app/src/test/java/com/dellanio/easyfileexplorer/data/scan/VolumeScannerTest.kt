package com.dellanio.easyfileexplorer.data.scan

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.nio.file.Files

class VolumeScannerTest {
    @get:Rule val tmp = TemporaryFolder()
    private fun file(rel: String, bytes: Int) = File(tmp.root, rel).apply { parentFile!!.mkdirs(); writeBytes(ByteArray(bytes)) }
    private fun DirNode.find(name: String): DirNode? = if (path.endsWith("/$name") || path.endsWith("\\$name")) this else children.firstNotNullOfOrNull { it.find(name) }

    @Test fun sizesAddUp() {
        file("a/x.bin", 2_000_000); file("a/b/y.bin", 1_500_000); file("z.bin", 10)
        val r = VolumeScanner().scan(tmp.root, {}, { false })
        assertEquals(3_500_010L, r.tree.size)
        assertEquals(3, r.tree.fileCount)
        assertEquals(3_500_000L, r.tree.find("a")!!.size)
        assertEquals(1_500_000L, r.tree.find("b")!!.size)
    }

    @Test fun smallDirsAreFoldedIntoParent() {
        file("big/x.bin", 2_000_000); file("tiny/y.bin", 100)
        val r = VolumeScanner().scan(tmp.root, {}, { false })
        assertEquals(listOf("big"), r.tree.children.map { File(it.path).name })
        assertEquals(2_000_100L, r.tree.size)
    }

    @Test fun childrenSortedBySizeDescending() {
        file("m/x.bin", 1_500_000); file("l/x.bin", 3_000_000); file("s/x.bin", 1_100_000)
        val r = VolumeScanner().scan(tmp.root, {}, { false })
        assertEquals(listOf("l", "m", "s"), r.tree.children.map { File(it.path).name })
    }

    @Test fun symlinksAreNotFollowed() {
        file("real/x.bin", 2_000_000)
        val link = File(tmp.root, "link").toPath()
        assumeTrue(runCatching { Files.createSymbolicLink(link, File(tmp.root, "real").toPath()) }.isSuccess)
        val r = VolumeScanner().scan(tmp.root, {}, { false })
        assertEquals(2_000_000L, r.tree.size)
    }

    @Test fun unreadableDirIsListedAndScanCompletes() {
        file("ok/x.bin", 10); File(tmp.root, "Android/data").mkdirs()
        val locked = File(tmp.root, "Android/data").absolutePath
        val scanner = VolumeScanner(listDir = { d -> if (d.absolutePath == locked) null else d.listFiles() })
        val r = scanner.scan(tmp.root, {}, { false })
        assertEquals(listOf(locked), r.lockedDirs)
        assertEquals(10L, r.tree.size)
    }

    @Test fun largestFilesTop50Descending() {
        repeat(60) { file("f/$it.bin", 1000 + it) }
        val r = VolumeScanner().scan(tmp.root, {}, { false })
        assertEquals(50, r.largestFiles.size)
        assertEquals(1059L, r.largestFiles.first().size)
        assertTrue(r.largestFiles.zipWithNext().all { (a, b) -> a.size >= b.size })
    }

    @Test fun deepTreeDoesNotOverflow() {
        var d = tmp.root
        repeat(400) { d = File(d, "d"); }
        d.mkdirs(); File(d, "x.bin").writeBytes(ByteArray(5))
        assertEquals(5L, VolumeScanner().scan(tmp.root, {}, { false }).tree.size)
    }

    @Test(expected = ScanCancelled::class) fun cancelStops() {
        file("a/x.bin", 1); file("b/y.bin", 1)
        VolumeScanner().scan(tmp.root, {}, { true })
    }
}
