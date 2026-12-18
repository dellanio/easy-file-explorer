package com.dellanio.easyfileexplorer.ui.viewer

import com.dellanio.easyfileexplorer.data.fs.Category
import com.dellanio.easyfileexplorer.util.categoryOf
import java.io.File
import kotlin.math.roundToInt
import java.nio.ByteBuffer
import java.nio.CharBuffer
import java.nio.charset.CodingErrorAction

/** Which built-in viewer opens a file; null means "open with" another app. */
enum class ViewerKind {
    IMAGE, MEDIA, PDF, TEXT;

    companion object {
        private val TEXT_EXT = setOf("txt", "md", "json", "log", "csv", "xml")
        // Formats Media3 cannot play (Windows Media, MIDI) and ".ts", which is usually TypeScript source.
        private val NOT_PLAYABLE = setOf("wmv", "wma", "mid", "ts")

        fun of(name: String): ViewerKind? {
            val ext = name.substringAfterLast('.', "").lowercase()
            return when {
                ext == "pdf" -> PDF
                ext in TEXT_EXT -> TEXT
                ext in NOT_PLAYABLE -> null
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

        /**
         * Splits [text] into pieces of at most [maxChars], cutting after a line break when there is one, so a
         * minified one-line file never becomes a single block too tall to lay out. Joined back, the pieces
         * are the original text.
         */
        fun chunks(text: String, maxChars: Int = 4_000): List<String> {
            val out = ArrayList<String>()
            var start = 0
            while (start < text.length) {
                if (text.length - start <= maxChars) { out += text.substring(start); break }
                val nl = text.lastIndexOf('\n', start + maxChars - 1)
                var end = if (nl >= start) nl + 1 else start + maxChars
                if (end - start > 1 && Character.isHighSurrogate(text[end - 1])) end--
                out += text.substring(start, end)
                start = end
            }
            return out
        }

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

/** Size of the bitmap a PDF page is drawn into: the screen width, scaled down so it stays in memory. */
object PdfSizing {
    const val MAX_SIDE = 4096
    const val MAX_PIXELS = 4_000_000L // about 16 MB in ARGB_8888
    /** For the one page being zoomed: about 48 MB, still under Android's limit for drawing a bitmap. */
    const val MAX_PIXELS_ZOOMED = 12_000_000L

    fun bitmapSize(targetWidth: Int, pageWidth: Int, pageHeight: Int, maxPixels: Long = MAX_PIXELS): Pair<Int, Int> {
        val w = targetWidth.coerceAtLeast(1)
        val h = (w.toLong() * pageHeight.coerceAtLeast(1) / pageWidth.coerceAtLeast(1)).toInt().coerceAtLeast(1)
        val scale = minOf(1.0, MAX_SIDE.toDouble() / w, MAX_SIDE.toDouble() / h, kotlin.math.sqrt(maxPixels.toDouble() / (w.toLong() * h)))
        if (scale >= 1.0) return w to h
        return (w * scale).roundToInt().coerceAtLeast(1) to (h * scale).roundToInt().coerceAtLeast(1)
    }
}
