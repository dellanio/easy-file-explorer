package com.dellanio.easyfileexplorer.data.clean

import kotlinx.serialization.Serializable
import java.io.File

enum class CleanGroup { LARGE_FILES, DUPLICATES, INSTALLED_APKS, OLD_DOWNLOADS, EMPTY_FOLDERS, THUMBNAILS, TEMP_FILES }

/** One thing the cleaner suggests. [keep] marks the copy of a duplicate set that is not selected by default. */
@Serializable
data class Candidate(
    val path: String,
    val size: Long,
    val group: CleanGroup,
    val reason: String? = null,
    val duplicateSetId: String? = null,
    val keep: Boolean = false,
    val modified: Long = 0,
)

data class ApkInfo(val packageName: String, val versionCode: Long)

interface InstalledPackages { fun versionOf(pkg: String): Long? }

/** The cleaner's rules, kept pure so each boundary is tested. */
object CleanerRules {
    const val LARGE_BYTES = 100_000_000L
    const val OLD_DOWNLOAD_DAYS = 90
    private const val DAY_MS = 24L * 60 * 60 * 1000
    private val TEMP = Regex(".*\\.(tmp|part|crdownload)$", RegexOption.IGNORE_CASE)

    fun isLarge(size: Long) = size >= LARGE_BYTES

    /** True for files under "<volume>/Download/" last modified more than 90 whole days ago. */
    fun isOldDownload(path: String, volumeRoot: String, modified: Long, now: Long): Boolean {
        val p = path.replace('\\', '/'); val r = volumeRoot.replace('\\', '/').trimEnd('/')
        return p.startsWith("$r/Download/") && now - modified > OLD_DOWNLOAD_DAYS * DAY_MS + DAY_MS - 1
    }

    fun isTemp(name: String) = TEMP.matches(name)

    /** A temporary file untouched for a day: a download or copy still in progress is left alone. */
    fun isStaleTemp(name: String, modified: Long, now: Long) = isTemp(name) && now - modified >= DAY_MS

    private val CHAT_BACKUP = Regex("(?:^|/)(WhatsApp Business|WhatsApp)/Databases/[^/]*\\.crypt\\d+$")

    /** "WhatsApp" or "WhatsApp Business" for a chat backup in that app's Databases folder, else null. */
    fun chatBackupApp(path: String): String? = CHAT_BACKUP.find(path.replace('\\', '/'))?.groupValues?.get(1)

    /**
     * Labels chat backups with their app (in [Candidate.reason]) and keeps the newest one of each app,
     * so it cannot be selected: it is the copy that restores the conversations.
     */
    fun protectNewestChatBackups(list: List<Candidate>): List<Candidate> {
        val app = list.associate { it.path to chatBackupApp(it.path) }
        val newest = list.filter { app[it.path] != null }.groupBy { app[it.path] }.values.map { g -> g.maxBy { it.modified }.path }.toSet()
        return list.map { c -> app[c.path]?.let { c.copy(reason = it, keep = c.path in newest) } ?: c }
    }

    fun isThumbnailDir(name: String) = name == ".thumbnails"

    fun isRedundantApk(info: ApkInfo?, installed: InstalledPackages): Boolean {
        info ?: return false
        val have = installed.versionOf(info.packageName) ?: return false
        return have >= info.versionCode
    }

    /**
     * Folders with no file at any depth, reported at their top-most level, never [root] itself.
     * Skips the trash and the Android folder (apps recreate their empty folders there).
     */
    fun emptyFolders(root: File, listDir: (File) -> Array<File>? = { it.listFiles() }): List<File> {
        val hasFile = HashMap<String, Boolean>()
        val order = ArrayList<File>()
        val stack = ArrayDeque<File>().apply { add(root) }
        while (stack.isNotEmpty()) {
            val d = stack.removeLast()
            order += d
            listDir(d)?.forEach { c ->
                if (c.isDirectory) { if (!(d == root && (c.name == ".EasyTrash" || c.name == "Android"))) stack.add(c) }
                else hasFile[d.path] = true
            } ?: run { hasFile[d.path] = true } // unreadable: treat as not empty
        }
        // Children were visited after parents: walk back so every child is final before its parent.
        for (d in order.asReversed()) if (hasFile[d.path] == true) d.parentFile?.let { hasFile[it.path] = true }
        val out = ArrayList<File>()
        for (d in order) {
            if (d == root || hasFile[d.path] == true) continue
            val parent = d.parentFile
            if (parent == root || hasFile[parent?.path] == true) out += d
        }
        return out
    }
}
