package com.dellanio.easyfileexplorer.data.find

import java.io.File

/** Where downloaded and received files usually land on Android, in the order the Search tab shows them. */
enum class PlaceKind(val paths: List<String>) {
    DOWNLOADS(listOf("Download")), // Chrome, Samsung Internet, Firefox and most apps
    WHATSAPP(listOf("Android/media/com.whatsapp/WhatsApp/Media", "WhatsApp/Media")),
    WHATSAPP_BUSINESS(listOf("Android/media/com.whatsapp.w4b/WhatsApp Business/Media", "WhatsApp Business/Media")),
    TELEGRAM(listOf("Download/Telegram", "Telegram", "Android/media/org.telegram.messenger/Telegram")),
    BLUETOOTH(listOf("Download/Bluetooth", "Bluetooth")),
    SCREENSHOTS(listOf("DCIM/Screenshots", "Pictures/Screenshots")),
    SCREEN_RECORDINGS(listOf("DCIM/Screen recordings", "Movies/Screen recordings", "Movies/ScreenRecords")),
    INSTAGRAM(listOf("Pictures/Instagram", "Movies/Instagram")),
    DOCUMENTS(listOf("Documents")),
    CARD_DOWNLOADS(listOf("Download")),
}

data class Place(val kind: PlaceKind, val folder: File)

object DownloadPlaces {
    /** Known places that exist: the first existing path of each kind on internal storage, then each card's Download. */
    fun existing(internal: File, cards: List<File>): List<Place> {
        val out = ArrayList<Place>()
        for (k in PlaceKind.entries) {
            if (k == PlaceKind.CARD_DOWNLOADS) {
                cards.forEach { c -> File(c, "Download").takeIf { it.isDirectory }?.let { out += Place(k, it) } }
            } else {
                k.paths.map { File(internal, it) }.firstOrNull { it.isDirectory }?.let { out += Place(k, it) }
            }
        }
        return out
    }
}
