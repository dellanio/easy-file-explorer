package com.dellanio.easyfileexplorer.data.clean

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File

/** The cleaner's last analysis, so opening the app does not walk and hash every volume again. */
@Serializable
data class CleanSnapshot(val takenAt: Long, val roots: List<String>, val candidates: List<Candidate>) {
    /** Usable while under a day old and taken on the same volumes that are mounted now. */
    fun isFresh(now: Long, currentRoots: List<String>): Boolean =
        now - takenAt in 0 until DAY_MS && roots.toSet() == currentRoots.toSet()

    companion object { const val DAY_MS = 24L * 60 * 60 * 1000 }
}

class CleanCache(private val dir: File) {
    private val json = Json { ignoreUnknownKeys = true }
    private val file get() = File(dir, "clean.json")

    fun load(): CleanSnapshot? =
        if (!file.exists()) null else runCatching { json.decodeFromString(CleanSnapshot.serializer(), file.readText()) }.getOrNull()

    fun save(s: CleanSnapshot) {
        dir.mkdirs()
        val tmp = File(dir, "clean.json.tmp")
        tmp.writeText(json.encodeToString(CleanSnapshot.serializer(), s))
        if (!tmp.renameTo(file)) { file.delete(); tmp.renameTo(file) }
    }
}
