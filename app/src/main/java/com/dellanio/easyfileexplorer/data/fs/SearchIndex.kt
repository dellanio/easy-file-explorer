package com.dellanio.easyfileexplorer.data.fs

import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import java.io.File
import java.text.Normalizer

/** Name search below a folder: case and accent insensitive, skips hidden folders, stops at [limit]. */
class SearchIndex(private val lister: FileLister = FileLister()) {
    fun search(root: File, query: String, limit: Int = 500): Flow<FileItem> = flow {
        val needle = fold(query.trim())
        if (needle.isEmpty()) return@flow
        var found = 0
        val stack = ArrayDeque<File>().apply { add(root) }
        while (stack.isNotEmpty() && found < limit) {
            currentCoroutineContext().ensureActive()
            val dir = stack.removeLast()
            val children = dir.listFiles() ?: continue
            for (c in children) {
                if (c.name.startsWith(".")) continue
                if (fold(c.name).contains(needle)) {
                    emit(lister.toItem(c)); found++
                    if (found >= limit) break
                }
                if (c.isDirectory) stack.add(c)
            }
        }
    }

    companion object {
        private val marks = Regex("\\p{Mn}+")
        fun fold(s: String): String = marks.replace(Normalizer.normalize(s, Normalizer.Form.NFD), "").lowercase()
    }
}
