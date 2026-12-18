package com.dellanio.easyfileexplorer.data.fs

import com.dellanio.easyfileexplorer.util.categoryOf
import java.io.File

class FileLister {
    fun list(dir: File, sort: SortOrder, showHidden: Boolean): ListResult {
        if (!dir.exists()) return ListResult.Missing
        val children = dir.listFiles() ?: return ListResult.Locked
        // Android 11+ hides other apps' Android/data and Android/obb: they list as empty, not as denied.
        if (children.isEmpty() && isAppPrivate(dir)) return ListResult.Locked
        val items = children.asSequence()
            .filter { showHidden || !it.name.startsWith(".") }
            .map { toItem(it) }
            .toList()
        return ListResult.Ok(sorted(items, sort))
    }

    private fun isAppPrivate(dir: File) = (dir.name == "data" || dir.name == "obb") && dir.parentFile?.name == "Android"

    fun toItem(f: File): FileItem {
        val isDir = f.isDirectory
        return FileItem(
            path = f.absolutePath,
            name = f.name,
            isDir = isDir,
            size = if (isDir) 0L else f.length(),
            modified = f.lastModified(),
            childCount = if (isDir) f.list()?.size else null,
            hidden = f.name.startsWith("."),
            readable = f.canRead(),
            category = if (isDir) Category.FOLDER else categoryOf(f.name),
        )
    }

    fun sorted(items: List<FileItem>, sort: SortOrder): List<FileItem> {
        val byName = Comparator<FileItem> { a, b -> NaturalOrder.compare(a.name, b.name) }
        val key: Comparator<FileItem> = when (sort.key) {
            SortKey.NAME -> byName
            SortKey.SIZE -> compareBy<FileItem> { it.size }.then(byName)
            SortKey.DATE -> compareBy<FileItem> { it.modified }.then(byName)
            SortKey.TYPE -> compareBy<FileItem> { it.name.substringAfterLast('.', "").lowercase() }.then(byName)
        }
        val directed = if (sort.ascending) key else key.reversed()
        // Folders always first, whatever the direction.
        return items.sortedWith(compareBy<FileItem> { !it.isDir }.then(directed))
    }
}
