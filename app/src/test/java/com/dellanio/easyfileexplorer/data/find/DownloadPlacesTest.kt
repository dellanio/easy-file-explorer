package com.dellanio.easyfileexplorer.data.find

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class DownloadPlacesTest {
    @get:Rule val tmp = TemporaryFolder()

    @Test fun onlyFoldersThatExistInKnownOrder() {
        val internal = tmp.newFolder("internal")
        listOf("Download", "Android/media/com.whatsapp/WhatsApp/Media", "DCIM/Screenshots", "Download/Telegram").forEach { File(internal, it).mkdirs() }
        val places = DownloadPlaces.existing(internal, emptyList())
        assertEquals(listOf(PlaceKind.DOWNLOADS, PlaceKind.WHATSAPP, PlaceKind.TELEGRAM, PlaceKind.SCREENSHOTS), places.map { it.kind })
        assertEquals(File(internal, "Download"), places[0].folder)
    }

    @Test fun telegramInEitherFolderAppearsOnce() {
        val internal = tmp.newFolder("internal")
        File(internal, "Telegram").mkdirs(); File(internal, "Download/Telegram").mkdirs()
        val places = DownloadPlaces.existing(internal, emptyList())
        assertEquals(1, places.count { it.kind == PlaceKind.TELEGRAM })
    }

    @Test fun cardDownloadFolderIsIncluded() {
        val internal = tmp.newFolder("internal")
        val card = tmp.newFolder("card"); File(card, "Download").mkdirs()
        val places = DownloadPlaces.existing(internal, listOf(card))
        assertTrue(places.any { it.kind == PlaceKind.CARD_DOWNLOADS && it.folder == File(card, "Download") })
    }

    @Test fun nothingWhenNoKnownFolder() {
        assertEquals(emptyList<Place>(), DownloadPlaces.existing(tmp.newFolder("empty"), emptyList()))
    }
}
