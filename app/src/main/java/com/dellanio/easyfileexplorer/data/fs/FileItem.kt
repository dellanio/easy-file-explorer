package com.dellanio.easyfileexplorer.data.fs

enum class Category { IMAGE, VIDEO, AUDIO, DOCUMENT, APK, ARCHIVE, OTHER, FOLDER }

data class FileItem(
    val path: String,
    val name: String,
    val isDir: Boolean,
    val size: Long,
    val modified: Long,
    val childCount: Int?,
    val hidden: Boolean,
    val readable: Boolean,
    val category: Category,
)

sealed interface ListResult {
    data class Ok(val items: List<FileItem>) : ListResult
    data object Locked : ListResult
    data object Missing : ListResult
}
