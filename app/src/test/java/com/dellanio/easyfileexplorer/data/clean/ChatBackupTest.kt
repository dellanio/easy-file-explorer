package com.dellanio.easyfileexplorer.data.clean

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ChatBackupTest {
    private val wa = "/s/Android/media/com.whatsapp/WhatsApp/Databases"

    @Test fun recognisesWhatsAppAndBusinessBackups() {
        assertEquals("WhatsApp", CleanerRules.chatBackupApp("$wa/msgstore.db.crypt14"))
        assertEquals("WhatsApp Business", CleanerRules.chatBackupApp("/s/Android/media/com.whatsapp.w4b/WhatsApp Business/Databases/msgstore-2026-12-01.1.db.crypt14"))
        assertEquals("WhatsApp", CleanerRules.chatBackupApp("/s/WhatsApp/Databases/msgstore.db.crypt12"))
    }

    @Test fun otherLargeFilesAreNotBackups() {
        assertNull(CleanerRules.chatBackupApp("/s/Download/movie.mp4"))
        assertNull(CleanerRules.chatBackupApp("$wa/notes.txt"))
    }

    @Test fun newestBackupOfEachAppIsKeptAndAllAreLabelled() {
        val old = Candidate("$wa/msgstore-2026-12-01.1.db.crypt14", 850, CleanGroup.LARGE_FILES, modified = 1)
        val newest = Candidate("$wa/msgstore.db.crypt14", 920, CleanGroup.LARGE_FILES, modified = 9)
        val mid = Candidate("$wa/msgstore-2026-12-05.1.db.crypt14", 858, CleanGroup.LARGE_FILES, modified = 5)
        val movie = Candidate("/s/Download/movie.mp4", 4000, CleanGroup.LARGE_FILES, modified = 10)
        val out = CleanerRules.protectNewestChatBackups(listOf(old, newest, mid, movie)).associateBy { it.path }
        assertTrue(out.getValue(newest.path).keep)
        assertFalse(out.getValue(old.path).keep)
        assertFalse(out.getValue(mid.path).keep)
        listOf(old, newest, mid).forEach { assertEquals("WhatsApp", out.getValue(it.path).reason) }
        assertEquals(movie, out.getValue(movie.path))
    }
}
