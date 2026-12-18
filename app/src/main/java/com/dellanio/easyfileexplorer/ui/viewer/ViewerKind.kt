package com.dellanio.easyfileexplorer.ui.viewer

import com.dellanio.easyfileexplorer.data.fs.Category
import com.dellanio.easyfileexplorer.util.categoryOf
import java.io.File
import java.nio.ByteBuffer
import java.nio.CharBuffer
import java.nio.charset.CodingErrorAction

/** Which built-in viewer opens a file; null means "open with" another app. */
enum class ViewerKind {
    IMAGE, MEDIA, PDF, TEXT;

    companion object {
        private val TEXT_EXT = setOf("txt", "md", "json", "log", "csv", "xml")

        fun of(name: String): ViewerKind? {
            val ext = name.substringAfterLast('.', "").lowercase()
            return when {
                ext == "pdf" -> PDF
                ext in TEXT_EXT -> TEXT
                else -> when (categoryOf(name)) {
                    Category.IMAGE -> IMAGE
                    Category.VIDEO, Category.AUDIO -> MEDIA
                    else -> null
                }
            }
        }
    }
}

data class TextPreview(val text: String, val truncated: Boolean) {
    companion object {
        const val LIMIT = 1_000_000

        /** Up to [limit] bytes of [f] as UTF-8; a character cut by the limit is dropped, bad bytes become "?". */
        fun read(f: File, limit: Int = LIMIT): TextPreview {
            val size = f.length()
            val bytes = f.inputStream().use { input ->
                val buf = ByteArray(minOf(size, limit.toLong()).toInt())
                var n = 0
                while (n < buf.size) { val r = input.read(buf, n, buf.size - n); if (r < 0) break; n += r }
                buf.copyOf(n)
            }
            val decoder = Charsets.UTF_8.newDecoder()
                .onMalformedInput(CodingErrorAction.REPLACE).onUnmappableCharacter(CodingErrorAction.REPLACE).replaceWith("?")
            val out = CharBuffer.allocate(bytes.size)
            val inBuf = ByteBuffer.wrap(bytes)
            decoder.decode(inBuf, out, size <= limit)
            if (size <= limit) decoder.flush(out)
            out.flip()
            return TextPreview(out.toString(), size > limit)
        }
    }
}
