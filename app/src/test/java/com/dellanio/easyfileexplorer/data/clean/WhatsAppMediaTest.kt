package com.dellanio.easyfileexplorer.data.clean

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class WhatsAppMediaTest {
    @get:Rule val tmp = TemporaryFolder()
    private val day = 24L * 60 * 60 * 1000
    private val now = 1_000 * day
    private val wa = "/s/Android/media/com.whatsapp/WhatsApp/Media"

    @Test fun typeComesFromTheMediaFolder() {
        assertEquals(WaType.IMAGES, WhatsAppMedia.typeOf("$wa/WhatsApp Images/IMG-1.jpg"))
        assertEquals(WaType.IMAGES, WhatsAppMedia.typeOf("$wa/WhatsApp Images/Sent/IMG-2.jpg"))
        assertEquals(WaType.VIDEOS, WhatsAppMedia.typeOf("$wa/WhatsApp Video/VID-1.mp4"))
        assertEquals(WaType.VIDEOS, WhatsAppMedia.typeOf("$wa/WhatsApp Video Notes/202650/x.mp4"))
        assertEquals(WaType.VOICE_NOTES, WhatsAppMedia.typeOf("$wa/WhatsApp Voice Notes/202650/PTT-1.opus"))
        assertEquals(WaType.AUDIO, WhatsAppMedia.typeOf("$wa/WhatsApp Audio/AUD-1.mp3"))
        assertEquals(WaType.DOCUMENTS, WhatsAppMedia.typeOf("$wa/WhatsApp Documents/a.pdf"))
        assertEquals(WaType.STICKERS, WhatsAppMedia.typeOf("$wa/WhatsApp Stickers/s.webp"))
        assertEquals(WaType.GIFS, WhatsAppMedia.typeOf("$wa/WhatsApp Animated Gifs/g.mp4"))
        assertEquals(WaType.IMAGES, WhatsAppMedia.typeOf("/s/Android/media/com.whatsapp.w4b/WhatsApp Business/Media/WhatsApp Business Images/b.jpg"))
        assertEquals(WaType.DOCUMENTS, WhatsAppMedia.typeOf("/s/WhatsApp/Media/WhatsApp Documents/old.pdf"))
    }

    @Test fun statusesHiddenFilesAndUnknownFoldersAreLeftOut() {
        assertNull(WhatsAppMedia.typeOf("$wa/.Statuses/x.jpg"))
        assertNull(WhatsAppMedia.typeOf("$wa/WhatsApp Images/.nomedia"))
        assertNull(WhatsAppMedia.typeOf("$wa/WhatsApp Profile Photos/p.jpg"))
        assertNull(WhatsAppMedia.typeOf("/s/Android/media/com.whatsapp/WhatsApp/Databases/msgstore.db.crypt14"))
    }

    @Test fun scanFindsMediaUnderEveryRootAndSummaryHonoursAge() {
        val vol = tmp.newFolder("vol")
        fun f(rel: String, bytes: Int, ageDays: Int) = File(vol, rel).apply { parentFile!!.mkdirs(); writeBytes(ByteArray(bytes)); setLastModified(now - ageDays * day) }
        f("Android/media/com.whatsapp/WhatsApp/Media/WhatsApp Images/a.jpg", 10, 10)
        f("Android/media/com.whatsapp/WhatsApp/Media/WhatsApp Images/Sent/b.jpg", 20, 200)
        f("Android/media/com.whatsapp/WhatsApp/Media/WhatsApp Video/v.mp4", 300, 400)
        f("Android/media/com.whatsapp/WhatsApp/Media/.Statuses/s.jpg", 5, 1)
        f("Android/media/com.whatsapp.w4b/WhatsApp Business/Media/WhatsApp Business Documents/d.pdf", 7, 100)
        val files = WhatsAppMedia.scan(WhatsAppMedia.mediaRoots(vol))
        assertEquals(4, files.size)
        val all = WhatsAppMedia.summarize(files, WaAge.ALL, now)
        assertEquals(WaSummary(2, 30), all[WaType.IMAGES])
        assertEquals(WaSummary(1, 300), all[WaType.VIDEOS])
        assertEquals(WaSummary(1, 7), all[WaType.DOCUMENTS])
        val old = WhatsAppMedia.summarize(files, WaAge.OVER_6_MONTHS, now)
        assertEquals(WaSummary(1, 20), old[WaType.IMAGES])
        assertEquals(WaSummary(1, 300), old[WaType.VIDEOS])
        assertNull(old[WaType.DOCUMENTS])
    }

    @Test fun ageThresholds() {
        assertTrue(WaAge.OVER_3_MONTHS.accepts(now - 91 * day, now))
        assertFalse(WaAge.OVER_3_MONTHS.accepts(now - 89 * day, now))
        assertTrue(WaAge.OVER_1_YEAR.accepts(now - 366 * day, now))
    }

    @Test fun onlyUnchangedFilesGoToTheTrash() {
        val vol = tmp.newFolder("vol2")
        val dir = File(vol, "Android/media/com.whatsapp/WhatsApp/Media/WhatsApp Video").apply { mkdirs() }
        val keep = File(dir, "a.mp4").apply { writeBytes(ByteArray(10)) }
        val grown = File(dir, "b.mp4").apply { writeBytes(ByteArray(10)) }
        val files = WhatsAppMedia.scan(WhatsAppMedia.mediaRoots(vol))
        grown.appendBytes(ByteArray(5))
        val n = WhatsAppMedia.trash(files, listOf(vol))
        assertEquals(1, n)
        assertFalse(keep.exists())
        assertTrue(grown.exists())
    }
}
