package com.dellanio.easyfileexplorer.data.clean

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class CleanerRulesTest {
    @get:Rule val tmp = TemporaryFolder()
    private val day = 24L * 60 * 60 * 1000
    private val now = 1_000_000_000_000L

    @Test fun largeBoundary() {
        assertFalse(CleanerRules.isLarge(99_999_999))
        assertTrue(CleanerRules.isLarge(100_000_000))
    }

    @Test fun oldDownloadBoundary() {
        val root = "/storage/emulated/0"
        assertFalse(CleanerRules.isOldDownload("$root/Download/a.pdf", root, now - 90 * day, now))
        assertTrue(CleanerRules.isOldDownload("$root/Download/a.pdf", root, now - 91 * day, now))
        assertTrue(CleanerRules.isOldDownload("$root/Download/sub/a.pdf", root, now - 91 * day, now))
        assertFalse(CleanerRules.isOldDownload("$root/Documents/a.pdf", root, now - 400 * day, now))
    }

    @Test fun tempFiles() {
        listOf("a.tmp", "b.PART", "c.crdownload").forEach { assertTrue(it, CleanerRules.isTemp(it)) }
        listOf("tmp.txt", "partition.img", "a.tmp.jpg").forEach { assertFalse(it, CleanerRules.isTemp(it)) }
    }

    @Test fun thumbnailFolders() {
        assertTrue(CleanerRules.isThumbnailDir(".thumbnails"))
        assertFalse(CleanerRules.isThumbnailDir("thumbnails"))
    }

    @Test fun nestedEmptyFoldersReportedOnceAtTop() {
        File(tmp.root, "empty/a/b").mkdirs(); File(tmp.root, "empty/c").mkdirs()
        File(tmp.root, "full/x").mkdirs(); File(tmp.root, "full/x/f.txt").writeText("1")
        File(tmp.root, "full/y").mkdirs()
        val found = CleanerRules.emptyFolders(tmp.root).map { it.relativeTo(tmp.root).invariantSeparatorsPath }.sorted()
        assertEquals(listOf("empty", "full/y"), found)
    }

    @Test fun volumeRootItselfIsNeverReported() {
        assertEquals(emptyList<File>(), CleanerRules.emptyFolders(tmp.root))
    }

    @Test fun apkAlreadyInstalledIsRedundant() {
        val installed = object : InstalledPackages { override fun versionOf(pkg: String) = mapOf("a.b" to 10L)[pkg] }
        assertTrue(CleanerRules.isRedundantApk(ApkInfo("a.b", 10), installed))
        assertTrue(CleanerRules.isRedundantApk(ApkInfo("a.b", 9), installed))
        assertFalse(CleanerRules.isRedundantApk(ApkInfo("a.b", 11), installed))
        assertFalse(CleanerRules.isRedundantApk(ApkInfo("other", 1), installed))
        assertFalse(CleanerRules.isRedundantApk(null, installed))
    }

    @Test fun aTempFileStillBeingWrittenIsNotSuggested() {
        val now = 10L * 24 * 60 * 60 * 1000
        val hour = 60L * 60 * 1000
        assertFalse(CleanerRules.isStaleTemp("video.mp4.crdownload", modified = now - hour, now = now))
        assertTrue(CleanerRules.isStaleTemp("video.mp4.crdownload", modified = now - 25 * hour, now = now))
        assertFalse(CleanerRules.isStaleTemp("notes.txt", modified = now - 25 * hour, now = now))
    }
}
