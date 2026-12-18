package com.dellanio.easyfileexplorer.data.apps

import com.dellanio.easyfileexplorer.data.fs.SearchIndex
import java.io.File

data class AppSizes(val app: Long, val data: Long, val cache: Long) {
    val total: Long get() = app + data + cache
}

/** One installed app. [sizes] is null without usage access; [splitCount] counts extra APKs beside base.apk. */
data class AppInfo(
    val packageName: String,
    val label: String,
    val versionName: String?,
    val system: Boolean,
    val apkPath: String,
    val splitCount: Int,
    val sizes: AppSizes?,
)

object AppList {
    /** User apps (and system apps when asked), largest first; alphabetical when sizes are unknown. */
    fun arrange(apps: List<AppInfo>, showSystem: Boolean): List<AppInfo> {
        val byName = compareBy<AppInfo> { SearchIndex.fold(it.label) }
        return apps.filter { showSystem || !it.system }
            .sortedWith(compareByDescending<AppInfo> { it.sizes?.total ?: -1L }.then(byName))
    }

    private val UNSAFE = Regex("[\\\\/:*?\"<>|\\p{Cntrl}]")

    /** "Label_version.apk" with characters no file system accepts replaced by "_". */
    fun exportName(label: String, version: String?): String {
        val name = label.trim().replace(UNSAFE, "_").ifEmpty { "app" }
        val v = version?.trim()?.replace(UNSAFE, "_")?.ifEmpty { null } ?: "unknown"
        return "${name}_$v.apk"
    }

    /** [name] in [dir], or "name (1).apk", "name (2).apk"… when it is taken. */
    fun target(dir: File, name: String): File {
        var f = File(dir, name)
        var i = 1
        while (f.exists()) { f = File(dir, "${name.substringBeforeLast('.')} ($i).${name.substringAfterLast('.')}"); i++ }
        return f
    }

    /** Copies [src] to [dst] through a ".part" file renamed at the end, so a failed copy leaves nothing behind. */
    fun copySafely(src: File, dst: File): Boolean {
        val part = File(dst.parentFile, dst.name + ".part")
        return try {
            src.inputStream().use { i -> part.outputStream().use { o -> i.copyTo(o) } }
            part.renameTo(dst).also { if (!it) part.delete() }
        } catch (e: java.io.IOException) {
            part.delete()
            false
        }
    }
}
