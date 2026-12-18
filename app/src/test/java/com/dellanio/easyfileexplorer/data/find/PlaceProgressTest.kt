package com.dellanio.easyfileexplorer.data.find

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.io.File

class PlaceProgressTest {
    private val download = Place(PlaceKind.DOWNLOADS, File("/s/Download"))
    private val whatsapp = Place(PlaceKind.WHATSAPP, File("/s/WhatsApp/Media"))

    @Test fun placesAreListedBeforeTheyAreCounted() {
        val shown = listOf(download, whatsapp).uncounted()
        assertEquals(listOf(download, whatsapp), shown.map { it.place })
        shown.forEach { assertNull(it.files) }
    }

    @Test fun aCountReplacesOnlyItsOwnPlaceAndKeepsOrder() {
        val shown = listOf(download, whatsapp).uncounted().withCounted(PlaceInfo(whatsapp, 44562, 7L))
        assertEquals(listOf(download, whatsapp), shown.map { it.place })
        assertNull(shown[0].files)
        assertEquals(44562, shown[1].files)
        assertEquals(7L, shown[1].newest)
    }
}
