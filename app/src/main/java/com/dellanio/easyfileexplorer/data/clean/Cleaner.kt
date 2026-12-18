package com.dellanio.easyfileexplorer.data.clean

import com.dellanio.easyfileexplorer.data.trash.TrashStore
import java.io.File
import java.nio.file.Files

/**
 * Finds clean-up candidates on the given volume roots in one walk, then lets the user remove a reviewed
 * selection (to the trash by default). Large files are listed for review but not counted in [estimate]:
 * they are big, not junk.
 */
class Cleaner(
    private val roots: List<File>,
    private val installed: InstalledPackages,
    private val apkReader: (File) -> ApkInfo?,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    @Volatile private var results: Map<CleanGroup, List<Candidate>> = emptyMap()

    fun analyze(isCancelled: () -> Boolean = { false }) {
        val now = clock()
        val out = CleanGroup.entries.associateWith { mutableListOf<Candidate>() }
        val forDuplicates = ArrayList<File>()
        for (root in roots) {
            val stack = ArrayDeque<File>().apply { add(root) }
            while (stack.isNotEmpty()) {
                if (isCancelled()) return
                val d = stack.removeLast()
                val children = d.listFiles() ?: continue
                for (c in children) {
                    if (runCatching { Files.isSymbolicLink(c.toPath()) }.getOrDefault(false)) continue
                    if (c.isDirectory) {
                        if (d == root && c.name == ".EasyTrash") continue
                        if (CleanerRules.isThumbnailDir(c.name)) {
                            val size = c.walkTopDown().filter { it.isFile }.sumOf { it.length() }
                            if (size > 0) out.getValue(CleanGroup.THUMBNAILS) += Candidate(c.path, size, CleanGroup.THUMBNAILS, modified = c.lastModified())
                            continue
                        }
                        stack.add(c)
                        continue
                    }
                    val size = c.length(); val mod = c.lastModified()
                    fun add(g: CleanGroup, reason: String? = null) { out.getValue(g) += Candidate(c.path, size, g, reason, modified = mod) }
                    if (CleanerRules.isLarge(size)) add(CleanGroup.LARGE_FILES)
                    if (CleanerRules.isStaleTemp(c.name, mod, now)) add(CleanGroup.TEMP_FILES)
                    if (CleanerRules.isOldDownload(c.path, root.path, mod, now)) add(CleanGroup.OLD_DOWNLOADS)
                    if (c.name.endsWith(".apk", ignoreCase = true)) {
                        val info = runCatching { apkReader(c) }.getOrNull()
                        if (CleanerRules.isRedundantApk(info, installed)) add(CleanGroup.INSTALLED_APKS, info?.packageName)
                    }
                    if (size >= 1024) forDuplicates += c
                }
            }
            CleanerRules.emptyFolders(root).forEach { out.getValue(CleanGroup.EMPTY_FOLDERS) += Candidate(it.path, 0, CleanGroup.EMPTY_FOLDERS, modified = it.lastModified()) }
        }
        DuplicateFinder().find(forDuplicates, isCancelled).forEachIndexed { i, set ->
            set.forEachIndexed { j, f ->
                out.getValue(CleanGroup.DUPLICATES) += Candidate(f.path, f.length(), CleanGroup.DUPLICATES, duplicateSetId = "set$i", keep = j == 0, modified = f.lastModified())
            }
        }
        results = out.mapValues { (g, list) ->
            when (g) {
                CleanGroup.DUPLICATES -> list
                CleanGroup.LARGE_FILES -> CleanerRules.protectNewestChatBackups(list).sortedByDescending { it.size }
                else -> list.sortedByDescending { it.size }
            }
        }
    }

    val analyzed: Boolean get() = results.isNotEmpty()

    fun snapshot(takenAt: Long = clock()): CleanSnapshot =
        CleanSnapshot(takenAt, roots.map { it.path }, results.values.flatten())

    /** Loads a previous analysis instead of walking again; removal re-checks every item anyway. */
    fun restore(s: CleanSnapshot) {
        val byGroup = s.candidates.groupBy { it.group }
        results = CleanGroup.entries.associateWith { byGroup[it].orEmpty() }
    }

    fun candidates(group: CleanGroup): List<Candidate> = results[group].orEmpty()

    /** Bytes removable by default: every group but large files, duplicates minus the kept copy, each path once. */
    fun estimate(): Long = results.filterKeys { it != CleanGroup.LARGE_FILES }.values.flatten()
        .filterNot { it.keep }.distinctBy { it.path }.sumOf { it.size }

    /**
     * Removes the chosen candidates; returns how many were removed. The analysis may be old, so each
     * candidate is checked again first: an "empty" folder must still be empty, a file must still have the
     * size it had, and a duplicate is removed only while its kept copy still exists with the same content.
     */
    fun remove(chosen: List<Candidate>, permanent: Boolean): Int {
        val files = chosen.filter { stillValid(it) }.map { File(it.path) }.distinctBy { it.path }
        var removed = 0
        if (permanent) files.forEach { f ->
            val ok = if (f.isDirectory && isEmptyTree(f)) deleteEmptyTree(f) else f.deleteRecursively()
            if (ok) removed++
        }
        else files.groupBy { f -> roots.filter { f.path.startsWith(it.path + File.separator) }.maxByOrNull { it.path.length } }
            .forEach { (root, group) -> if (root != null) removed += TrashStore(root).trash(group).size }
        val gone = files.filterNot { it.exists() }.map { it.path }.toSet()
        results = results.mapValues { (_, list) -> list.filterNot { c -> c.path in gone || gone.any { c.path.startsWith(it + File.separator) } } }
        return removed
    }

    private fun stillValid(c: Candidate): Boolean {
        val f = File(c.path)
        if (!f.exists()) return false
        return when (c.group) {
            CleanGroup.EMPTY_FOLDERS -> f.isDirectory && isEmptyTree(f)
            CleanGroup.THUMBNAILS -> f.isDirectory
            CleanGroup.DUPLICATES -> {
                if (c.keep || f.length() != c.size) return false
                val kept = results[CleanGroup.DUPLICATES].orEmpty().firstOrNull { it.duplicateSetId == c.duplicateSetId && it.keep } ?: return false
                val k = File(kept.path)
                k.isFile && k.length() == f.length() && sha256(k).contentEquals(sha256(f))
            }
            else -> f.isFile && f.length() == c.size
        }
    }

    private fun isEmptyTree(d: File): Boolean = d.walkTopDown().none { it.isFile }

    /** Deletes a tree of folders only, deepest first, with plain delete(): a file that appears stops it. */
    private fun deleteEmptyTree(d: File): Boolean {
        d.walkBottomUp().forEach { if (it.isDirectory) it.delete() }
        return !d.exists()
    }

    private fun sha256(f: File): ByteArray {
        val md = java.security.MessageDigest.getInstance("SHA-256")
        f.inputStream().use { input -> val buf = ByteArray(1 shl 16); while (true) { val n = input.read(buf); if (n < 0) break; md.update(buf, 0, n) } }
        return md.digest()
    }
}
