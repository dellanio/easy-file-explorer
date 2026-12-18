package com.dellanio.easyfileexplorer.data.fs

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class ZipOpsTest {
    @get:Rule val tmp = TemporaryFolder()
    private val zip = ZipOps()

    @Test fun zipThenUnzipRoundTrips() {
        val d = File(tmp.root, "pack").apply { mkdirs() }
        File(d, "a.txt").writeText("A"); File(d, "sub").mkdir(); File(d, "sub/b.txt").writeText("B")
        val target = File(tmp.root, "pack.zip")
        assertTrue(zip.zip(listOf(d), target, {}) is OpResult.Done)
        val out = File(tmp.root, "out").apply { mkdirs() }
        assertTrue(zip.unzip(target, out, { Resolution.SKIP }, {}) is OpResult.Done)
        assertEquals("A", File(out, "pack/a.txt").readText())
        assertEquals("B", File(out, "pack/sub/b.txt").readText())
    }

    @Test fun unzipRejectsZipSlip() {
        val evil = File(tmp.root, "evil.zip")
        ZipOutputStream(evil.outputStream()).use { z ->
            z.putNextEntry(ZipEntry("../escaped.txt")); z.write("x".toByteArray()); z.closeEntry()
        }
        val out = File(tmp.root, "out").apply { mkdirs() }
        val r = zip.unzip(evil, out, { Resolution.SKIP }, {})
        assertTrue(r is OpResult.Failed && r.reason == FailReason.UNSAFE_ARCHIVE)
        assertFalse(File(tmp.root, "escaped.txt").exists())
    }
}
