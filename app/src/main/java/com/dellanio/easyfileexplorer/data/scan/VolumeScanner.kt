package com.dellanio.easyfileexplorer.data.scan

import kotlinx.serialization.Serializable
import java.io.File
import java.nio.file.Files
import java.util.PriorityQueue

@Serializable
data class DirNode(val path: String, val size: Long, val fileCount: Int, val children: List<DirNode>)

@Serializable
data class FileStat(val path: String, val size: Long, val modified: Long)

@Serializable
data class ScanResult(
    val root: String,
    val scannedAt: Long,
    val tree: DirNode,
    val largestFiles: List<FileStat>,
    val lockedDirs: List<String>,
)

class ScanCancelled : RuntimeException()

/**
 * Walks a volume once and sums sizes per folder. Iterative (deep trees cannot overflow the stack),
 * never follows symbolic links, and records folders it cannot read instead of failing.
 * Only folders of at least [minChildBytes] keep their own node, which bounds the cached tree.
 */
class VolumeScanner(
    private val listDir: (File) -> Array<File>? = { it.listFiles() },
    private val minChildBytes: Long = 1_000_000,
    private val topN: Int = 50,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    private class Frame(val dir: File, val entries: Array<File>) {
        var next = 0
        var size = 0L
        var count = 0
        val kids = ArrayList<DirNode>()
    }

    fun scan(root: File, progress: (Int) -> Unit, isCancelled: () -> Boolean): ScanResult {
        val locked = ArrayList<String>()
        val largest = PriorityQueue<FileStat>(compareBy { it.size })
        var files = 0
        val stack = ArrayDeque<Frame>()
        stack.addLast(Frame(root, listDir(root) ?: emptyArray<File>().also { locked += root.absolutePath }))
        var tree: DirNode? = null
        while (stack.isNotEmpty()) {
            val top = stack.last()
            if (top.next < top.entries.size) {
                val f = top.entries[top.next++]
                if (isSymlink(f)) continue
                if (f.isDirectory) {
                    if (isCancelled()) throw ScanCancelled()
                    val entries = listDir(f)
                    if (entries == null) { locked += f.absolutePath; continue }
                    stack.addLast(Frame(f, entries))
                } else {
                    val len = f.length()
                    top.size += len; top.count++
                    largest.add(FileStat(f.absolutePath, len, f.lastModified()))
                    if (largest.size > topN) largest.poll()
                    if (++files % 500 == 0) progress(files)
                }
            } else {
                stack.removeLast()
                val node = DirNode(top.dir.absolutePath, top.size, top.count, top.kids.sortedByDescending { it.size })
                val parent = stack.lastOrNull()
                if (parent == null) tree = node
                else {
                    parent.size += node.size; parent.count += node.fileCount
                    if (node.size >= minChildBytes) parent.kids += node
                }
            }
        }
        progress(files)
        return ScanResult(root.absolutePath, clock(), tree!!, largest.sortedByDescending { it.size }, locked)
    }

    private fun isSymlink(f: File) = runCatching { Files.isSymbolicLink(f.toPath()) }.getOrDefault(false)
}
