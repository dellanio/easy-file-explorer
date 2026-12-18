package com.dellanio.easyfileexplorer.data.find

/** Other apps' trash and recycle bins (Gallery, Files, desktop file managers), left out of search. */
object SearchNoise {
    private val TRASH_FOLDER = Regex("^\\.(trash|trashed|recycle|recyclebin|recycle bin)(-.*)?$", RegexOption.IGNORE_CASE)

    fun isTrash(path: String): Boolean {
        val parts = path.replace('\\', '/').split('/').filter { it.isNotEmpty() }
        if (parts.isEmpty()) return false
        // Android's own trash renames files to ".trashed-<expiry>-<name>".
        if (parts.last().startsWith(".trashed-", ignoreCase = true)) return true
        return parts.dropLast(1).any { TRASH_FOLDER.matches(it) }
    }
}
