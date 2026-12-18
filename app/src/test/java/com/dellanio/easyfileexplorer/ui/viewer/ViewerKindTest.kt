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
