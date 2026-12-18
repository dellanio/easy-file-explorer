package com.dellanio.easyfileexplorer.data.find

import com.dellanio.easyfileexplorer.data.fs.SearchIndex

data class IndexedFile(val path: String, val name: String, val size: Long, val modified: Long)

/**
 * Every file name on the disk, kept in memory so a search can run on each keystroke. Case and accent
 * insensitive; every word typed must appear; names that start with the first word come first, then the
 * newest.
 */
class NameIndex(entries: List<IndexedFile>) {
    private val folded = entries.map { SearchIndex.fold(it.name) to it }
    val size: Int get() = folded.size

    fun find(query: String, limit: Int = 200): List<IndexedFile> {
        val words = SearchIndex.fold(query).split(Regex("\\s+")).filter { it.isNotEmpty() }
        if (words.isEmpty()) return emptyList()
        return folded.asSequence()
            .filter { (n, _) -> words.all { n.contains(it) } }
            .sortedWith(compareBy<Pair<String, IndexedFile>> { (n, _) -> if (n.startsWith(words[0])) 0 else 1 }.thenByDescending { it.second.modified })
            .take(limit).map { it.second }.toList()
    }
}
