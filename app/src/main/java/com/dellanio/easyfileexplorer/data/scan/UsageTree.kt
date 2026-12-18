package com.dellanio.easyfileexplorer.data.scan

/** Lookups on a cached scan tree. */
object UsageTree {
    fun find(root: DirNode, path: String): DirNode? = pathTo(root, path)?.last()

    /** Nodes from [root] down to [path], or null when the scan does not have that folder. */
    fun pathTo(root: DirNode, path: String): List<DirNode>? {
        val out = mutableListOf(root)
        var node = root
        while (node.path != path) {
            node = node.children.firstOrNull { path == it.path || path.startsWith(it.path + "/") } ?: return null
            out += node
        }
        return out
    }

    /** Bytes in files directly inside [node] plus folders too small to keep their own node. */
    fun rest(node: DirNode): Long = (node.size - node.children.sumOf { it.size }).coerceAtLeast(0)
}
