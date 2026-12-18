package com.dellanio.easyfileexplorer.ui.viewer

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class ViewerKindTest {
    @get:Rule val tmp = TemporaryFolder()

    @Test fun kindFromName() {
        assertEquals(ViewerKind.IMAGE, ViewerKind.of("a.JPG"))
        assertEquals(ViewerKind.MEDIA, ViewerKind.of("clip.mp4"))
        assertEquals(ViewerKind.MEDIA, ViewerKind.of("PTT-1.opus"))
        assertEquals(ViewerKind.PDF, ViewerKind.of("Report.PDF"))
        listOf("n.txt", "r.md", "d.json", "x.log", "t.csv", "m.xml").forEach { assertEquals(it, ViewerKind.TEXT, ViewerKind.of(it)) }
        assertNull(ViewerKind.of("doc.docx"))
        assertNull(ViewerKind.of("app.apk"))
        assertNull(ViewerKind.of("noext"))
    }

    @Test fun smallTextIsReadWhole() {
        val f = tmp.newFile("a.txt").apply { writeText("olá\nmundo") }
        val t = TextPreview.read(f, limit = 1_000)
        assertEquals("olá\nmundo", t.text)
        assertFalse(t.truncated)
    }

    @Test fun largeTextIsCutAtTheLimitWithoutBreakingACharacter() {
        val f = tmp.newFile("b.txt").apply { writeText("é".repeat(10)) } // 20 bytes
        val t = TextPreview.read(f, limit = 5)
        assertEquals("éé", t.text)
        assertTrue(t.truncated)
    }
}

class ViewerLimitsTest {
    @Test fun formatsTheBuiltInPlayerCannotPlayGoToOpenWith() {
        listOf("a.wmv", "a.wma", "a.mid", "index.ts").forEach { assertNull(it, ViewerKind.of(it)) }
        assertEquals(ViewerKind.MEDIA, ViewerKind.of("a.mkv"))
    }

    @Test fun textIsChunkedSoNoBlockIsHuge() {
        val oneLongLine = "x".repeat(20_000)
        val chunks = TextPreview.chunks(oneLongLine, maxChars = 4_000)
        assertEquals(5, chunks.size)
        assertTrue(chunks.all { it.length <= 4_000 })
        assertEquals(oneLongLine, chunks.joinToString(""))
    }

    @Test fun shortLinesStayTogetherAndKeepTheirBreaks() {
        val text = (1..10).joinToString("\n") { "line $it" }
        val chunks = TextPreview.chunks(text, maxChars = 30)
        assertTrue(chunks.all { it.length <= 30 })
        assertEquals(text, chunks.joinToString(""))
    }

    @Test fun pdfPageBitmapStaysWithinBudget() {
        assertEquals(1080 to 1528, PdfSizing.bitmapSize(1080, 595, 842))   // A4 fits: 1080 * 842 / 595 = 1528.3
        val (w, h) = PdfSizing.bitmapSize(1080, 100, 4000)                   // receipt 1:40
        assertTrue(h <= PdfSizing.MAX_SIDE && w.toLong() * h <= PdfSizing.MAX_PIXELS)
        assertEquals(4096, h)
    }

    @Test fun zoomedPageMayUseTheLargerBudget() {
        val (w, h) = PdfSizing.bitmapSize(2880, 595, 842, PdfSizing.MAX_PIXELS_ZOOMED)
        assertEquals(2880 to 4075, w to h)
        assertTrue(w.toLong() * h <= PdfSizing.MAX_PIXELS_ZOOMED)
        assertTrue(PdfSizing.bitmapSize(2880, 595, 842).let { (a, b) -> a.toLong() * b <= PdfSizing.MAX_PIXELS })
    }
}
