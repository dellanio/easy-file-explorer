package com.dellanio.easyfileexplorer.data.find

import com.dellanio.easyfileexplorer.data.fs.Category
import com.dellanio.easyfileexplorer.data.fs.SearchIndex
import com.dellanio.easyfileexplorer.util.categoryOf

data class IndexedFile(val path: String, val name: String, val size: Long, val modified: Long, val category: Category = categoryOf(name))

enum class SizeFilter(val minBytes: Long) {
    ANY(0), OVER_10MB(10_000_000), OVER_100MB(100_000_000), OVER_1GB(1_000_000_000);
    fun accepts(size: Long) = size >= minBytes
}

enum class AgeFilter(val days: Int?) {
    ANY(null), DAY(1), WEEK(7), MONTH(30), YEAR(365);
    fun accepts(modified: Long, now: Long) = days == null || now - modified <= days * 24L * 60 * 60 * 1000
}

data class SearchResult(val items: List<IndexedFile>, val total: Int)

/** Narrows a search by kind of file, size and age; with no text typed, an active filter lists every match. */
data class SearchFilter(val category: Category? = null, val size: SizeFilter = SizeFilter.ANY, val age: AgeFilter = AgeFilter.ANY) {
    val isActive: Boolean get() = category != null || size != SizeFilter.ANY || age != AgeFilter.ANY
    fun accepts(f: IndexedFile, now: Long) = (category == null || f.category == category) && size.accepts(f.size) && age.accepts(f.modified, now)
}

/**
 * Every file name on the disk, kept in memory so a search can run on each keystroke. Case and accent
 * insensitive; every word typed must appear; names that start with the first word come first, then the
 * newest. With only a filter, matches come newest first.
 */
class NameIndex(entries: List<IndexedFile>) {
    private val folded = entries.map { SearchIndex.fold(it.name) to it }
    val size: Int get() = folded.size

    fun find(query: String, limit: Int = 200): List<IndexedFile> = find(query, SearchFilter(), 0L, limit)

    fun find(query: String, filter: SearchFilter, now: Long, limit: Int = 200): List<IndexedFile> = search(query, filter, now, limit).items

    /** The first [limit] matches in order, and how many matched in all. */
    fun search(query: String, filter: SearchFilter, now: Long, limit: Int = 200): SearchResult {
        val words = SearchIndex.fold(query).split(Regex("\\s+")).filter { it.isNotEmpty() }
        if (words.isEmpty() && !filter.isActive) return SearchResult(emptyList(), 0)
        val matches = folded.filter { (n, f) -> words.all { n.contains(it) } && filter.accepts(f, now) }
        val ordered = if (words.isEmpty()) matches.sortedByDescending { it.second.modified }
        else matches.sortedWith(compareBy<Pair<String, IndexedFile>> { (n, _) -> if (n.startsWith(words[0])) 0 else 1 }.thenByDescending { it.second.modified })
        return SearchResult(ordered.take(limit).map { it.second }, matches.size)
    }
}
