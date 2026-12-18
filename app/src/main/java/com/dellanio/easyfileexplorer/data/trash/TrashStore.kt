package com.dellanio.easyfileexplorer.data.trash

import com.dellanio.easyfileexplorer.data.fs.uniqueName
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import java.io.File
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

@Serializable
data class TrashEntry(val id: String, val originalPath: String, val deletedAt: Long, val size: Long, val isDir: Boolean) {
    val name: String get() = File(originalPath).name
}

/**
 * Trash of one volume: payloads live in "<volume>/.EasyTrash/<id>" (a rename, so even huge files are
 * trashed instantly) and "index.json" remembers where each came from. A ".nomedia" file keeps trashed
 * photos out of galleries.
 *
 * Every read-change-write of the index holds a lock shared by all stores of the same volume, and each
 * file is recorded right after it moves, so a failure or a crash never leaves an unlisted payload.
 * A corrupt index is kept aside and the entries are rebuilt from the payloads.
 */
class TrashStore(
    private val volumeRoot: File,
    private val clock: () -> Long = System::currentTimeMillis,
    private val mover: (File, File) -> Boolean = ::defaultMove,
) {
    private val dir = File(volumeRoot, ".EasyTrash")
    private val indexFile = File(dir, "index.json")
    private val lock: Any = locks.computeIfAbsent(runCatching { volumeRoot.canonicalPath }.getOrDefault(volumeRoot.absolutePath)) { Any() }

    fun list(): List<TrashEntry> = synchronized(lock) { read() }.sortedByDescending { it.deletedAt }

    fun totalSize(): Long = synchronized(lock) { read() }.sumOf { it.size }

    /**
     * Moves each file to the trash; files that cannot be moved stay where they are and are left out.
     * [onProgress] gets how many files were handled so far. The index is written at most every
     * half second and once at the end, so thousands of files do not rewrite it thousands of times; a
     * payload moved just before a crash is still listed, under "Recovered from trash" (see [read]).
     */
    fun trash(files: List<File>, onProgress: (Int) -> Unit = {}): List<TrashEntry> = synchronized(lock) {
        val added = ArrayList<TrashEntry>()
        var current = read()
        var dirty = false
        var lastWrite = System.nanoTime()
        ensureDir()
        files.forEachIndexed { i, f ->
            if (f.exists()) {
                val id = UUID.randomUUID().toString().replace("-", "").take(16)
                val payload = File(dir, id)
                val size = if (f.isDirectory) f.walkTopDown().filter { it.isFile }.sumOf { it.length() } else f.length()
                val entry = TrashEntry(id, f.absolutePath, clock(), size, f.isDirectory)
                val moved = runCatching { mover(f, payload) }.getOrDefault(false)
                if (!moved) {
                    if (payload.exists() && f.exists()) payload.deleteRecursively() // partial copy: original is intact
                } else {
                    current = current + entry
                    added += entry
                    dirty = true
                    if (System.nanoTime() - lastWrite > WRITE_EVERY_NS) { write(current); dirty = false; lastWrite = System.nanoTime() }
                }
            }
            onProgress(i + 1)
        }
        if (dirty) write(current)
        added
    }

    fun restore(entry: TrashEntry): Result<File> = runCatching {
        synchronized(lock) {
            val payload = File(dir, entry.id)
            check(payload.exists()) { "payload missing" }
            val original = File(entry.originalPath)
            val parent = original.parentFile!!.apply { mkdirs() }
            val target = File(parent, uniqueName(parent, original.name))
            if (!mover(payload, target)) error("could not restore ${entry.name}")
            write(read().filterNot { it.id == entry.id })
            target
        }
    }

    fun deletePermanently(entry: TrashEntry) = synchronized(lock) {
        File(dir, entry.id).deleteRecursively()
        write(read().filterNot { it.id == entry.id })
    }

    fun empty() = synchronized(lock) {
        read().forEach { File(dir, it.id).deleteRecursively() }
        write(emptyList())
    }

    /** Removes entries older than [days]; returns how many were removed. */
    fun purgeOlderThan(days: Int): Int = synchronized(lock) {
        val limit = clock() - days * 24L * 60 * 60 * 1000
        val (old, keep) = read().partition { it.deletedAt < limit }
        old.forEach { File(dir, it.id).deleteRecursively() }
        if (old.isNotEmpty()) write(keep)
        old.size
    }

    private fun ensureDir() {
        dir.mkdirs()
        File(dir, ".nomedia").let { if (!it.exists()) it.createNewFile() }
    }

    private fun read(): List<TrashEntry> {
        val listed = if (!indexFile.exists()) emptyList()
        else runCatching { json.decodeFromString(serializer, indexFile.readText()) }.getOrElse { return recover() }
        val known = listed.mapTo(HashSet()) { it.id }
        val orphans = payloads().filter { it.name !in known }
        if (orphans.isEmpty()) return listed
        val all = listed + orphans.map(::recovered)
        write(all)
        return all
    }

    private fun payloads(): List<File> = dir.listFiles().orEmpty()
        .filter { it.name != ".nomedia" && !it.name.startsWith("index.json") && !it.name.endsWith(".tmp") }

    private fun recovered(p: File): TrashEntry {
        val size = if (p.isDirectory) p.walkTopDown().filter { it.isFile }.sumOf { it.length() } else p.length()
        return TrashEntry(p.name, File(File(volumeRoot, "Recovered from trash"), p.name).absolutePath, p.lastModified(), size, p.isDirectory)
    }

    /** Keeps the unreadable index aside and lists every payload again, so nothing becomes invisible. */
    private fun recover(): List<TrashEntry> {
        indexFile.renameTo(File(dir, "index.json.corrupt-${clock()}"))
        val rebuilt = payloads().map(::recovered)
        write(rebuilt)
        return rebuilt
    }

    private fun write(entries: List<TrashEntry>) {
        ensureDir()
        val tmp = File(dir, "index.json.tmp")
        tmp.writeText(json.encodeToString(serializer, entries))
        if (!tmp.renameTo(indexFile)) { indexFile.delete(); tmp.renameTo(indexFile) }
    }

    companion object {
        private val locks = ConcurrentHashMap<String, Any>()
        private const val WRITE_EVERY_NS = 500_000_000L
        private val json = Json { ignoreUnknownKeys = true }
        private val serializer = ListSerializer(TrashEntry.serializer())

        /** Rename when possible; across volumes copy then delete, removing a partial copy on failure. */
        fun defaultMove(from: File, to: File): Boolean {
            if (from.renameTo(to)) return true
            return try {
                from.copyRecursively(to, overwrite = false) && from.deleteRecursively()
            } catch (e: Exception) {
                to.deleteRecursively(); false
            }
        }
    }
}
