package com.dellanio.easyfileexplorer.data.find

/**
 * Files apps write for themselves (chat backups, sticker thumbnails, hidden folders) that would bury real
 * downloads in "Recently added".
 */
object RecentNoise {
    private val APP_DATA = setOf("Backups", "Databases")

    fun isNoise(path: String): Boolean {
        val parts = path.replace('\\', '/').split('/').filter { it.isNotEmpty() }
        val folders = parts.dropLast(1)
        if (folders.any { it.startsWith(".") }) return true
        // Backups/ and Databases/ count only inside an app's media folder, not the user's own folders.
        val media = folders.indexOf("media").takeIf { it > 0 && folders[it - 1] == "Android" } ?: return false
        return folders.drop(media + 1).any { it in APP_DATA }
    }
}
