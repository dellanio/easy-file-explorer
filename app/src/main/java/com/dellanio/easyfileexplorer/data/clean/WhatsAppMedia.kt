package com.dellanio.easyfileexplorer.data.clean

import com.dellanio.easyfileexplorer.data.trash.TrashStore
import java.io.File

enum class WaType { IMAGES, VIDEOS, AUDIO, VOICE_NOTES, DOCUMENTS, STICKERS, GIFS }

enum class WaAge(val days: Int?) {
    ALL(null), OVER_3_MONTHS(90), OVER_6_MONTHS(180), OVER_1_YEAR(365);
    fun accepts(modified: Long, now: Long) = days == null || now - modified > days * 24L * 60 * 60 * 1000
}

data class WaFile(val path: String, val size: Long, val modified: Long, val type: WaType)
data class WaSummary(val count: Int, val bytes: Long)

/**
 * WhatsApp and WhatsApp Business media, grouped by the folder WhatsApp files each kind in. Backups,
 * databases, statuses and profile photos are never listed.
 */
object WhatsAppMedia {
    // Longest names first, so "Video Notes" is not read as "Video".
    private val FOLDERS = listOf(
        "Animated Gifs" to WaType.GIFS, "Voice Notes" to WaType.VOICE_NOTES, "Video Notes" to WaType.VIDEOS,
        "Documents" to WaType.DOCUMENTS, "Stickers" to WaType.STICKERS, "Images" to WaType.IMAGES,
        "Video" to WaType.VIDEOS, "Audio" to WaType.AUDIO,
    )
    private val APPS = listOf("WhatsApp", "WhatsApp Business")

    /** The kind of a file inside WhatsApp's Media folder, or null when it is not media the user should review. */
    fun typeOf(path: String): WaType? {
        val parts = path.replace('\\', '/').split('/').filter { it.isNotEmpty() }
        if (parts.isEmpty() || parts.last().startsWith(".")) return null
        val media = parts.indexOf("Media").takeIf { it > 0 && parts[it - 1] in APPS } ?: return null
        val app = parts[media - 1]
        val folder = parts.getOrNull(media + 1)?.takeIf { media + 1 < parts.size - 1 } ?: return null
        val kind = folder.removePrefix("$app ").takeIf { folder.startsWith("$app ") } ?: return null
        return FOLDERS.firstOrNull { (name, _) -> kind == name }?.second
    }

    /** WhatsApp's Media folders that exist on a volume (current, Business, and the pre-Android 11 location). */
    fun mediaRoots(volume: File): List<File> = listOf(
        "Android/media/com.whatsapp/WhatsApp/Media",
        "Android/media/com.whatsapp.w4b/WhatsApp Business/Media",
        "WhatsApp/Media",
        "WhatsApp Business/Media",
    ).map { File(volume, it) }.filter { it.isDirectory }

    fun scan(mediaRoots: List<File>, isCancelled: () -> Boolean = { false }): List<WaFile> {
        val out = ArrayList<WaFile>()
        for (root in mediaRoots) {
            for (f in root.walkTopDown().onEnter { !it.name.startsWith(".") && !isCancelled() }) {
                if (!f.isFile) continue
                val type = typeOf(f.path) ?: continue
                out += WaFile(f.path, f.length(), f.lastModified(), type)
            }
        }
        return out
    }

    fun summarize(files: List<WaFile>, age: WaAge, now: Long): Map<WaType, WaSummary> =
        files.filter { age.accepts(it.modified, now) }.groupBy { it.type }
            .mapValues { (_, l) -> WaSummary(l.size, l.sumOf { it.size }) }

    /**
     * Moves the chosen files to the trash of their volume. A file whose size changed since the scan
     * (WhatsApp may still be writing it) or that is gone is skipped. Returns how many were moved.
     */
    fun trash(chosen: List<WaFile>, volumeRoots: List<File>, onProgress: (Int) -> Unit = {}): Int {
        val valid = chosen.map { it to File(it.path) }.filter { (w, f) -> f.isFile && f.length() == w.size }.map { it.second }
        var done = chosen.size - valid.size
        onProgress(done)
        return valid.groupBy { f -> volumeRoots.filter { f.path.startsWith(it.path + File.separator) }.maxByOrNull { it.path.length } }
            .entries.sumOf { (root, group) ->
                val base = done
                val n = if (root == null) 0 else TrashStore(root).trash(group) { onProgress(base + it) }.size
                done = base + group.size
                onProgress(done)
                n
            }
    }
}
