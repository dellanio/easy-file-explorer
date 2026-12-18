package com.dellanio.easyfileexplorer.data.find

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RecentNoiseTest {
    private val wa = "/storage/emulated/0/Android/media/com.whatsapp/WhatsApp"

    @Test fun appBackupsAndHiddenFoldersAreNoise() {
        assertTrue(RecentNoise.isNoise("$wa/Backups/chatsettingsbackup.db.crypt14"))
        assertTrue(RecentNoise.isNoise("$wa/Databases/msgstore.db.crypt14"))
        assertTrue(RecentNoise.isNoise("$wa/.StickerThumbs/abc.webp"))
        assertTrue(RecentNoise.isNoise("$wa/Media/.Statuses/x.jpg"))
    }

    @Test fun realDownloadsAndMediaAreKept() {
        assertFalse(RecentNoise.isNoise("/storage/emulated/0/Download/report.pdf"))
        assertFalse(RecentNoise.isNoise("$wa/Media/WhatsApp Images/IMG-1.jpg"))
        assertFalse(RecentNoise.isNoise("/storage/emulated/0/Backups/my-notes.txt"))
    }
}
