package com.dellanio.easyfileexplorer.data.fs

import java.io.File
import java.io.IOException

/**
 * Copy, move, rename and create on plain java.io.File. Files are written to a hidden ".part" sibling
 * and renamed at the end, so a cancelled or failed copy never leaves a truncated file behind.
 */
class FileOps(private val bufferSize: Int = 256 * 1024) {

    private class Run(
        val onConflict: (File) -> Resolution,
        val progress: (Progress) -> Unit,
        val isCancelled: () -> Boolean,
        val total: Long,
    ) {
        var done = 0L
        var processed = 0
        var skipped = 0
        /** Files and folders a copy created that did not exist before, in creation order. */
        val created = ArrayList<File>()
    }

    private class CancelledSignal : RuntimeException()

    fun copy(sources: List<File>, destDir: File, onConflict: (File) -> Resolution, progress: (Progress) -> Unit, isCancelled: () -> Boolean): OpResult =
        transfer(sources, destDir, onConflict, progress, isCancelled, move = false)

    fun move(sources: List<File>, destDir: File, onConflict: (File) -> Resolution, progress: (Progress) -> Unit, isCancelled: () -> Boolean): OpResult =
        transfer(sources, destDir, onConflict, progress, isCancelled, move = true)

    private fun transfer(
        sources: List<File>, destDir: File, onConflict: (File) -> Resolution,
        progress: (Progress) -> Unit, isCancelled: () -> Boolean, move: Boolean,
    ): OpResult {
        sources.firstOrNull { !it.exists() }?.let { return OpResult.Failed(FailReason.SOURCE_MISSING, it.path) }
        sources.firstOrNull { it.isDirectory && isInside(destDir, it) }?.let { return OpResult.Failed(FailReason.INTO_ITSELF, it.path) }
        if (!destDir.isDirectory && !destDir.mkdirs()) return OpResult.Failed(FailReason.IO_ERROR, destDir.path)
        val run = Run(onConflict, progress, isCancelled, sources.sumOf { sizeOf(it) })
        return try {
            for (s in sources) {
                if (move && s.parentFile?.canonicalPath == destDir.canonicalPath) { run.skipped++; continue }
                if (move) moveOne(s, destDir, run) else copyOne(s, destDir, run)
            }
            OpResult.Done(run.processed, run.skipped)
        } catch (_: CancelledSignal) {
            if (!move) rollback(run)
            OpResult.Cancelled
        } catch (e: OpFailure) {
            if (!move) rollback(run)
            OpResult.Failed(e.reason, e.message)
        } catch (e: IOException) {
            if (!move) rollback(run)
            OpResult.Failed(if (e is java.io.FileNotFoundException) FailReason.SOURCE_MISSING else FailReason.IO_ERROR, e.message)
        }
    }

    /**
     * A copy that stops half-way removes what it created, newest first, so the destination is as it was.
     * Files it replaced cannot come back, and folders that already existed stay.
     */
    private fun rollback(run: Run) {
        for (f in run.created.asReversed()) f.delete() // a folder goes only once it is empty
    }

    private fun sizeOf(f: File): Long = if (f.isDirectory) f.walkTopDown().filter { it.isFile }.sumOf { it.length() } else f.length()

    /** Where [source] lands in [destDir] after asking about a conflict; null means skip. */
    private fun target(source: File, destDir: File, run: Run): File? {
        val t = File(destDir, source.name)
        if (!t.exists()) return t
        return when (run.onConflict(t)) {
            Resolution.SKIP -> null
            Resolution.KEEP_BOTH -> File(destDir, uniqueName(destDir, source.name))
            Resolution.REPLACE -> t
        }
    }

    private fun copyOne(source: File, destDir: File, run: Run) {
        val t = target(source, destDir, run) ?: run { run.skipped++; return }
        copyInto(source, t, run)
        run.processed++
    }

    /** Copies [source] to exactly [t]; folders merge into an existing folder, their files ask about conflicts. */
    private fun copyInto(source: File, t: File, run: Run) {
        if (source.isDirectory) {
            if (t.exists() && !t.isDirectory) t.delete()
            if (!t.isDirectory) {
                if (!t.mkdirs()) throw OpFailure(FailReason.IO_ERROR, t.path)
                run.created += t
            }
            val children = source.listFiles() ?: throw OpFailure(FailReason.IO_ERROR, source.path)
            for (c in children) {
                val ct = target(c, t, run) ?: run { run.skipped++; null } ?: continue
                copyInto(c, ct, run)
            }
        } else {
            copyFile(source, t, run)
        }
    }

    private fun copyFile(source: File, t: File, run: Run) {
        val part = File(t.parentFile, ".${t.name}.part")
        try {
            source.inputStream().use { input ->
                part.outputStream().use { out ->
                    val buf = ByteArray(bufferSize)
                    while (true) {
                        val n = input.read(buf)
                        if (n < 0) break
                        out.write(buf, 0, n)
                        run.done += n
                        run.progress(Progress(run.done, run.total, source.name))
                        if (run.isCancelled()) throw CancelledSignal()
                    }
                }
            }
            val existed = t.exists()
            if (existed && !t.delete()) throw OpFailure(FailReason.IO_ERROR, t.path)
            if (!part.renameTo(t)) throw OpFailure(FailReason.IO_ERROR, t.path)
            if (!existed) run.created += t
            t.setLastModified(source.lastModified())
        } catch (e: Throwable) {
            part.delete()
            throw e
        }
    }

    private fun moveOne(source: File, destDir: File, run: Run) {
        val t = target(source, destDir, run) ?: run { run.skipped++; return }
        moveInto(source, t, run)
        run.processed++
    }

    /**
     * Moves [source] to exactly [t]. A plain rename when possible; otherwise file by file, deleting each
     * source file only after its copy is complete. Skipped files stay where they were, and a source folder
     * is removed only once it is empty, so a merge, a skip or a cancel never loses data.
     */
    private fun moveInto(source: File, t: File, run: Run) {
        if (run.isCancelled()) throw CancelledSignal()
        if (!t.exists() && source.renameTo(t)) {
            run.done += sizeOf(t)
            run.progress(Progress(run.done, run.total, source.name))
            return
        }
        if (source.isDirectory) {
            if (t.exists() && !t.isDirectory) t.delete()
            if (!t.isDirectory && !t.mkdirs()) throw OpFailure(FailReason.IO_ERROR, t.path)
            val children = source.listFiles() ?: throw OpFailure(FailReason.IO_ERROR, source.path)
            for (c in children) {
                val ct = target(c, t, run) ?: run { run.skipped++; null } ?: continue
                moveInto(c, ct, run)
            }
            source.delete() // only succeeds when everything inside was moved
        } else {
            copyFile(source, t, run)
            if (run.isCancelled()) {
                // The copy is complete; finish this file so it is not left in two places, then stop.
                source.delete(); throw CancelledSignal()
            }
            source.delete()
        }
    }

    fun rename(file: File, newName: String): Result<File> {
        if (!validName(newName)) return Result.failure(OpFailure(FailReason.INVALID_NAME, newName))
        val t = File(file.parentFile, newName)
        val sameFile = t.exists() && t.canonicalPath.equals(file.canonicalPath, ignoreCase = true) && t.name != file.name
        if (t.exists() && !sameFile) return Result.failure(OpFailure(FailReason.NAME_EXISTS, newName))
        if (sameFile) {
            // Case-only rename on a case-insensitive volume: go through a temporary name.
            val tmp = File(file.parentFile, ".${file.name}.renaming")
            if (!file.renameTo(tmp) || !tmp.renameTo(t)) return Result.failure(OpFailure(FailReason.IO_ERROR, newName))
            return Result.success(t)
        }
        return if (file.renameTo(t)) Result.success(t) else Result.failure(OpFailure(FailReason.IO_ERROR, newName))
    }

    fun createFolder(parent: File, name: String): Result<File> {
        if (!validName(name)) return Result.failure(OpFailure(FailReason.INVALID_NAME, name))
        val d = File(parent, name)
        if (d.exists()) return Result.failure(OpFailure(FailReason.NAME_EXISTS, name))
        return if (d.mkdirs()) Result.success(d) else Result.failure(OpFailure(FailReason.IO_ERROR, name))
    }
}
