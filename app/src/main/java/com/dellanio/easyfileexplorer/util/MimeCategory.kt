package com.dellanio.easyfileexplorer.util

import com.dellanio.easyfileexplorer.data.fs.Category

private val IMAGE = setOf("jpg", "jpeg", "png", "gif", "webp", "heic", "heif", "bmp", "dng", "avif", "svg")
private val VIDEO = setOf("mp4", "mkv", "webm", "mov", "avi", "3gp", "m4v", "ts", "wmv")
private val AUDIO = setOf("mp3", "m4a", "aac", "ogg", "opus", "flac", "wav", "amr", "mid", "wma")
private val DOCUMENT = setOf("pdf", "doc", "docx", "xls", "xlsx", "ppt", "pptx", "odt", "ods", "odp",
    "txt", "md", "rtf", "csv", "epub", "json", "xml", "html", "htm")
private val ARCHIVE = setOf("zip", "rar", "7z", "tar", "gz", "tgz", "bz2", "xz", "zst")

/** Category from the file name's extension; "y.tar.gz" counts as an archive. */
fun categoryOf(name: String): Category {
    val ext = name.substringAfterLast('.', "").lowercase()
    if (ext.isEmpty() || ext == name.lowercase()) return Category.OTHER
    return when (ext) {
        in IMAGE -> Category.IMAGE
        in VIDEO -> Category.VIDEO
        in AUDIO -> Category.AUDIO
        in DOCUMENT -> Category.DOCUMENT
        "apk", "apks", "xapk" -> Category.APK
        in ARCHIVE -> Category.ARCHIVE
        else -> Category.OTHER
    }
}

/** Category from a MediaStore MIME type, falling back to the name when the MIME is missing or generic. */
fun categoryOf(name: String, mime: String?): Category {
    val m = mime?.lowercase().orEmpty()
    return when {
        m.startsWith("image/") -> Category.IMAGE
        m.startsWith("video/") -> Category.VIDEO
        m.startsWith("audio/") -> Category.AUDIO
        m == "application/vnd.android.package-archive" -> Category.APK
        m == "application/zip" || m == "application/x-7z-compressed" || m == "application/x-rar-compressed" ||
            m == "application/gzip" || m == "application/x-tar" -> Category.ARCHIVE
        m == "application/pdf" || m.startsWith("text/") || m.contains("document") || m.contains("msword") ||
            m.contains("spreadsheet") || m.contains("presentation") || m.contains("ms-excel") || m.contains("ms-powerpoint") -> Category.DOCUMENT
        else -> categoryOf(name)
    }
}
