package com.dellanio.easyfileexplorer.data.clean

import java.io.File
import java.security.MessageDigest

/**
 * Finds files with identical content: same size, then same SHA-256 of the first 64 KB, then same full
 * SHA-256. Files under 1 KB are ignored. Each set is ordered oldest first (the copy kept by default).
 */
class DuplicateFinder(private val minBytes: Long = 1024, private val headBytes: Int = 64 * 1024) {
    fun find(files: List<File>, isCancelled: () -> Boolean = { false }): List<List<File>> =
        files.filter { it.isFile && it.length() >= minBytes }
            .groupBy { it.length() }.values.filter { it.size > 1 }
            .flatMap { sameSize -> sameSize.groupBy { if (isCancelled()) "" else hash(it, headBytes.toLong()) }.values.filter { it.size > 1 } }
            .flatMap { sameHead ->
                if (sameHead[0].length() <= headBytes) listOf(sameHead)
                else sameHead.groupBy { hash(it, Long.MAX_VALUE) }.values.filter { it.size > 1 }
            }
            .map { set -> set.sortedWith(compareBy<File> { it.lastModified() }.thenBy { it.path }) }

    private fun hash(f: File, limit: Long): String = runCatching {
        val md = MessageDigest.getInstance("SHA-256")
        f.inputStream().use { input ->
            val buf = ByteArray(64 * 1024); var left = limit
            while (left > 0) {
                val n = input.read(buf, 0, minOf(buf.size.toLong(), left).toInt()); if (n < 0) break
                md.update(buf, 0, n); left -= n
            }
        }
        md.digest().joinToString("") { "%02x".format(it) }
    }.getOrElse { "unreadable:${f.path}" }
}
