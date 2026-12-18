package com.dellanio.easyfileexplorer.data.fs

import java.io.File
import java.io.IOException
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream

/** ZIP create and extract with java.util.zip; extraction refuses entries that escape the target folder. */
class ZipOps(private val bufferSize: Int = 256 * 1024) {

    fun zip(sources: List<File>, target: File, progress: (Progress) -> Unit, isCancelled: () -> Boolean = { false }): OpResult {
        sources.firstOrNull { !it.exists() }?.let { return OpResult.Failed(FailReason.SOURCE_MISSING, it.path) }
        val part = File(target.parentFile, ".${target.name}.part")
        val total = sources.sumOf { s -> s.walkTopDown().filter { it.isFile }.sumOf { it.length() } }
        var done = 0L
        var count = 0
        return try {
            ZipOutputStream(part.outputStream().buffered()).use { z ->
                val buf = ByteArray(bufferSize)
                for (s in sources) {
                    val base = s.parentFile ?: s
                    s.walkTopDown().forEach { f ->
                        val rel = f.relativeTo(base).invariantSeparatorsPath
                        if (f.isDirectory) {
                            z.putNextEntry(ZipEntry("$rel/")); z.closeEntry()
                        } else {
                            z.putNextEntry(ZipEntry(rel).apply { time = f.lastModified() })
                            f.inputStream().use { input ->
                                while (true) {
                                    val n = input.read(buf); if (n < 0) break
                                    z.write(buf, 0, n); done += n
                                    progress(Progress(done, total, f.name))
                                    if (isCancelled()) throw CancellationException()
                                }
                            }
                            z.closeEntry(); count++
                        }
                    }
                }
            }
            if (target.exists()) target.delete()
            if (!part.renameTo(target)) throw IOException("rename failed")
            OpResult.Done(count, 0)
        } catch (_: CancellationException) {
            part.delete(); OpResult.Cancelled
        } catch (e: IOException) {
            part.delete(); OpResult.Failed(FailReason.IO_ERROR, e.message)
        }
    }

    fun unzip(zip: File, destDir: File, onConflict: (File) -> Resolution, progress: (Progress) -> Unit, isCancelled: () -> Boolean = { false }): OpResult {
        if (!zip.isFile) return OpResult.Failed(FailReason.SOURCE_MISSING, zip.path)
        val root = destDir.canonicalFile
        return try {
            ZipFile(zip).use { zf ->
                val entries = zf.entries().toList()
                // Check every entry before writing anything.
                if (entries.any { e -> !isInside(File(root, e.name), root) }) return OpResult.Failed(FailReason.UNSAFE_ARCHIVE, zip.path)
                val total = entries.sumOf { it.size.coerceAtLeast(0) }
                var done = 0L; var count = 0; var skipped = 0
                val buf = ByteArray(bufferSize)
                for (e in entries) {
                    val out = File(root, e.name)
                    if (e.isDirectory) { out.mkdirs(); continue }
                    out.parentFile?.mkdirs()
                    var t = out
                    if (out.exists()) {
                        when (onConflict(out)) {
                            Resolution.SKIP -> { skipped++; continue }
                            Resolution.KEEP_BOTH -> t = File(out.parentFile, uniqueName(out.parentFile!!, out.name))
                            Resolution.REPLACE -> Unit
                        }
                    }
                    val part = File(t.parentFile, ".${t.name}.part")
                    try {
                        zf.getInputStream(e).use { input ->
                            part.outputStream().use { o ->
                                while (true) {
                                    val n = input.read(buf); if (n < 0) break
                                    o.write(buf, 0, n); done += n
                                    progress(Progress(done, total, t.name))
                                    if (isCancelled()) throw CancellationException()
                                }
                            }
                        }
                        if (t.exists()) t.delete()
                        if (!part.renameTo(t)) throw IOException("rename failed")
                    } catch (x: Throwable) { part.delete(); throw x }
                    count++
                }
                OpResult.Done(count, skipped)
            }
        } catch (_: CancellationException) {
            OpResult.Cancelled
        } catch (e: IOException) {
            OpResult.Failed(FailReason.IO_ERROR, e.message)
        }
    }

    private class CancellationException : RuntimeException()
}
