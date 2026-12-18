package com.dellanio.easyfileexplorer.data.fs

import java.io.File

enum class Resolution { REPLACE, KEEP_BOTH, SKIP }

enum class FailReason { SOURCE_MISSING, INTO_ITSELF, NAME_EXISTS, INVALID_NAME, IO_ERROR, UNSAFE_ARCHIVE }

data class Progress(val bytesDone: Long, val bytesTotal: Long, val currentName: String)

sealed interface OpResult {
    data class Done(val processed: Int, val skipped: Int) : OpResult
    data object Cancelled : OpResult
    data class Failed(val reason: FailReason, val path: String? = null) : OpResult
}

class OpFailure(val reason: FailReason, message: String) : Exception(message)

private val NUMBERED = Regex("^(.*) \\((\\d+)\\)$")

/** "a.txt" -> "a (1).txt", "folder" -> "folder (1)", counting up until the name is free in [dir]. */
fun uniqueName(dir: File, name: String): String {
    if (!File(dir, name).exists()) return name
    val dot = name.lastIndexOf('.')
    val hasExt = dot > 0 && !File(dir, name).isDirectory
    val stem = if (hasExt) name.substring(0, dot) else name
    val ext = if (hasExt) name.substring(dot) else ""
    val base = NUMBERED.matchEntire(stem)?.groupValues?.get(1) ?: stem
    var n = 1
    while (File(dir, "$base ($n)$ext").exists()) n++
    return "$base ($n)$ext"
}

internal fun isInside(child: File, parent: File): Boolean {
    val c = child.canonicalPath
    val p = parent.canonicalPath
    return c == p || c.startsWith(p + File.separator)
}

internal fun validName(name: String): Boolean =
    name.isNotBlank() && name != "." && name != ".." && name.none { it == '/' || it == '\u0000' } && name.length <= 255
